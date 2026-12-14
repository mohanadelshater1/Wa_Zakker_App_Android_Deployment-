package com.example.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.receiver.AlarmReceiver

class AzanSilenceService : Service(), SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private val handler = Handler(Looper.getMainLooper())
    
    private val stopRunnable = Runnable {
        Log.d("AzanSilenceService", "Auto-stopping after timeout")
        stopSelf()
    }

    override fun onCreate() {
        super.onCreate()
        Log.d("AzanSilenceService", "Service created, registering sensor")

        // Foreground Service compliance
        val channelId = "azan_silence_channel_notif"
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId,
                "مستشعر كتم الأذان",
                android.app.NotificationManager.IMPORTANCE_MIN
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            manager.createNotificationChannel(channel)
        }
        val notification = androidx.core.app.NotificationCompat.Builder(this, channelId)
            .setContentTitle("مستشعر قلب الهاتف لكتم الأذان نشط")
            .setContentText("اقلب الهاتف على شاشته لكتم صوت الأذان")
            .setSmallIcon(com.example.R.drawable.ic_mosque)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_MIN)
            .build()
            
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(9992, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(9992, notification)
            }
        } catch (e: Exception) {
            Log.e("AzanSilenceService", "Failed to start foreground service", e)
            stopSelf()
            return
        }

        val sm = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        sensorManager = sm
        accelerometer = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        
        accelerometer?.let {
            sm?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        
        // Auto-stop after 4 minutes to avoid battery drain
        handler.postDelayed(stopRunnable, 240000)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Reset the timeout timer on new starts
        handler.removeCallbacks(stopRunnable)
        handler.postDelayed(stopRunnable, 240000)
        return START_NOT_STICKY
    }

    private var hasBeenFaceUp = false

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
            AlarmReceiver.silenceAzan(this)
            stopSelf()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroy() {
        super.onDestroy()
        Log.d("AzanSilenceService", "Service destroyed, unregistering sensor")
        sensorManager?.unregisterListener(this)
        handler.removeCallbacks(stopRunnable)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
