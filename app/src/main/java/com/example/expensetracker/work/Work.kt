package com.example.expensetracker.work

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.PendingIntent
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.expensetracker.App
import com.example.expensetracker.MainActivity
import com.example.expensetracker.R
import com.example.expensetracker.util.today
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

private const val CHANNEL = "reminders"

/** Adds the recurring entries that have become due. */
class RecurringWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        (applicationContext as App).repo.runRecurring()
        return Result.success()
    }
}

/** Shows the reminder, unless something was already added today. */
object ReminderNotifier {
    suspend fun show(app: App) {
        if (app.repo.countOnDay(today()) > 0) return
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val open = PendingIntent.getActivity(
            app, 0, Intent(app, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(app, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Anything to add today?")
            .setContentText("Take a minute to log today's spending.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(app).notify(1, n)
    }
}

/**
 * Fires at the time the person chose, using the phone's clock. After it fires it sets the next day's alarm.
 * It also runs again after a reboot, an app update, or when the clock or time zone is changed, because
 * those clear or move alarms.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as App
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val s = app.prefs.flow.first()
                if (intent.action == Scheduler.ACTION_FIRE) ReminderNotifier.show(app)
                if (s.reminderOn) Scheduler.scheduleReminder(app, s.reminderHour, s.reminderMinute)
            } finally {
                pending.finish()
            }
        }
    }
}

object Scheduler {
    fun createChannel(ctx: Context) {
        val ch = NotificationChannel(CHANNEL, "Daily reminder", NotificationManager.IMPORTANCE_DEFAULT)
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    fun scheduleRecurring(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<RecurringWorker>(12, TimeUnit.HOURS).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("recurring", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    const val ACTION_FIRE = "com.example.expensetracker.REMINDER"

    private fun alarmIntent(ctx: Context): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, 7, Intent(ctx, ReminderReceiver::class.java).setAction(ACTION_FIRE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /** True when Android lets this app fire at the exact minute. */
    fun canBeExact(ctx: Context): Boolean = ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    /** Sets the next reminder at [hour]:[minute] by the phone's clock and time zone. */
    fun scheduleReminder(ctx: Context, hour: Int, minute: Int) {
        // an earlier version used WorkManager for this
        WorkManager.getInstance(ctx).cancelUniqueWork("reminder")
        val now = LocalDateTime.now()
        var at = now.toLocalDate().atTime(hour, minute)
        if (!at.isAfter(now)) at = at.plusDays(1)
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val am = ctx.getSystemService(AlarmManager::class.java)
        if (am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, alarmIntent(ctx))
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, alarmIntent(ctx))
        }
    }

    fun cancelReminder(ctx: Context) {
        ctx.getSystemService(AlarmManager::class.java).cancel(alarmIntent(ctx))
        WorkManager.getInstance(ctx).cancelUniqueWork("reminder")
    }
}
