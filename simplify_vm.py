import re

file_path = 'app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt'
with open(file_path, 'r') as f:
    text = f.read()

target = r'            testMediaPlayer = android\.media\.MediaPlayer\(\)\.apply \{.*?                \}\n            \}'

replacement = """            testMediaPlayer = if (resId != null) {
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

pattern = re.compile(target, re.DOTALL)
text = pattern.sub(replacement, text)

with open(file_path, 'w') as f:
    f.write(text)
