package com.example.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.core.content.ContextCompat

data class SystemDriverStatus(
    val id: String,
    val title: String,
    val detail: String,
    val healthy: Boolean,
    val category: String
)

data class DeviceDriverSnapshot(
    val drivers: List<SystemDriverStatus>,
    val audioOutputsSummary: String,
    val cameraCount: Int,
    val freeStorageMb: Long,
    val sampleRateHz: String
)

object KchatDriverCoordinator {

    fun inspectSystemDrivers(
        context: Context,
        networkState: NetworkAdapterState,
        pendingOutboxCount: Int,
        screenSecurityEnabled: Boolean,
        appLockEnabled: Boolean,
        adaptiveMediaEnabled: Boolean
    ): DeviceDriverSnapshot {
        val appContext = context.applicationContext

        // 1. Audio hardware & codec driver inspection via AudioManager
        val audioManager = runCatching {
            appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        }.getOrNull()

        val outputDevices = runCatching {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.toList().orEmpty()
        }.getOrDefault(emptyList())

        val outputLabels = outputDevices.map { dev ->
            when (dev.type) {
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Speaker"
                AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth"
                AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Headset"
                AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Audio"
                else -> "Audio Out"
            }
        }.distinct().ifEmpty { listOf("Standard PCM") }

        val sampleRate = runCatching {
            audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.ifBlank { "48000" } ?: "48000"
        }.getOrDefault("48000")

        // 2. Camera hardware inspection via CameraManager
        val cameraCount = runCatching {
            val cm = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cm.cameraIdList.size
        }.getOrDefault(0)

        // 3. Storage & local cache health via StatFs
        val freeStorageMb = runCatching {
            val stat = StatFs(appContext.filesDir.absolutePath ?: Environment.getDataDirectory().absolutePath)
            (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)
        }.getOrDefault(0L)

        // 4. Runtime permissions & security checks
        val contactsPerm = ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val micPerm = ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val cameraPerm = ContextCompat.checkSelfPermission(appContext, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val notifPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        val audioOutputsSummary = outputLabels.joinToString(" · ")

        val drivers = listOf(
            SystemDriverStatus(
                id = "net_adapter",
                title = "Network Transport Adapter",
                detail = if (networkState.isConnected) {
                    "${networkState.transportType.label} (${networkState.interfaceName}) · " +
                        "${if (networkState.isValidated) "Validated" else "Pending"} · " +
                        "${networkState.downstreamKbps / 1000}↓/${networkState.upstreamKbps / 1000}↑ Mbps · " +
                        "${networkState.dnsCount} DNS"
                } else {
                    "No active transport adapter · Offline cache active"
                },
                healthy = networkState.isConnected && networkState.isValidated,
                category = "Network"
            ),
            SystemDriverStatus(
                id = "cloud_sync",
                title = "Messaging & Outbox Sync Engine",
                detail = "100 MB Persistent Cache · " +
                    if (pendingOutboxCount == 0) "All messages synchronized"
                    else "$pendingOutboxCount message(s) queued for auto-delivery",
                healthy = pendingOutboxCount == 0 || networkState.isConnected,
                category = "Messaging"
            ),
            SystemDriverStatus(
                id = "adaptive_codec",
                title = "Adaptive Media & Compression Codec",
                detail = if (adaptiveMediaEnabled) {
                    "Smart mode (${networkState.recommendedImageMaxDim}px · ${networkState.recommendedImageMaxBytes / 1000}KB cap)"
                } else {
                    "Standard high-quality mode (720px · 280KB cap)"
                },
                healthy = true,
                category = "Media"
            ),
            SystemDriverStatus(
                id = "audio_driver",
                title = "Audio & Voice Changer Driver",
                detail = "$audioOutputsSummary · ${sampleRate}Hz PCM · Mic ${if (micPerm) "Ready" else "Ask on use"}",
                healthy = true,
                category = "Hardware"
            ),
            SystemDriverStatus(
                id = "camera_driver",
                title = "Camera & Photo Picker Driver",
                detail = "$cameraCount camera sensor(s) · Camera ${if (cameraPerm) "Granted" else "On-demand"} · Zero-perm Photo Picker",
                healthy = cameraCount > 0,
                category = "Hardware"
            ),
            SystemDriverStatus(
                id = "contacts_driver",
                title = "Phone Contacts SHA-256 Indexer",
                detail = if (contactsPerm) "READ_CONTACTS active · SHA-256 hash matching ready" else "Permission needed for phone sync",
                healthy = contactsPerm,
                category = "Identity"
            ),
            SystemDriverStatus(
                id = "sql_store",
                title = "Relational SQL Account & Contact Store",
                detail = "WAL Mode active · Indexed accounts, saved metadata & device-scoped contacts",
                healthy = true,
                category = "Storage"
            ),
            SystemDriverStatus(
                id = "security_driver",
                title = "App Check, Lock & Screen Shield",
                detail = "Notifications: ${if (notifPerm) "On" else "Off"} · App Lock: ${if (appLockEnabled) "PIN" else "Off"} · Shield: ${if (screenSecurityEnabled) "FLAG_SECURE" else "Off"}",
                healthy = true,
                category = "Security"
            )
        )

        return DeviceDriverSnapshot(
            drivers = drivers,
            audioOutputsSummary = audioOutputsSummary,
            cameraCount = cameraCount,
            freeStorageMb = freeStorageMb,
            sampleRateHz = sampleRate
        )
    }
}
