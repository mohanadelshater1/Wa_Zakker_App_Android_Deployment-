import re

files = [
    'app/src/main/java/com/example/receiver/AlarmReceiver.kt',
    'app/src/main/java/com/example/service/PrayerPersistentService.kt'
]

for file_path in files:
    with open(file_path, 'r') as f:
        text = f.read()

    if 'AlarmReceiver' in file_path:
        ctx_ref = 'context'
        tag = 'AlarmReceiver'
        var_name = 'activeMediaPlayer'
        target = r'            val player = android\.media\.MediaPlayer\(\)\.apply \{.*?            activeMediaPlayer = player'
    else:
        ctx_ref = 'this@PrayerPersistentService'
        tag = 'PrayerPersistentService'
        var_name = 'AlarmReceiver.activeMediaPlayer'
        target = r'            val player = android\.media\.MediaPlayer\(\)\.apply \{.*?            AlarmReceiver\.activeMediaPlayer = player'

    replacement = f"""            val player = if (resId != null) {{
                android.media.MediaPlayer.create({ctx_ref}, resId, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
            }} else if (uri != null) {{
                android.media.MediaPlayer.create({ctx_ref}, uri, null, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
            }} else null

            player?.apply {{
                setOnErrorListener {{ _, _, _ ->
                    android.util.Log.e("{tag}", "MediaPlayer error occurred")
                    true
                }}
                setOnCompletionListener {{
                    silenceAzan({'context' if 'AlarmReceiver' in file_path else ''})
                }}
                start()
            }}
            {var_name} = player"""

    pattern = re.compile(target, re.DOTALL)
    text = pattern.sub(replacement, text)

    with open(file_path, 'w') as f:
        f.write(text)

