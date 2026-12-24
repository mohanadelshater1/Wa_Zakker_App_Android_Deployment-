package com.example.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager
import android.os.VibrationEffect
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.model.AppPreference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    private val CHANNEL_ID = "salah_notifications_channel_v2"
    private val CHANNEL_NAME = "تنبيهات الأذان والذكر"

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return

        if (action == "com.example.ACTION_UPDATE_LOCATION_GPS") {
            Log.d("AlarmReceiver", "Received ACTION_UPDATE_LOCATION_GPS broadcast")
            val pendingResult = goAsync()
            
            // Check location permissions first
            if (androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ACCESS_FINE_LOCATION
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                // Show a Toast
                val handler = android.os.Handler(android.os.Looper.getMainLooper())
                handler.post {
                    android.widget.Toast.makeText(
                        context,
                        "يرجى تفعيل إذن الموقع الجغرافي من الإعدادات أولاً لتحديث مواقيت الصلاة\nPlease enable location permission from settings first",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
                pendingResult.finish()
                return
            }

            val fusedLocationClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)
            
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            handler.post {
                android.widget.Toast.makeText(
                    context,
                    "جاري تحديد موقعك الجغرافي وتحديث المواقيت...\nUpdating location and prayer times...",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }

            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            performLocationUpdate(context, loc.latitude, loc.longitude)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        } finally {
                            pendingResult.finish()
                        }
                    }
                } else {
                    val request = com.google.android.gms.location.LocationRequest.Builder(
                        com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
                        1000L
                    ).setMaxUpdates(1).build()
                    var isFinished = false
                    lateinit var timeoutRunnable: Runnable
                    val callback = object : com.google.android.gms.location.LocationCallback() {
                        override fun onLocationResult(res: com.google.android.gms.location.LocationResult) {
                            if (isFinished) return
                            isFinished = true
                            handler.removeCallbacks(timeoutRunnable)
                            try {
                                fusedLocationClient.removeLocationUpdates(this)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                            res.lastLocation?.let { freshLoc ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    try {
                                        performLocationUpdate(context, freshLoc.latitude, freshLoc.longitude)
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    } finally {
                                        pendingResult.finish()
                                    }
                                }
                            } ?: run {
                                pendingResult.finish()
                            }
                        }
                    }
                    timeoutRunnable = Runnable {
                        if (isFinished) return@Runnable
                        isFinished = true
                        try {
                            fusedLocationClient.removeLocationUpdates(callback)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                        pendingResult.finish()
                    }
                    try {
                        fusedLocationClient.requestLocationUpdates(request, callback, android.os.Looper.getMainLooper())
                        handler.postDelayed(timeoutRunnable, 8000L)
                    } catch(e: SecurityException) {
                        e.printStackTrace()
                        pendingResult.finish()
                    }
                }
            }.addOnFailureListener {
                Log.e("AlarmReceiver", "Failed to get location", it)
                pendingResult.finish()
            }
            return
        }

        if (action == "com.example.ACTION_DISMISS_AZAN") {
            Log.d("AlarmReceiver", "Dismissing Azan via notification")
            silenceAzan(context)
            try {
                context.stopService(Intent(context, com.example.service.AzanSilenceService::class.java))
            } catch (e: Exception) {
                e.printStackTrace()
            }
            return
        }
        
        if (action == "com.example.ACTION_RESTORE_RINGER") {
            Log.d("AlarmReceiver", "Restoring ringer mode")
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
                    val database = com.example.data.local.SajdahDatabase.getDatabase(context)
                    val previousMode = database.sajdahDao().getPreference("pref_previous_ringer_mode")?.value?.toIntOrNull()
                        ?: android.media.AudioManager.RINGER_MODE_NORMAL
                    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        if (notificationManager.isNotificationPolicyAccessGranted) {
                            audioManager.ringerMode = previousMode
                        }
                    } else {
                        audioManager.ringerMode = previousMode
                    }
                } catch (e: Exception) {
                    Log.e("AlarmReceiver", "Error restoring ringer mode", e)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        if (action != "com.example.ACTION_PRAYER_ALARM") return

        val pendingResult = goAsync()
        val wakeLock = try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "SalahAthkar:ReceiverWL").apply { acquire(20000L) }
        } catch (e: Exception) {
            Log.w("AlarmReceiver", "WakeLock failed", e)
            null
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handlePrayerAlarm(context, intent)
            } catch (e: Exception) {
                Log.e("AlarmReceiver", "Failed to handle prayer alarm", e)
            } finally {
                try { if (wakeLock?.isHeld == true) wakeLock.release() } catch (_: Exception) {}
                pendingResult.finish()
            }
        }
    }

    private suspend fun handlePrayerAlarm(context: Context, intent: Intent) {

        val prayerName = intent.getStringExtra("EXTRA_PRAYER_NAME") ?: "الصلاة"
        val isPreReminder = intent.getBooleanExtra("EXTRA_IS_PRE_REMINDER", false)
        val isIqamaReminder = intent.getBooleanExtra("EXTRA_IS_IQAMA_REMINDER", false)
        val preMinutes = intent.getIntExtra("EXTRA_PRE_MINUTES", 15)
        val iqamaMinutes = intent.getIntExtra("EXTRA_IQAMA_MINUTES", 20)

        Log.d("AlarmReceiver", "Received alarm for: $prayerName, PreReminder=$isPreReminder, IqamaReminder=$isIqamaReminder")

        // 1. Create Notification Channel (vibration managed dynamically via AdhanVibrationHelper so it can be toggled off cleanly)
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "قناة مخصصة للتنبيه بمواعيد الأذان وإقامة الصلاة وتنبيه الذاكر"
                enableVibration(false)
                setSound(null, null)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val database = com.example.data.local.SajdahDatabase.getDatabase(context)
        val (adhanSoundPref, customAdhanUri, vibEnabled, vibPattern, autoSilentPref) = run {
            val dao = database.sajdahDao()
            var sound = dao.getPreference("pref_adhan_sound")?.value ?: "adhan_makkah"
            if (sound == "full_adhan") sound = "adhan_makkah"
            val uri = dao.getPreference("pref_custom_adhan_uri")?.value
            val isVibOn = dao.getPreference(com.example.util.AdhanVibrationHelper.PREF_ENABLED_KEY)?.value?.toBoolean() ?: true
            val vib = dao.getPreference("pref_vibration_pattern")?.value ?: com.example.util.AdhanVibrationHelper.PATTERN_GENTLE
            val autoSilent = dao.getPreference("pref_auto_silent_mode")?.value ?: "off"
            Tuple5(sound, uri, isVibOn, vib, autoSilent)
        }   }

        if (!isPreReminder && !isIqamaReminder && autoSilentPref != "off") {
            try {
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
                val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                
                // Save current mode
                val currentMode = audioManager.ringerMode
                database.sajdahDao().insertPreference(com.example.data.model.AppPreference("pref_previous_ringer_mode", currentMode.toString()))
                
                val targetMode = if (autoSilentPref == "silent") android.media.AudioManager.RINGER_MODE_SILENT else android.media.AudioManager.RINGER_MODE_VIBRATE
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    if (notifManager.isNotificationPolicyAccessGranted) {
                        audioManager.ringerMode = targetMode
                    }
                } else {
                    audioManager.ringerMode = targetMode
                }
                
                // Schedule restore after 30 mins
                val restoreIntent = Intent(context, AlarmReceiver::class.java).apply {
                    this.action = "com.example.ACTION_RESTORE_RINGER"
                }
                val pendingRestore = android.app.PendingIntent.getBroadcast(
                    context,
                    8888,
                    restoreIntent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                )
                val am = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
                val restoreTime = System.currentTimeMillis() + 30 * 60 * 1000
                try {
                    am.setExactAndAllowWhileIdle(
                        android.app.AlarmManager.RTC_WAKEUP,
                        restoreTime,
                        pendingRestore
                    )
                } catch (se: SecurityException) {
                    am.set(android.app.AlarmManager.RTC_WAKEUP, restoreTime, pendingRestore)
                }
            } catch (e: Exception) {
                Log.e("AlarmReceiver", "Failed to set auto silent mode", e)
            }
        }

        // 2. Query sound Preference & play Adhan (PrayerPersistentService handles optional vibration when playing Adhan audio)
        val isPrimaryAdhan = !isPreReminder && !isIqamaReminder
        if (isPrimaryAdhan && adhanSoundPref != "silent") {
            val serviceIntent = Intent(context, com.example.service.PrayerPersistentService::class.java).apply {
                this.action = "com.example.ACTION_PLAY_ADHAN"
                putExtra("EXTRA_SOUND_TYPE", adhanSoundPref)
                putExtra("EXTRA_CUSTOM_URI", customAdhanUri)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            } catch (e: Exception) {
                Log.e("AlarmReceiver", "Failed to start PrayerPersistentService for sound play", e)
                triggerVibration(context, vibEnabled, vibPattern, repeatDuringAdhan = true)
                playAdhanSound(context, adhanSoundPref, customAdhanUri)
            }
        } else {
            // Pre-reminder, Iqama reminder, or silent-sound Adhan: honor optional vibration preference directly
            triggerVibration(context, vibEnabled, vibPattern, repeatDuringAdhan = isPrimaryAdhan)
        }

        // 3. Prepare Content
        val title = if (isPreReminder) {
            "اقترب موعد أذان $prayerName"
        } else if (isIqamaReminder) {
            "إقامة صلاة $prayerName"
        } else {
            "حان الآن موعد أذان $prayerName"
        }

        val text = if (isPreReminder) {
            "متبقي $preMinutes دقيقة على صلاة $prayerName. استعد للوضوء والصلوات."
        } else if (isIqamaReminder) {
            "حان الآن موعد إقامة صلاة $prayerName."
        } else {
            "أرحنا بها يا بلال.. أذان $prayerName الآن بموقعك الدقيق."
        }

        // 4. Build Intent to open MainActivity when clicking notification
        val notificationIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            if (isPreReminder) 2 else 1,
            notificationIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = "com.example.ACTION_DISMISS_AZAN"
        }
        val pendingDismiss = android.app.PendingIntent.getBroadcast(
            context, 5555, dismissIntent, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        // 5. Build and post Notification (silent/no channel buzz; optional vibration is triggered via AdhanVibrationHelper)
        val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.example.R.drawable.ic_mosque)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVibrate(longArrayOf(0L))
            .setSilent(true)
            .setFullScreenIntent(pendingIntent, true)

        if (!isPreReminder && !isIqamaReminder) {
            notificationBuilder.setDeleteIntent(pendingDismiss)
            val lang = database.sajdahDao().getPreference("pref_language")?.value ?: "ar"
            val stopActionText = if (lang == "ar") "إيقاف الأذان" else "Stop Adhan"
            notificationBuilder.addAction(com.example.R.drawable.ic_mosque, stopActionText, pendingDismiss)
        }
        
        val notification = notificationBuilder.build()

        try {
            notificationManager.notify(if (isPreReminder) 20000 + prayerName.hashCode() else 10000 + prayerName.hashCode(), notification)
        } catch (se: SecurityException) {
            Log.w("AlarmReceiver", "POST_NOTIFICATIONS permission missing", se)
        }

        // Reschedule upcoming rolling alarms to ensure rolling window is always populated
        com.example.data.calculation.PrayerAlarmScheduler.rescheduleFromPreferences(context)
    }

    private suspend fun playAdhanSound(context: Context, soundType: String, customUriStr: String? = null) {
        if (soundType == "silent") return
        try {
            val resId = when (soundType) {
                "adhan_makkah", "full_adhan" -> com.example.R.raw.adhan_makkah
                "adhan_madinah" -> com.example.R.raw.adhan_madinah
                "adhan_egypt" -> com.example.R.raw.adhan_egypt
                "adhan_islam_sobhy" -> com.example.R.raw.adhan_islam_sobhy
                else -> null
            }
            
            val uri = if (resId == null) {
                when (soundType) {
                    "beep" -> android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
                    "custom" -> {
                        if (!customUriStr.isNullOrEmpty()) {
                            android.net.Uri.parse(customUriStr)
                        } else {
                            android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
                        }
                    }
                    else -> null
                }
            } else null

            silenceAzan(context) // stop any previous playing Adhan sound first
            
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            val audioAttributes = android.media.AudioAttributes.Builder()
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                .build()

            // Request Audio Focus
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    val focusRequest = android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                        .setAudioAttributes(audioAttributes)
                        .setAcceptsDelayedFocusGain(true)
                        .setOnAudioFocusChangeListener { }
                        .build()
                    activeAudioFocusRequest = focusRequest
                    audioManager.requestAudioFocus(focusRequest)
                } else {
                    @Suppress("DEPRECATION")
                    audioManager.requestAudioFocus(
                        legacyAudioFocusListener,
                        android.media.AudioManager.STREAM_ALARM,
                        android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("AlarmReceiver", "Failed to request audio focus", e)
            }

            val player = try {
                var mp = if (resId != null) {
                    android.media.MediaPlayer.create(context, resId, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
                } else if (uri != null) {
                    android.media.MediaPlayer.create(context, uri, null, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
                } else null
                
                if (mp == null && resId != null) {
                    android.util.Log.w("AlarmReceiver", "MediaPlayer.create with audio attributes failed, trying basic create")
                    mp = android.media.MediaPlayer.create(context, resId)
                }
                mp?.setVolume(1.0f, 1.0f)
                mp
            } catch (e: Exception) {
                android.util.Log.e("AlarmReceiver", "MediaPlayer.create failed, trying fallback", e)
                try {
                    if (resId != null) {
                        val fallbackMp = android.media.MediaPlayer.create(context, resId)
                        fallbackMp?.setVolume(1.0f, 1.0f)
                        fallbackMp
                    } else null
                } catch (e2: Exception) {
                    android.util.Log.e("AlarmReceiver", "Fallback create failed", e2)
                    null
                }
            }
            
            player?.apply {
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("AlarmReceiver", "MediaPlayer error occurred")
                    true
                }
                setOnCompletionListener {
                    silenceAzan(context)
                }
                start()
            }
            activeMediaPlayer = player

            // Start the sensor listener service to mute Azan when phone is flipped face down
            try {
                val database = com.example.data.local.SajdahDatabase.getDatabase(context)
                val isFlipEnabled = database.sajdahDao().getPreference("pref_flip_to_silence")?.value?.toBoolean() ?: true
                if (isFlipEnabled) {
                    val serviceIntent = Intent(context, com.example.service.AzanSilenceService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                }
            } catch (e: Exception) {
                Log.e("AlarmReceiver", "Failed to start AzanSilenceService", e)
            }

        } catch (e: Exception) {
            Log.e("AlarmReceiver", "Failed to play Adhan sound", e)
        }
    }

    private suspend fun performLocationUpdate(context: Context, lat: Double, lng: Double) {
        val database = com.example.data.local.SajdahDatabase.getDatabase(context)
        val dao = database.sajdahDao()
        
        // 1. Geocode
        val lang = dao.getPreference("pref_language")?.value ?: "ar"
        val geocoder = android.location.Geocoder(context, java.util.Locale.forLanguageTag(lang))
        var areaName = "موقع منسق تلقائياً"
        try {
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(lat, lng, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                val subLocality = address.subLocality
                val locality = address.locality
                val adminArea = address.adminArea
                val country = address.countryName

                val area = when {
                    !subLocality.isNullOrBlank() -> subLocality
                    !locality.isNullOrBlank() -> locality
                    !adminArea.isNullOrBlank() -> adminArea
                    else -> ""
                }

                val secondary = when {
                    !locality.isNullOrBlank() && locality != area -> locality
                    !adminArea.isNullOrBlank() && adminArea != area -> adminArea
                    !country.isNullOrBlank() -> country
                    else -> ""
                }

                areaName = if (area.isNotEmpty()) {
                    if (secondary.isNotEmpty()) {
                        "$area، $secondary"
                    } else {
                        area
                    }
                } else {
                    if (lang == "ar") "موقعك الحالي (تلقائي)" else "My Location (GPS)"
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 2. Insert into DB
        dao.insertPreference(AppPreference("pref_lat", lat.toString()))
        dao.insertPreference(AppPreference("pref_lng", lng.toString()))
        dao.insertPreference(AppPreference("pref_location_name", areaName))

        // 3. Calculate times and schedule alarms
        val methodStr = dao.getPreference("pref_calculation_method")?.value ?: "EGYPT"
        val madhabStr = dao.getPreference("pref_madhab")?.value ?: "SHAFI"
        val preMinutes = dao.getPreference("pref_pre_minutes")?.value?.toIntOrNull() ?: 15
        val prayerAct = dao.getPreference("pref_prayer_enabled")?.value?.toBoolean() ?: true
        val preAct = dao.getPreference("pref_pre_enabled")?.value?.toBoolean() ?: true
        val iqamaAct = dao.getPreference("pref_iqama_enabled")?.value?.toBoolean() ?: false
        val dstPref = dao.getPreference("pref_dst")?.value?.toBoolean() ?: false

        val method = try { com.example.data.calculation.CalculationMethod.valueOf(methodStr) } catch (e: Exception) { com.example.data.calculation.CalculationMethod.EGYPT }
        val madhab = try { com.example.data.calculation.Madhab.valueOf(madhabStr) } catch (e: Exception) { com.example.data.calculation.Madhab.SHAFI }

        val calendar = java.util.Calendar.getInstance()
        var times = com.example.data.calculation.PrayerTimeCalculator.calculateTimes(
            com.example.data.calculation.Coordinates(lat, lng),
            calendar,
            method,
            madhab
        )
        if (dstPref) {
            val hourMs = 3600000L
            times = com.example.data.calculation.PrayerTimes(
                fajr = java.util.Date(times.fajr.time + hourMs),
                sunrise = java.util.Date(times.sunrise.time + hourMs),
                dhuhr = java.util.Date(times.dhuhr.time + hourMs),
                asr = java.util.Date(times.asr.time + hourMs),
                maghrib = java.util.Date(times.maghrib.time + hourMs),
                isha = java.util.Date(times.isha.time + hourMs)
            )
        }

        com.example.data.calculation.PrayerAlarmScheduler.scheduleAlarmsForToday(
            context,
            times,
            preMinutes,
            prayerAct,
            preAct,
            iqamaAct
        )

        // 4. Force Widget and notification update
        // Send local broadcast so SajdahViewModel updates UI live
        val localIntent = Intent("com.example.ACTION_LOCATION_UPDATED_BG").apply {
            setPackage(context.packageName)
        }
        context.sendBroadcast(localIntent)

        // Force persistent notification to rebuild itself
        val refreshNotifIntent = Intent("com.example.ACTION_REFRESH_PERSISTENT_NOTIF").apply {
            setPackage(context.packageName)
        }
        context.sendBroadcast(refreshNotifIntent)

        // Show Toast on Main Thread to confirm completion
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        mainHandler.post {
            val successMsg = if (lang == "ar") {
                "تم تحديث الموقع بنجاح إلى: $areaName"
            } else {
                "Location updated successfully to: $areaName"
            }
            android.widget.Toast.makeText(context, successMsg, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun triggerVibration(
        context: Context,
        enabled: Boolean,
        pattern: String,
        repeatDuringAdhan: Boolean = false
    ) {
        val vibrator = com.example.util.AdhanVibrationHelper.triggerVibration(
            context = context,
            enabled = enabled,
            pattern = pattern,
            allowLooping = repeatDuringAdhan
        )
        if (vibrator != null) {
            activeVibrator = vibrator
        }
    }

    data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
    
    companion object {
        @Volatile
        var activeMediaPlayer: android.media.MediaPlayer? = null
        @Volatile
        var activeVibrator: android.os.Vibrator? = null
        @Volatile
        var activeAudioFocusRequest: Any? = null
        val legacyAudioFocusListener = android.media.AudioManager.OnAudioFocusChangeListener { }

        fun silenceAzan(context: Context? = null) {
            val mp = activeMediaPlayer
            activeMediaPlayer = null
            if (mp != null) {
                try {
                    if (mp.isPlaying) {
                        mp.stop()
                    }
                } catch (_: Exception) {}
                try {
                    mp.release()
                } catch (_: Exception) {}
            }
            
            try {
                if (context != null) {
                    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val req = activeAudioFocusRequest as? android.media.AudioFocusRequest
                        if (req != null) {
                            audioManager?.abandonAudioFocusRequest(req)
                            activeAudioFocusRequest = null
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        audioManager?.abandonAudioFocus(legacyAudioFocusListener)
                    }
                }
            } catch (e: Exception) {}

            
            try {
                activeVibrator?.cancel()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                activeVibrator = null
            }
        }
    }
}
