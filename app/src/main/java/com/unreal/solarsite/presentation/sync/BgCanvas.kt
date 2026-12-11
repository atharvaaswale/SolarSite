package com.unreal.solarsite.presentation.sync

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private val BgCanvas = Color(0xFFF8FAFC)
private val CardBg = Color.White
private val SurfaceMuted = Color(0xFFF1F5F9)
private val TextPrimary = Color(0xFF0F172A)
private val TextSecondary = Color(0xFF64748B)
private val ActiveRust = Color(0xFF8B3A00)
private val SyncedGreen = Color(0xFF16A34A)

enum class SyncItemStatus {
    PENDING,
    SYNCING,
    SYNCED,
    FAILED
}

data class SyncQueueItemUi(
    val siteId: String,
    val siteName: String,
    val clientName: String,
    val hasPendingPhoto: Boolean,
    val status: SyncItemStatus,
    val lastUpdatedLabel: String,
    val errorMessage: String? = null
)

data class SyncUiState(
    val isSyncingAll: Boolean = false,
    val lastSyncTimeLabel: String = "Not synced yet",
    val items: List<SyncQueueItemUi> = emptyList()
) {
    val pendingCount: Int get() = items.count { it.status == SyncItemStatus.PENDING || it.status == SyncItemStatus.FAILED }
    val syncedCount: Int get() = items.count { it.status == SyncItemStatus.SYNCED }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncScreen(
    uiState: SyncUiState = SyncUiState(),
    onSyncAllClick: () -> Unit = {},
    onRetryItemClick: (String) -> Unit = {}
) {
    Scaffold(
        containerColor = BgCanvas,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgCanvas),
                title = {
                    Text(
                        text = "Data & Photo Sync",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Top Sync Summary & Primary Action Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardBg,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (uiState.pendingCount > 0) {
                                        "${uiState.pendingCount} Survey${if (uiState.pendingCount > 1) "s" else ""} Pending"
                                    } else {
                                        "All Surveys Up to Date"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Last sync: ${uiState.lastSyncTimeLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (uiState.pendingCount > 0) ActiveRust.copy(alpha = 0.1f)
                                        else SyncedGreen.copy(alpha = 0.1f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (uiState.pendingCount > 0) Icons.Default.CloudUpload else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (uiState.pendingCount > 0) ActiveRust else SyncedGreen,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        // Metric Pills Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SyncStatBox(
                                label = "Pending Queue",
                                count = uiState.pendingCount,
                                accentColor = ActiveRust,
                                modifier = Modifier.weight(1f)
                            )
                            SyncStatBox(
                                label = "Synced to Cloud",
                                count = uiState.syncedCount,
                                accentColor = SyncedGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Button(
                            onClick = onSyncAllClick,
                            enabled = !uiState.isSyncingAll && uiState.pendingCount > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = ActiveRust),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (uiState.isSyncingAll) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Syncing Surveys & Photos...", fontWeight = FontWeight.SemiBold)
                            } else {
                                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.pendingCount > 0) "Sync Now (${uiState.pendingCount})" else "Everything Synced",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 2. Section Header
            item {
                Text(
                    text = "SYNC QUEUE",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // 3. Queue Items or Empty State
            if (uiState.items.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No surveys in the sync queue yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(items = uiState.items, key = { it.siteId }) { item ->
                    SyncQueueRow(
                        item = item,
                        onRetryClick = { onRetryItemClick(item.siteId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncStatBox(
    label: String,
    count: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceMuted)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = accentColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun SyncQueueRow(
    item: SyncQueueItemUi,
    onRetryClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardBg,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Status Indicator Badge
            val (badgeBg, badgeTint, statusIcon) = when (item.status) {
                SyncItemStatus.SYNCED -> Triple(SyncedGreen.copy(alpha = 0.12f), SyncedGreen, Icons.Default.CheckCircle)
                SyncItemStatus.FAILED -> Triple(Color(0xFFDC2626).copy(alpha = 0.12f), Color(0xFFDC2626), Icons.Default.ErrorOutline)
                else -> Triple(ActiveRust.copy(alpha = 0.12f), ActiveRust, Icons.Default.CloudUpload)
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.siteName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.clientName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.hasPendingPhoto) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(SurfaceMuted)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                tint = ActiveRust,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Photo",
                                style = MaterialTheme.typography.labelSmall,
                                color = ActiveRust,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (item.status == SyncItemStatus.FAILED && !item.errorMessage.isNullOrBlank()) {
                    Text(
                        text = item.errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFDC2626),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = item.lastUpdatedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            when (item.status) {
                SyncItemStatus.SYNCING -> CircularProgressIndicator(
                    color = ActiveRust,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
                SyncItemStatus.FAILED -> TextButton(onClick = onRetryClick) {
                    Text("Retry", color = ActiveRust, fontWeight = FontWeight.SemiBold)
                }
                SyncItemStatus.PENDING -> Text(
                    text = "Queued",
                    style = MaterialTheme.typography.labelSmall,
                    color = ActiveRust,
                    fontWeight = FontWeight.SemiBold
                )
                SyncItemStatus.SYNCED -> Text(
                    text = "Synced",
                    style = MaterialTheme.typography.labelSmall,
                    color = SyncedGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SyncScreenPreview() {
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