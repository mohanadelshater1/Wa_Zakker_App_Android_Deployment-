import re

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'r') as f:
    text = f.read()

# Add wakeLock field
text = re.sub(r'(private var tickerJob: Job\? = null)', r'\1\n    private var wakeLock: android.os.PowerManager.WakeLock? = null', text)

# Acquire WakeLock in playAdhanSound
play_adhan = """    private fun playAdhanSound(soundType: String, customUriStr: String?) {
        if (soundType == "silent") return
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            wakeLock = pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "SalahAthkar:AdhanWakeLock")
            wakeLock?.acquire(10 * 60 * 1000L /*10 minutes*/)"""
text = re.sub(r'    private fun playAdhanSound\(soundType: String, customUriStr: String\?\) \{\n        if \(soundType == "silent"\) return\n        try \{', play_adhan, text)

# Release WakeLock in silenceAzan
silence = """    private fun silenceAzan() {
        try {
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                }
            }
            wakeLock = null
        } catch (e: Exception) { e.printStackTrace() }
        AlarmReceiver.silenceAzan()"""
text = re.sub(r'    private fun silenceAzan\(\) \{\n        AlarmReceiver\.silenceAzan\(\)', silence, text)

with open('app/src/main/java/com/example/service/PrayerPersistentService.kt', 'w') as f:
    f.write(text)
