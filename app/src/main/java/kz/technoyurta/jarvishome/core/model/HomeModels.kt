package kz.technoyurta.jarvishome.core.model

/** UI-, database- and protocol-independent domain models. */
data class Home(val id: String, val name: String, val createdAtEpochMs: Long) {
    init { require(id.isNotBlank() && name.isNotBlank() && createdAtEpochMs >= 0) }
}

data class Room(val id: String, val homeId: String, val name: String, val sortOrder: Int = 0) {
    init { require(id.isNotBlank() && homeId.isNotBlank() && name.isNotBlank()) }
}

enum class DiscoveryStatus { NOT_SCANNED, DISCOVERED }
enum class ConnectionStatus { NOT_CONNECTED, CONNECTING, CONNECTED, OFFLINE, ERROR }
enum class ControlStatus { UNKNOWN, NOT_SUPPORTED, CONTROLLABLE }
enum class CapabilityKind { POWER, BRIGHTNESS, COLOR_TEMPERATURE, TEMPERATURE, HUMIDITY, PLAY_PAUSE, VOLUME, MOTION, CONTACT, CUSTOM }

data class DeviceCapability(val key: String, val kind: CapabilityKind, val label: String, val minValue: Double? = null, val maxValue: Double? = null, val unit: String? = null) {
    init { require(key.isNotBlank() && label.isNotBlank()); require(minValue == null || maxValue == null || minValue <= maxValue) }
}

data class Device(
    val id: String, val name: String, val integrationId: String, val roomId: String? = null,
    val manufacturer: String? = null, val model: String? = null,
    val discoveryStatus: DiscoveryStatus = DiscoveryStatus.NOT_SCANNED,
    val connectionStatus: ConnectionStatus = ConnectionStatus.NOT_CONNECTED,
    val controlStatus: ControlStatus = ControlStatus.UNKNOWN,
    val capabilities: List<DeviceCapability> = emptyList(), val lastSeenAtEpochMs: Long? = null
) {
    init {
        require(id.isNotBlank() && name.isNotBlank() && integrationId.isNotBlank())
        require(lastSeenAtEpochMs == null || lastSeenAtEpochMs >= 0)
        require(controlStatus != ControlStatus.CONTROLLABLE || capabilities.isNotEmpty()) { "Controllable devices require verified capabilities." }
    }
}

data class DeviceState(val deviceId: String, val values: Map<String, String>, val updatedAtEpochMs: Long, val isStale: Boolean) {
    init { require(deviceId.isNotBlank() && updatedAtEpochMs >= 0) }
}

enum class CommandStatus { PENDING, SENT, CONFIRMED, FAILED, TIMEOUT }

data class DeviceCommand(val id: String, val deviceId: String, val capabilityKey: String, val parameters: Map<String, String> = emptyMap(), val createdAtEpochMs: Long, val status: CommandStatus = CommandStatus.PENDING) {
    init { require(id.isNotBlank() && deviceId.isNotBlank() && capabilityKey.isNotBlank() && createdAtEpochMs >= 0) }
}

data class SceneAction(val deviceId: String, val capabilityKey: String, val parameters: Map<String, String> = emptyMap()) {
    init { require(deviceId.isNotBlank() && capabilityKey.isNotBlank()) }
}

data class Scene(val id: String, val name: String, val actions: List<SceneAction>, val enabled: Boolean = true) {
    init { require(id.isNotBlank() && name.isNotBlank()) }
}

data class AutomationTrigger(val type: String, val configuration: Map<String, String> = emptyMap()) {
    init { require(type.isNotBlank()) }
}

data class AutomationCondition(val type: String, val configuration: Map<String, String> = emptyMap()) {
    init { require(type.isNotBlank()) }
}

data class Automation(val id: String, val name: String, val trigger: AutomationTrigger, val conditions: List<AutomationCondition> = emptyList(), val actions: List<SceneAction> = emptyList(), val enabled: Boolean = false) {
    init { require(id.isNotBlank() && name.isNotBlank()) }
}
