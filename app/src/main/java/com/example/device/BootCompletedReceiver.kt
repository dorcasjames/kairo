package com.example.device

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.KairoDatabase
import com.example.data.KairoPreferences
import com.example.data.KairoRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val TAG = "BootCompletedReceiver"

object KairoLaunchIntents {
    const val CHANNEL_ID = "kairo_boot_ready_channel"
    const val NOTIFICATION_ID = 7001
    const val EXTRA_LAUNCH_MODE = "kairo_launch_mode"
    const val MODE_VOICE = "voice"
    const val MODE_VISION = "vision"

    fun postQuickLaunchNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Log.w(TAG, "POST_NOTIFICATIONS not granted; skipping boot ready notification")
                return
            }
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.boot_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.boot_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }

        val openMainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val mainPending = PendingIntent.getActivity(
            context,
            0,
            openMainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val voiceIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_LAUNCH_MODE, MODE_VOICE)
        }
        val voicePending = PendingIntent.getActivity(
            context,
            1,
            voiceIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val visionIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_LAUNCH_MODE, MODE_VISION)
        }
        val visionPending = PendingIntent.getActivity(
            context,
            2,
            visionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(context.getString(R.string.boot_notif_title))
            .setContentText(context.getString(R.string.boot_notif_body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(mainPending)
            .addAction(0, context.getString(R.string.boot_action_voice), voicePending)
            .addAction(0, context.getString(R.string.boot_action_vision), visionPending)
            .setAutoCancel(false)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Missing notification permission on boot", e)
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = KairoRepository(KairoDatabase.getInstance(context))
                // 1. Restore all enabled alarms after device reboot or app update
                val alarms = repo.getEnabledAlarms()
                alarms.forEach { alarm ->
                    val nextTrigger = ReminderScheduler.scheduleAlarm(context, alarm)
                    repo.updateAlarmStatus(alarm.id, enabled = true, nextTriggerMillis = nextTrigger)
                }

                // 2. Restore any pending scheduled task/medication/appointment reminders
                val now = System.currentTimeMillis()
                val reminders = repo.getPendingScheduledReminders()
                reminders.forEach { task ->
                    val due = task.dueAtMillis ?: return@forEach
                    if (due > now - 60_000L) {
                        ReminderScheduler.scheduleReminder(context, task.id, task.title, due)
                    }
                }

                if (alarms.isNotEmpty() || reminders.isNotEmpty()) {
                    repo.addAuditLog(
                        action = "Boot Restoration",
                        details = "Restored ${alarms.size} alarms and ${reminders.size} reminders after restart.",
                        status = "COMPLETED"
                    )
                }

                // 3. Post quick-launch notification if boot readiness is enabled
                val enabled = KairoPreferences(context).isBootReadyEnabled()
                if (enabled) {
                    KairoLaunchIntents.postQuickLaunchNotification(context)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error handling boot completed", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
