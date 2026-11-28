package com.unreal.solarsite.presentation.sites

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.rememberCameraPositionState
import com.unreal.solarsite.utils.rememberUserLocation
import org.koin.androidx.compose.koinViewModel

@Composable
fun SitesScreen(
    onAddClick: () -> Unit,
    onEditClick: (String) -> Unit,
    viewModel: SitesViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Reload sites everytime user come back to this screen
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.loadSites()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(19.0760, 72.8777), 10f) // Mumbai
    }
    val hasLocationPermission = rememberUserLocation(cameraPositionState = cameraPositionState, autoMoveOnStart = false)

    SitesContent(
        state = state,
        cameraPositionState = cameraPositionState,
        hasLocationPermission = hasLocationPermission,
        onAddClick = onAddClick,
        onEditClick = onEditClick,
        onDeleteConfirm = viewModel::deleteSite,
        onRetry = viewModel::loadSites
    )
}