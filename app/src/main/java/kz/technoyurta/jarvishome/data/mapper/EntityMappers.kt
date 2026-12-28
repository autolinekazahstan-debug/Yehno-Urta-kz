package kz.technoyurta.jarvishome.data.mapper

import kz.technoyurta.jarvishome.core.model.CapabilityKind
import kz.technoyurta.jarvishome.core.model.ConnectionStatus
import kz.technoyurta.jarvishome.core.model.ControlStatus
import kz.technoyurta.jarvishome.core.model.Device
import kz.technoyurta.jarvishome.core.model.DeviceCapability
import kz.technoyurta.jarvishome.core.model.DiscoveryStatus
import kz.technoyurta.jarvishome.core.model.Home
import kz.technoyurta.jarvishome.core.model.Room
import kz.technoyurta.jarvishome.data.local.entity.DeviceCapabilityEntity
import kz.technoyurta.jarvishome.data.local.entity.DeviceEntity
import kz.technoyurta.jarvishome.data.local.entity.DeviceWithCapabilities
import kz.technoyurta.jarvishome.data.local.entity.HomeEntity
import kz.technoyurta.jarvishome.data.local.entity.RoomEntity

fun HomeEntity.toDomain() = Home(id = id, name = name, createdAtEpochMs = createdAtEpochMs)
fun Home.toEntity() = HomeEntity(id = id, name = name, createdAtEpochMs = createdAtEpochMs)

fun RoomEntity.toDomain() = Room(id = id, homeId = homeId, name = name, sortOrder = sortOrder)
fun Room.toEntity() = RoomEntity(id = id, homeId = homeId, name = name, sortOrder = sortOrder)

fun Device.toEntity() = DeviceEntity(
    id = id,
    roomId = roomId,
    name = name,
    manufacturer = manufacturer,
    model = model,
    integrationId = integrationId,
    discoveryStatus = discoveryStatus.name,
    connectionStatus = connectionStatus.name,
    controlStatus = controlStatus.name,
    lastSeenAtEpochMs = lastSeenAtEpochMs
)

fun DeviceCapability.toEntity(deviceId: String) = DeviceCapabilityEntity(
    deviceId = deviceId,
    key = key,
    kind = kind.name,
    label = label,
    minValue = minValue,
    maxValue = maxValue,
    unit = unit
)

fun DeviceWithCapabilities.toDomain(): Device {
    val safeDiscovery = runCatching { DiscoveryStatus.valueOf(device.discoveryStatus) }.getOrDefault(DiscoveryStatus.NOT_SCANNED)
    val safeConnection = runCatching { ConnectionStatus.valueOf(device.connectionStatus) }.getOrDefault(ConnectionStatus.ERROR)
    val safeControl = runCatching { ControlStatus.valueOf(device.controlStatus) }.getOrDefault(ControlStatus.UNKNOWN)
    val mappedCapabilities = capabilities.mapNotNull { entity ->
        val kind = runCatching { CapabilityKind.valueOf(entity.kind) }.getOrNull() ?: return@mapNotNull null
        DeviceCapability(
            key = entity.key,
            kind = kind,
            label = entity.label,
            minValue = entity.minValue,
            maxValue = entity.maxValue,
            unit = entity.unit
        )
    }
    val effectiveControl = if (safeControl == ControlStatus.CONTROLLABLE && mappedCapabilities.isEmpty()) {
        ControlStatus.UNKNOWN
    } else safeControl

    return Device(
        id = device.id,
        roomId = device.roomId,
        name = device.name,
        manufacturer = device.manufacturer,
        model = device.model,
        integrationId = device.integrationId,
        discoveryStatus = safeDiscovery,
        connectionStatus = safeConnection,
        controlStatus = effectiveControl,
        capabilities = mappedCapabilities,
        lastSeenAtEpochMs = device.lastSeenAtEpochMs
    )
}
