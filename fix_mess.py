import re

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
    text = f.read()

correct_block = """            testMediaPlayer = android.media.MediaPlayer().apply {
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
            }
        } catch (e: Exception) {"""

pattern = re.compile(r'            testMediaPlayer = android\.media\.MediaPlayer\(\)\.apply \{.*?        \} catch \(e: Exception\) \{', re.DOTALL)
text = pattern.sub(correct_block, text, count=1)

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
    f.write(text)
