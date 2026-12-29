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
import java.util.ArrayDeque
import java.util.Locale

/** DNS-SD discovery on the active LAN. It never authenticates to or controls discovered services. */
data class DiscoveredLanService(
    val serviceName: String,
    val serviceType: String,
    val hostAddress: String?,
    val port: Int
) {
    val endpoint: String get() = hostAddress?.let { "$it:$port" } ?: "Адрес пока не предоставлен"
    val identity: String get() = LanServiceCatalog.identity(serviceType, serviceName)
}

data class NsdScanProgress(val currentType: String, val index: Int, val total: Int)

/** Pure normalization/deduplication rules, kept separate for deterministic tests. */
object LanServiceCatalog {
    fun identity(serviceType: String, serviceName: String): String =
        serviceType.trim().lowercase(Locale.ROOT) + "|" + serviceName.trim().lowercase(Locale.ROOT)

    fun distinct(services: Iterable<DiscoveredLanService>): List<DiscoveredLanService> =
        services.associateBy { it.identity }.values.toList()
}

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
                found[item.identity] = item
                onService(item)
            }
        }
        found.values.toList()
    }

    private suspend fun scanType(type: String, onResolved: (DiscoveredLanService) -> Unit) {
        val started = CompletableDeferred<Unit>()
        val allResolvesFinished = CompletableDeferred<Unit>()
        val pending = ArrayDeque<NsdServiceInfo>()
        val seen = mutableSetOf<String>()
        var acceptingServices = true
        var resolving = false
        var discoveryRequested = false

        lateinit var resolveNext: () -> Unit
        resolveNext = {
            if (!resolving && pending.isNotEmpty()) {
                val next = pending.removeFirst()
                resolving = true
                @Suppress("DEPRECATION")
                try {
                    manager.resolveService(next, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                            resolving = false
                            resolveNext()
                        }

                        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                            val address: InetAddress? = serviceInfo.host
                            onResolved(
                                DiscoveredLanService(
                                    serviceName = serviceInfo.serviceName,
                                    serviceType = type,
                                    hostAddress = address?.hostAddress,
                                    port = serviceInfo.port
                                )
                            )
                            resolving = false
                            resolveNext()
                        }
                    })
                } catch (_: IllegalArgumentException) {
                    resolving = false
                    resolveNext()
                }
            } else if (!acceptingServices && !resolving && pending.isEmpty() && !allResolvesFinished.isCompleted) {
                allResolvesFinished.complete(Unit)
            }
        }

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                if (!started.isCompleted) started.complete(Unit)
            }

            override fun onServiceFound(info: NsdServiceInfo) {
                if (!acceptingServices) return
                if (!info.serviceType.equals(type, ignoreCase = true)) return
                if (!seen.add(info.serviceName.lowercase(Locale.ROOT))) return
                pending.addLast(info)
                resolveNext()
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
            // Local-network access can be restricted by OS or device policy.
        } catch (_: IllegalArgumentException) {
            // Unsupported service type or platform discovery conflict.
        } catch (_: IllegalStateException) {
            // Android reported an asynchronous discovery failure.
        } finally {
            acceptingServices = false
            if (discoveryRequested) runCatching { manager.stopServiceDiscovery(listener) }
            resolveNext()
            withTimeoutOrNull(RESOLVE_DRAIN_MS) { allResolvesFinished.await() }
        }
    }

    companion object {
        const val SCAN_WINDOW_MS = 1_800L
        const val RESOLVE_DRAIN_MS = 2_500L
        val SERVICE_TYPES = listOf(
            "_googlecast._tcp.",
            "_airplay._tcp.",
            "_http._tcp.",
            "_https._tcp.",
            "_mqtt._tcp.",
            "_home-assistant._tcp.",
            "_esphomelib._tcp.",
            "_hap._tcp.",
            "_matter._tcp.",
            "_sonos._tcp.",
            "_spotify-connect._tcp."
        )
    }
}
