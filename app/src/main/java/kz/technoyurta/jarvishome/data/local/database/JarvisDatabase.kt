package kz.technoyurta.jarvishome.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kz.technoyurta.jarvishome.data.local.dao.DeviceDao
import kz.technoyurta.jarvishome.data.local.dao.HomeDao
import kz.technoyurta.jarvishome.data.local.dao.RoomDao
import kz.technoyurta.jarvishome.data.local.entity.DeviceCapabilityEntity
import kz.technoyurta.jarvishome.data.local.entity.DeviceEntity
import kz.technoyurta.jarvishome.data.local.entity.HomeEntity
import kz.technoyurta.jarvishome.data.local.entity.RoomEntity

@Database(
    entities = [
        HomeEntity::class,
        RoomEntity::class,
        DeviceEntity::class,
        DeviceCapabilityEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class JarvisDatabase : RoomDatabase() {
    abstract fun homeDao(): HomeDao
    abstract fun roomDao(): RoomDao
    abstract fun deviceDao(): DeviceDao

    companion object {
        @Volatile private var instance: JarvisDatabase? = null

        fun getInstance(context: Context): JarvisDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    JarvisDatabase::class.java,
                    "jarvis-home.db"
                ).build().also { instance = it }
            }
    }
}
