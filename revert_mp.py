import re

# Revert AlarmReceiver.kt
with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'r') as f:
    text = f.read()

target = r'            val player = if \(resId != null\) \{.*?            activeMediaPlayer = player'

replacement = """            val player = android.media.MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("AlarmReceiver", "MediaPlayer error occurred")
                    true
                }
                setOnCompletionListener {
                    silenceAzan(context)
                }
                setOnPreparedListener { start() }
                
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
                    android.util.Log.e("AlarmReceiver", "Failed to set data source", e)
                }
            }
            activeMediaPlayer = player"""

text = re.sub(target, replacement, text, flags=re.DOTALL)
with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'w') as f:
    f.write(text)

# Revert PrayerPersistentService.kt
with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'r') as f:
    text2 = f.read()

target2 = r'            val player = if \(resId != null\) \{.*?            AlarmReceiver\.activeMediaPlayer = player'

replacement2 = """            val player = android.media.MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("PrayerPersistentService", "MediaPlayer error occurred")
                    true
                }
                setOnCompletionListener {
                    silenceAzan()
                }
                setOnPreparedListener { start() }
                
                try {
                    if (resId != null) {
                        val afd = resources.openRawResourceFd(resId)
                        if (afd != null) {
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            afd.close()
                        }
                    } else if (uri != null) {
                        setDataSource(this@PrayerPersistentService, uri)
                    }
                    prepareAsync()
                } catch (e: Exception) {
                    android.util.Log.e("PrayerPersistentService", "Failed to set data source", e)
                }
            }
            AlarmReceiver.activeMediaPlayer = player"""

text2 = re.sub(target2, replacement2, text2, flags=re.DOTALL)
with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'w') as f:
    f.write(text2)

# Revert SajdahViewModel.kt
with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
    text3 = f.read()

target3 = r'            testMediaPlayer = if \(resId != null\) \{.*?\n                _isTestAdhanPlaying\.value = true\n            \}'

replacement3 = """            testMediaPlayer = android.media.MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                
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
            }"""

text3 = re.sub(target3, replacement3, text3, flags=re.DOTALL)
with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
    f.write(text3)

