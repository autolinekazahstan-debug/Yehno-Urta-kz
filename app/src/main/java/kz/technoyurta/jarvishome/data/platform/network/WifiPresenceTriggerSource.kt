package kz.technoyurta.jarvishome.data.platform.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kz.technoyurta.jarvishome.core.runtime.TriggerEvent
import kz.technoyurta.jarvishome.core.runtime.TriggerSource

/**
 * Observes the default network; it never scans nearby networks.
 *
 * SSID access is permission-gated by Android. Missing/hidden SSID is treated as
 * unknown, never as "away", to avoid accidental execution of departure rules.
 */
class WifiPresenceTriggerSource(
    context: Context,
    private val homeSsid: () -> String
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

        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            trySend(TriggerEvent.SourceUnavailable(id, "Location permission is required to identify the connected Wi-Fi network."))
            close()
            return@callbackFlow
        }

        var defaultNetwork: Network? = null
        var lastKnownPresence: Boolean? = null

        fun publish(isHome: Boolean) {
            val previous = lastKnownPresence
            lastKnownPresence = isHome
            if (previous == null) {
                // Establish a baseline without firing an "away" automation at startup.
                if (isHome) trySend(TriggerEvent.PresenceChanged(true))
            } else if (previous != isHome) {
                trySend(TriggerEvent.PresenceChanged(isHome))
            }
        }

        fun readSsid(capabilities: NetworkCapabilities): String? {
            if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return null
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                capabilities.transportInfo as? WifiInfo
            } else {
                @Suppress("DEPRECATION")
                wifi.connectionInfo
            } ?: return null
            val ssid = info.ssid
            if (ssid.isNullOrBlank() || ssid == WifiManager.UNKNOWN_SSID) return null
            return normalizeSsid(ssid)
        }

        val callback = object : ConnectivityManager.NetworkCallback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) FLAG_INCLUDE_LOCATION_INFO else 0
        ) {
            override fun onAvailable(network: Network) {
                defaultNetwork = network
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                if (defaultNetwork != network) return
                if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    publish(false)
                    return
                }
                val ssid = readSsid(capabilities) ?: run {
                    trySend(TriggerEvent.SourceUnavailable(id, "Android did not expose the current Wi-Fi name."))
                    return
                }
                publish(ssid == configuredSsid)
            }

            override fun onLost(network: Network) {
                if (defaultNetwork == network) {
                    defaultNetwork = null
                    publish(false)
                }
            }
        }

        try {
            connectivity.registerDefaultNetworkCallback(callback)
            connectivity.activeNetwork?.let { active ->
                defaultNetwork = active
                connectivity.getNetworkCapabilities(active)?.let { capabilities ->
                    if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                        val ssid = readSsid(capabilities)
                        if (ssid != null) publish(ssid == configuredSsid)
                        else trySend(TriggerEvent.SourceUnavailable(id, "Android did not expose the current Wi-Fi name."))
                    } else {
                        publish(false)
                    }
                }
            }
        } catch (security: SecurityException) {
            trySend(TriggerEvent.SourceUnavailable(id, "Wi-Fi identity permission was denied."))
            close()
            return@callbackFlow
        }

        awaitClose { connectivity.unregisterNetworkCallback(callback) }
    }

    private fun normalizeSsid(value: String): String =
        value.trim().removeSurrounding("\"").lowercase(Locale.ROOT)

    private companion object {
        const val FLAG_INCLUDE_LOCATION_INFO = 1
    }
}
