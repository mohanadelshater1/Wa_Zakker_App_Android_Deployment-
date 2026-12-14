import re

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'r') as f:
    text = f.read()

correct_audio = """            val resId = when (soundType) {
                "adhan_makkah", "full_adhan" -> com.example.R.raw.adhan_makkah
                "adhan_madinah" -> com.example.R.raw.adhan_madinah
                "adhan_egypt" -> com.example.R.raw.adhan_egypt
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

            silenceAzan() // stop any previous playing Adhan sound first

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
                    audioManager.requestAudioFocus(focusRequest)
                } else {
                    @Suppress("DEPRECATION")
                    audioManager.requestAudioFocus(
                        { },
                        android.media.AudioManager.STREAM_ALARM,
                        android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("PrayerPersistentService", "Failed to request audio focus", e)
            }

            val player = if (resId != null) {
                android.media.MediaPlayer.create(this@PrayerPersistentService, resId)
            } else if (uri != null) {
                android.media.MediaPlayer().apply {
                    setAudioAttributes(audioAttributes)
                    try {
                        setDataSource(this@PrayerPersistentService, uri)
                        prepareAsync()
                    } catch (e: Exception) {
                        android.util.Log.e("PrayerPersistentService", "Failed to set data source", e)
                    }
                }
            } else {
                null
            }

            player?.apply {
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("PrayerPersistentService", "MediaPlayer error occurred")
                    true
                }
                setOnCompletionListener {
                    silenceAzan()
                }
                if (resId != null) {
                    start()
                } else {
                    setOnPreparedListener { start() }
                }
            }
            AlarmReceiver.activeMediaPlayer = player"""

pattern = re.compile(r'            val resId = when \(soundType\) \{.*?            AlarmReceiver\.activeMediaPlayer = player', re.DOTALL)
text = pattern.sub(correct_audio, text)

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'w') as f:
    f.write(text)
