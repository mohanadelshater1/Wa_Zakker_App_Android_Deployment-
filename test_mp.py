import re

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
    vm_content = f.read()

# Replace the player creation in ViewModel
orig_vm = """
            val attributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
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
"""

new_vm = """
            val attributes = android.media.AudioAttributes.Builder()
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
"""

vm_content = vm_content.replace(orig_vm.strip(), new_vm.strip())

# Remove the synchronous start if resId != null
orig_vm_start = """
                if (resId != null) {
                    start()
                    _isTestAdhanPlaying.value = true
                } else {
                    setOnPreparedListener {
                        start()
                        _isTestAdhanPlaying.value = true
                    }
                }
"""

new_vm_start = """
                setOnPreparedListener {
                    start()
                    _isTestAdhanPlaying.value = true
                }
"""

vm_content = vm_content.replace(orig_vm_start.strip(), new_vm_start.strip())

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
    f.write(vm_content)
