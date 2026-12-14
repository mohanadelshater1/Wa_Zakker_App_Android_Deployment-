import re

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'r') as f:
    text = f.read()

text = text.replace("AlarmReceiver.silenceAzan()", "AlarmReceiver.silenceAzan(this)")

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'w') as f:
    f.write(text)
