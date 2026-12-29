package kz.technoyurta.jarvishome.core.integration

import kz.technoyurta.jarvishome.core.model.DeviceCapability
import kz.technoyurta.jarvishome.core.model.DeviceCommand
import kz.technoyurta.jarvishome.core.model.DeviceState

/** A LAN service is not trusted or controllable merely because discovery found it. */
data class DiscoveredDevice(val stableId: String, val displayName: String, val integrationId: String, val address: String? = null, val serviceType: String? = null) {
    init { require(stableId.isNotBlank() && displayName.isNotBlank() && integrationId.isNotBlank()) }
}

sealed interface ConnectionResult {
    data class Connected(val deviceId: String) : ConnectionResult
    data class Rejected(val reason: String) : ConnectionResult
    data class Failed(val reason: String) : ConnectionResult
}

sealed interface CommandResult {
    /**
     * A command is confirmed only when the adapter supplies a fresh state read
     * for the same device. An HTTP acknowledgement alone is not confirmation.
     */
    data class Confirmed(val state: DeviceState) : CommandResult {
        init { require(!state.isStale) { "Confirmed state must be fresh." } }
    }
    data class Rejected(val reason: String) : CommandResult
    data class Failed(val reason: String) : CommandResult
    data object TimedOut : CommandResult
}

/** Protocol boundary. Implementations must not depend on Compose or store secrets in domain models/logs. */
interface IntegrationAdapter {
    val id: String
    val displayName: String
    suspend fun discover(): List<DiscoveredDevice>
    suspend fun connect(device: DiscoveredDevice): ConnectionResult
    suspend fun getCapabilities(deviceId: String): List<DeviceCapability>
    suspend fun getState(deviceId: String): DeviceState?
    suspend fun execute(command: DeviceCommand): CommandResult
    suspend fun disconnect(deviceId: String)
}
