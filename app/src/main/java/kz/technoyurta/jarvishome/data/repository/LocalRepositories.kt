package kz.technoyurta.jarvishome.data.repository

import kz.technoyurta.jarvishome.core.model.Device
import kz.technoyurta.jarvishome.core.model.Home
import kz.technoyurta.jarvishome.core.model.Room
import kz.technoyurta.jarvishome.data.local.dao.DeviceDao
import kz.technoyurta.jarvishome.data.local.dao.HomeDao
import kz.technoyurta.jarvishome.data.local.dao.RoomDao
import kz.technoyurta.jarvishome.data.mapper.toDomain
import kz.technoyurta.jarvishome.data.mapper.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface HomeRepository {
    fun observeHomes(): Flow<List<Home>>
    suspend fun save(home: Home)
    suspend fun delete(homeId: String)
}

interface RoomRepository {
    fun observeRooms(homeId: String): Flow<List<Room>>
    suspend fun save(room: Room)
    suspend fun rename(roomId: String, name: String)
    suspend fun delete(roomId: String)
}

interface DeviceRepository {
    fun observeDevices(): Flow<List<Device>>
    fun observeDevicesInRoom(roomId: String): Flow<List<Device>>
    suspend fun save(device: Device)
    suspend fun getDevice(deviceId: String): Device?
    suspend fun delete(deviceId: String)
}

class LocalHomeRepository(private val dao: HomeDao) : HomeRepository {
    override fun observeHomes() = dao.observeHomes().map { rows -> rows.map { it.toDomain() } }
    override suspend fun save(home: Home) = dao.upsert(home.toEntity())
    override suspend fun delete(homeId: String) = dao.delete(homeId)
}

class LocalRoomRepository(private val dao: RoomDao) : RoomRepository {
    override fun observeRooms(homeId: String) = dao.observeRooms(homeId).map { rows -> rows.map { it.toDomain() } }
    override suspend fun save(room: Room) = dao.upsert(room.toEntity())
    override suspend fun rename(roomId: String, name: String) = dao.rename(roomId, name.trim())
    override suspend fun delete(roomId: String) = dao.delete(roomId)
}

class LocalDeviceRepository(private val dao: DeviceDao) : DeviceRepository {
    override fun observeDevices() = dao.observeDevices().map { rows -> rows.map { it.toDomain() } }
    override fun observeDevicesInRoom(roomId: String) = dao.observeDevicesInRoom(roomId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun save(device: Device) {
        dao.replaceDeviceAndCapabilities(
            device = device.toEntity(),
            capabilities = device.capabilities.map { it.toEntity(device.id) }
        )
    }

    override suspend fun getDevice(deviceId: String): Device? = dao.getDevice(deviceId)?.toDomain()
    override suspend fun delete(deviceId: String) = dao.delete(deviceId)
}
