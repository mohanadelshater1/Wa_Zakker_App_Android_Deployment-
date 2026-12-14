import re

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'r') as f:
    text = f.read()

# We need to add the vibration logic inside playAdhanSound, and silence it in silenceAzan.

play_adhan = """    private fun playAdhanSound(soundType: String, customUriStr: String?) {
        if (soundType == "silent") return
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            wakeLock = pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "SalahAthkar:AdhanWakeLock")
            wakeLock?.acquire(10 * 60 * 1000L /*10 minutes*/)
            
            // Start call vibration pattern
            try {
                val vibrator = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
                    vibratorManager.defaultVibrator
                } else {
                    getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
                }
                val timings = longArrayOf(0, 1000, 1000)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(android.os.VibrationEffect.createWaveform(timings, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(timings, 0)
                }
                AlarmReceiver.activeVibrator = vibrator
            } catch (e: Exception) {
                android.util.Log.e("PrayerPersistentService", "Failed to start vibration", e)
            }"""

text = re.sub(r'    private fun playAdhanSound\(soundType: String, customUriStr: String\?\) \{\n        if \(soundType == "silent"\) return\n        try \{\n            val pm = getSystemService\(Context\.POWER_SERVICE\) as android\.os\.PowerManager\n            wakeLock = pm\.newWakeLock\(android\.os\.PowerManager\.PARTIAL_WAKE_LOCK, "SalahAthkar:AdhanWakeLock"\)\n            wakeLock\?\.acquire\(10 \* 60 \* 1000L /\*10 minutes\*/\)', play_adhan, text)

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'w') as f:
    f.write(text)
