package com.edmedprices.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

/** Refill reminders, five days before and on the day. The words name no medicine and no seller, since a lock screen is read by others. */
object Reminders {
    const val CHANNEL = "refills"
    private val daysBefore = listOf(5, 0)

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, "Refill reminders", NotificationManager.IMPORTANCE_DEFAULT)
        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    fun allowed(context: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun set(context: Context, id: String, refill: LocalDate) {
        cancel(context, id)
        val now = ZonedDateTime.now()
        for (days in daysBefore) {
            val at = refill.minusDays(days.toLong()).atTime(10, 0).atZone(now.zone)
            if (!at.isAfter(now)) continue
            val work = OneTimeWorkRequestBuilder<RefillWorker>()
                .setInitialDelay(Duration.between(now, at))
                .setInputData(workDataOf("days" to days, "id" to id))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(name(id, days), ExistingWorkPolicy.REPLACE, work)
        }
    }

    fun cancel(context: Context, id: String) = daysBefore.forEach { WorkManager.getInstance(context).cancelUniqueWork(name(id, it)) }

    private fun name(id: String, days: Int) = "refill-$id-$days"
}

class RefillWorker(context: Context, parameters: WorkerParameters) : Worker(context, parameters) {
    override fun doWork(): Result {
        val context = applicationContext
        if (!Reminders.allowed(context)) return Result.success()
        val days = inputData.getInt("days", 0)
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val note = NotificationCompat.Builder(context, Reminders.CHANNEL)
            .setSmallIcon(R.drawable.ic_reminder)
            .setColor(context.getColor(R.color.icon_blue))
            .setContentTitle("Refill reminder")
            .setContentText(if (days == 0) "A refill you saved is due today." else "A refill you saved is due in $days days.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(inputData.getString("id").hashCode(), note)
        return Result.success()
    }
}
