package app.clera.launcher.core.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import app.clera.launcher.core.model.BatteryState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Battery-conscious system event flows driven exclusively by Android broadcasts
 * (zero polling loops or wake locks).
 */
class SystemStatusMonitor(
    context: Context,
) {
    private val appContext = context.applicationContext

    /**
     * Emits current epoch millis on subscription and whenever the system minute ticks,
     * clock changes, or timezone changes.
     */
    fun observeClockTicks(): Flow<Long> = callbackFlow {
        trySend(System.currentTimeMillis())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                trySend(System.currentTimeMillis())
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        appContext.registerReceiver(receiver, filter)

        awaitClose {
            runCatching { appContext.unregisterReceiver(receiver) }
        }
    }

    /**
     * Emits battery percentage and charging state from sticky ACTION_BATTERY_CHANGED broadcasts.
     */
    fun observeBatteryState(): Flow<BatteryState> = callbackFlow {
        fun extract(intent: Intent?): BatteryState {
            if (intent == null) return BatteryState()
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val percentage = if (level >= 0 && scale > 0) {
                (level * 100f / scale).toInt().coerceIn(0, 100)
            } else {
                100
            }
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            return BatteryState(percentage = percentage, isCharging = isCharging)
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                trySend(extract(intent))
            }
        }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val initial = appContext.registerReceiver(receiver, filter)
        trySend(extract(initial))

        awaitClose {
            runCatching { appContext.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged()
}
