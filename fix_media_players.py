import re

def patch_viewmodel():
    with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
        content = f.read()
    orig = """            val attributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            testMediaPlayer = android.media.MediaPlayer().apply {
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
                    android.util.Log.e("SajdahViewModel", "Failed to set data source", e)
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
                setOnPreparedListener {
                    start()
                    _isTestAdhanPlaying.value = true
                }
            }"""
    
    new_code = """            val attributes = android.media.AudioAttributes.Builder()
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
                if (resId != null) {
                    start()
                    _isTestAdhanPlaying.value = true
                } else {
                    setOnPreparedListener {
                        start()
                        _isTestAdhanPlaying.value = true
                    }
                }
            }"""
    content = content.replace(orig, new_code)
    with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
        f.write(content)

def patch_alarm():
    with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'r') as f:
        content = f.read()
    orig = """            val attributes = android.media.AudioAttributes.Builder()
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
                setOnPreparedListener { start() }
            }"""
    
    new_code = """            val attributes = android.media.AudioAttributes.Builder()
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
            }

            player?.apply {
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("AlarmReceiver", "MediaPlayer error occurred")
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
            }"""
    content = content.replace(orig, new_code)
    with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'w') as f:
        f.write(content)

def patch_service():
    with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'r') as f:
        content = f.read()
    orig = """            val attributes = android.media.AudioAttributes.Builder()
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

            player?.apply {
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("PrayerPersistentService", "MediaPlayer error occurred, playing fallback sound")
                    try {
                        val fallbackUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                            ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                        val backupMp = android.media.MediaPlayer.create(this@PrayerPersistentService, fallbackUri)
                        AlarmReceiver.activeMediaPlayer = backupMp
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
                    start()
                } else {
                    setOnPreparedListener { start() }
                }
            }"""
    
    new_code = """            val attributes = android.media.AudioAttributes.Builder()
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
            }"""
    content = content.replace(orig, new_code)
    with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'w') as f:
        f.write(content)

patch_viewmodel()
patch_alarm()
patch_service()
