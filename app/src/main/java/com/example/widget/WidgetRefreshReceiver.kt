package com.example.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.PowerRepository
import com.example.data.WarningRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

class WidgetRefreshReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_MANUAL_REFRESH) return
        if (!tryAcquireRefreshSlot()) {
            Log.d(TAG, "Ignoring duplicate manual widget refresh within ${REFRESH_COOLDOWN_MS}ms")
            return
        }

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

                SvitloAppWidgetProvider.refreshWidgetViewsNow(appContext)
            } catch (t: Throwable) {
                Log.e(TAG, "Failed during manual widget refresh", t)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "WidgetRefreshReceiver"
        const val ACTION_MANUAL_REFRESH = "com.example.widget.ACTION_MANUAL_REFRESH"
        internal const val REFRESH_COOLDOWN_MS = 5_000L

        private val lastRefreshRequestMs = AtomicLong(-REFRESH_COOLDOWN_MS)

        internal fun tryAcquireRefreshSlot(nowMs: Long = System.currentTimeMillis()): Boolean {
            while (true) {
                val previous = lastRefreshRequestMs.get()
                if (nowMs - previous < REFRESH_COOLDOWN_MS) {
                    return false
                }
                if (lastRefreshRequestMs.compareAndSet(previous, nowMs)) {
                    return true
                }
            }
        }

        internal fun resetRateLimitForTest() {
            lastRefreshRequestMs.set(-REFRESH_COOLDOWN_MS)
        }
    }
}
