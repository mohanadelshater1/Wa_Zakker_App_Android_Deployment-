import re
with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'r') as f:
    content = f.read()

# Change channel ID
content = content.replace('val CHANNEL_ID = "salah_notifications_channel"', 'val CHANNEL_ID = "salah_notifications_channel_v2"')

# add setSound(null, null)
content = content.replace('enableVibration(true)', 'enableVibration(true)\n                setSound(null, null)')

# Map full_adhan to adhan_makkah
content = content.replace('val sound = dao.getPreference("pref_adhan_sound")?.value ?: "adhan_makkah"', 'var sound = dao.getPreference("pref_adhan_sound")?.value ?: "adhan_makkah"\n            if (sound == "full_adhan") sound = "adhan_makkah"')

# Add full_adhan -> adhan_makkah to when block
content = content.replace('"adhan_makkah" -> com.example.R.raw.adhan_makkah', '"adhan_makkah", "full_adhan" -> com.example.R.raw.adhan_makkah')

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'w') as f:
    f.write(content)
