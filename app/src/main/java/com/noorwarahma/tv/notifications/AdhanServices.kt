package com.noorwarahma.tv.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.noorwarahma.tv.MainActivity
import com.noorwarahma.tv.NoorWaRahmaApplication
import com.noorwarahma.tv.R
import com.noorwarahma.tv.domain.model.AsrMadhhab
import com.noorwarahma.tv.domain.model.CalculationMethod
import com.noorwarahma.tv.domain.model.MuezzinPreset
import com.noorwarahma.tv.domain.model.PrayerType
import com.noorwarahma.tv.prayer.PrayerOffsets
import com.noorwarahma.tv.prayer.PrayerTimesCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class ActiveAdhanEvent(
    val prayerType: PrayerType,
    val triggeredAtMillis: Long,
    val isPlaying: Boolean
)

object AdhanEventBus {
    private val _activeAdhan = MutableStateFlow<ActiveAdhanEvent?>(null)
    val activeAdhan: StateFlow<ActiveAdhanEvent?> = _activeAdhan.asStateFlow()

    fun trigger(prayerType: PrayerType) {
        _activeAdhan.value = ActiveAdhanEvent(prayerType, System.currentTimeMillis(), isPlaying = true)
    }

    fun dismiss() {
        _activeAdhan.value = null
    }
}

object AdhanNotificationHelper {
    const val CHANNEL_ADHAN = "noor_adhan_channel"
    const val CHANNEL_REMINDER = "noor_prayer_reminder_channel"
    const val ACTION_STOP_ADHAN = "com.noorwarahma.tv.ACTION_STOP_ADHAN"
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_IS_REMINDER = "extra_is_reminder"
    const val EXTRA_REMINDER_MINUTES = "extra_reminder_minutes"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val adhanChannel = NotificationChannel(
            CHANNEL_ADHAN,
            context.getString(R.string.adhan_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.adhan_channel_description)
            setSound(null, null)
        }
        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDER,
            context.getString(R.string.adhan_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(adhanChannel)
        manager.createNotificationChannel(reminderChannel)
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun buildAdhanNotification(context: Context, prayerType: PrayerType): Notification {
        ensureChannels(context)
        val openIntent = PendingIntent.getActivity(
            context,
            901,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_PRAYER_KEY, prayerType.key)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            context,
            902,
            Intent(context, AdhanPlaybackService::class.java).apply { action = ACTION_STOP_ADHAN },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_ADHAN)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("حان الآن موعد صلاة ${prayerType.nameAr}")
            .setContentText("It is now time for ${prayerType.nameEn} prayer")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openIntent)
            .addAction(0, "إيقاف الأذان / Stop", stopIntent)
            .setOngoing(true)
            .build()
    }

    fun showReminderNotification(context: Context, prayerType: PrayerType, minutesBefore: Int) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("تذكير: متبقي $minutesBefore دقائق على صلاة ${prayerType.nameAr}")
            .setContentText("$minutesBefore minutes remaining until ${prayerType.nameEn} prayer")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        manager.notify(2000 + prayerType.ordinal * 10 + minutesBefore, notification)
    }

    fun showFallbackAdhanNotification(context: Context, prayerType: PrayerType) {
        if (!canPostNotifications(context)) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(7001, buildAdhanNotification(context, prayerType))
    }
}

class AdhanPlaybackService : Service() {
    private var player: ExoPlayer? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var startJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == AdhanNotificationHelper.ACTION_STOP_ADHAN) {
            stopAdhanPlayback()
            return START_NOT_STICKY
        }

        val prayerKey = intent?.getStringExtra(AdhanNotificationHelper.EXTRA_PRAYER_KEY) ?: PrayerType.FAJR.key
        val prayerType = PrayerType.entries.firstOrNull { it.key == prayerKey } ?: PrayerType.FAJR

        val notification = AdhanNotificationHelper.buildAdhanNotification(this, prayerType)
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, 7001, notification, fgType)
        AdhanEventBus.trigger(prayerType)

        startJob?.cancel()
        startJob = serviceScope.launch {
            val app = applicationContext as NoorWaRahmaApplication
            val settings = app.database.settingsDao().getAppSettingsSync()
            val muezzinId = settings?.selectedMuezzinId ?: MuezzinPreset.MAKKAH.id
            val volume = settings?.adhanVolume ?: 0.85f
            val resId = when (muezzinId) {
                MuezzinPreset.MADINAH.id -> R.raw.adhan_madinah
                MuezzinPreset.QUDS.id -> R.raw.adhan_quds
                else -> R.raw.adhan_makkah
            }
            playRawAdhan(resId, volume)
        }
        return START_NOT_STICKY
    }

    private fun playRawAdhan(resId: Int, volume: Float) {
        player?.release()
        val rawUri = Uri.parse("android.resource://$packageName/$resId")
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .setUsage(C.USAGE_ALARM)
                    .build(),
                true
            )
            .build().apply {
                this.volume = volume.coerceIn(0f, 1f)
                setMediaItem(MediaItem.fromUri(rawUri))
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            stopAdhanPlayback()
                        }
                    }
                })
                prepare()
                play()
            }
    }

    private fun stopAdhanPlayback() {
        startJob?.cancel()
        player?.release()
        player = null
        AdhanEventBus.dismiss()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        player?.release()
        player = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerKey = intent.getStringExtra(AdhanNotificationHelper.EXTRA_PRAYER_KEY) ?: return
        val prayerType = PrayerType.entries.firstOrNull { it.key == prayerKey } ?: return
        val isReminder = intent.getBooleanExtra(AdhanNotificationHelper.EXTRA_IS_REMINDER, false)
        if (isReminder) {
            val mins = intent.getIntExtra(AdhanNotificationHelper.EXTRA_REMINDER_MINUTES, 10)
            AdhanNotificationHelper.showReminderNotification(context, prayerType, mins)
        } else {
            val serviceIntent = Intent(context, AdhanPlaybackService::class.java).apply {
                putExtra(AdhanNotificationHelper.EXTRA_PRAYER_KEY, prayerType.key)
            }
            runCatching {
                context.startForegroundService(serviceIntent)
            }.onFailure {
                AdhanNotificationHelper.showFallbackAdhanNotification(context, prayerType)
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { AdhanScheduler.rescheduleAll(context) }
                pendingResult.finish()
            }
        }
    }
}

class PrayerRescheduleWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        AdhanScheduler.rescheduleAll(applicationContext)
        return Result.success()
    }
}

object AdhanScheduler {

    suspend fun rescheduleAll(context: Context) {
        val app = context.applicationContext as? NoorWaRahmaApplication ?: return
        val prayerDao = app.database.prayerDao()
        val settings = prayerDao.getPrayerSettingsSync() ?: return
        val notifications = prayerDao.getNotificationsSync().associateBy { it.prayerKey }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelAllScheduled(context, alarmManager)

        val tz = TimeZone.getTimeZone(settings.timeZoneId)
        val cal = Calendar.getInstance(tz)
        val method = CalculationMethod.entries.firstOrNull { it.id == settings.calculationMethod } ?: CalculationMethod.UMM_AL_QURA
        val madhhab = AsrMadhhab.entries.firstOrNull { it.id == settings.asrMadhhab } ?: AsrMadhhab.SHAFI
        val offsets = PrayerOffsets(
            settings.fajrOffsetMin, settings.sunriseOffsetMin, settings.dhuhrOffsetMin,
            settings.asrOffsetMin, settings.maghribOffsetMin, settings.ishaOffsetMin
        )

        val now = System.currentTimeMillis()
        for (dayOffset in 0..1) {
            val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
            val entries = PrayerTimesCalculator.calculateForDate(
                year = dayCal.get(Calendar.YEAR),
                month = dayCal.get(Calendar.MONTH) + 1,
                day = dayCal.get(Calendar.DAY_OF_MONTH),
                latitude = settings.latitude,
                longitude = settings.longitude,
                timeZoneId = settings.timeZoneId,
                method = method,
                madhhab = madhhab,
                offsets = offsets,
                dstOffsetMinutes = settings.dstOffsetMinutes,
                use24HourFormat = settings.use24HourFormat
            )

            for (entry in entries) {
                val cfg = notifications[entry.type.key] ?: continue
                if (cfg.adhanEnabled && entry.epochMillis > now) {
                    scheduleExactOrSafe(
                        context, alarmManager,
                        requestCode = dayOffset * 100 + entry.type.ordinal,
                        triggerAtMillis = entry.epochMillis,
                        prayerType = entry.type,
                        isReminder = false,
                        reminderMinutes = 0
                    )
                }
                if (cfg.remind10MinBefore) {
                    val t10 = entry.epochMillis - 10 * 60_000L
                    if (t10 > now) {
                        scheduleExactOrSafe(
                            context, alarmManager,
                            requestCode = 500 + dayOffset * 100 + entry.type.ordinal,
                            triggerAtMillis = t10,
                            prayerType = entry.type,
                            isReminder = true,
                            reminderMinutes = 10
                        )
                    }
                }
                if (cfg.remind5MinBefore) {
                    val t5 = entry.epochMillis - 5 * 60_000L
                    if (t5 > now) {
                        scheduleExactOrSafe(
                            context, alarmManager,
                            requestCode = 800 + dayOffset * 100 + entry.type.ordinal,
                            triggerAtMillis = t5,
                            prayerType = entry.type,
                            isReminder = true,
                            reminderMinutes = 5
                        )
                    }
                }
            }
        }
    }

    fun scheduleDailyWorker(context: Context) {
        val work = PeriodicWorkRequestBuilder<PrayerRescheduleWorker>(12, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "noor_daily_prayer_reschedule",
            ExistingPeriodicWorkPolicy.KEEP,
            work
        )
    }

    private fun cancelAllScheduled(context: Context, alarmManager: AlarmManager) {
        val bases = listOf(0, 100, 500, 600, 800, 900)
        for (base in bases) {
            for (ordinal in PrayerType.entries.indices) {
                val pi = PendingIntent.getBroadcast(
                    context,
                    base + ordinal,
                    Intent(context, PrayerAlarmReceiver::class.java),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) {
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
            }
        }
    }

    private fun scheduleExactOrSafe(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        prayerType: PrayerType,
        isReminder: Boolean,
        reminderMinutes: Int
    ) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(AdhanNotificationHelper.EXTRA_PRAYER_KEY, prayerType.key)
            putExtra(AdhanNotificationHelper.EXTRA_IS_REMINDER, isReminder)
            putExtra(AdhanNotificationHelper.EXTRA_REMINDER_MINUTES, reminderMinutes)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }
}
