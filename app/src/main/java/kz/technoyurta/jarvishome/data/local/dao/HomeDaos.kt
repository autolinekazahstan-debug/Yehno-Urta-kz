package kz.technoyurta.jarvishome.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kz.technoyurta.jarvishome.data.local.entity.DeviceCapabilityEntity
import kz.technoyurta.jarvishome.data.local.entity.DeviceEntity
import kz.technoyurta.jarvishome.data.local.entity.DeviceWithCapabilities
import kz.technoyurta.jarvishome.data.local.entity.HomeEntity
import kz.technoyurta.jarvishome.data.local.entity.RoomEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeDao {
    @Query("SELECT * FROM homes ORDER BY name COLLATE NOCASE")
    fun observeHomes(): Flow<List<HomeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(home: HomeEntity)

    @Query("DELETE FROM homes WHERE id = :homeId")
    suspend fun delete(homeId: String)
}

@Dao
interface RoomDao {
    @Query("SELECT * FROM rooms WHERE homeId = :homeId ORDER BY sortOrder, name COLLATE NOCASE")
    fun observeRooms(homeId: String): Flow<List<RoomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(room: RoomEntity)

    @Query("UPDATE rooms SET name = :name WHERE id = :roomId")
    suspend fun rename(roomId: String, name: String)

    @Query("DELETE FROM rooms WHERE id = :roomId")
    suspend fun delete(roomId: String)
}

@Dao
interface DeviceDao {
    @Transaction
    @Query("SELECT * FROM devices ORDER BY name COLLATE NOCASE")
    fun observeDevices(): Flow<List<DeviceWithCapabilities>>

    @Transaction
    @Query("SELECT * FROM devices WHERE roomId = :roomId ORDER BY name COLLATE NOCASE")
    fun observeDevicesInRoom(roomId: String): Flow<List<DeviceWithCapabilities>>

    @Transaction
    @Query("SELECT * FROM devices WHERE id = :deviceId LIMIT 1")
    suspend fun getDevice(deviceId: String): DeviceWithCapabilities?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevice(device: DeviceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCapabilities(capabilities: List<DeviceCapabilityEntity>)

    @Query("DELETE FROM device_capabilities WHERE deviceId = :deviceId")
    suspend fun clearCapabilities(deviceId: String)

    @Transaction
    suspend fun replaceDeviceAndCapabilities(
        device: DeviceEntity,
        capabilities: List<DeviceCapabilityEntity>
    ) {
        upsertDevice(device)
        clearCapabilities(device.id)
        if (capabilities.isNotEmpty()) upsertCapabilities(capabilities)
    }

    @Query("DELETE FROM devices WHERE id = :deviceId")
    suspend fun delete(deviceId: String)
}
