package kz.technoyurta.jarvishome.data

import android.content.Context

/** Small local settings store; no account, cloud or external dependency. */
class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("jarvis_home_settings", Context.MODE_PRIVATE)

    var homeSsid: String
        get() = prefs.getString(KEY_HOME_SSID, "").orEmpty()
        set(value) { prefs.edit().putString(KEY_HOME_SSID, value.trim().removeSurrounding("\"")).apply() }

    var presenceMonitoring: Boolean
        get() = prefs.getBoolean(KEY_PRESENCE_MONITORING, false)
        set(value) { prefs.edit().putBoolean(KEY_PRESENCE_MONITORING, value).apply() }

    companion object {
        private const val KEY_HOME_SSID = "home_ssid"
        private const val KEY_PRESENCE_MONITORING = "presence_monitoring"
    }
}
