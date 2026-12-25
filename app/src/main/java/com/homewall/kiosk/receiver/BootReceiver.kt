package com.homewall.kiosk.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.homewall.kiosk.config.KioskPreferences
import com.homewall.kiosk.service.KioskForegroundService
import com.homewall.kiosk.ui.MainActivity

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON"
        ) {
            val prefs = KioskPreferences(context)
            if (prefs.launchOnBoot) {
                KioskForegroundService.ensureStarted(context)
                val launch = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(launch)
            }
        }
    }
}
