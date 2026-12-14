import re

files = [
    'app/src/main/java/com/example/receiver/AlarmReceiver.kt',
    'app/src/main/java/com/example/service/PrayerPersistentService.kt',
    'app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt'
]

for file_path in files:
    with open(file_path, 'r') as f:
        text = f.read()

    # Find where the audioAttributes are defined and add FLAG_AUDIBILITY_ENFORCED
    text = text.replace(
        '.setUsage(android.media.AudioAttributes.USAGE_ALARM)',
        '.setUsage(android.media.AudioAttributes.USAGE_ALARM)\n                .setFlags(android.media.AudioAttributes.FLAG_AUDIBILITY_ENFORCED)'
    )

    with open(file_path, 'w') as f:
        f.write(text)

