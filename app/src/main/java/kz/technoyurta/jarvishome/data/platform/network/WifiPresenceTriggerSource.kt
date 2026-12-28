package kz.technoyurta.jarvishome.data.platform.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kz.technoyurta.jarvishome.core.runtime.TriggerEvent
import kz.technoyurta.jarvishome.core.runtime.TriggerSource

/**
 * Observes Wi-Fi transports through ConnectivityManager callbacks; it never scans nearby networks.
 *
 * SSID access is permission-gated by Android. Missing/hidden SSID is treated as
 * unknown, never as "away", to avoid accidental execution of departure rules.
 */
class WifiPresenceTriggerSource(
    context: Context,
    private val homeSsid: () -> String,
    private val previousPresence: () -> Boolean? = { null }
) : TriggerSource {
    override val id: String = "wifi_presence"

    private val appContext = context.applicationContext
    private val connectivity = appContext.getSystemService(ConnectivityManager::class.java)
    private val wifi = appContext.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    override fun events(): Flow<TriggerEvent> = callbackFlow {
        val configuredSsid = normalizeSsid(homeSsid())
        if (configuredSsid.isBlank()) {
            trySend(TriggerEvent.SourceUnavailable(id, "Home Wi-Fi network is not configured."))
            close()
            return@callbackFlow
        }

        val hasLocationPermission =
            appContext.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                appContext.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasLocationPermission) {
            trySend(TriggerEvent.SourceUnavailable(id, "Location permission is required to identify the connected Wi-Fi network."))
            close()
            return@callbackFlow
        }

        val wifiNetworks = mutableSetOf<Network>()
        var lastKnownPresence: Boolean? = previousPresence()
        val closeSource: () -> Unit = { close() }

        fun publish(isHome: Boolean) {
            val previous = lastKnownPresence
            lastKnownPresence = isHome
            if (previous == null) {
                // First-ever baseline: publish it, but only an initial home state may run a home rule.
                trySend(TriggerEvent.PresenceInitialized(isHome))
                if (isHome) trySend(TriggerEvent.PresenceChanged(true))
            } else if (previous != isHome) {
                trySend(TriggerEvent.PresenceChanged(isHome))
            }
        }

        fun readSsid(capabilities: NetworkCapabilities): String? {
            if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return null
            @Suppress("DEPRECATION")
            val info = try { wifi.connectionInfo } catch (_: SecurityException) { null } ?: return null
            val ssid = info.ssid
            if (ssid.isNullOrBlank() || ssid == WifiManager.UNKNOWN_SSID) return null
            return normalizeSsid(ssid)
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                wifiNetworks.add(network)
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return
                wifiNetworks.add(network)
                val ssid = readSsid(capabilities) ?: run {
                    trySend(TriggerEvent.SourceUnavailable(id, "Android did not expose the current Wi-Fi name."))
                    closeSource()
                    return
                }
                publish(ssid == configuredSsid)
            }

            override fun onLost(network: Network) {
                wifiNetworks.remove(network)
                if (wifiNetworks.isEmpty()) publish(false)
            }
        }

        try {
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            // This observes Wi-Fi transports even when the access point has no internet.
            connectivity.registerNetworkCallback(request, callback)
        } catch (security: SecurityException) {
            trySend(TriggerEvent.SourceUnavailable(id, "Wi-Fi identity permission was denied."))
            close()
            return@callbackFlow
        }

        // Network callbacks are replayed for matching networks, but explicitly establish
        // an away baseline when the service starts with no Wi-Fi transport at all.
        val existingWifiNetworks = connectivity.allNetworks.filter { network ->
            connectivity.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
        wifiNetworks.addAll(existingWifiNetworks)
        if (existingWifiNetworks.isEmpty()) publish(false)

        awaitClose { connectivity.unregisterNetworkCallback(callback) }
    }

    private fun normalizeSsid(value: String): String =
        value.removeSurrounding("\"")

}
