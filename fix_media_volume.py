import re

files = [
    'app/src/main/java/com/example/receiver/AlarmReceiver.kt',
    'app/src/main/java/com/example/service/PrayerPersistentService.kt',
    'app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt'
]

for file_path in files:
    with open(file_path, 'r') as f:
        text = f.read()

    text = text.replace(
        'setAudioAttributes(audioAttributes)',
        'setAudioAttributes(audioAttributes)\n                setVolume(1.0f, 1.0f)'
    )

    with open(file_path, 'w') as f:
        f.write(text)

