import re

file_path = 'app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt'
with open(file_path, 'r') as f:
    text = f.read()

pattern = re.compile(r'            testMediaPlayer = android\.media\.MediaPlayer\(\)\.apply \{.*?                setOnPreparedListener \{ \n                    start\(\) \n                    _isTestAdhanPlaying\.value = true\n                \}\n            \}', re.DOTALL)

replacement = """            testMediaPlayer = android.media.MediaPlayer().apply {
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

text = pattern.sub(replacement, text)

with open(file_path, 'w') as f:
    f.write(text)

