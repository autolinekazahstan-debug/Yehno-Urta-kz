package kz.technoyurta.jarvishome.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class PresenceSnapshot(
    val isHome: Boolean?,
    val monitoring: Boolean,
    val updatedAtEpochMs: Long?
)

/** Small local settings store; no account, cloud or external dependency. */
class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("jarvis_home_settings", Context.MODE_PRIVATE)

    var homeSsid: String
        get() = prefs.getString(KEY_HOME_SSID, "").orEmpty()
        set(value) { prefs.edit().putString(KEY_HOME_SSID, value.trim().removeSurrounding("\"")).apply() }

    var presenceMonitoring: Boolean
        get() = prefs.getBoolean(KEY_PRESENCE_MONITORING, false)
        set(value) { prefs.edit().putBoolean(KEY_PRESENCE_MONITORING, value).apply() }

    var presenceIsHome: Boolean?
        get() = if (prefs.contains(KEY_PRESENCE_HOME)) prefs.getBoolean(KEY_PRESENCE_HOME, false) else null
        set(value) {
            prefs.edit().apply {
                if (value == null) remove(KEY_PRESENCE_HOME) else putBoolean(KEY_PRESENCE_HOME, value)
            }.apply()
        }

    var presenceUpdatedAtEpochMs: Long?
        get() = if (prefs.contains(KEY_PRESENCE_UPDATED_AT)) prefs.getLong(KEY_PRESENCE_UPDATED_AT, 0L) else null
        set(value) {
            prefs.edit().apply {
                if (value == null) remove(KEY_PRESENCE_UPDATED_AT) else putLong(KEY_PRESENCE_UPDATED_AT, value)
            }.apply()
        }

    fun presenceSnapshot() = PresenceSnapshot(presenceIsHome, presenceMonitoring, presenceUpdatedAtEpochMs)

    fun observePresence(): Flow<PresenceSnapshot> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_PRESENCE_HOME || key == KEY_PRESENCE_MONITORING || key == KEY_PRESENCE_UPDATED_AT) {
                trySend(presenceSnapshot())
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(presenceSnapshot())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    companion object {
        private const val KEY_HOME_SSID = "home_ssid"
        private const val KEY_PRESENCE_MONITORING = "presence_monitoring"
        private const val KEY_PRESENCE_HOME = "presence_is_home"
        private const val KEY_PRESENCE_UPDATED_AT = "presence_updated_at"
    }
}
