import re

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'r') as f:
    text = f.read()

correct_alarm = """            val player = android.media.MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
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
            
            player.apply {
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("AlarmReceiver", "MediaPlayer error occurred")
                    true
                }
                setOnCompletionListener {
                    silenceAzan(context)
                }
                setOnPreparedListener { start() }
            }
            activeMediaPlayer = player"""

pattern = re.compile(r'            val player = if \(resId != null\) \{.*?            activeMediaPlayer = player', re.DOTALL)
text = pattern.sub(correct_alarm, text)

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'w') as f:
    f.write(text)

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
    text2 = f.read()

correct_vm = """            testMediaPlayer = android.media.MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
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
                setOnPreparedListener { 
                    start() 
                    _isTestAdhanPlaying.value = true
                }
            }"""

pattern2 = re.compile(r'            testMediaPlayer = if \(resId != null\) \{.*?                \}\n            \}', re.DOTALL)
text2 = pattern2.sub(correct_vm, text2)

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
    f.write(text2)

