package kz.technoyurta.jarvishome.core.runtime

import kz.technoyurta.jarvishome.core.integration.CommandResult
import kz.technoyurta.jarvishome.core.integration.ConnectionResult
import kz.technoyurta.jarvishome.core.integration.DiscoveredDevice
import kz.technoyurta.jarvishome.core.integration.IntegrationAdapter
import kz.technoyurta.jarvishome.core.model.CapabilityKind
import kz.technoyurta.jarvishome.core.model.CommandStatus
import kz.technoyurta.jarvishome.core.model.ConnectionStatus
import kz.technoyurta.jarvishome.core.model.ControlStatus
import kz.technoyurta.jarvishome.core.model.Device
import kz.technoyurta.jarvishome.core.model.DeviceCapability
import kz.technoyurta.jarvishome.core.model.DeviceCommand
import kz.technoyurta.jarvishome.core.model.DeviceState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IntegrationRegistryTest {
    @Test fun registryReturnsAdapterAndRejectsDuplicateId() {
        val adapter = FakeAdapter()
        val registry = IntegrationRegistry(listOf(adapter))
        assertEquals(adapter, registry.get("fake"))
        assertEquals(1, registry.all().size)
        assertTrue(runCatching { registry.register(FakeAdapter()) }.exceptionOrNull() is IllegalStateException)
    }

    @Test fun commandRejectedWhenDeviceIsOffline() = runBlocking {
        val adapter = FakeAdapter()
        val result = CommandDispatcher(IntegrationRegistry(listOf(adapter))).execute(device(ConnectionStatus.OFFLINE), command())
        assertTrue(result is CommandResult.Rejected)
        assertEquals(0, adapter.executeCount)
    }

    @Test fun commandRejectedWhenCapabilityIsNotVerified() = runBlocking {
        val adapter = FakeAdapter()
        val result = CommandDispatcher(IntegrationRegistry(listOf(adapter))).execute(device(), command("brightness"))
        assertTrue(result is CommandResult.Rejected)
        assertEquals(0, adapter.executeCount)
    }

    @Test fun validCommandIsRoutedAndReturnsFreshState() = runBlocking {
        val adapter = FakeAdapter()
        val result = CommandDispatcher(IntegrationRegistry(listOf(adapter))).execute(device(), command())
        assertTrue(result is CommandResult.Confirmed)
        val confirmed = result as CommandResult.Confirmed
        assertEquals("lamp-1", confirmed.state.deviceId)
        assertEquals(false, confirmed.state.isStale)
        assertEquals(1, adapter.executeCount)
    }

    @Test fun confirmationForDifferentDeviceIsRejected() = runBlocking {
        val adapter = FakeAdapter().apply {
            response = CommandResult.Confirmed(DeviceState("other-lamp", mapOf("power" to "off"), 1L, false))
        }
        val result = CommandDispatcher(IntegrationRegistry(listOf(adapter))).execute(device(), command())
        assertTrue(result is CommandResult.Failed)
    }

    @Test fun sentCommandCannotBeExecutedAgain() = runBlocking {
        val adapter = FakeAdapter()
        val result = CommandDispatcher(IntegrationRegistry(listOf(adapter))).execute(device(), command(status = CommandStatus.SENT))
        assertTrue(result is CommandResult.Rejected)
        assertEquals(0, adapter.executeCount)
    }

    private fun device(connection: ConnectionStatus = ConnectionStatus.CONNECTED) = Device(
        id = "lamp-1", name = "Test lamp", integrationId = "fake",
        connectionStatus = connection, controlStatus = ControlStatus.CONTROLLABLE,
        capabilities = listOf(DeviceCapability("power", CapabilityKind.POWER, "Power"))
    )

    private fun command(capabilityKey: String = "power", status: CommandStatus = CommandStatus.PENDING) = DeviceCommand(
        id = "cmd-1", deviceId = "lamp-1", capabilityKey = capabilityKey, createdAtEpochMs = 1L, status = status
    )

    private class FakeAdapter : IntegrationAdapter {
        override val id = "fake"
        override val displayName = "Fake adapter"
        var executeCount = 0
        var response: CommandResult = CommandResult.Confirmed(DeviceState("lamp-1", mapOf("power" to "off"), 1L, false))
        override suspend fun discover() = emptyList<DiscoveredDevice>()
        override suspend fun connect(device: DiscoveredDevice) = ConnectionResult.Connected(device.stableId)
        override suspend fun getCapabilities(deviceId: String) = emptyList<DeviceCapability>()
        override suspend fun getState(deviceId: String): DeviceState? = null
        override suspend fun execute(command: DeviceCommand): CommandResult { executeCount += 1; return response }
        override suspend fun disconnect(deviceId: String) = Unit
    }
}
