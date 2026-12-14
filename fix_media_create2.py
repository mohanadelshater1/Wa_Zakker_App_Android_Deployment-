import re

# 1. AlarmReceiver.kt
file1 = 'app/src/main/java/com/example/receiver/AlarmReceiver.kt'
with open(file1, 'r') as f:
    text1 = f.read()

pattern1 = re.compile(r'            val player = android\.media\.MediaPlayer\(\)\.apply \{.*?            activeMediaPlayer = player', re.DOTALL)
replacement1 = """            val player = if (resId != null) {
                android.media.MediaPlayer.create(context, resId, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
            } else if (uri != null) {
                android.media.MediaPlayer.create(context, uri, null, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
            } else null
            
            player?.apply {
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("AlarmReceiver", "MediaPlayer error occurred")
                    true
                }
                setOnCompletionListener {
                    silenceAzan(context)
                }
                start()
            }
            activeMediaPlayer = player"""

text1 = pattern1.sub(replacement1, text1)
with open(file1, 'w') as f: f.write(text1)


# 2. PrayerPersistentService.kt
file2 = 'app/src/main/java/com/example/service/PrayerPersistentService.kt'
with open(file2, 'r') as f:
    text2 = f.read()

pattern2 = re.compile(r'            val player = android\.media\.MediaPlayer\(\)\.apply \{.*?            AlarmReceiver\.activeMediaPlayer = player', re.DOTALL)
replacement2 = """            val player = if (resId != null) {
                android.media.MediaPlayer.create(this@PrayerPersistentService, resId, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
            } else if (uri != null) {
                android.media.MediaPlayer.create(this@PrayerPersistentService, uri, null, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
            } else null
            
            player?.apply {
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("PrayerPersistentService", "MediaPlayer error occurred")
                    true
                }
                setOnCompletionListener {
                    silenceAzan()
                }
                start()
            }
            AlarmReceiver.activeMediaPlayer = player"""

text2 = pattern2.sub(replacement2, text2)
with open(file2, 'w') as f: f.write(text2)


# 3. SajdahViewModel.kt
file3 = 'app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt'
with open(file3, 'r') as f:
    text3 = f.read()

pattern3 = re.compile(r'            testMediaPlayer = android\.media\.MediaPlayer\(\)\.apply \{.*?                \} catch \(e: Exception\) \{\n                    android\.util\.Log\.e\("SajdahViewModel", "Failed to set data source or prepare", e\)\n                \}\n            \}', re.DOTALL)
replacement3 = """            testMediaPlayer = if (resId != null) {
                android.media.MediaPlayer.create(context, resId, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
            } else if (uri != null) {
                android.media.MediaPlayer.create(context, uri, null, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
            } else null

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
                start()
                _isTestAdhanPlaying.value = true
            }"""

text3 = pattern3.sub(replacement3, text3)

# Remove FLAG_AUDIBILITY_ENFORCED as it may require special permission or mute depending on the OS
text3 = text3.replace('.setFlags(android.media.AudioAttributes.FLAG_AUDIBILITY_ENFORCED)\n', '')

with open(file3, 'w') as f: f.write(text3)

