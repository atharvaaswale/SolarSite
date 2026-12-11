package com.unreal.solarsite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.unreal.solarsite.presentation.dashboard.DashboardScreen
import com.unreal.solarsite.presentation.sites.SitesScreen
import com.unreal.solarsite.presentation.boundary.PolygonBoundaryScreen
import com.unreal.solarsite.presentation.navigation.AppDestinations
import com.unreal.solarsite.presentation.navigation.SolarSiteBottomBar
import com.unreal.solarsite.presentation.navigation.TopLevelDestination
import com.unreal.solarsite.presentation.siteform.SiteFormScreen
import com.unreal.solarsite.presentation.siteform.SiteFormViewModel
import com.unreal.solarsite.presentation.sync.SyncItemStatus
import com.unreal.solarsite.presentation.sync.SyncQueueItemUi
import com.unreal.solarsite.presentation.sync.SyncScreen
import com.unreal.solarsite.presentation.sync.SyncUiState
import com.unreal.solarsite.ui.theme.SolarSiteTheme
import org.koin.androidx.compose.koinViewModel
import android.graphics.Color as AndroidColor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                scrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.TRANSPARENT
            )
        )
        setContent {
            SolarSiteTheme {
                MainLayout()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainLayout() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    // Resolve the active screen title dynamically
    val currentTopBarTitle = TopLevelDestination.entries
        .firstOrNull { it.route == currentRoute }
        ?.label ?: "SolarSite"

    val topLevelRoutes = TopLevelDestination.entries.map { it.route }
    val showTopBar = currentRoute in topLevelRoutes
    val isTopLevel = showTopBar
    Scaffold(
        topBar = {
            /*TopAppBar(
                title = {
                    Text(
                        text = currentTopBarTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

            )*/

            if (showTopBar) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding() // Pushes below the clock/battery icons cleanly
                        .padding(horizontal = 20.dp, vertical = 8.dp) // Tight, controlled height
                ) {
                    Text(
                        text = currentTopBarTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        },
        containerColor = Color(0xFFF8F9FF),
        bottomBar = {
            if (showTopBar) {
                SolarSiteBottomBar(
                    currentRoute = currentRoute,
                    onNavigateToDestination = { destination ->
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            //avoid multi copies of same screen
                            launchSingleTop = true
                            restoreState =
                                true //restore state when selecting previously selected tab
                        }
                    }
                )
            }        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.HOME.route,
            modifier = Modifier.padding(
                if (isTopLevel) innerPadding
                else PaddingValues(bottom = innerPadding.calculateBottomPadding())
            )
        ) {
            composable(TopLevelDestination.HOME.route) {
                DashboardScreen(
                    onNewSurveyClick = { navController.navigate("site_form") },
                    onSiteClick = { siteId -> navController.navigate("site_form?siteId=$siteId") },
                    onSeeAllSitesClick = {
                        // Navigate to your Sites tab route
                        navController.navigate("sites") {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(TopLevelDestination.SITES.route) {
                SitesScreen(
                    onAddClick = { navController.navigate(AppDestinations.createSiteFormRoute()) },
                    onEditClick = { siteId ->
                        navController.navigate(AppDestinations.createSiteFormRoute(siteId))
                    }
                )
            }
            composable(
                route = AppDestinations.SITE_FORM,
                arguments = listOf(
                    navArgument("siteId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val siteId = backStackEntry.arguments?.getString("siteId")
                val formViewModel: SiteFormViewModel = koinViewModel()
                val formState by formViewModel.uiState.collectAsStateWithLifecycle()

                val savedStateHandle = backStackEntry.savedStateHandle
                val returnedArea by savedStateHandle.getStateFlow<Double?>("calculated_area", null)
                    .collectAsStateWithLifecycle()
                val returnedGeoJson by savedStateHandle.getStateFlow<String?>("boundary_geojson", null)
                    .collectAsStateWithLifecycle()
                val returnedPoints by savedStateHandle.getStateFlow("point_count", 0)
                    .collectAsStateWithLifecycle()
                val returnedLat by savedStateHandle.getStateFlow<Double?>("centroid_lat", null)
                    .collectAsStateWithLifecycle()
                val returnedLng by savedStateHandle.getStateFlow<Double?>("centroid_lng", null)
                    .collectAsStateWithLifecycle()

                LaunchedEffect(returnedArea, returnedGeoJson) {
                    if (returnedArea != null && returnedGeoJson != null) {
                        formViewModel.onPolygonResult(
                            areaSqm = returnedArea!!,
                            geoJson = returnedGeoJson!!,
                            pointCount = returnedPoints,
                            lat = returnedLat,
                            lng = returnedLng
                        )
                        savedStateHandle.remove<Double>("calculated_area")
                        savedStateHandle.remove<String>("boundary_geojson")
                        savedStateHandle.remove<Int>("point_count")
                        savedStateHandle.remove<Double>("centroid_lat")
                        savedStateHandle.remove<Double>("centroid_lng")
                    }
                }

                SiteFormScreen(
                    siteId = siteId,
                    onBackClick = { navController.popBackStack() },
                    onOpenBoundaryMap = {
                        backStackEntry.savedStateHandle["initial_geojson"] = formState.boundaryGeoJson
                        navController.navigate(AppDestinations.POLYGON_MAP)
                    }
                )
            }
            composable(TopLevelDestination.SYNC.route) {
                Text(text = "Sync Screen Content", modifier = Modifier.padding(16.dp))
                SyncScreen(
                    uiState = SyncUiState(
                        lastSyncTimeLabel = "Today, 10:15 PM",
                        items = listOf(
                            SyncQueueItemUi("1", "Emerald Towers Survey", "Karan Malhotra", true, SyncItemStatus.PENDING, "Captured 2m ago"),
                            SyncQueueItemUi("2", "Horizon Heights", "Rohan Desai", true, SyncItemStatus.FAILED, "Failed 5m ago", "Network timeout"),
                            SyncQueueItemUi("3", "Silver Oaks Complex", "Meera Nair", false, SyncItemStatus.SYNCED, "Synced Today, 9:40 PM")
                        )
                    )
                )
            }
            composable("polygon_map") {
                val initialGeoJson = navController.previousBackStackEntry
                    ?.savedStateHandle
                    ?.get<String>("initial_geojson")

                PolygonBoundaryScreen(
                    initialGeoJson = initialGeoJson,
                    onBackClick = { navController.popBackStack() },
                    onConfirmBoundary = { result ->
                        navController.previousBackStackEntry?.savedStateHandle?.apply {
                            set("calculated_area", result.areaSqm)
                            set("boundary_geojson", result.geoJsonString)
                            set("point_count", result.pointCount)
                            set("centroid_lat", result.centroidLat)
                            set("centroid_lng", result.centroidLng)
                        }
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun GreetingPreview() {
    SolarSiteTheme {
        MainLayout()
    }
}