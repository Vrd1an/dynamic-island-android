package com.dynamic.island.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.BatteryManager

/**
 * BroadcastReceiver to monitor battery level and charging status
 */
class BatteryReceiver(
    private val onBatteryStatusChanged: (percent: Int, isCharging: Boolean) -> Unit,
    private val onPowerConnected: () -> Unit = {}
) : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent == null) return

        when (intent.action) {
            Intent.ACTION_BATTERY_CHANGED -> {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)

                val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL

                val percent = if (level >= 0 && scale > 0) {
                    (level * 100) / scale
                } else 100

                onBatteryStatusChanged(percent, isCharging)
            }
            Intent.ACTION_POWER_CONNECTED -> {
                onPowerConnected()
            }
        }
    }
}
