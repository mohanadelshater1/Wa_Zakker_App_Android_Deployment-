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

            val player = android.media.MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                try {
                    if (resId != null) {
                        val afd = resources.openRawResourceFd(resId)
                        if (afd != null) {
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            afd.close()
                        }
                    } else if (uri != null) {
                        setDataSource(this@PrayerPersistentService, uri)
                    } else {
                        return
                    }
                    prepareAsync()
                } catch (e: Exception) {
                    android.util.Log.e("PrayerPersistentService", "Failed to set data source", e)
                }
            }

            player.apply {
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("PrayerPersistentService", "MediaPlayer error occurred")
                    true
                }
                setOnCompletionListener {
                    silenceAzan()
                }
                setOnPreparedListener { start() }
            }
            AlarmReceiver.activeMediaPlayer = player"""

pattern = re.compile(r'            val resId = when \(soundType\) \{.*?            AlarmReceiver\.activeMediaPlayer = player', re.DOTALL)
text = pattern.sub(correct_audio, text)

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'w') as f:
    f.write(text)
