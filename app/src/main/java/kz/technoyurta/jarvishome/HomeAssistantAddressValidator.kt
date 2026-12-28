package kz.technoyurta.jarvishome

import java.net.URI

object HomeAssistantAddressValidator {
    fun isValid(rawAddress: String): Boolean {
        val value = rawAddress.trim()
        if (value.isEmpty() || value.any(Char::isWhitespace)) return false

        return try {
            val uri = URI(value)
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host ?: return false
            if (uri.userInfo != null || uri.query != null || uri.fragment != null) return false
            if (uri.port !in -1..65535) return false

            when (scheme) {
                "https" -> true
                "http" -> isLocalHost(host)
                else -> false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun isLocalHost(host: String): Boolean {
        val normalized = host.lowercase().removeSuffix(".")
        if (normalized == "localhost" || normalized == "homeassistant" || normalized.endsWith(".local")) {
            return true
        }

        val octets = normalized.split(".").map { it.toIntOrNull() ?: return false }
        if (octets.size != 4 || octets.any { it !in 0..255 }) return false
        val first = octets[0]
        val second = octets[1]
        return first == 10 ||
            (first == 192 && second == 168) ||
            (first == 172 && second in 16..31) ||
            first == 127
    }
}
