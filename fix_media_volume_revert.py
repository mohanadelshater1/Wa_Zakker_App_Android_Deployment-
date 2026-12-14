import re

files = [
    'app/src/main/java/com/example/receiver/AlarmReceiver.kt',
    'app/src/main/java/com/example/service/PrayerPersistentService.kt',
    'app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt'
]

for file_path in files:
    with open(file_path, 'r') as f:
        text = f.read()

    # Revert the AudioFocusRequest.Builder mess
    text = text.replace(
        'setAudioAttributes(audioAttributes)\n                setVolume(1.0f, 1.0f)',
        'setAudioAttributes(audioAttributes)'
    )

    with open(file_path, 'w') as f:
        f.write(text)

