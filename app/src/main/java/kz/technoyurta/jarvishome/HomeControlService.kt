package kz.technoyurta.jarvishome

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import kz.technoyurta.jarvishome.core.runtime.TriggerRuntime
import kz.technoyurta.jarvishome.core.runtime.TriggerEvent
import kz.technoyurta.jarvishome.data.AppPreferences
import kz.technoyurta.jarvishome.data.platform.network.WifiPresenceTriggerSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * User-started local presence monitor. It stays foreground while enabled and
 * never starts itself silently after boot. Android/OEM may still stop services.
 */
class HomeControlService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var preferences: AppPreferences
    private var runtimeJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        preferences = AppPreferences(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            preferences.presenceMonitoring = false
            stopSelf()
            return START_NOT_STICKY
        }

        val ssid = preferences.homeSsid
        if (ssid.isBlank()) {
            preferences.presenceMonitoring = false
            stopSelf()
            return START_NOT_STICKY
        }

        if (runtimeJob?.isActive == true) return START_STICKY

        startAsForeground()
        preferences.presenceMonitoring = true
        runtimeJob = serviceScope.launch {
            try {
                val graph = AppGraph(applicationContext)
                TriggerRuntime(
                    engine = graph.ruleEngine,
                    sources = listOf(WifiPresenceTriggerSource(context = applicationContext, homeSsid = { preferences.homeSsid }, previousPresence = { preferences.presenceIsHome })),
                    onEvent = { event ->
                        val presence = when (event) {
                            is TriggerEvent.PresenceInitialized -> event.isHome
                            is TriggerEvent.PresenceChanged -> event.isHome
                            is TriggerEvent.SourceUnavailable -> null
                        }
                        if (presence != null) {
                            preferences.presenceIsHome = presence
                            preferences.presenceUpdatedAtEpochMs = System.currentTimeMillis()
                        }
                    }
                ).run()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Fail closed: stop instead of leaving a misleading enabled status.
            } finally {
                preferences.presenceMonitoring = false
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startAsForeground() {
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.presence_notification_text))
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, getString(R.string.presence_channel_name), NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    override fun onDestroy() {
        preferences.presenceMonitoring = false
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP = "kz.technoyurta.jarvishome.action.STOP_PRESENCE"
        private const val CHANNEL_ID = "jarvis_presence"
        private const val NOTIFICATION_ID = 4102
    }
}
