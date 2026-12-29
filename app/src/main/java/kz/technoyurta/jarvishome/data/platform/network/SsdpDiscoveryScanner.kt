package kz.technoyurta.jarvishome.data.platform.network

import android.content.Context
import android.net.wifi.WifiManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.util.Locale

data class DiscoveredSsdpDevice(
    val sourceAddress: String,
    val searchTarget: String,
    val uniqueServiceName: String?,
    val server: String?,
    val location: String?
) {
    val identity: String
        get() = uniqueServiceName?.lowercase(Locale.ROOT)
            ?: "${sourceAddress.lowercase(Locale.ROOT)}|${searchTarget.lowercase(Locale.ROOT)}"
}

object SsdpResponseParser {
    fun parse(response: String, sourceAddress: String): DiscoveredSsdpDevice? {
        if (!response.startsWith("HTTP/1.1 200", ignoreCase = true)) return null
        val headers = response.lineSequence()
            .drop(1)
            .mapNotNull { line ->
                val separator = line.indexOf(':')
                if (separator <= 0) null
                else line.substring(0, separator).trim().lowercase(Locale.ROOT) to line.substring(separator + 1).trim()
            }.toMap()
        val target = headers["st"] ?: return null
        return DiscoveredSsdpDevice(
            sourceAddress = sourceAddress,
            searchTarget = target,
            uniqueServiceName = headers["usn"],
            server = headers["server"],
            location = headers["location"]
        )
    }
}

class SsdpDiscoveryScanner(context: Context) {
    private val appContext = context.applicationContext

    suspend fun scan(
        onProgress: (String) -> Unit = {},
        onDevice: (DiscoveredSsdpDevice) -> Unit = {}
    ): List<DiscoveredSsdpDevice> = withContext(Dispatchers.IO) {
        val wifi = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val connectivity = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networks = connectivity.allNetworks.toList()
        val localNetwork = networks.firstOrNull { network ->
            connectivity.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        } ?: networks.firstOrNull { network ->
            connectivity.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        } ?: throw IllegalStateException("No local Wi-Fi or Ethernet network is connected")
        val lock = wifi.createMulticastLock("JarvisHomeKZ-SSDP").apply { setReferenceCounted(false) }
        val found = linkedMapOf<String, DiscoveredSsdpDevice>()
        lock.acquire()
        try {
            DatagramSocket().use { socket ->
                localNetwork?.bindSocket(socket)
                socket.soTimeout = RECEIVE_TIMEOUT_MS
                val target = InetAddress.getByName(SSDP_MULTICAST_ADDRESS)
                val request = buildString {
                    append("M-SEARCH * HTTP/1.1\r\n")
                    append("HOST: $SSDP_MULTICAST_ADDRESS:1900\r\n")
                    append("MAN: \"ssdp:discover\"\r\n")
                    append("MX: 2\r\n")
                    append("ST: ssdp:all\r\n\r\n")
                }.toByteArray(Charsets.US_ASCII)
                socket.send(DatagramPacket(request, request.size, target, SSDP_PORT))
                withContext(Dispatchers.Main.immediate) { onProgress("SSDP / UPnP") }
                val deadline = System.currentTimeMillis() + SCAN_WINDOW_MS
                val buffer = ByteArray(MAX_PACKET_SIZE)
                while (System.currentTimeMillis() < deadline) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(packet)
                        val text = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
                        val device = SsdpResponseParser.parse(text, packet.address.hostAddress ?: continue) ?: continue
                        found[device.identity] = device
                        switchContext(Dispatchers.Main.immediate) { onDevice(device) }
                    } catch (_: SocketTimeoutException) {
                        // Continue until the bounded discovery window expires.
                    }
                }
            }
        } finally {
            if (lock.isHeld) lock.release()
        }
        found.values.toList()
    }

    companion object {
        const val SSDP_MULTICAST_ADDRESS = "239.255.255.250"
        const val SSDP_PORT = 1900
        const val SCAN_WINDOW_MS = 3_500L
        const val RECEIVE_TIMEOUT_MS = 250
        const val MAX_PACKET_SIZE = 8_192
    }
}
