package kz.technoyurta.jarvishome.data.platform.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.LinkProperties

data class LanNetworkDiagnostics(
    val connected: Boolean,
    val transport: Transport,
    val localAddresses: List<String>,
    val internetValidated: Boolean
) {
    enum class Transport { WIFI, ETHERNET, CELLULAR, OTHER, NONE }
}

object LanNetworkInspector {
    fun read(context: Context): LanNetworkDiagnostics {
        val manager = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networks = manager.allNetworks.toList()
        val wifiNetwork = networks.firstOrNull { candidate ->
            manager.getNetworkCapabilities(candidate)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
        val ethernetNetwork = networks.firstOrNull { candidate ->
            manager.getNetworkCapabilities(candidate)?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        }
        val network = wifiNetwork ?: ethernetNetwork ?: manager.activeNetwork
            ?: return LanNetworkDiagnostics(false, LanNetworkDiagnostics.Transport.NONE, emptyList(), false)
        val capabilities = manager.getNetworkCapabilities(network)
            ?: return LanNetworkDiagnostics(false, LanNetworkDiagnostics.Transport.NONE, emptyList(), false)
        val transport = when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> LanNetworkDiagnostics.Transport.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> LanNetworkDiagnostics.Transport.ETHERNET
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> LanNetworkDiagnostics.Transport.CELLULAR
            else -> LanNetworkDiagnostics.Transport.OTHER
        }
        val links: LinkProperties? = manager.getLinkProperties(network)
        val addresses = links?.linkAddresses
            ?.mapNotNull { it.address.hostAddress?.substringBefore('%') }
            ?.filter { it.isNotBlank() && !it.startsWith("127.") && it != "::1" }
            ?.distinct()
            .orEmpty()
        return LanNetworkDiagnostics(
            connected = true,
            transport = transport,
            localAddresses = addresses,
            internetValidated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        )
    }
}
