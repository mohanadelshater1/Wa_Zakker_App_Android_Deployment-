import re

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'r') as f:
    pps_content = f.read()

orig_pps = """
            val attributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            val player = if (resId != null) {
                android.media.MediaPlayer.create(this@PrayerPersistentService, resId, attributes, 0)
            } else {
                android.media.MediaPlayer().apply {
                    setAudioAttributes(attributes)
                    try {
                        setDataSource(this@PrayerPersistentService, uri)
                        prepareAsync()
                    } catch (e: Exception) {
                        android.util.Log.e("PrayerPersistentService", "Failed to set data source", e)
                    }
                }
            }
"""

new_pps = """
            val attributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val player = android.media.MediaPlayer().apply {
                setAudioAttributes(attributes)
                try {
                    val finalUri = if (resId != null) {
                        android.net.Uri.parse("android.resource://" + packageName + "/" + resId)
                    } else {
                        uri
                    }
                    setDataSource(this@PrayerPersistentService, finalUri)
                    prepareAsync()
                } catch (e: Exception) {
                    android.util.Log.e("PrayerPersistentService", "Failed to set data source", e)
                }
            }
"""

pps_content = pps_content.replace(orig_pps.strip(), new_pps.strip())

orig_pps_start = """
                if (resId != null) {
                    // MediaPlayer.create already prepares synchronously
                    start()
                } else {
                    setOnPreparedListener { start() }
                }
"""

new_pps_start = """
                setOnPreparedListener { start() }
"""

pps_content = pps_content.replace(orig_pps_start.strip(), new_pps_start.strip())

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'w') as f:
    f.write(pps_content)
