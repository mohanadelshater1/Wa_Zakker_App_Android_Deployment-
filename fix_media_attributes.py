import re

def fix_viewmodel():
    with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
        content = f.read()

    orig = """            val attributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ALARM)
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
            }"""

    new_code = """            testMediaPlayer = if (resId != null) {
                android.media.MediaPlayer.create(context, resId)
            } else {
                android.media.MediaPlayer().apply {
                    try {
                        setDataSource(context, uri)
                        prepareAsync()
                    } catch (e: Exception) {
                        android.util.Log.e("SajdahViewModel", "Failed to set data source", e)
                    }
                }
            }"""
    content = content.replace(orig, new_code)
    with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
        f.write(content)

def fix_alarm():
    with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'r') as f:
        content = f.read()

    orig = """            val attributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ALARM)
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
            }"""

    new_code = """            val player = if (resId != null) {
                android.media.MediaPlayer.create(context, resId)
            } else {
                android.media.MediaPlayer().apply {
                    try {
                        setDataSource(context, uri)
                        prepareAsync()
                    } catch (e: Exception) {
                        android.util.Log.e("AlarmReceiver", "Failed to set data source", e)
                    }
                }
            }"""
    content = content.replace(orig, new_code)
    with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'w') as f:
        f.write(content)

def fix_service():
    with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'r') as f:
        content = f.read()

    orig = """            val attributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ALARM)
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
            }"""

    new_code = """            val player = if (resId != null) {
                android.media.MediaPlayer.create(this@PrayerPersistentService, resId)
            } else {
                android.media.MediaPlayer().apply {
                    try {
                        setDataSource(this@PrayerPersistentService, uri)
                        prepareAsync()
                    } catch (e: Exception) {
                        android.util.Log.e("PrayerPersistentService", "Failed to set data source", e)
                    }
                }
            }"""
    content = content.replace(orig, new_code)
    with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'w') as f:
        f.write(content)

fix_viewmodel()
fix_alarm()
fix_service()
