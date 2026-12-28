package kz.technoyurta.jarvishome.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kz.technoyurta.jarvishome.data.local.dao.AutomationDao
import kz.technoyurta.jarvishome.data.local.dao.DeviceDao
import kz.technoyurta.jarvishome.data.local.dao.HomeDao
import kz.technoyurta.jarvishome.data.local.dao.RoomDao
import kz.technoyurta.jarvishome.data.local.entity.AutomationActionEntity
import kz.technoyurta.jarvishome.data.local.entity.AutomationConditionEntity
import kz.technoyurta.jarvishome.data.local.entity.AutomationRuleEntity
import kz.technoyurta.jarvishome.data.local.entity.DeviceCapabilityEntity
import kz.technoyurta.jarvishome.data.local.entity.DeviceEntity
import kz.technoyurta.jarvishome.data.local.entity.HomeEntity
import kz.technoyurta.jarvishome.data.local.entity.RoomEntity

@Database(
    entities = [
        HomeEntity::class, RoomEntity::class, DeviceEntity::class, DeviceCapabilityEntity::class,
        AutomationRuleEntity::class, AutomationConditionEntity::class, AutomationActionEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class JarvisDatabase : RoomDatabase() {
    abstract fun homeDao(): HomeDao
    abstract fun roomDao(): RoomDao
    abstract fun deviceDao(): DeviceDao
    abstract fun automationDao(): AutomationDao

    companion object {
        @Volatile private var instance: JarvisDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS automation_rules (id TEXT NOT NULL, name TEXT NOT NULL, enabled INTEGER NOT NULL, triggerType TEXT NOT NULL, triggerConfiguration TEXT NOT NULL, createdAtEpochMs INTEGER NOT NULL, PRIMARY KEY(id))"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS automation_conditions (ruleId TEXT NOT NULL, position INTEGER NOT NULL, type TEXT NOT NULL, configuration TEXT NOT NULL, PRIMARY KEY(ruleId, position), FOREIGN KEY(ruleId) REFERENCES automation_rules(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_automation_conditions_ruleId ON automation_conditions(ruleId)")
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS automation_actions (ruleId TEXT NOT NULL, position INTEGER NOT NULL, deviceId TEXT NOT NULL, capabilityKey TEXT NOT NULL, parameters TEXT NOT NULL, PRIMARY KEY(ruleId, position), FOREIGN KEY(ruleId) REFERENCES automation_rules(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_automation_actions_ruleId ON automation_actions(ruleId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_automation_actions_deviceId ON automation_actions(deviceId)")
            }
        }

        fun getInstance(context: Context): JarvisDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext, JarvisDatabase::class.java, "jarvis-home.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
