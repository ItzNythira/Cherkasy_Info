package com.example.notifications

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
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.PowerRepository
import com.example.data.SettingsRepository
import com.example.data.WarningRepository
import com.example.model.KYIV_ZONE
import com.example.widget.SvitloAppWidgetProvider
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object PowerNotificationScheduler {

    const val CHANNEL_ID = "svitlo_schedule_reminders"
    private const val PERIODIC_WORK_NAME = "svitlo_power_schedule_periodic_check"
    private const val IMMEDIATE_WORK_NAME = "svitlo_power_schedule_immediate_check"
    private const val AUTO_SYNC_WORK_NAME = "svitlo_auto_sync_periodic_work"

    fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_desc)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun schedulePeriodicChecks(context: Context, triggerImmediateCheck: Boolean = false) {
        ensureNotificationChannel(context)
        val workManager = WorkManager.getInstance(context)

        val periodicRequest = PeriodicWorkRequestBuilder<PowerScheduleWorker>(
            15,
            TimeUnit.MINUTES
        ).build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicRequest
        )

        if (triggerImmediateCheck) {
            val immediateRequest = OneTimeWorkRequestBuilder<PowerScheduleWorker>().build()
            workManager.enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                immediateRequest
            )
        }
    }

    fun cancelChecks(context: Context) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
        workManager.cancelUniqueWork(IMMEDIATE_WORK_NAME)
    }

    fun scheduleAutoSync(context: Context, intervalMinutes: Int) {
        val effectiveIntervalMinutes = maxOf(15L, intervalMinutes.toLong())
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<PowerScheduleWorker>(
            effectiveIntervalMinutes,
            TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            AUTO_SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelAutoSync(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(AUTO_SYNC_WORK_NAME)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}

class PowerScheduleWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settingsRepository = SettingsRepository(applicationContext)
        val settings = settingsRepository.settingsFlow.first()
        val powerRepository = PowerRepository(applicationContext)
        val warningRepository = WarningRepository(applicationContext)

        if (settings.autoSyncEnabled) {
            runCatching { powerRepository.fetchAndCacheLatest() }
            runCatching { warningRepository.refreshSitrepOnly() }
        }

        if (!settings.notificationsEnabled ||
            !PowerNotificationScheduler.hasNotificationPermission(applicationContext)
        ) {
            if (settings.autoSyncEnabled) {
                SvitloAppWidgetProvider.updateAllWidgets(applicationContext)
            }
            return Result.success()
        }

        PowerNotificationScheduler.ensureNotificationChannel(applicationContext)

        val cachedData = powerRepository.cachedChannelDataFlow.first()
        val gopAlert = powerRepository.gopAlertFlow.first() ?: cachedData?.gopAlert
        val selectedQueues = powerRepository.selectedQueuesFlow.first()
        val nowKyiv = ZonedDateTime.now(KYIV_ZONE)

        val pendingEvents = ScheduleNotificationEvaluator.findPendingEvents(
            channelData = cachedData,
            selectedQueues = selectedQueues,
            leadMinutes = settings.notifyLeadMinutes,
            alreadyNotifiedKeys = settings.notifiedEventKeys,
            nowKyiv = nowKyiv
        )

        val pendingGop = ScheduleNotificationEvaluator.findPendingGopNotification(
            gopAlert = gopAlert,
            alreadyNotifiedKeys = settings.notifiedEventKeys,
            nowKyiv = nowKyiv
        )

        if (pendingEvents.isEmpty() && pendingGop == null) {
            SvitloAppWidgetProvider.updateAllWidgets(applicationContext)
            return Result.success()
        }

        val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationManager = NotificationManagerCompat.from(applicationContext)
        val notifiedKeys = mutableListOf<String>()

        for (event in pendingEvents) {
            val (title, body) = event.buildTitleAndBody()
            val notification = NotificationCompat.Builder(applicationContext, PowerNotificationScheduler.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            if (PowerNotificationScheduler.hasNotificationPermission(applicationContext)) {
                runCatching {
                    notificationManager.notify(event.eventKey.hashCode(), notification)
                    notifiedKeys.add(event.eventKey)
                }
            }
        }

        if (pendingGop != null) {
            val gopNotification = NotificationCompat.Builder(applicationContext, PowerNotificationScheduler.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(pendingGop.title)
                .setContentText(pendingGop.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(pendingGop.body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            if (PowerNotificationScheduler.hasNotificationPermission(applicationContext)) {
                runCatching {
                    notificationManager.notify(pendingGop.eventKey.hashCode(), gopNotification)
                    notifiedKeys.add(pendingGop.eventKey)
                }
            }
        }

        settingsRepository.markEventsNotified(notifiedKeys)
        SvitloAppWidgetProvider.updateAllWidgets(applicationContext)
        return Result.success()
    }
}
