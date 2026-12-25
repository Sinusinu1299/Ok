package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AudioPreferencesRepository
import com.example.model.AudioLanguage
import com.example.model.AudioSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Keeps the global AudioBoostEngine alive in the background with a crisp ongoing
 * notification showing active boost %, plus quick Reset and Stop actions.
 * Uses foregroundServiceType="mediaPlayback" for Android 14+ compliance.
 */
class AudioBoostService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var engine: AudioBoostEngine
    private lateinit var repository: AudioPreferencesRepository

    override fun onCreate() {
        super.onCreate()
        engine = AudioBoostEngine.getInstance(applicationContext)
        repository = AudioPreferencesRepository(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    val current = repository.settingsFlow.first()
                    repository.saveSettings(current.copy(backgroundServiceEnabled = false))
                }
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RESET -> {
                serviceScope.launch {
                    val current = repository.settingsFlow.first()
                    val reset = current.copy(boostPercent = 0, boostEnabled = false)
                    engine.applySettings(reset)
                    repository.saveSettings(reset)
                    updateNotification(reset)
                }
                return START_STICKY
            }
            ACTION_UPDATE -> {
                val totalPercent = intent.getIntExtra(EXTRA_TOTAL_PERCENT, 100)
                val gainDb = intent.getFloatExtra(EXTRA_GAIN_DB, 0f)
                val enabled = intent.getBooleanExtra(EXTRA_ENABLED, true)
                val langCode = intent.getStringExtra(EXTRA_LANG_CODE) ?: AudioLanguage.HINDI.code
                val started = startAsForeground(buildNotification(totalPercent, gainDb, enabled, AudioLanguage.fromCode(langCode)))
                return if (started) START_STICKY else START_NOT_STICKY
            }
            else -> {
                val started = startAsForeground(buildNotification(100, 0f, true, AudioLanguage.HINDI))
                if (!started) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                serviceScope.launch {
                    val saved = repository.settingsFlow.first()
                    engine.applySettings(saved)
                    updateNotification(saved)
                }
                return START_STICKY
            }
        }
    }

    private fun startAsForeground(notification: Notification): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        } catch (_: Throwable) {
            stopSelf()
            false
        }
    }

    private fun updateNotification(settings: AudioSettings) {
        runCatching {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(
                NOTIFICATION_ID,
                buildNotification(
                    settings.totalVolumePercent,
                    settings.gainDb,
                    settings.boostEnabled,
                    settings.language
                )
            )
        }
    }

    private fun buildNotification(
        totalPercent: Int,
        gainDb: Float,
        enabled: Boolean,
        language: AudioLanguage
    ): Notification {
        val isEn = language == AudioLanguage.ENGLISH
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val resetIntent = Intent(this, AudioBoostService::class.java).apply { action = ACTION_RESET }
        val resetPending = PendingIntent.getService(
            this,
            1,
            resetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AudioBoostService::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = getString(if (isEn) R.string.notif_title_en else R.string.notif_title, totalPercent)
        val body = if (enabled && totalPercent > 100) {
            getString(if (isEn) R.string.notif_text_active_en else R.string.notif_text_active, gainDb)
        } else {
            getString(if (isEn) R.string.notif_text_idle_en else R.string.notif_text_idle)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_boost)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(contentPending)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(if (isEn) R.string.notif_action_reset_en else R.string.notif_action_reset), resetPending)
            .addAction(0, getString(if (isEn) R.string.notif_action_stop_en else R.string.notif_action_stop), stopPending)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "awaaz_boost_channel"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_STOP = "com.example.audio.ACTION_STOP"
        private const val ACTION_RESET = "com.example.audio.ACTION_RESET"
        private const val ACTION_UPDATE = "com.example.audio.ACTION_UPDATE"
        private const val EXTRA_TOTAL_PERCENT = "total_percent"
        private const val EXTRA_GAIN_DB = "gain_db"
        private const val EXTRA_ENABLED = "enabled"
        private const val EXTRA_LANG_CODE = "lang_code"

        fun startOrUpdate(context: Context, settings: AudioSettings) {
            val intent = Intent(context, AudioBoostService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_TOTAL_PERCENT, settings.totalVolumePercent)
                putExtra(EXTRA_GAIN_DB, settings.gainDb)
                putExtra(EXTRA_ENABLED, settings.boostEnabled)
                putExtra(EXTRA_LANG_CODE, settings.language.code)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, AudioBoostService::class.java))
            }
        }
    }
}
