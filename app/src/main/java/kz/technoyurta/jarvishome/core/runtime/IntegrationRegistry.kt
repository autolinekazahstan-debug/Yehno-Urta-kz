package kz.technoyurta.jarvishome.core.runtime

import kz.technoyurta.jarvishome.core.integration.CommandResult
import kz.technoyurta.jarvishome.core.integration.IntegrationAdapter
import kz.technoyurta.jarvishome.core.model.CommandStatus
import kz.technoyurta.jarvishome.core.model.ConnectionStatus
import kz.technoyurta.jarvishome.core.model.ControlStatus
import kz.technoyurta.jarvishome.core.model.Device
import kz.technoyurta.jarvishome.core.model.DeviceCommand
import kotlinx.coroutines.CancellationException

/** In-process registry for protocol adapters. */
class IntegrationRegistry(adapters: Collection<IntegrationAdapter> = emptyList()) {
    private val registered = linkedMapOf<String, IntegrationAdapter>()

    init { adapters.forEach(::register) }

    @Synchronized
    fun register(adapter: IntegrationAdapter) {
        require(adapter.id.isNotBlank()) { "Integration ID must not be blank." }
        check(!registered.containsKey(adapter.id)) { "An adapter with ID '${adapter.id}' is already registered." }
        registered[adapter.id] = adapter
    }

    @Synchronized
    fun get(integrationId: String): IntegrationAdapter? = registered[integrationId]

    @Synchronized
    fun all(): List<IntegrationAdapter> = registered.values.toList()
}

sealed interface CommandValidation {
    data object Allowed : CommandValidation
    data class Rejected(val reason: String) : CommandValidation
}

object DeviceCommandPolicy {
    fun validate(device: Device, command: DeviceCommand): CommandValidation {
        if (command.deviceId != device.id) return CommandValidation.Rejected("Command targets a different device.")
        if (command.status != CommandStatus.PENDING) return CommandValidation.Rejected("Only pending commands can be executed.")
        if (device.connectionStatus != ConnectionStatus.CONNECTED) return CommandValidation.Rejected("Device is not connected.")
        if (device.controlStatus != ControlStatus.CONTROLLABLE) return CommandValidation.Rejected("Device is not confirmed as controllable.")
        if (device.capabilities.none { it.key == command.capabilityKey }) return CommandValidation.Rejected("Requested capability is not supported by this device.")
        return CommandValidation.Allowed
    }
}

/** Routes only verified commands to the adapter responsible for the device. */
class CommandDispatcher(private val registry: IntegrationRegistry) {
    suspend fun execute(device: Device, command: DeviceCommand): CommandResult {
        when (val validation = DeviceCommandPolicy.validate(device, command)) {
            is CommandValidation.Rejected -> return CommandResult.Rejected(validation.reason)
            CommandValidation.Allowed -> Unit
        }
        val adapter = registry.get(device.integrationId)
            ?: return CommandResult.Rejected("No adapter is registered for this device.")
        return try {
            when (val result = adapter.execute(command)) {
                is CommandResult.Confirmed ->
                    if (result.state.deviceId == device.id && !result.state.isStale) result
                    else CommandResult.Failed("The adapter did not verify a fresh state for the target device.")
                else -> result
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            CommandResult.Failed("The integration could not execute the command.")
        }
    }
}
