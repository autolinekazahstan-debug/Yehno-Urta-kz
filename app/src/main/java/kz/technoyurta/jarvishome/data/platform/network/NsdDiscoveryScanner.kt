package kz.technoyurta.jarvishome.data.platform.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.util.Locale

/**
 * Discovers explicitly supported DNS-SD service types on the current local network.
 * Discovery is informational only: it does not pair with or control the advertised device.
 */
data class DiscoveredLanService(
    val serviceName: String,
    val serviceType: String,
    val hostAddress: String?,
    val port: Int
) {
    val endpoint: String
        get() = hostAddress?.let { "$it:$port" } ?: "Адрес пока не предоставлен"
}

data class NsdScanProgress(val currentType: String, val index: Int, val total: Int)

class NsdDiscoveryScanner(context: Context) {
    private val manager = context.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager

    suspend fun scan(
        onProgress: (NsdScanProgress) -> Unit = {},
        onService: (DiscoveredLanService) -> Unit = {}
    ): List<DiscoveredLanService> = withContext(Dispatchers.Main.immediate) {
        val discovered = linkedMapOf<String, DiscoveredLanService>()
        SERVICE_TYPES.forEachIndexed { index, serviceType ->
            onProgress(NsdScanProgress(serviceType, index + 1, SERVICE_TYPES.size))
            scanType(serviceType) { service ->
                val key = "${service.serviceType.lowercase(Locale.ROOT)}|${service.serviceName.lowercase(Locale.ROOT)}"
                discovered[key] = service
                onService(service)
            }
        }
        discovered.values.toList()
    }

    private suspend fun scanType(
        serviceType: String,
        onResolved: (DiscoveredLanService) -> Unit
    ) {
        var discoveryStarted = false
        val resolvedNames = mutableSetOf<String>()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                discoveryStarted = true
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!serviceInfo.serviceType.equals(serviceType, ignoreCase = true)) return
                val nameKey = serviceInfo.serviceName.lowercase(Locale.ROOT)
                if (!resolvedNames.add(nameKey)) return
                @Suppress("DEPRECATION")
                try {
                    manager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit

                        override fun onServiceResolved(info: NsdServiceInfo) {
                            val address: InetAddress? = if (Build.VERSION.SDK_INT >= 34) {
                                info.host
                            } else {
                                @Suppress("DEPRECATION")
                                info.host
                            }
                            onResolved(
                                DiscoveredLanService(
                                    serviceName = info.serviceName,
                                    serviceType = serviceType,
                                    hostAddress = address?.hostAddress,
                                    port = info.port
                                )
                            )
                        }
                    })
                } catch (_: IllegalArgumentException) {
                    // Android can reject overlapping resolve requests. The next scan can retry.
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                discoveryStarted = false
                runCatching { manager.stopServiceDiscovery(this) }
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { manager.stopServiceDiscovery(this) }
            }
        }

        try {
            manager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
            delay(SCAN_WINDOW_MS)
        } catch (_: SecurityException) {
            // Local-network access may be restricted by the OS or device policy.
        } catch (_: IllegalArgumentException) {
            // Unsupported service type or a platform discovery conflict.
        } finally {
            if (discoveryStarted) {
                runCatching { manager.stopServiceDiscovery(listener) }
            }
        }
    }

    companion object {
        const val SCAN_WINDOW_MS = 1_500L

        /** A deliberately bounded set of common LAN advertisements, not a universal device scan. */
        val SERVICE_TYPES = listOf(
            "_googlecast._tcp.",
            "_airplay._tcp.",
            "_http._tcp.",
            "_https._tcp.",
            "_hap._tcp.",
            "_matter._tcp."
        )
    }
}
