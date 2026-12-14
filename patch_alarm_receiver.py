import re

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'r') as f:
    ar_content = f.read()

orig_ar = """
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
"""

new_ar = """
            val attributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val player = android.media.MediaPlayer().apply {
                setAudioAttributes(attributes)
                try {
                    val finalUri = if (resId != null) {
                        android.net.Uri.parse("android.resource://" + context.packageName + "/" + resId)
                    } else {
                        uri
                    }
                    setDataSource(context, finalUri)
                    prepareAsync()
                } catch (e: Exception) {
                    android.util.Log.e("AlarmReceiver", "Failed to set data source", e)
                }
            }
"""

ar_content = ar_content.replace(orig_ar.strip(), new_ar.strip())

orig_ar_start = """
                if (resId != null) {
                    // MediaPlayer.create already prepares synchronously
                    start()
                } else {
                    setOnPreparedListener { start() }
                }
"""

new_ar_start = """
                setOnPreparedListener { start() }
"""

ar_content = ar_content.replace(orig_ar_start.strip(), new_ar_start.strip())

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'w') as f:
    f.write(ar_content)
