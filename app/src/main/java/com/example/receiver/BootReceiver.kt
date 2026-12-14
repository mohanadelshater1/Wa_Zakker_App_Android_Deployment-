package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.calculation.PrayerAlarmScheduler
import com.example.data.local.SajdahDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null || intent.action != Intent.ACTION_BOOT_COMPLETED) return

        Log.d("BootReceiver", "Device rebooted. Rescheduling prayer alarms...")

        val pendingResult = goAsync()
        PrayerAlarmScheduler.rescheduleFromPreferences(context)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = SajdahDatabase.getDatabase(context.applicationContext)
                val dao = db.sajdahDao()
                val isPersistentNotifEnabledStr = dao.getPreference("pref_persistent_notification")?.value ?: "true"
                val isPersistentNotifEnabled = isPersistentNotifEnabledStr.toBoolean()

                if (isPersistentNotifEnabled) {
                    val serviceIntent = Intent(context.applicationContext, com.example.service.PrayerPersistentService::class.java).apply {
                        action = "com.example.ACTION_UPDATE_NOTIF"
                    }
                    try {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                            context.applicationContext.startForegroundService(serviceIntent)
                        } else {
                            context.applicationContext.startService(serviceIntent)
                        }
                    } catch (e: Exception) {
                        Log.e("BootReceiver", "Failed to start PrayerPersistentService on boot", e)
                    }
                }
            } catch (e: Exception) {
                Log.e("BootReceiver", "Error checking persistent notification after reboot", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
