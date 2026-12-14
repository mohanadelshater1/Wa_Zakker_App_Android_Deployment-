import re

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
    text = f.read()

correct_func = """    fun playTestAdhanSound() {
        try {
            stopTestAdhanSound()
            val soundType = _adhanSoundType.value
            val resId = when (soundType) {
                "adhan_makkah", "full_adhan" -> com.example.R.raw.adhan_makkah
                "adhan_madinah" -> com.example.R.raw.adhan_madinah
                "adhan_egypt" -> com.example.R.raw.adhan_egypt
                else -> null
            }
            
            val uri = if (resId == null) {
                when (soundType) {
                    "beep" -> android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
                    "custom" -> {
                        val customStr = _customAdhanUri.value
                        if (!customStr.isNullOrEmpty()) {
                            android.net.Uri.parse(customStr)
                        } else {
                            android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
                        }
                    }
                    else -> null
                }
            } else null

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
                android.util.Log.e("SajdahViewModel", "Failed to request audio focus", e)
            }

            testMediaPlayer = android.media.MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                try {
                    if (resId != null) {
                        val afd = context.resources.openRawResourceFd(resId)
                        if (afd != null) {
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            afd.close()
                        }
                    } else if (uri != null) {
                        setDataSource(context, uri)
                    }
                    prepareAsync()
                } catch (e: Exception) {
                    android.util.Log.e("SajdahViewModel", "Failed to set data source", e)
                }
            }
            
            testMediaPlayer?.apply {
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("SajdahViewModel", "MediaPlayer error occurred")
                    _isTestAdhanPlaying.value = false
                    true
                }
                setOnCompletionListener {
                    _isTestAdhanPlaying.value = false
                    stopTestAdhanSound()
                }
                setOnPreparedListener { 
                    start() 
                    _isTestAdhanPlaying.value = true
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            _isTestAdhanPlaying.value = false
        }
    }

"""

pattern = re.compile(r'    fun playTestAdhanSound\(\) \{.*?    fun stopTestAdhanSound\(\) \{', re.DOTALL)
text = pattern.sub(correct_func + "    fun stopTestAdhanSound() {", text)

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
    f.write(text)
