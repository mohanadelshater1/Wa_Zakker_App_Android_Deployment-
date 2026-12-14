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
                activeVibrator?.cancel()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                activeVibrator = null
            }
            
            try {
                if (context != null) {
                    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
                    audioManager?.abandonAudioFocus { }
                }
            } catch (e: Exception) {}
"""

# Find `fun silenceAzan(context: Context? = null) {` up to `} catch (e: Exception) {}`
pattern = re.compile(r'        fun silenceAzan\(context: Context\? = null\) \{.*?                \} catch \(e: Exception\) \{\}', re.DOTALL)
text = pattern.sub(correct_silence, text)

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'w') as f:
    f.write(text)
