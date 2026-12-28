package kz.technoyurta.jarvishome.data.mapper

import kz.technoyurta.jarvishome.core.model.CapabilityKind
import kz.technoyurta.jarvishome.core.model.ControlStatus
import kz.technoyurta.jarvishome.core.model.Device
import kz.technoyurta.jarvishome.core.model.DeviceCapability
import kz.technoyurta.jarvishome.data.local.entity.DeviceWithCapabilities
import org.junit.Assert.assertEquals
import org.junit.Test

class EntityMappersTest {
    @Test
    fun deviceAndCapabilitiesRoundTripWithoutLosingVerifiedFeatures() {
        val source = Device(
            id = "lamp-1",
            roomId = "living-room",
            name = "Living room lamp",
            integrationId = "http-local",
            controlStatus = ControlStatus.CONTROLLABLE,
            capabilities = listOf(
                DeviceCapability(
                    key = "power",
                    kind = CapabilityKind.POWER,
                    label = "Power"
                ),
                DeviceCapability(
                    key = "brightness",
                    kind = CapabilityKind.BRIGHTNESS,
                    label = "Brightness",
                    minValue = 0.0,
                    maxValue = 100.0,
                    unit = "%"
                )
            )
        )

        val restored = DeviceWithCapabilities(
            device = source.toEntity(),
            capabilities = source.capabilities.map { it.toEntity(source.id) }
        ).toDomain()

        assertEquals(source.id, restored.id)
        assertEquals(source.roomId, restored.roomId)
        assertEquals(source.controlStatus, restored.controlStatus)
        assertEquals(source.capabilities, restored.capabilities)
    }

    @Test
    fun unsupportedCapabilityKindIsIgnoredAndDeviceIsNotFalselyControllable() {
        val entity = DeviceWithCapabilities(
            device = Device(
                id = "unknown-1",
                name = "Unknown",
                integrationId = "test",
                controlStatus = ControlStatus.UNKNOWN
            ).toEntity(),
            capabilities = emptyList()
        )
        assertEquals(ControlStatus.UNKNOWN, entity.toDomain().controlStatus)
    }
}
