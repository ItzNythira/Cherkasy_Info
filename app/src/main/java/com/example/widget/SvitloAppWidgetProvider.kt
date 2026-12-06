package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.util.Log
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.PowerRepository
import com.example.data.ScheduleCalculator
import com.example.data.WarningRepository
import com.example.model.ALL_QUEUES
import com.example.model.AirAlertStatus
import com.example.model.KYIV_ZONE
import com.example.model.ParsedChannelData
import com.example.model.PowerCountdownState
import com.example.model.formatMinuteOfDay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

class SvitloAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return

        // Push an immediate safe initial RemoteViews state synchronously before async DataStore work
        try {
            val initialViews = buildInitialRemoteViews(context)
            appWidgetIds.forEach { appWidgetId ->
                appWidgetManager.updateAppWidget(appWidgetId, initialViews)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to push initial widget RemoteViews", t)
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                renderWidgets(
                    context = appContext,
                    appWidgetManager = appWidgetManager,
                    appWidgetIds = appWidgetIds
                )
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to update widget asynchronously", t)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_MANUAL_REFRESH) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val powerRepository = PowerRepository(appContext)
                    val warningRepository = WarningRepository(appContext)
                    runCatching { powerRepository.fetchAndCacheLatest() }
                        .onFailure { Log.w(TAG, "Widget manual power refresh failed", it) }
                    runCatching { warningRepository.refreshSitrepOnly() }
                        .onFailure { Log.w(TAG, "Widget manual alert refresh failed", it) }

                    val manager = AppWidgetManager.getInstance(appContext)
                    val ids = manager.getAppWidgetIds(
                        ComponentName(appContext, SvitloAppWidgetProvider::class.java)
                    )
                    if (ids.isNotEmpty()) {
                        renderWidgets(
                            context = appContext,
                            appWidgetManager = manager,
                            appWidgetIds = ids
                        )
                    }
                } catch (t: Throwable) {
                    Log.e(TAG, "Failed during manual widget refresh", t)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    private suspend fun renderWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        try {
            val powerRepository = PowerRepository(context)
            val warningRepository = WarningRepository(context)

            val selectedQueues = powerRepository.selectedQueuesFlow.first()
            val activeQueue = ALL_QUEUES.firstOrNull { it in selectedQueues } ?: "1.1"
            val rawChannelData = powerRepository.cachedChannelDataFlow.first()
            val nowKyiv = ZonedDateTime.now(KYIV_ZONE)
            val alignedData = rawChannelData?.let { alignCachedDates(it, nowKyiv.toLocalDate()) }

            val countdownState = ScheduleCalculator.computeCountdown(
                queue = activeQueue,
                todaySchedule = alignedData?.todaySchedule,
                tomorrowSchedule = alignedData?.tomorrowSchedule,
                nowKyiv = nowKyiv
            )

            val warningFeed = warningRepository.cachedWarningFeedFlow.first()
            val alertStatus = warningFeed?.airAlertStatus ?: AirAlertStatus.Unknown

            val views = buildRemoteViews(
                context = context,
                queue = activeQueue,
                countdownState = countdownState,
                alertStatus = alertStatus
            )

            appWidgetIds.forEach { widgetId ->
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Error rendering widget RemoteViews", t)
        }
    }

    companion object {
        private const val TAG = "SvitloWidgetProvider"
        const val ACTION_MANUAL_REFRESH = "com.example.widget.ACTION_MANUAL_REFRESH"

        fun updateAllWidgets(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext) ?: return
                val componentName = ComponentName(appContext, SvitloAppWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(componentName)
                if (ids.isEmpty()) return

                val updateIntent = Intent(appContext, SvitloAppWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                appContext.sendBroadcast(updateIntent)
            }.onFailure {
                Log.w(TAG, "Failed to request widget update broadcast", it)
            }
        }

        internal fun buildInitialRemoteViews(context: Context): RemoteViews {
            return buildRemoteViews(
                context = context,
                queue = "1.1",
                countdownState = PowerCountdownState.NoScheduleAvailable("1.1"),
                alertStatus = AirAlertStatus.Unknown
            )
        }

        internal fun buildRemoteViews(
            context: Context,
            queue: String,
            countdownState: PowerCountdownState,
            alertStatus: AirAlertStatus
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_svitlo_status)

            val isPowerOn = countdownState.isPowerOn
            views.setInt(
                R.id.widget_root,
                "setBackgroundResource",
                if (isPowerOn) R.drawable.widget_bg_on else R.drawable.widget_bg_off
            )
            views.setTextViewText(R.id.widget_queue_badge, "Черга $queue")
            views.setTextViewText(
                R.id.widget_power_status,
                context.getString(
                    if (isPowerOn) R.string.status_power_on else R.string.status_power_off
                )
            )
            views.setTextViewText(
                R.id.widget_next_switch,
                formatSwitchLabel(countdownState)
            )

            val (alertBgRes, alertText, alertTextColor) = resolveAlertAppearance(alertStatus)
            views.setInt(R.id.widget_alert_pill_container, "setBackgroundResource", alertBgRes)
            views.setTextViewText(R.id.widget_alert_text, alertText)
            views.setTextColor(R.id.widget_alert_text, alertTextColor)

            // Body tap -> open MainActivity
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val launchPendingIntent = PendingIntent.getActivity(
                context,
                1001,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, launchPendingIntent)

            // Refresh button tap -> manual widget refresh broadcast
            val refreshIntent = Intent(context, SvitloAppWidgetProvider::class.java).apply {
                action = ACTION_MANUAL_REFRESH
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                1002,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)

            return views
        }

        internal fun formatSwitchLabel(state: PowerCountdownState): String {
            return when (state) {
                is PowerCountdownState.PowerOnUpcomingOutage -> {
                    val time = formatMinuteOfDay(state.nextChangeMinute)
                    if (state.isTomorrow) "до завтра $time" else "до $time"
                }
                is PowerCountdownState.PowerOffUntilOn -> {
                    val time = formatMinuteOfDay(state.nextChangeMinute)
                    if (state.isTomorrow) "до завтра $time" else "до $time"
                }
                is PowerCountdownState.PowerOnNoMoreToday -> "Більше вимкнень немає"
                is PowerCountdownState.NoScheduleAvailable -> "Очікування графіка"
            }
        }

        internal fun resolveAlertAppearance(status: AirAlertStatus): Triple<Int, String, Int> {
            return when (status) {
                is AirAlertStatus.Green -> Triple(
                    R.drawable.widget_alert_pill,
                    "Тривоги немає • Черкащина",
                    Color.parseColor("#66E89F")
                )
                is AirAlertStatus.Yellow -> {
                    val suffix = status.raions?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    Triple(
                        R.drawable.widget_alert_pill_yellow,
                        "БпЛА • Черкащина$suffix",
                        Color.parseColor("#FFE4B8")
                    )
                }
                is AirAlertStatus.Red -> {
                    val suffix = status.raions?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    Triple(
                        R.drawable.widget_alert_pill_red,
                        "Тривога • Черкащина$suffix",
                        Color.parseColor("#FFDAD6")
                    )
                }
                is AirAlertStatus.Unknown -> Triple(
                    R.drawable.widget_alert_pill,
                    "Тривога: невідомо",
                    Color.parseColor("#CFD8DC")
                )
            }
        }

        private fun alignCachedDates(
            data: ParsedChannelData,
            today: LocalDate
        ): ParsedChannelData {
            val todayIso = today.toString()
            val tomorrowIso = today.plusDays(1).toString()
            val resolvedToday = when {
                data.todaySchedule?.dateIso == todayIso -> data.todaySchedule
                data.tomorrowSchedule?.dateIso == todayIso -> data.tomorrowSchedule
                else -> null
            }
            val resolvedTomorrow = when {
                data.tomorrowSchedule?.dateIso == tomorrowIso -> data.tomorrowSchedule
                else -> null
            }
            return data.copy(
                todaySchedule = resolvedToday,
                tomorrowSchedule = resolvedTomorrow
            )
        }
    }
}
