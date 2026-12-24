package com.example.util

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/**
 * Detects older or memory-constrained Android devices so the app can
 * automatically default to Lite Performance Mode and avoid GPU/CPU stutter.
 */
object DevicePerformanceHelper {
    const val PREF_LITE_MODE_KEY = "pref_lite_mode_enabled"

    /** 3.5 GiB RAM threshold (covers most budget / older phones). */
    const val LOW_RAM_THRESHOLD_BYTES: Long = 3_758_096_384L

    /** Android 10 (API 29) threshold for older GPUs/RenderEffect support. */
    const val OLD_SDK_THRESHOLD: Int = 29

    fun shouldDefaultToLiteMode(
        isLowRamDevice: Boolean,
        totalRamBytes: Long,
        sdkInt: Int
    ): Boolean {
        if (isLowRamDevice) return true
        if (sdkInt < OLD_SDK_THRESHOLD) return true
        if (totalRamBytes in 1L..LOW_RAM_THRESHOLD_BYTES) return true
        return false
    }

    fun isLowEndDevice(context: Context): Boolean {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return false
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            shouldDefaultToLiteMode(
                isLowRamDevice = am.isLowRamDevice,
                totalRamBytes = memInfo.totalMem,
                sdkInt = Build.VERSION.SDK_INT
            )
        } catch (_: Exception) {
            false
        }
    }
}
