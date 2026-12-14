import re

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
    text = f.read()

correct_stop = """    fun stopTestAdhanSound() {
        _isTestAdhanPlaying.value = false
        testMediaPlayer?.let {
            try {
                if (it.isPlaying) it.stop()
                it.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        testMediaPlayer = null
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            audioManager?.abandonAudioFocus { }
        } catch (e: Exception) {}
    }"""

text = re.sub(r'    fun stopTestAdhanSound\(\) \{\n        _isTestAdhanPlaying\.value = false\n        testMediaPlayer\?\.let \{\n            try \{\n                if \(it\.isPlaying\) it\.stop\(\)\n                it\.release\(\)\n            \} catch \(e: Exception\) \{\n                e\.printStackTrace\(\)\n            \}\n        \}\n        testMediaPlayer = null\n    \}', correct_stop, text)

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
    f.write(text)
