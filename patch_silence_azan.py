import re

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'r') as f:
    text = f.read()

correct_silence = """        fun silenceAzan(context: Context? = null) {
            try {
                activeMediaPlayer?.let {
                    if (it.isPlaying) {
                        it.stop()
                    }
                    it.release()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                activeMediaPlayer = null
            }
            
            try {
                if (context != null) {
                    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
                    audioManager?.abandonAudioFocus { }
                }
            } catch (e: Exception) {}
"""

text = re.sub(r'        fun silenceAzan\(\) \{\n            try \{\n                activeMediaPlayer\?\.let \{\n                    if \(it\.isPlaying\) \{\n                        it\.stop\(\)\n                    \}\n                    it\.release\(\)\n                \}\n            \} catch \(e: Exception\) \{\n                e\.printStackTrace\(\)\n            \} finally \{\n                activeMediaPlayer = null\n            \}', correct_silence, text)

# We need to find all silenceAzan() and change it to silenceAzan(context) where possible, but actually we can just pass null.

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'w') as f:
    f.write(text)
