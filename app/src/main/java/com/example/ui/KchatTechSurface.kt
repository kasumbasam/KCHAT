package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalKchatPalette
import com.example.util.KchatTransportType
import com.example.util.NetworkAdapterState
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun KchatTechAmbientBackground(
    modifier: Modifier = Modifier,
    showMeshImage: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalKchatPalette.current
    val transition = rememberInfiniteTransition(label = "kchat_tech_ambient")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        if (showMeshImage) {
            Image(
                painter = painterResource(id = R.drawable.img_kchat_tech_bg_1797158667258),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (palette.isLight) 0.09f else 0.36f,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Animated GPU aurora glow orbs + precision micro-grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val orb1Center = Offset(
                x = w * (0.78f + 0.08f * cos(phase)),
                y = h * (0.14f + 0.05f * sin(phase))
            )
            val orb2Center = Offset(
                x = w * (0.18f + 0.07f * sin(phase)),
                y = h * (0.80f + 0.06f * cos(phase))
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = if (palette.isLight) 0.12f else 0.18f),
                        palette.primaryBlue.copy(alpha = if (palette.isLight) 0.05f else 0.08f),
                        Color.Transparent
                    ),
                    center = orb1Center,
                    radius = size.maxDimension * 0.48f
                ),
                center = orb1Center,
                radius = size.maxDimension * 0.48f
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primaryBlue.copy(alpha = if (palette.isLight) 0.10f else 0.20f),
                        Color.Transparent
                    ),
                    center = orb2Center,
                    radius = size.maxDimension * 0.46f
                ),
                center = orb2Center,
                radius = size.maxDimension * 0.46f
            )

            val gridStep = 44.dp.toPx()
            val gridLineColor = palette.accent.copy(alpha = if (palette.isLight) 0.045f else 0.04f)
            var x = gridStep
            while (x < w) {
                drawLine(
                    color = gridLineColor,
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 1f
                )
                x += gridStep
            }
            var y = gridStep
            while (y < h) {
                drawLine(
                    color = gridLineColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
                y += gridStep
            }
        }

        // Subtle readability scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (palette.isLight) {
                            listOf(
                                palette.bg.copy(alpha = 0.72f),
                                palette.bg.copy(alpha = 0.86f),
                                palette.bg.copy(alpha = 0.92f)
                            )
                        } else {
                            listOf(
                                palette.bg.copy(alpha = 0.48f),
                                palette.bg.copy(alpha = 0.68f),
                                palette.bg.copy(alpha = 0.82f)
                            )
                        }
                    )
                )
        )

        content()
    }
}

@Composable
fun TechGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalKchatPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (highlighted) {
        Brush.linearGradient(
            colors = listOf(
                palette.accent.copy(alpha = 0.85f),
                palette.primaryBlue.copy(alpha = 0.65f),
                palette.accent.copy(alpha = 0.35f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                palette.accent.copy(alpha = if (palette.isLight) 0.22f else 0.26f),
                palette.border.copy(alpha = 0.8f),
                palette.primaryBlue.copy(alpha = if (palette.isLight) 0.16f else 0.20f)
            )
        )
    }

    val surfaceColor = if (palette.isLight) {
        palette.panel.copy(alpha = 0.92f)
    } else {
        palette.panel.copy(alpha = 0.80f)
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(surfaceColor)
            .border(1.dp, borderBrush, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content
    )
}

@Composable
fun NetworkStatusChip(
    networkState: NetworkAdapterState,
    pendingOutboxCount: Int,
    isFlushing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalKchatPalette.current
    val statusColor = when {
        !networkState.isConnected -> palette.danger
        isFlushing || pendingOutboxCount > 0 -> palette.accent
        networkState.isValidated -> palette.onlineGreen
        else -> Color(0xFFFACC15)
    }
    val label = when {
        !networkState.isConnected && pendingOutboxCount > 0 -> "Offline · $pendingOutboxCount queued"
        !networkState.isConnected -> "Offline"
        isFlushing -> "Syncing..."
        pendingOutboxCount > 0 -> "Sending ($pendingOutboxCount)"
        else -> networkState.badgeLabel
    }
    val icon = when {
        isFlushing -> Icons.Default.Sync
        !networkState.isConnected -> Icons.Default.WifiOff
        networkState.transportType == KchatTransportType.WIFI -> Icons.Default.Wifi
        networkState.transportType == KchatTransportType.CELLULAR -> Icons.Default.SignalCellularAlt
        networkState.transportType == KchatTransportType.VPN -> Icons.Default.VpnKey
        networkState.transportType == KchatTransportType.ETHERNET -> Icons.Default.Lan
        networkState.transportType == KchatTransportType.BLUETOOTH -> Icons.Default.Bluetooth
        else -> Icons.Default.Wifi
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = statusColor.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        modifier = modifier.testTag("network_status_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Icon(
                imageVector = icon,
                contentDescription = "Network adapter status",
                tint = statusColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
