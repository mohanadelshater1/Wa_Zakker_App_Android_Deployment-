import re

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'r') as f:
    text = f.read()

correct_func = """    private fun triggerVibration(context: Context, pattern: String, repeatDuringAdhan: Boolean = false) {
        if (pattern == "silent") return
        try {
            val isLooping = pattern == "during_azan" || repeatDuringAdhan
            val repeatIndex = if (isLooping) 0 else -1
            
            val timings = when (pattern) {
                "continuous" -> longArrayOf(0, 1000)
                "heartbeat" -> longArrayOf(0, 200, 200, 200, 400, 200, 200, 200)
                "during_azan" -> longArrayOf(0, 1000, 1000) // vibrate 1s, wait 1s
                else -> if (isLooping) longArrayOf(0, 1000, 1000) else longArrayOf(0, 800)
            }"""

text = text.replace("""    private fun triggerVibration(context: Context, pattern: String, repeatDuringAdhan: Boolean = false) {
        try {
            val isLooping = pattern == "during_azan" || repeatDuringAdhan
            val repeatIndex = if (isLooping) 0 else -1
            
            val timings = when (pattern) {
                "continuous" -> longArrayOf(0, 1000)
                "heartbeat" -> longArrayOf(0, 200, 200, 200, 400, 200, 200, 200)
                "during_azan" -> longArrayOf(0, 1000, 1000) // vibrate 1s, wait 1s
                else -> if (isLooping) longArrayOf(0, 1000, 1000) else longArrayOf(0, 800)
            }""", correct_func)

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'w') as f:
    f.write(text)
