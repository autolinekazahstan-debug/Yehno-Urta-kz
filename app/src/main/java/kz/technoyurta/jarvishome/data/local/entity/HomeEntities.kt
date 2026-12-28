package kz.technoyurta.jarvishome.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Embedded
import androidx.room.Relation

@Entity(tableName = "homes")
data class HomeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "rooms",
    foreignKeys = [ForeignKey(
        entity = HomeEntity::class,
        parentColumns = ["id"],
        childColumns = ["homeId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("homeId")]
)
data class RoomEntity(
    @PrimaryKey val id: String,
    val homeId: String,
    val name: String,
    val sortOrder: Int
)

@Entity(
    tableName = "devices",
    foreignKeys = [ForeignKey(
        entity = RoomEntity::class,
        parentColumns = ["id"],
        childColumns = ["roomId"],
        onDelete = ForeignKey.SET_NULL
    )],
    indices = [Index("roomId"), Index("integrationId")]
)
data class DeviceEntity(
    @PrimaryKey val id: String,
    val roomId: String?,
    val name: String,
    val manufacturer: String?,
    val model: String?,
    val integrationId: String,
    val discoveryStatus: String,
    val connectionStatus: String,
    val controlStatus: String,
    val lastSeenAtEpochMs: Long?
)

@Entity(
    tableName = "device_capabilities",
    primaryKeys = ["deviceId", "key"],
    foreignKeys = [ForeignKey(
        entity = DeviceEntity::class,
        parentColumns = ["id"],
        childColumns = ["deviceId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("deviceId")]
)
data class DeviceCapabilityEntity(
    val deviceId: String,
    val key: String,
    val kind: String,
    val label: String,
    val minValue: Double?,
    val maxValue: Double?,
    val unit: String?
)

data class DeviceWithCapabilities(
    @Embedded val device: DeviceEntity,
    @Relation(parentColumn = "id", entityColumn = "deviceId")
    val capabilities: List<DeviceCapabilityEntity>
)
