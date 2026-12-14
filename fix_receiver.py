import re

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'r') as f:
    content = f.read()

replacement = """
            silenceAzan() // stop any previous playing Adhan sound first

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

            val player = if (resId != null) {
                android.media.MediaPlayer.create(context, resId, attributes, 0)
            } else {
                android.media.MediaPlayer().apply {
                    setAudioAttributes(attributes)
                    try {
                        setDataSource(context, uri)
                        prepareAsync()
                    } catch (e: Exception) {
                        android.util.Log.e("AlarmReceiver", "Failed to set data source", e)
                    }
                }
            }

            player?.apply {
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("AlarmReceiver", "MediaPlayer error occurred, playing fallback sound")
                    try {
                        val fallbackUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                            ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                        val backupMp = android.media.MediaPlayer.create(context, fallbackUri)
                        activeMediaPlayer = backupMp
                        backupMp?.start()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    true
                }
                setOnCompletionListener {
                    silenceAzan()
                }
                if (resId != null) {
                    // MediaPlayer.create already prepares synchronously
                    start()
                } else {
                    setOnPreparedListener { start() }
                }
            }
            activeMediaPlayer = player
"""

content = re.sub(r'silenceAzan\(\) // stop any previous playing Adhan sound first.*?activeMediaPlayer = player', replacement.strip(), content, flags=re.DOTALL)

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'w') as f:
    f.write(content)
