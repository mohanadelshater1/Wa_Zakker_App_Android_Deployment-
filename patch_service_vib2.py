import re

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'r') as f:
    text = f.read()

correct_vib = """            // Start call vibration pattern
            try {
                val database = com.example.data.local.SajdahDatabase.getDatabase(this)
                val vibPattern = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    database.sajdahDao().getPreference("pref_vibration_pattern")?.value ?: "continuous"
                }
                
                if (vibPattern != "silent") {
                    val vibrator = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
                        vibratorManager.defaultVibrator
                    } else {
                        getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
                    }
                    val timings = longArrayOf(0, 1000, 1000) // Call vibration pattern
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        vibrator.vibrate(android.os.VibrationEffect.createWaveform(timings, 0))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(timings, 0)
                    }
                    AlarmReceiver.activeVibrator = vibrator
                }
            } catch (e: Exception) {
                android.util.Log.e("PrayerPersistentService", "Failed to start vibration", e)
            }"""

pattern = re.compile(r'            // Start call vibration pattern.*?            \} catch \(e: Exception\) \{\n                android\.util\.Log\.e\("PrayerPersistentService", "Failed to start vibration", e\)\n            \}', re.DOTALL)
text = pattern.sub(correct_vib, text)

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'w') as f:
    f.write(text)
