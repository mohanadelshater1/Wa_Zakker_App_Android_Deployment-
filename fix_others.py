import re

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'r') as f:
    content = f.read()

content = content.replace('val CHANNEL_ID = "prayer_persistent_channel"', 'val CHANNEL_ID = "prayer_persistent_channel_v2"')
content = content.replace('val soundType = intent.getStringExtra("EXTRA_SOUND_TYPE") ?: "adhan_makkah"', 'var soundType = intent.getStringExtra("EXTRA_SOUND_TYPE") ?: "adhan_makkah"\n            if (soundType == "full_adhan") soundType = "adhan_makkah"')
content = content.replace('"adhan_makkah" -> com.example.R.raw.adhan_makkah', '"adhan_makkah", "full_adhan" -> com.example.R.raw.adhan_makkah')

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'w') as f:
    f.write(content)

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
    content = f.read()
content = content.replace('val adhanSoundPref = dao.getPreference("pref_adhan_sound")?.value ?: "adhan_makkah"', 'var adhanSoundPref = dao.getPreference("pref_adhan_sound")?.value ?: "adhan_makkah"\n        if (adhanSoundPref == "full_adhan") adhanSoundPref = "adhan_makkah"')
content = content.replace('"adhan_makkah" -> com.example.R.raw.adhan_makkah', '"adhan_makkah", "full_adhan" -> com.example.R.raw.adhan_makkah')

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
    f.write(content)

