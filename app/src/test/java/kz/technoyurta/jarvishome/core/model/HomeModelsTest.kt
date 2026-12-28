package kz.technoyurta.jarvishome.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class HomeModelsTest {
    @Test fun controllableDeviceRequiresVerifiedCapability() {
        assertThrows(IllegalArgumentException::class.java) {
            Device(id = "lamp-1", name = "Lamp", integrationId = "lan", controlStatus = ControlStatus.CONTROLLABLE)
        }
    }

    @Test fun discoveredDoesNotMeanConnectedOrControllable() {
        val device = Device(id = "service-1", name = "Unknown service", integrationId = "nsd", discoveryStatus = DiscoveryStatus.DISCOVERED)
        assertEquals(ConnectionStatus.NOT_CONNECTED, device.connectionStatus)
        assertEquals(ControlStatus.UNKNOWN, device.controlStatus)
    }

    @Test fun capabilityRejectsInvertedRange() {
        assertThrows(IllegalArgumentException::class.java) {
            DeviceCapability("brightness", CapabilityKind.BRIGHTNESS, "Brightness", 100.0, 0.0)
        }
    }
}
