import re

# Fix AndroidManifest.xml
with open('app/src/main/AndroidManifest.xml', 'r') as f:
    manifest = f.read()

if '<attribution android:tag="prayer_tag" android:label="@string/app_name" />' not in manifest:
    manifest = manifest.replace('<application', '    <attribution android:tag="prayer_tag" android:label="@string/app_name" />\n\n    <application')
    
    with open('app/src/main/AndroidManifest.xml', 'w') as f:
        f.write(manifest)

# Fix PrayerPersistentService.kt Audio Attributes
with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'r') as f:
    text = f.read()

correct_service = """            val player = android.media.MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                try {
                    if (resId != null) {
                        val afd = resources.openRawResourceFd(resId)
                        if (afd != null) {
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            afd.close()
                        }
                    } else if (uri != null) {
                        setDataSource(this@PrayerPersistentService, uri)
                    }
                    prepareAsync()
                } catch (e: Exception) {
                    android.util.Log.e("PrayerPersistentService", "Failed to set data source", e)
                }
            }

            player.apply {
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("PrayerPersistentService", "MediaPlayer error occurred")
                    true
                }
                setOnCompletionListener {
                    silenceAzan()
                }
                setOnPreparedListener { start() }
            }
            AlarmReceiver.activeMediaPlayer = player"""

pattern = re.compile(r'            val player = if \(resId != null\) \{.*?            AlarmReceiver\.activeMediaPlayer = player', re.DOTALL)
text = pattern.sub(correct_service, text)

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'w') as f:
    f.write(text)

