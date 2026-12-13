package com.example.util

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class KchatTransportType(val label: String) {
    WIFI("Wi-Fi"),
    CELLULAR("5G / Cellular"),
    ETHERNET("Ethernet"),
    VPN("VPN Tunnel"),
    BLUETOOTH("Bluetooth PAN"),
    OTHER("Network"),
    OFFLINE("Offline")
}

data class NetworkAdapterState(
    val isConnected: Boolean = false,
    val isValidated: Boolean = false,
    val transportType: KchatTransportType = KchatTransportType.OFFLINE,
    val interfaceName: String = "none",
    val downstreamKbps: Int = 0,
    val upstreamKbps: Int = 0,
    val isMetered: Boolean = false,
    val dnsCount: Int = 0,
    val hasWifiHardware: Boolean = true,
    val hasTelephonyHardware: Boolean = true,
    val lastUpdatedMs: Long = System.currentTimeMillis()
) {
    val recommendedImageMaxDim: Int
        get() = when {
            !isConnected -> 640
            isMetered || transportType == KchatTransportType.CELLULAR -> 680
            else -> 960
        }

    val recommendedImageMaxBytes: Int
        get() = when {
            !isConnected -> 180_000
            isMetered || transportType == KchatTransportType.CELLULAR -> 200_000
            else -> 320_000
        }

    val badgeLabel: String
        get() = when {
            !isConnected -> "Offline"
            isValidated && downstreamKbps >= 1000 -> "${transportType.label} · ${downstreamKbps / 1000} Mbps"
            isValidated -> "${transportType.label} · Live"
            else -> "${transportType.label} · Checking"
        }
}

class KchatNetworkAdapter(context: Context) {

    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val hasWifiHardware =
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI)
    private val hasTelephonyHardware =
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

    private val _state = MutableStateFlow(snapshotCurrentState())
    val state: StateFlow<NetworkAdapterState> = _state.asStateFlow()

    private var registered = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refreshNow()
        }

        override fun onLost(network: Network) {
            refreshNow()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            updateFrom(networkCapabilities, runCatching { connectivityManager.getLinkProperties(network) }.getOrNull())
        }

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            updateFrom(
                runCatching { connectivityManager.getNetworkCapabilities(network) }.getOrNull(),
                linkProperties
            )
        }
    }

    init {
        register()
    }

    fun register() {
        if (registered) return
        runCatching {
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
            registered = true
        }
        refreshNow()
    }

    fun unregister() {
        if (!registered) return
        runCatching {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
        registered = false
    }

    fun refreshNow() {
        _state.value = snapshotCurrentState()
    }

    private fun updateFrom(caps: NetworkCapabilities?, linkProps: LinkProperties?) {
        _state.value = buildState(caps, linkProps)
    }

    private fun snapshotCurrentState(): NetworkAdapterState {
        return try {
            val active = connectivityManager.activeNetwork ?: return offlineState()
            val caps = connectivityManager.getNetworkCapabilities(active) ?: return offlineState()
            val props = connectivityManager.getLinkProperties(active)
            buildState(caps, props)
        } catch (_: Exception) {
            offlineState()
        }
    }

    private fun offlineState() = NetworkAdapterState(
        isConnected = false,
        isValidated = false,
        transportType = KchatTransportType.OFFLINE,
        interfaceName = "none",
        hasWifiHardware = hasWifiHardware,
        hasTelephonyHardware = hasTelephonyHardware,
        lastUpdatedMs = System.currentTimeMillis()
    )

    private fun buildState(caps: NetworkCapabilities?, props: LinkProperties?): NetworkAdapterState {
        if (caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return offlineState()
        }
        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> KchatTransportType.VPN
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> KchatTransportType.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> KchatTransportType.ETHERNET
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> KchatTransportType.CELLULAR
            caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> KchatTransportType.BLUETOOTH
            else -> KchatTransportType.OTHER
        }
        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val unmetered = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

        return NetworkAdapterState(
            isConnected = true,
            isValidated = validated,
            transportType = transport,
            interfaceName = props?.interfaceName ?: "default",
            downstreamKbps = caps.linkDownstreamBandwidthKbps.coerceAtLeast(0),
            upstreamKbps = caps.linkUpstreamBandwidthKbps.coerceAtLeast(0),
            isMetered = !unmetered,
            dnsCount = props?.dnsServers?.size ?: 0,
            hasWifiHardware = hasWifiHardware,
            hasTelephonyHardware = hasTelephonyHardware,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }
}
