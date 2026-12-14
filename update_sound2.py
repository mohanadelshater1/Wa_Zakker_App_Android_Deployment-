import re

def update_file(filepath):
    with open(filepath, 'r') as f:
        content = f.read()

    new_code = """
            val player = android.media.MediaPlayer().apply {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                    val attributes = android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    setAudioAttributes(attributes)
                } else {
                    @Suppress("DEPRECATION")
                    setAudioStreamType(android.media.AudioManager.STREAM_ALARM)
                }
                
                try {
                    val resId = when (soundType) {
                        "adhan_makkah" -> com.example.R.raw.adhan_makkah
                        "adhan_madinah" -> com.example.R.raw.adhan_madinah
                        "adhan_mishary" -> com.example.R.raw.adhan_mishary
                        "full_adhan" -> com.example.R.raw.adhan
                        else -> null
                    }
                    if (resId != null) {
                        val afd = context.resources.openRawResourceFd(resId)
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        afd.close()
                    } else {
                        setDataSource(context, uri)
                    }
                } catch (e: Exception) {
                    setDataSource(context, uri)
                }
                
                setOnPreparedListener { start() }
"""
    
    content = re.sub(r'val player = (android\.media\.)?MediaPlayer\(\)\.apply \{[\s\n]+setDataSource\(context, uri\)[\s\n]+setOnPreparedListener \{ start\(\) \}', new_code, content)
    
    with open(filepath, 'w') as f:
        f.write(content)

update_file('app/src/main/java/com/example/receiver/AlarmReceiver.kt')
