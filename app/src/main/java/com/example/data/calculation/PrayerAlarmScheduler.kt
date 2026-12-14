package com.example.data.calculation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.local.SajdahDatabase
import com.example.receiver.AlarmReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Date

object PrayerAlarmScheduler {

    private const val TAG = "PrayerAlarmScheduler"
    
    // Request codes for Today:
    // Fajr = 100, Dhuhr = 101, Asr = 102, Maghrib = 103, Isha = 104
    // Pre-Fajr = 200, Pre-Dhuhr = 201, Pre-Asr = 202, Pre-Maghrib = 203, Pre-Isha = 204
    // Iqama = 300, 301, 302, 303, 304
    private val PRAYER_CODES = listOf(100, 101, 102, 103, 104)
    private val PRE_PRAYER_CODES = listOf(200, 201, 202, 203, 204)
    private val IQAMA_CODES = listOf(300, 301, 302, 303, 304)

    // Request codes for Tomorrow (offset by 10 to ensure seamless overnight rollover):
    private val TOMORROW_PRAYER_CODES = listOf(110, 111, 112, 113, 114)
    private val TOMORROW_PRE_PRAYER_CODES = listOf(210, 211, 212, 213, 214)
    private val TOMORROW_IQAMA_CODES = listOf(310, 311, 312, 313, 314)

    private val PRAYER_NAMES = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")

    private val scheduleMutex = Mutex()

    /**
     * Reschedules all upcoming prayer alarms for both Today and Tomorrow from persistent preferences.
     * Guarantees next-day alarms (including Fajr) are always set even after the final daily prayer.
     */
    fun rescheduleFromPreferences(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            scheduleMutex.withLock {
                try {
                    val db = SajdahDatabase.getDatabase(appContext)
                    val dao = db.sajdahDao()

                val lat = dao.getPreference("pref_lat")?.value?.toDoubleOrNull() ?: 30.0444
                val lng = dao.getPreference("pref_lng")?.value?.toDoubleOrNull() ?: 31.2357
                val methodStr = dao.getPreference("pref_calculation_method")?.value ?: CalculationMethod.EGYPT.name
                val madhabStr = dao.getPreference("pref_madhab")?.value ?: Madhab.SHAFI.name
                val preMinutes = dao.getPreference("pref_pre_minutes")?.value?.toIntOrNull() ?: 15
                val isPrayerEnabled = dao.getPreference("pref_prayer_enabled")?.value?.toBoolean() ?: true
                val isPreEnabled = dao.getPreference("pref_pre_enabled")?.value?.toBoolean() ?: true
                val isIqamaEnabled = dao.getPreference("pref_iqama_enabled")?.value?.toBoolean() ?: false
                val isDstEnabled = dao.getPreference("pref_dst")?.value?.toBoolean() ?: false

                val method = try { CalculationMethod.valueOf(methodStr) } catch(e: Exception) { CalculationMethod.EGYPT }
                val madhab = try { Madhab.valueOf(madhabStr) } catch(e: Exception) { Madhab.SHAFI }

                val coordinates = Coordinates(lat, lng)

                // Today
                val todayCal = Calendar.getInstance()
                var todayTimes = PrayerTimeCalculator.calculateTimes(coordinates, todayCal, method, madhab)

                // Tomorrow
                val tomorrowCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
                var tomorrowTimes = PrayerTimeCalculator.calculateTimes(coordinates, tomorrowCal, method, madhab)

                if (isDstEnabled) {
                    val hourMs = 3600000L
                    todayTimes = PrayerTimes(
                        fajr = Date(todayTimes.fajr.time + hourMs),
                        sunrise = Date(todayTimes.sunrise.time + hourMs),
                        dhuhr = Date(todayTimes.dhuhr.time + hourMs),
                        asr = Date(todayTimes.asr.time + hourMs),
                        maghrib = Date(todayTimes.maghrib.time + hourMs),
                        isha = Date(todayTimes.isha.time + hourMs)
                    )
                    tomorrowTimes = PrayerTimes(
                        fajr = Date(tomorrowTimes.fajr.time + hourMs),
                        sunrise = Date(tomorrowTimes.sunrise.time + hourMs),
                        dhuhr = Date(tomorrowTimes.dhuhr.time + hourMs),
                        asr = Date(tomorrowTimes.asr.time + hourMs),
                        maghrib = Date(tomorrowTimes.maghrib.time + hourMs),
                        isha = Date(tomorrowTimes.isha.time + hourMs)
                    )
                }

                withContext(Dispatchers.Main) {
                    scheduleRollingAlarms(
                        context = appContext,
                        todayTimes = todayTimes,
                        tomorrowTimes = tomorrowTimes,
                        preMinutes = preMinutes,
                        isPrayerEnabled = isPrayerEnabled,
                        isPreEnabled = isPreEnabled,
                        isIqamaEnabled = isIqamaEnabled
                    )
                }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to reschedule alarms from preferences", e)
                }
            }
        }
    }

    /**
     * Backward-compatible helper method.
     */
    fun scheduleAlarmsForToday(
        context: Context,
        prayerTimes: PrayerTimes,
        preMinutes: Int,
        isPrayerEnabled: Boolean,
        isPreEnabled: Boolean,
        isIqamaEnabled: Boolean
    ) {
        rescheduleFromPreferences(context)
    }

    private fun scheduleRollingAlarms(
        context: Context,
        todayTimes: PrayerTimes,
        tomorrowTimes: PrayerTimes,
        preMinutes: Int,
        isPrayerEnabled: Boolean,
        isPreEnabled: Boolean,
        isIqamaEnabled: Boolean
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        cancelAllAlarms(context)

        val now = System.currentTimeMillis()

        // 1. Schedule today's remaining prayers
        val todayList = listOf(
            todayTimes.fajr,
            todayTimes.dhuhr,
            todayTimes.asr,
            todayTimes.maghrib,
            todayTimes.isha
        )
        for (i in todayList.indices) {
            val prayerTime = todayList[i]
            val prayerName = PRAYER_NAMES[i]
            val prayerCode = PRAYER_CODES[i]
            val preCode = PRE_PRAYER_CODES[i]
            val iqamaCode = IQAMA_CODES[i]

            if (isPrayerEnabled && prayerTime.time > now) {
                scheduleExactAlarm(context, alarmManager, prayerTime.time, prayerCode, prayerName, false, false)
            }

            if (isPreEnabled && preMinutes > 0) {
                val preTimeMillis = prayerTime.time - (preMinutes * 60 * 1000)
                if (preTimeMillis > now) {
                    scheduleExactAlarm(context, alarmManager, preTimeMillis, preCode, prayerName, true, false, preMinutes)
                }
            }

            if (isIqamaEnabled) {
                val iqamaMinutes = if (i == 3) 10 else 20
                val iqamaTimeMillis = prayerTime.time + (iqamaMinutes * 60 * 1000)
                if (iqamaTimeMillis > now) {
                    scheduleExactAlarm(context, alarmManager, iqamaTimeMillis, iqamaCode, prayerName, false, true, 0, iqamaMinutes)
                }
            }
        }

        // 2. Schedule tomorrow's prayers to ensure overnight uninterrupted alerts
        val tomorrowList = listOf(
            tomorrowTimes.fajr,
            tomorrowTimes.dhuhr,
            tomorrowTimes.asr,
            tomorrowTimes.maghrib,
            tomorrowTimes.isha
        )
        for (i in tomorrowList.indices) {
            val prayerTime = tomorrowList[i]
            val prayerName = PRAYER_NAMES[i]
            val prayerCode = TOMORROW_PRAYER_CODES[i]
            val preCode = TOMORROW_PRE_PRAYER_CODES[i]
            val iqamaCode = TOMORROW_IQAMA_CODES[i]

            if (isPrayerEnabled && prayerTime.time > now) {
                scheduleExactAlarm(context, alarmManager, prayerTime.time, prayerCode, prayerName, false, false)
            }

            if (isPreEnabled && preMinutes > 0) {
                val preTimeMillis = prayerTime.time - (preMinutes * 60 * 1000)
                if (preTimeMillis > now) {
                    scheduleExactAlarm(context, alarmManager, preTimeMillis, preCode, prayerName, true, false, preMinutes)
                }
            }

            if (isIqamaEnabled) {
                val iqamaMinutes = if (i == 3) 10 else 20
                val iqamaTimeMillis = prayerTime.time + (iqamaMinutes * 60 * 1000)
                if (iqamaTimeMillis > now) {
                    scheduleExactAlarm(context, alarmManager, iqamaTimeMillis, iqamaCode, prayerName, false, true, 0, iqamaMinutes)
                }
            }
        }

        Log.d(TAG, "Successfully scheduled rolling alarms for today & tomorrow (Pre-minutes=$preMinutes, PrayerEnabled=$isPrayerEnabled)")
    }

    private fun scheduleExactAlarm(
        context: Context,
        alarmManager: AlarmManager,
        timeMillis: Long,
        requestCode: Int,
        prayerName: String,
        isPreReminder: Boolean,
        isIqamaReminder: Boolean,
        preMinutes: Int = 0,
        iqamaMinutes: Int = 0
    ) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.ACTION_PRAYER_ALARM"
            putExtra("EXTRA_PRAYER_NAME", prayerName)
            putExtra("EXTRA_IS_PRE_REMINDER", isPreReminder)
            putExtra("EXTRA_IS_IQAMA_REMINDER", isIqamaReminder)
            putExtra("EXTRA_PRE_MINUTES", preMinutes)
            putExtra("EXTRA_IQAMA_MINUTES", iqamaMinutes)
            putExtra("EXTRA_TIME", timeMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!isPreReminder) {
            // Schedule as genuine system AlarmClock for guaranteed timeliness under Doze/Power Save
            val showIntent = Intent(context, com.example.MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val showPendingIntent = PendingIntent.getActivity(
                context,
                requestCode + 10000,
                showIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarmClockInfo = AlarmManager.AlarmClockInfo(timeMillis, showPendingIntent)
            
            try {
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
                Log.d(TAG, "Scheduled $prayerName alarm clock at $timeMillis (code=$requestCode)")
            } catch (e: SecurityException) {
                Log.w(TAG, "SecurityException setting alarm clock, falling back to RTC_WAKEUP", e)
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
                } catch (ex: Exception) {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
                }
            } catch (e: Exception) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
                } catch (ex: Exception) {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
                }
            }
        } else {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
            } catch (e: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
            } catch (e: Exception) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
            }
        }
    }

    fun cancelAllAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.ACTION_PRAYER_ALARM"
        }

        val allCodes = PRAYER_CODES + PRE_PRAYER_CODES + IQAMA_CODES +
                TOMORROW_PRAYER_CODES + TOMORROW_PRE_PRAYER_CODES + TOMORROW_IQAMA_CODES

        for (code in allCodes) {
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
        Log.d(TAG, "Cancelled all active alarms.")
    }
}
