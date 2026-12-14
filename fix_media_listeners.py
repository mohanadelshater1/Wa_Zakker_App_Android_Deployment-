import re

files = [
    'app/src/main/java/com/example/receiver/AlarmReceiver.kt',
    'app/src/main/java/com/example/service/PrayerPersistentService.kt'
]

for file_path in files:
    with open(file_path, 'r') as f:
        text = f.read()

    # Find the player definition
    if 'AlarmReceiver.kt' in file_path:
        ctx_ref = 'context'
        tag = 'AlarmReceiver'
    else:
        ctx_ref = 'this@PrayerPersistentService'
        tag = 'PrayerPersistentService'

    if 'AlarmReceiver' in file_path:
        pattern = re.compile(r'            val player = android\.media\.MediaPlayer\(\)\.apply \{.*?            activeMediaPlayer = player', re.DOTALL)
        replacement = f"""            val player = android.media.MediaPlayer().apply {{
                setAudioAttributes(audioAttributes)
                setOnErrorListener {{ _, _, _ ->
                    android.util.Log.e("{tag}", "MediaPlayer error occurred")
                    true
                }}
                setOnCompletionListener {{
                    silenceAzan({ctx_ref if 'AlarmReceiver' in file_path else ''})
                }}
                setOnPreparedListener {{ start() }}
                
                try {{
                    if (resId != null) {{
                        val afd = resources.openRawResourceFd(resId)
                        if (afd != null) {{
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            afd.close()
                        }}
                    }} else if (uri != null) {{
                        setDataSource({ctx_ref}, uri)
                    }}
                    prepareAsync()
                }} catch (e: Exception) {{
                    android.util.Log.e("{tag}", "Failed to set data source", e)
                }}
            }}
            activeMediaPlayer = player"""
    else:
        pattern = re.compile(r'            val player = android\.media\.MediaPlayer\(\)\.apply \{.*?            AlarmReceiver\.activeMediaPlayer = player', re.DOTALL)
        replacement = f"""            val player = android.media.MediaPlayer().apply {{
                setAudioAttributes(audioAttributes)
                setOnErrorListener {{ _, _, _ ->
                    android.util.Log.e("{tag}", "MediaPlayer error occurred")
                    true
                }}
                setOnCompletionListener {{
                    silenceAzan()
                }}
                setOnPreparedListener {{ start() }}
                
                try {{
                    if (resId != null) {{
                        val afd = resources.openRawResourceFd(resId)
                        if (afd != null) {{
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            afd.close()
                        }}
                    }} else if (uri != null) {{
                        setDataSource({ctx_ref}, uri)
                    }}
                    prepareAsync()
                }} catch (e: Exception) {{
                    android.util.Log.e("{tag}", "Failed to set data source", e)
                }}
            }}
            AlarmReceiver.activeMediaPlayer = player"""
            
    if 'AlarmReceiver' in file_path:
        replacement = replacement.replace('resources.openRawResourceFd', 'context.resources.openRawResourceFd')

    text = pattern.sub(replacement, text)

    with open(file_path, 'w') as f:
        f.write(text)

