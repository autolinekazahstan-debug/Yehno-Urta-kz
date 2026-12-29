package kz.technoyurta.jarvishome.data.platform.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.InetAddress
import java.util.Locale

/** DNS-SD discovery on the active LAN. It never authenticates to or controls discovered services. */
data class DiscoveredLanService(
    val serviceName: String,
    val serviceType: String,
    val hostAddress: String?,
    val port: Int
) {
    val endpoint: String get() = hostAddress?.let { "$it:$port" } ?: "Адрес пока не предоставлен"
}

data class NsdScanProgress(val currentType: String, val index: Int, val total: Int)

class NsdDiscoveryScanner(context: Context) {
    private val manager = context.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager

    suspend fun scan(
        onProgress: (NsdScanProgress) -> Unit = {},
        onService: (DiscoveredLanService) -> Unit = {}
    ): List<DiscoveredLanService> = withContext(Dispatchers.Main.immediate) {
        val found = linkedMapOf<String, DiscoveredLanService>()
        SERVICE_TYPES.forEachIndexed { index, type ->
            onProgress(NsdScanProgress(type, index + 1, SERVICE_TYPES.size))
            scanType(type) { item ->
                val key = item.serviceType.lowercase(Locale.ROOT) + "|" + item.serviceName.lowercase(Locale.ROOT)
                found[key] = item
                onService(item)
            }
        }
        found.values.toList()
    }

    private suspend fun scanType(type: String, onResolved: (DiscoveredLanService) -> Unit) {
        val started = CompletableDeferred<Unit>()
        val resolved = mutableSetOf<String>()
        var discoveryRequested = false
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) { if (!started.isCompleted) started.complete(Unit) }
            override fun onServiceFound(info: NsdServiceInfo) {
                if (!info.serviceType.equals(type, ignoreCase = true)) return
                if (!resolved.add(info.serviceName.lowercase(Locale.ROOT))) return
                @Suppress("DEPRECATION")
                try {
                    manager.resolveService(info, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                            val address: InetAddress? = serviceInfo.host
                            onResolved(DiscoveredLanService(serviceInfo.serviceName, type, address?.hostAddress, serviceInfo.port))
                        }
                    })
                } catch (_: IllegalArgumentException) {
                    // A resolve request can be rejected while Android is changing discovery state.
                }
            }
            override fun onServiceLost(serviceInfo: NsdServiceInfo) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                if (!started.isCompleted) started.completeExceptionally(IllegalStateException("NSD start failed: $errorCode"))
                runCatching { manager.stopServiceDiscovery(this) }
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { manager.stopServiceDiscovery(this) }
            }
        }
        try {
            manager.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener)
            discoveryRequested = true
            val didStart = withTimeoutOrNull(3_000L) { started.await(); true } ?: false
            if (didStart) delay(SCAN_WINDOW_MS)
        } catch (_: SecurityException) {
            // Local-network access may be restricted by the OS or device policy.
        } catch (_: IllegalArgumentException) {
            // Unsupported service type or platform discovery conflict.
        } catch (_: IllegalStateException) {
            // Android reported an asynchronous discovery failure.
        } finally {
            if (discoveryRequested) runCatching { manager.stopServiceDiscovery(listener) }
            delay(RESOLVE_SETTLE_MS)
        }
    }

    companion object {
        const val SCAN_WINDOW_MS = 1_700L
        const val RESOLVE_SETTLE_MS = 250L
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
