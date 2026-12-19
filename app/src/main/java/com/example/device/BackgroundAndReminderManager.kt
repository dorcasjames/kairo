package com.example.device

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.CalendarContract
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AlarmEntity
import com.example.data.KairoDatabase
import com.example.data.KairoRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

private const val TAG = "BackgroundReminder"

object ReminderScheduler {
    const val REMINDER_CHANNEL_ID = "kairo_task_reminders_channel"
    const val PREFERENCE_CHANNEL_ID = "kairo_preference_updates_channel"
    const val ALARM_CHANNEL_ID = "kairo_alarms_channel"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TASK_TITLE = "extra_task_title"
    const val EXTRA_IS_PREFERENCE_DIGEST = "extra_is_preference_digest"
    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_SOUND = "extra_alarm_sound"
    const val ACTION_FIRE_ALARM = "com.example.action.FIRE_KAIRO_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.example.action.SNOOZE_KAIRO_ALARM"
    const val ACTION_DISMISS_ALARM = "com.example.action.DISMISS_KAIRO_ALARM"
    private const val DIGEST_REQUEST_CODE = 9942
    private const val ALARM_REQ_OFFSET = 20_000

    fun computeNextAlarmMillis(hour: Int, minute: Int, recurringRule: String): Long {
        val now = Calendar.getInstance()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= now.timeInMillis + 2_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        if (recurringRule.equals("WEEKDAYS", ignoreCase = true)) {
            while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
            ) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
        } else if (recurringRule.equals("WEEKENDS", ignoreCase = true)) {
            while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SATURDAY &&
                cal.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY
            ) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    fun scheduleAlarm(context: Context, alarm: AlarmEntity): Long {
        val triggerAt = computeNextAlarmMillis(alarm.hour, alarm.minute, alarm.recurringRule)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return triggerAt
        val fireIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE_ALARM
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_TASK_TITLE, "${alarm.category}: ${alarm.label}")
            putExtra(EXTRA_ALARM_SOUND, alarm.soundUri)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQ_OFFSET + alarm.id.toInt(),
            fireIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPending = PendingIntent.getActivity(
            context,
            ALARM_REQ_OFFSET + alarm.id.toInt(),
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAt, showPending),
                pendingIntent
            )
        } catch (se: SecurityException) {
            Log.w(TAG, "Exact alarm permission missing; falling back to inexact while-idle alarm", se)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
        return triggerAt
    }

    fun snoozeAlarm(context: Context, alarmId: Long, title: String, minutes: Int = 10) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + minutes.coerceAtLeast(1) * 60_000L
        val fireIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_TASK_TITLE, "$title (Snoozed)")
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQ_OFFSET + alarmId.toInt(),
            fireIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    fun cancelAlarm(context: Context, alarmId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val fireIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQ_OFFSET + alarmId.toInt(),
            fireIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        NotificationManagerCompat.from(context).cancel(ALARM_REQ_OFFSET + alarmId.toInt())
    }

    fun scheduleReminder(
        context: Context,
        taskId: Long,
        title: String,
        triggerAtMillis: Long
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_TITLE, title)
            putExtra(EXTRA_IS_PREFERENCE_DIGEST, false)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val safeTrigger = maxOf(triggerAtMillis, System.currentTimeMillis() + 5_000L)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
    }

    fun schedulePreferenceDigest(
        context: Context,
        topics: List<String>,
        delayMinutes: Int = 60
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val summaryTopics = topics.ifEmpty { listOf("technology") }.joinToString(", ")
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, DIGEST_REQUEST_CODE.toLong())
            putExtra(EXTRA_TASK_TITLE, "Your tailored updates for: $summaryTopics. Tap to read & listen.")
            putExtra(EXTRA_IS_PREFERENCE_DIGEST, true)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DIGEST_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val safeTrigger = System.currentTimeMillis() + delayMinutes.coerceAtLeast(1) * 60_000L
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
    }

    fun cancelPreferenceDigest(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DIGEST_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun postPreferenceNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int = 9201
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                PREFERENCE_CHANNEL_ID,
                "Kairo Tailored Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Personalized news, verified updates, and topic alerts based on your preferences."
            }
            manager.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, PREFERENCE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission denied", e)
            false
        }
    }

    fun cancelReminder(context: Context, taskId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun isBatteryOptimizationIgnored(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true
        }
    }

    fun openBatteryOptimizationSettings(context: Context): String {
        return try {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Opened Battery Optimization settings."
        } catch (e: Exception) {
            "Could not open battery optimization settings."
        }
    }

    fun openCalendarEventComposer(
        context: Context,
        title: String,
        startMillis: Long = System.currentTimeMillis() + 3_600_000L,
        description: String = "Scheduled via Kairo"
    ): String {
        return try {
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, title)
                putExtra(CalendarContract.Events.DESCRIPTION, description)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 1_800_000L)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Opened Calendar event composer for '$title'."
        } catch (e: Exception) {
            "No calendar app available on this device."
        }
    }

    fun formatAlarmTime(hour: Int, minute: Int): String {
        val amPm = if (hour < 12) "AM" else "PM"
        val displayH = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%d:%02d %s", displayH, minute, amPm)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ReminderScheduler.ACTION_SNOOZE_ALARM -> {
                val alarmId = intent.getLongExtra(ReminderScheduler.EXTRA_ALARM_ID, -1L)
                val title = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_TITLE).orEmpty().ifBlank { "Kairo Alarm" }
                NotificationManagerCompat.from(context).cancel(20_000 + alarmId.toInt())
                if (alarmId > 0L) {
                    ReminderScheduler.snoozeAlarm(context, alarmId, title, minutes = 10)
                }
                return
            }
            ReminderScheduler.ACTION_DISMISS_ALARM -> {
                val alarmId = intent.getLongExtra(ReminderScheduler.EXTRA_ALARM_ID, -1L)
                NotificationManagerCompat.from(context).cancel(20_000 + alarmId.toInt())
                return
            }
            ReminderScheduler.ACTION_FIRE_ALARM -> {
                handleAlarmFired(context, intent)
                return
            }
        }

        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, System.currentTimeMillis())
        val isPrefDigest = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_PREFERENCE_DIGEST, false)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_TITLE).orEmpty()
            .ifBlank { if (isPrefDigest) "New tailored updates ready in Kairo" else "Scheduled Kairo Reminder" }

        if (isPrefDigest) {
            ReminderScheduler.postPreferenceNotification(
                context = context,
                title = "Kairo Personalized Digest",
                body = title,
                notificationId = 9202
            )
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Log.w(TAG, "POST_NOTIFICATIONS missing; skipping reminder notification")
                return
            }
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                ReminderScheduler.REMINDER_CHANNEL_ID,
                "Kairo Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Offline scheduled task and reminder alerts from Kairo."
            }
            manager.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            taskId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.REMINDER_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Kairo Reminder")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(8000 + (taskId.toInt() and 0x0FFF), notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission denied during reminder", e)
        }
    }

    private fun handleAlarmFired(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(ReminderScheduler.EXTRA_ALARM_ID, -1L)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_TITLE).orEmpty().ifBlank { "Kairo Alarm" }
        val customSoundStr = intent.getStringExtra(ReminderScheduler.EXTRA_ALARM_SOUND).orEmpty()
        val alarmUri: Uri = if (customSoundStr.isNotBlank()) {
            Uri.parse(customSoundStr)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (manager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttr = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                ReminderScheduler.ALARM_CHANNEL_ID,
                "Kairo Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Persistent alarm notifications with Snooze and Dismiss."
                setSound(alarmUri, audioAttr)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }

        val openPending = PendingIntent.getActivity(
            context,
            20_000 + alarmId.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozePending = PendingIntent.getBroadcast(
            context,
            30_000 + alarmId.toInt(),
            Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderScheduler.ACTION_SNOOZE_ALARM
                putExtra(ReminderScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra(ReminderScheduler.EXTRA_TASK_TITLE, title)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissPending = PendingIntent.getBroadcast(
            context,
            40_000 + alarmId.toInt(),
            Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderScheduler.ACTION_DISMISS_ALARM
                putExtra(ReminderScheduler.EXTRA_ALARM_ID, alarmId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            val notif = NotificationCompat.Builder(context, ReminderScheduler.ALARM_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Kairo Alarm")
                .setContentText(title)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setSound(alarmUri)
                .setOngoing(true)
                .setContentIntent(openPending)
                .addAction(0, "Snooze 10m", snoozePending)
                .addAction(0, "Dismiss", dismissPending)
                .build()

            try {
                NotificationManagerCompat.from(context).notify(20_000 + alarmId.toInt(), notif)
            } catch (e: SecurityException) {
                Log.w(TAG, "Alarm notification permission missing", e)
            }
        }

        // Reschedule recurring alarms automatically for next cycle, or mark ONCE as disabled
        if (alarmId > 0L) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = KairoRepository(KairoDatabase.getInstance(context))
                    val alarm = repo.getAlarmById(alarmId)
                    if (alarm != null) {
                        if (alarm.recurringRule.equals("ONCE", ignoreCase = true)) {
                            repo.updateAlarmStatus(alarm.id, enabled = false, nextTriggerMillis = 0L)
                        } else if (alarm.isEnabled) {
                            val nextAt = ReminderScheduler.scheduleAlarm(context, alarm)
                            repo.updateAlarmStatus(alarm.id, enabled = true, nextTriggerMillis = nextAt)
                        }
                        repo.addAuditLog("Alarm Fired", "$title (${alarm.recurringRule})", "COMPLETED")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed post-alarm reschedule", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

class KairoBackgroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val channelId = ensureChannel()
        val openVoice = Intent(this, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(KairoLaunchIntents.EXTRA_LAUNCH_MODE, KairoLaunchIntents.MODE_VOICE)
        }
        val voicePending = PendingIntent.getActivity(
            this,
            101,
            openVoice,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openVision = Intent(this, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(KairoLaunchIntents.EXTRA_LAUNCH_MODE, KairoLaunchIntents.MODE_VISION)
        }
        val visionPending = PendingIntent.getActivity(
            this,
            102,
            openVision,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, KairoBackgroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            103,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(getString(R.string.app_name) + " Running in Background")
            .setContentText("Ready for voice commands, Vision Eye, alarms, and offline reminders.")
            .setOngoing(true)
            .setContentIntent(voicePending)
            .addAction(0, getString(R.string.boot_action_voice), voicePending)
            .addAction(0, getString(R.string.boot_action_vision), visionPending)
            .addAction(0, "Stop", stopPending)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        return START_STICKY
    }

    private fun ensureChannel(): String {
        val channelId = "kairo_background_ready"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = NotificationChannel(
                channelId,
                "Kairo Background Readiness",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps Kairo accessible from the status bar while other apps are open."
            }
            manager?.createNotificationChannel(channel)
        }
        return channelId
    }

    companion object {
        const val NOTIFICATION_ID = 7102
        const val ACTION_STOP = "com.example.action.STOP_KAIRO_BG"

        fun start(context: Context) {
            try {
                val intent = Intent(context, KairoBackgroundService::class.java)
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start KairoBackgroundService", e)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, KairoBackgroundService::class.java)
            context.stopService(intent)
        }
    }
}
