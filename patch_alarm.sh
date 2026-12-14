sed -i 's/\.setVibrate(timings)/\.setVibrate(timings)\n            \.setSilent(true)/' app/src/main/java/com/example/receiver/AlarmReceiver.kt
