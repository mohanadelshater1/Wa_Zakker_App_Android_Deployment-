import re

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'r') as f:
    text = f.read()

wake_lock = """        if (action != "com.example.ACTION_PRAYER_ALARM") return
        
        try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            val wl = pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "SalahAthkar:ReceiverWL")
            wl.acquire(20000L) // 20 seconds
        } catch (e: Exception) { e.printStackTrace() }"""
text = re.sub(r'        if \(action != "com.example.ACTION_PRAYER_ALARM"\) return', wake_lock, text)

full_screen = """            .setVibrate(timings)
            .setSilent(true)
            .setFullScreenIntent(pendingIntent, true)"""
text = re.sub(r'            \.setVibrate\(timings\)\n            \.setSilent\(true\)', full_screen, text)

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'w') as f:
    f.write(text)
