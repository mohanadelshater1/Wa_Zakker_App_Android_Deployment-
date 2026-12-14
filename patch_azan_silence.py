import re

with open('app/src/main/java/com/example/service/AzanSilenceService.kt', 'r') as f:
    content = f.read()

orig = """    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        
        val z = event.values[2] // Z-axis acceleration
        
        // Standard gravity is ~9.8 m/s^2.
        // Face-down is exactly negative (-9.8 m/s^2).
        // If Z is less than -8.5 m/s^2, the phone is flipped screen-down!
        if (z < -8.5f) {
            Log.d("AzanSilenceService", "Flip detected! Silencing Azan player.")
            AlarmReceiver.silenceAzan()
            stopSelf()
        }
    }"""

new_code = """    private var hasBeenFaceUp = false

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        
        val z = event.values[2] // Z-axis acceleration
        
        // Face-up is positive gravity
        if (z > 5.0f) {
            hasBeenFaceUp = true
        }
        
        // Standard gravity is ~9.8 m/s^2.
        // Face-down is exactly negative (-9.8 m/s^2).
        // If Z is less than -8.5 m/s^2, the phone is flipped screen-down!
        if (z < -8.5f && hasBeenFaceUp) {
            Log.d("AzanSilenceService", "Flip detected! Silencing Azan player.")
            AlarmReceiver.silenceAzan()
            stopSelf()
        }
    }"""

content = content.replace(orig, new_code)

with open('app/src/main/java/com/example/service/AzanSilenceService.kt', 'w') as f:
    f.write(content)
