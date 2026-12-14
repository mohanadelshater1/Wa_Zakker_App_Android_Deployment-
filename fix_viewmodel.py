import re

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
    content = f.read()

replacement = """
            val resId = when (soundType) {
                "adhan_makkah" -> com.example.R.raw.adhan_makkah
                "adhan_madinah" -> com.example.R.raw.adhan_madinah
                "adhan_mishary" -> com.example.R.raw.adhan_mishary
                else -> null
            }

            val attributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            testMediaPlayer = if (resId != null) {
                android.media.MediaPlayer.create(context, resId, attributes, 0)
            } else {
                android.media.MediaPlayer().apply {
                    setAudioAttributes(attributes)
                    try {
                        setDataSource(context, uri)
                        prepareAsync()
                    } catch (e: Exception) {
                        android.util.Log.e("SajdahViewModel", "Failed to set data source", e)
                    }
                }
            }

            testMediaPlayer?.apply {
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("SajdahViewModel", "MediaPlayer error occurred, playing fallback sound")
                    _isTestAdhanPlaying.value = false
                    try {
                        val fallbackUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                            ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                        val backupMp = android.media.MediaPlayer.create(context, fallbackUri)
                        backupMp?.start()
                        testMediaPlayer = backupMp
                        _isTestAdhanPlaying.value = true
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    true
                }
                setOnCompletionListener {
                    _isTestAdhanPlaying.value = false
                    stopTestAdhanSound()
                }
                if (resId != null) {
                    start()
                    _isTestAdhanPlaying.value = true
                } else {
                    setOnPreparedListener {
                        start()
                        _isTestAdhanPlaying.value = true
                    }
                }
            }
"""

# Find the block from `testMediaPlayer = android.media.MediaPlayer().apply {` to `}`
# The original code looks like:
#             testMediaPlayer = android.media.MediaPlayer().apply {
#                 ...
#                 prepareAsync()
#             }
# We'll regex it out

content = re.sub(r'testMediaPlayer = android\.media\.MediaPlayer\(\)\.apply \{.*?prepareAsync\(\)\n            \}', replacement.strip(), content, flags=re.DOTALL)

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
    f.write(content)
