package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.example.MainActivity
import com.example.R
import java.util.concurrent.TimeUnit

class MedicationNotificationWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val medicationName = inputData.getString(KEY_MEDICATION_NAME) ?: "Medication"
        val dosageAmount = inputData.getString(KEY_DOSAGE_AMOUNT) ?: "1 dose"
        val doseLogId = inputData.getLong(KEY_DOSE_LOG_ID, -1L)

        sendNotification(medicationName, dosageAmount, doseLogId)
        return Result.success()
    }

    private fun sendNotification(medicationName: String, dosageAmount: String, doseLogId: Long) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channelId = CHANNEL_MEDICATION_REMINDERS

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Medication Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority alerts for scheduled acute doses"
                enableLights(true)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 350, 150, 350)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("EXTRA_DOSE_LOG_ID", doseLogId)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            doseLogId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Time to take: $medicationName")
            .setContentText("Your scheduled dose of $dosageAmount is due now. Tap to verify or log.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Your scheduled dose of $dosageAmount $medicationName is due now. Please take with a glass of water and log via AI Camera or Trust Confirmation.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 350, 150, 350))
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(doseLogId.toInt().coerceAtLeast(1001), notification)
    }

    companion object {
        const val CHANNEL_MEDICATION_REMINDERS = "curetrack_medication_channel"
        const val KEY_MEDICATION_NAME = "key_medication_name"
        const val KEY_DOSAGE_AMOUNT = "key_dosage_amount"
        const val KEY_DOSE_LOG_ID = "key_dose_log_id"
    }
}

object MedicationNotificationScheduler {

    fun scheduleDoseReminder(
        context: Context,
        doseLogId: Long,
        medicationName: String,
        dosageAmount: String,
        scheduledTimeMillis: Long
    ) {
        val now = System.currentTimeMillis()
        val delayMillis = scheduledTimeMillis - now

        if (delayMillis <= 0) {
            // Already past or due immediately within 1 minute
            return
        }

        val data = workDataOf(
            MedicationNotificationWorker.KEY_DOSE_LOG_ID to doseLogId,
            MedicationNotificationWorker.KEY_MEDICATION_NAME to medicationName,
            MedicationNotificationWorker.KEY_DOSAGE_AMOUNT to dosageAmount
        )

        val workRequest = OneTimeWorkRequestBuilder<MedicationNotificationWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag("medication_reminder_$doseLogId")
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "dose_reminder_$doseLogId",
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }

    fun triggerInstantTestAlert(context: Context, medicationName: String, dosageAmount: String) {
        val data = workDataOf(
            MedicationNotificationWorker.KEY_DOSE_LOG_ID to System.currentTimeMillis(),
            MedicationNotificationWorker.KEY_MEDICATION_NAME to medicationName,
            MedicationNotificationWorker.KEY_DOSAGE_AMOUNT to dosageAmount
        )

        val workRequest = OneTimeWorkRequestBuilder<MedicationNotificationWorker>()
            .setInputData(data)
            .build()

        WorkManager.getInstance(context).enqueue(workRequest)
    }

    fun cancelDoseReminder(context: Context, doseLogId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork("dose_reminder_$doseLogId")
    }

    fun cancelAllReminders(context: Context) {
        WorkManager.getInstance(context).cancelAllWork()
    }
}
