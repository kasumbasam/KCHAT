package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalKchatPalette
import com.example.util.DeviceDriverSnapshot
import com.example.util.KchatTransportType
import com.example.util.NetworkAdapterState
import com.example.util.SystemDriverStatus

@Composable
fun SystemDriversScreenContent(
    networkState: NetworkAdapterState,
    driverSnapshot: DeviceDriverSnapshot,
    pendingOutboxCount: Int,
    isFlushingOutbox: Boolean,
    adaptiveMediaEnabled: Boolean,
    onRefreshAndFlush: () -> Unit,
    onSetAdaptiveMediaEnabled: (Boolean) -> Unit
) {
    val palette = LocalKchatPalette.current
    val healthTint = when {
        !networkState.isConnected -> palette.danger
        networkState.isValidated -> palette.onlineGreen
        else -> Color(0xFFFACC15)
    }
    val transportIcon = when {
        !networkState.isConnected -> Icons.Default.WifiOff
        networkState.transportType == KchatTransportType.WIFI -> Icons.Default.Wifi
        networkState.transportType == KchatTransportType.CELLULAR -> Icons.Default.SignalCellularAlt
        networkState.transportType == KchatTransportType.ETHERNET -> Icons.Default.Lan
        else -> Icons.Default.Router
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Network Adapter Hero Card
        TechGlassCard(
            highlighted = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(healthTint.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = transportIcon,
                            contentDescription = "Active Network Transport",
                            tint = healthTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (networkState.isConnected) {
                                "${networkState.transportType.label} Adapter"
                            } else {
                                "Offline Mode (Outbox Queued)"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.text,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Interface: ${networkState.interfaceName} · " +
                                if (networkState.isValidated) "Validated route" else "Waiting for route",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = healthTint.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (networkState.isConnected && networkState.isValidated) "LIVE" else if (networkState.isConnected) "SYNC" else "OFFLINE",
                            color = healthTint,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DriverMetricPill(
                        label = "Downlink",
                        value = if (networkState.downstreamKbps > 0) "${networkState.downstreamKbps / 1000} Mbps" else "—",
                        modifier = Modifier.weight(1f)
                    )
                    DriverMetricPill(
                        label = "Uplink",
                        value = if (networkState.upstreamKbps > 0) "${networkState.upstreamKbps / 1000} Mbps" else "—",
                        modifier = Modifier.weight(1f)
                    )
                    DriverMetricPill(
                        label = "Metering",
                        value = if (!networkState.isConnected) "Cached" else if (networkState.isMetered) "Metered" else "Unmetered",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DriverMetricPill(
                        label = "DNS Servers",
                        value = "${networkState.dnsCount}",
                        modifier = Modifier.weight(1f)
                    )
                    DriverMetricPill(
                        label = "Outbox Queue",
                        value = if (pendingOutboxCount == 0) "Clear" else "$pendingOutboxCount pending",
                        modifier = Modifier.weight(1f)
                    )
                    DriverMetricPill(
                        label = "Free Storage",
                        value = "${driverSnapshot.freeStorageMb} MB",
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = onRefreshAndFlush,
                    enabled = !isFlushingOutbox,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sync_network_drivers_button")
                ) {
                    if (isFlushingOutbox) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Synchronizing Outbox & Adapters...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (pendingOutboxCount > 0) {
                                "Flush $pendingOutboxCount Queued Message(s) & Sync"
                            } else {
                                "Sync Cloud & Refresh Adapters"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Smart Adaptive Media Codec Toggle Card
        TechGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Smart Adaptive Media Compression",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.text,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (adaptiveMediaEnabled) {
                            "Auto-scales uploads (${networkState.recommendedImageMaxDim}px · ${networkState.recommendedImageMaxBytes / 1000}KB) based on ${networkState.transportType.label}"
                        } else {
                            "Fixed 720px · 280KB media encoding preset"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                }
                Switch(
                    checked = adaptiveMediaEnabled,
                    onCheckedChange = onSetAdaptiveMediaEnabled,
                    modifier = Modifier.testTag("adaptive_media_switch")
                )
            }
        }

        Text(
            text = "Device Hardware & Software Drivers",
            style = MaterialTheme.typography.titleMedium,
            color = palette.text,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp)
        )

        driverSnapshot.drivers.forEach { drv ->
            DriverStatusTile(driver = drv)
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun DriverMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalKchatPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.panel2.copy(alpha = 0.85f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.muted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = palette.accent,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DriverStatusTile(driver: SystemDriverStatus) {
    val palette = LocalKchatPalette.current
    val icon = when (driver.id) {
        "net_adapter" -> Icons.Default.Router
        "cloud_sync" -> Icons.Default.CloudDone
        "adaptive_codec" -> Icons.Default.Speed
        "audio_driver" -> Icons.Default.Mic
        "camera_driver" -> Icons.Default.CameraAlt
        "contacts_driver" -> Icons.Default.Contacts
        "security_driver" -> Icons.Default.Security
        else -> Icons.Default.Memory
    }
    val statusColor = if (driver.healthy) palette.onlineGreen else Color(0xFFFACC15)

    TechGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.primaryBlue.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = driver.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.text,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = palette.panel2
                    ) {
                        Text(
                            text = driver.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = driver.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
            }
            Icon(
                imageVector = if (driver.healthy) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = if (driver.healthy) "Driver active" else "Attention needed",
                tint = statusColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
