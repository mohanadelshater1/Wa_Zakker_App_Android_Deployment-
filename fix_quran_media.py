import re

file_path = 'app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt'
with open(file_path, 'r') as f:
    text = f.read()

# Replace setAudioStreamType(android.media.AudioManager.STREAM_MUSIC)
# with setAudioAttributes(...)
replacement = """val quranAttrs = android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .build()
                setAudioAttributes(quranAttrs)"""

text = text.replace('setAudioStreamType(android.media.AudioManager.STREAM_MUSIC)', replacement)

with open(file_path, 'w') as f:
    f.write(text)

