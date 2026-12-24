package com.example.service

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.IBinder
import android.util.Log
import com.example.receiver.AlarmReceiver
import kotlinx.coroutines.*

class PrayerPersistentService : Service() {

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)
    private var tickerJob: Job? = null
    private var wakeLock: android.os.PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannelIfNeeded()

        // Immediate startForeground to guarantee compliance on Android 8+ through 15
        val channelId = "persistent_salah_tracker_channel"
        val initialNotif = androidx.core.app.NotificationCompat.Builder(this, channelId)
            .setContentTitle("صلاتي وأذكاري")
            .setContentText("جاري تهيئة مواقيت الصلاة...")
            .setSmallIcon(com.example.R.drawable.ic_mosque)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setSilent(true)
            .build()
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(999, initialNotif, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(999, initialNotif)
            }
        } catch (e: Exception) {
            Log.e("PrayerPersistentService", "Initial onCreate startForeground failed", e)
        }

        startTicker()
    }

    private var lastWidgetCheckTimeMs: Long = 0L
    private var cachedHasWidgets: Boolean = false
    private var lastWidgetBroadcastTimeMs: Long = 0L

    private fun startTicker() {
        if (tickerJob != null) return
        tickerJob = serviceScope.launch {
            while (isActive) {
                val pm = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
                val isScreenOn = pm?.isInteractive ?: true
                updateServiceStateAndNotification(isScreenOn = isScreenOn)
                // When screen is off, slow polling drastically to save CPU & battery on older devices
                delay(if (isScreenOn) 1000L else 30_000L)
            }
        }
    }

    private suspend fun updateServiceStateAndNotification(isScreenOn: Boolean = true) {
        try {
            val db = com.example.data.local.SajdahDatabase.getDatabase(this)
            val dao = db.sajdahDao()
            
            val isNotifEnabled = withContext(Dispatchers.IO) {
                dao.getPreference("pref_persistent_notification")?.value?.toBoolean() ?: true
            }
            if (!isNotifEnabled) {
                if (AlarmReceiver.activeMediaPlayer == null) {
                    stopSelf()
                }
                return
            }

            // Get widget data non-blockingly
            val data = withContext(Dispatchers.IO) {
                com.example.receiver.WidgetHelper.getWidgetPrayerData(this@PrayerPersistentService)
            }
            
            val lang = data.language
            val nextName = data.nextNameLocal
            val countdown = data.countdownStr
            val localizedLoc = data.locationName

            if (nextName.isEmpty() || countdown.isEmpty()) return

            val channelId = "persistent_salah_tracker_channel"
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager

            val title = if (lang == "en") "Upcoming: $nextName" else "الصلاة القادمة: $nextName"
            
            val negCountdown = if (countdown != "--:--:--") {
                "-$countdown"
            } else {
                "--:--:--"
            }
            
            val isCloseToAdhan = runCatching {
                val parts = countdown.split(":")
                parts[0].toInt() == 0 && parts[1].toInt() <= data.countdownThreshold
            }.getOrDefault(false)
            
            val contentTextString = if (lang == "en") {
                "Remaining: $negCountdown\n$localizedLoc"
            } else {
                "الوقت المتبقي: $negCountdown\n$localizedLoc"
            }
            
            val diffText: CharSequence = run {
                val spannable = android.text.SpannableString(contentTextString)
                val startIndex = contentTextString.indexOf(negCountdown)
                if (startIndex >= 0) {
                    val colorHex = if (isCloseToAdhan) "#EF4444" else "#38BDF8"
                    spannable.setSpan(
                        android.text.style.ForegroundColorSpan(android.graphics.Color.parseColor(colorHex)),
                        startIndex,
                        startIndex + negCountdown.length,
                        android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
                spannable
            }

            val notificationIntent = android.content.Intent(this, com.example.MainActivity::class.java).apply {
                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent = android.app.PendingIntent.getActivity(
                this,
                999,
                notificationIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )

            val actionIntent = android.content.Intent("com.example.ACTION_UPDATE_LOCATION_GPS").apply {
                setPackage(packageName)
            }
            val actionPendingIntent = android.app.PendingIntent.getBroadcast(
                this,
                1005,
                actionIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )

            val actionLabel = if (lang == "en") "Sync Location 📍" else "تحديث الموقع 📍"

            val notification = androidx.core.app.NotificationCompat.Builder(this, channelId)
                .setSmallIcon(com.example.R.drawable.ic_mosque)
                .setContentTitle(title)
                .setContentText(diffText)
                .setStyle(androidx.core.app.NotificationCompat.BigTextStyle().bigText(diffText))
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setSilent(true)
                .setContentIntent(pendingIntent)
                .addAction(android.R.drawable.ic_menu_mylocation, actionLabel, actionPendingIntent)
                .build()

            // Update existing foreground notification efficiently without calling startForeground every second
            try {
                notificationManager.notify(999, notification)
            } catch (se: SecurityException) {
                Log.w("PrayerPersistentService", "Notification permission missing", se)
            }
            
            // Trigger widget updates only while screen is on, widgets are installed, and at most every 2s
            // (cuts background broadcast + Room query overhead drastically on older phones)
            if (isScreenOn) {
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastWidgetCheckTimeMs > 10_000L) {
                    cachedHasWidgets = com.example.receiver.PrayerWidgetProvider.hasInstalledWidgets(this)
                    lastWidgetCheckTimeMs = nowMs
                }
                if (cachedHasWidgets && nowMs - lastWidgetBroadcastTimeMs >= 2_000L) {
                    lastWidgetBroadcastTimeMs = nowMs
                    com.example.receiver.PrayerWidgetProvider.triggerWidgetUpdate(this)
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannelIfNeeded()
        if (intent == null) return START_STICKY
        
        val action = intent.action
        if (action == "com.example.ACTION_UPDATE_NOTIF") {
            val notification: Notification? = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra("EXTRA_NOTIF", Notification::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra("EXTRA_NOTIF")
            }
            if (notification != null) {
                try {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        startForeground(999, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                    } else {
                        startForeground(999, notification)
                    }
                } catch (e: Exception) {
                    Log.e("PrayerPersistentService", "Failed to start foreground service", e)
                }
            } else {
                // Initial immediate foreground start to avoid API 31+ background start crashes
                val channelId = "persistent_salah_tracker_channel"
                val initialNotification = androidx.core.app.NotificationCompat.Builder(this, channelId)
                    .setContentTitle("صلاتي وأذكاري")
                    .setContentText("جاري تحديث مواقيت الصلاة...")
                    .setSmallIcon(com.example.R.drawable.ic_mosque)
                    .setPriority(androidx.core.app.NotificationCompat.PRIORITY_LOW)
                    .build()
                try {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        startForeground(999, initialNotification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                    } else {
                        startForeground(999, initialNotification)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        } else if (action == "com.example.ACTION_PLAY_ADHAN") {
            // Call startForeground immediately to comply with Android foreground service requirements
            val channelId = "persistent_salah_tracker_channel"
            val notification = androidx.core.app.NotificationCompat.Builder(this, channelId)
                .setContentTitle("جاري تشغيل صوت الأذان")
                .setContentText("يتم تشغيل الأذان في الخلفية حالياً")
                .setSmallIcon(com.example.R.drawable.ic_mosque)
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_LOW)
                .build()
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(999, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(999, notification)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            var soundType = intent.getStringExtra("EXTRA_SOUND_TYPE") ?: "adhan_makkah"
            if (soundType == "full_adhan") soundType = "adhan_makkah"
            val customUriStr = intent.getStringExtra("EXTRA_CUSTOM_URI")
            playAdhanSound(soundType, customUriStr)
        } else if (action == "com.example.ACTION_STOP_ADHAN") {
            silenceAzan()
        }
        
        return START_STICKY
    }

    private fun playAdhanSound(soundType: String, customUriStr: String?) {
        if (soundType == "silent") return
        serviceScope.launch {
            try {
                // Stop any previous playing Adhan, wakeLock, and vibration FIRST before acquiring new ones!
                silenceAzan()

                val database = com.example.data.local.SajdahDatabase.getDatabase(this@PrayerPersistentService)
                val (isVibEnabled, vibPattern, isFlipEnabled) = withContext(Dispatchers.IO) {
                    val vibOn = database.sajdahDao().getPreference(com.example.util.AdhanVibrationHelper.PREF_ENABLED_KEY)?.value?.toBoolean() ?: true
                    val vib = database.sajdahDao().getPreference("pref_vibration_pattern")?.value ?: com.example.util.AdhanVibrationHelper.PATTERN_GENTLE
                    val flip = database.sajdahDao().getPreference("pref_flip_to_silence")?.value?.toBoolean() ?: true
                    Triple(vibOn, vib, flip)
                }

                val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                wakeLock = pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "SalahAthkar:AdhanWakeLock")
                wakeLock?.acquire(10 * 60 * 1000L /*10 minutes*/)

                // Trigger optional Adhan vibration using the user's chosen pattern (gentle/simple/standard/heartbeat/continuous)
                AlarmReceiver.activeVibrator = com.example.util.AdhanVibrationHelper.triggerVibration(
                    context = this@PrayerPersistentService,
                    enabled = isVibEnabled,
                    pattern = vibPattern,
                    allowLooping = true
                )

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

                val audioManager = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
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
                        AlarmReceiver.activeAudioFocusRequest = focusRequest
                        audioManager.requestAudioFocus(focusRequest)
                    } else {
                        @Suppress("DEPRECATION")
                        audioManager.requestAudioFocus(
                            AlarmReceiver.legacyAudioFocusListener,
                            android.media.AudioManager.STREAM_ALARM,
                            android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
                        )
                    }
                } catch (e: Exception) {
                    android.util.Log.e("PrayerPersistentService", "Failed to request audio focus", e)
                }

                val player = try {
                    var mp = if (resId != null) {
                        android.media.MediaPlayer.create(this@PrayerPersistentService, resId, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
                    } else if (uri != null) {
                        android.media.MediaPlayer.create(this@PrayerPersistentService, uri, null, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
                    } else null
                    
                    if (mp == null && resId != null) {
                        android.util.Log.w("PrayerPersistentService", "MediaPlayer.create with audio attributes failed, trying basic create")
                        mp = android.media.MediaPlayer.create(this@PrayerPersistentService, resId)
                    }
                    mp?.setVolume(1.0f, 1.0f)
                    mp
                } catch (e: Exception) {
                    android.util.Log.e("PrayerPersistentService", "MediaPlayer.create failed, trying fallback", e)
                    try {
                        if (resId != null) {
                            val fallbackMp = android.media.MediaPlayer.create(this@PrayerPersistentService, resId)
                            fallbackMp?.setVolume(1.0f, 1.0f)
                            fallbackMp
                        } else null
                    } catch (e2: Exception) {
                        android.util.Log.e("PrayerPersistentService", "Fallback create failed", e2)
                        null
                    }
                }
                
                player?.apply {
                    setOnErrorListener { _, _, _ ->
                        android.util.Log.e("PrayerPersistentService", "MediaPlayer error occurred")
                        silenceAzan()
                        true
                    }
                    setOnCompletionListener {
                        silenceAzan()
                    }
                    start()
                }
                AlarmReceiver.activeMediaPlayer = player

                // Trigger persistent notification update
                try {
                    val refreshIntent = Intent("com.example.ACTION_REFRESH_PERSISTENT_NOTIF").apply {
                        setPackage(packageName)
                    }
                    sendBroadcast(refreshIntent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                // Start the sensor listener service to mute Azan when phone is flipped face down
                try {
                    if (isFlipEnabled) {
                        val serviceIntent = Intent(this@PrayerPersistentService, AzanSilenceService::class.java)
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                            startForegroundService(serviceIntent)
                        } else {
                            startService(serviceIntent)
                        }
                    }
                } catch (e: Exception) {
                    Log.e("PrayerPersistentService", "Failed to start AzanSilenceService", e)
                }

            } catch (e: Exception) {
                Log.e("PrayerPersistentService", "Failed to play Adhan sound", e)
            }
        }
    }

    private fun silenceAzan() {
        try {
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                }
            }
            wakeLock = null
        } catch (e: Exception) { e.printStackTrace() }
        AlarmReceiver.silenceAzan(this)
        // Trigger persistent notification update
        try {
            val refreshIntent = Intent("com.example.ACTION_REFRESH_PERSISTENT_NOTIF").apply {
                setPackage(packageName)
            }
            sendBroadcast(refreshIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun createNotificationChannelIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            val channelId = "persistent_salah_tracker_channel"
            val channel = android.app.NotificationChannel(
                channelId,
                "مواقيت الصلاة - شريط دائم",
                android.app.NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "عرض موعد الصلاة القادمة والوقت المتبقي بشكل دائم وتنبيهات الأذان"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        try {
            serviceJob.cancel()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        super.onDestroy()
        Log.d("PrayerPersistentService", "Service destroyed")
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
