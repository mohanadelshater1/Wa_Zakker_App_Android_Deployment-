package com.example.receiver

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.toArgb
import com.example.data.calculation.PrayerTimes
import com.example.ui.theme.AppThemeStyle
import com.example.ui.theme.LiquidGlassPalette
import java.util.Date

data class UpcomingPrayerSlot(
    val prayerIndex: Int,
    val nameLocal: String,
    val time: Date,
    val isTomorrow: Boolean,
    val isImmediateNext: Boolean
)

object WidgetUpcomingHelper {

    private const val PREFS_NAME = "sajdah_widget_slider"
    private const val KEY_SLIDE_PREFIX = "slide_idx_"

    fun prayerName(index: Int, language: String): String {
        return if (language == "en") {
            when (index) {
                0 -> "Fajr"
                1 -> "Dhuhr"
                2 -> "Asr"
                3 -> "Maghrib"
                4 -> "Isha"
                else -> "Fajr"
            }
        } else {
            when (index) {
                0 -> "الفجر"
                1 -> "الظهر"
                2 -> "العصر"
                3 -> "المغرب"
                4 -> "العشاء"
                else -> "الفجر"
            }
        }
    }

    /**
     * Returns the index (0=Fajr .. 4=Isha) of the next upcoming prayer.
     * After Isha, wraps cleanly to 0 (Tomorrow's Fajr).
     */
    fun findNextPrayerIndex(timesToday: PrayerTimes, now: Date): Int {
        val ordered = listOf(
            timesToday.fajr,
            timesToday.dhuhr,
            timesToday.asr,
            timesToday.maghrib,
            timesToday.isha
        )
        for (i in ordered.indices) {
            if (ordered[i].after(now)) {
                return i
            }
        }
        return 0
    }

    /**
     * Builds the ordered list of the next 5 upcoming prayers starting from [now],
     * wrapping seamlessly into [timesTomorrow] so sliding always has 5 upcoming slots.
     */
    fun computeUpcomingSchedule(
        timesToday: PrayerTimes,
        timesTomorrow: PrayerTimes,
        now: Date,
        language: String
    ): List<UpcomingPrayerSlot> {
        val todayList = listOf(
            0 to timesToday.fajr,
            1 to timesToday.dhuhr,
            2 to timesToday.asr,
            3 to timesToday.maghrib,
            4 to timesToday.isha
        )
        val tomorrowList = listOf(
            0 to timesTomorrow.fajr,
            1 to timesTomorrow.dhuhr,
            2 to timesTomorrow.asr,
            3 to timesTomorrow.maghrib,
            4 to timesTomorrow.isha
        )

        val result = ArrayList<UpcomingPrayerSlot>(5)
        for ((idx, date) in todayList) {
            if (date.after(now)) {
                result.add(
                    UpcomingPrayerSlot(
                        prayerIndex = idx,
                        nameLocal = prayerName(idx, language),
                        time = date,
                        isTomorrow = false,
                        isImmediateNext = result.isEmpty()
                    )
                )
            }
        }
        for ((idx, date) in tomorrowList) {
            if (result.size >= 5) break
            result.add(
                UpcomingPrayerSlot(
                    prayerIndex = idx,
                    nameLocal = prayerName(idx, language),
                    time = date,
                    isTomorrow = true,
                    isImmediateNext = result.isEmpty()
                )
            )
        }
        return result
    }

    fun formatCountdown(targetTimeMs: Long, nowMs: Long): String {
        val diff = targetTimeMs - nowMs
        if (diff <= 0L) return "--:--:--"
        val totalSeconds = diff / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(java.util.Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun getSlideIndex(context: Context, appWidgetId: Int, totalCount: Int = 5): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getInt(KEY_SLIDE_PREFIX + appWidgetId, 0)
        return if (totalCount <= 0) 0 else raw.coerceIn(0, totalCount - 1)
    }

    fun setSlideIndex(context: Context, appWidgetId: Int, index: Int, totalCount: Int = 5): Int {
        val safe = if (totalCount <= 0) 0 else ((index % totalCount) + totalCount) % totalCount
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_SLIDE_PREFIX + appWidgetId, safe)
            .apply()
        return safe
    }

    fun stepSlideIndex(context: Context, appWidgetId: Int, delta: Int, totalCount: Int = 5): Int {
        val current = getSlideIndex(context, appWidgetId, totalCount)
        return setSlideIndex(context, appWidgetId, current + delta, totalCount)
    }

    fun clearSlideIndex(context: Context, appWidgetId: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SLIDE_PREFIX + appWidgetId)
            .apply()
    }

    private fun withAlpha(argb: Int, alphaFraction: Float): Int {
        val a = (alphaFraction.coerceIn(0f, 1f) * 255f).toInt()
        return Color.argb(a, Color.red(argb), Color.green(argb), Color.blue(argb))
    }

    /**
     * Computes isotropic pixel dimensions preserving the exact widthDp:heightDp aspect ratio
     * so ImageView(fitXY) never stretches corners or stroke widths on any launcher cell size.
     */
    fun computeProportionalBitmapSize(
        widthDp: Float,
        heightDp: Float,
        maxPixels: Int = 90_000
    ): Triple<Int, Int, Float> {
        val safeW = widthDp.coerceAtLeast(32f)
        val safeH = heightDp.coerceAtLeast(32f)
        var pxPerDp = 2.0f
        val area = (safeW * pxPerDp) * (safeH * pxPerDp)
        if (area > maxPixels) {
            pxPerDp = kotlin.math.sqrt(maxPixels.toFloat() / (safeW * safeH))
        }
        val wPx = (safeW * pxPerDp).toInt().coerceAtLeast(48)
        val hPx = (safeH * pxPerDp).toInt().coerceAtLeast(48)
        return Triple(wPx, hPx, pxPerDp)
    }

    /**
     * Renders a geometrically exact, symmetrical rounded highlight box matching the active app theme
     * (Obsidian Liquid Glass 5-palette or Classic Cosmic) at the tile's exact live dp aspect ratio.
     */
    fun createHighlightBoxBitmap(
        themeStyle: AppThemeStyle,
        palette: LiquidGlassPalette,
        widthDp: Float = 64f,
        heightDp: Float = 64f,
        cornerRadiusDp: Float = 16f
    ): Bitmap {
        val (w, h, pxPerDp) = computeProportionalBitmapSize(widthDp, heightDp, maxPixels = 52_000)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val strokePx = (1.25f * pxPerDp).coerceIn(1.5f, 3.2f)
        val inset = strokePx * 0.5f + 0.5f
        val rect = RectF(inset, inset, w - inset, h - inset)
        val maxRadius = minOf(rect.width(), rect.height()) * 0.36f
        val radius = (cornerRadiusDp * pxPerDp).coerceAtMost(maxRadius)

        val clipPath = Path().apply {
            addRoundRect(rect, radius, radius, Path.Direction.CW)
        }

        val primary = if (themeStyle == AppThemeStyle.LIQUID_GLASS) palette.primary.toArgb() else 0xFF38BDF8.toInt()
        val secondary = if (themeStyle == AppThemeStyle.LIQUID_GLASS) palette.secondary.toArgb() else 0xFF6366F1.toInt()
        val core = if (themeStyle == AppThemeStyle.LIQUID_GLASS) palette.glassCore.toArgb() else 0xFF0F2442.toInt()
        val baseDark = if (themeStyle == AppThemeStyle.LIQUID_GLASS) palette.backgroundBase.toArgb() else 0xFF0A1428.toInt()

        canvas.save()
        canvas.clipPath(clipPath)

        // 1. Clean smoked glass base gradient
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, rect.top, 0f, rect.bottom,
                intArrayOf(withAlpha(core, 0.94f), withAlpha(baseDark, 0.96f)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, basePaint)

        // 2. Centered symmetrical top accent glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f,
                h * 0.16f,
                maxOf(w, h) * 0.85f,
                intArrayOf(
                    withAlpha(primary, 0.56f),
                    withAlpha(secondary, 0.24f),
                    withAlpha(primary, 0.05f)
                ),
                floatArrayOf(0f, 0.50f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, glowPaint)

        // 3. Subtle top frosted sheen
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, rect.top, 0f, rect.top + rect.height() * 0.32f,
                intArrayOf(Color.argb(30, 255, 255, 255), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, sheenPaint)

        // 4. Precision top specular highlight strictly between the two top corner arcs
        val beamStart = (rect.left + radius * 0.65f).coerceAtMost(w * 0.35f)
        val beamEnd = (rect.right - radius * 0.65f).coerceAtLeast(w * 0.65f)
        if (beamEnd > beamStart + 4f) {
            val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx * 1.15f
                strokeCap = Paint.Cap.ROUND
                shader = LinearGradient(
                    beamStart, rect.top, beamEnd, rect.top,
                    intArrayOf(
                        Color.TRANSPARENT,
                        withAlpha(primary, 0.85f),
                        Color.argb(230, 255, 255, 255),
                        withAlpha(secondary, 0.78f),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawLine(beamStart, rect.top + strokePx * 0.6f, beamEnd, rect.top + strokePx * 0.6f, beamPaint)
        }

        canvas.restore()

        // 5. Uniform geometric accent border (identical thickness on all 4 sides & true circular corners)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            shader = LinearGradient(
                0f, rect.top, 0f, rect.bottom,
                intArrayOf(
                    Color.argb(175, 255, 255, 255),
                    withAlpha(primary, 0.88f),
                    withAlpha(secondary, 0.56f)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        return bmp
    }
}
