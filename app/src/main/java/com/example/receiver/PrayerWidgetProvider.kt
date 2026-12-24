package com.example.receiver

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.example.MainActivity
import com.example.R
import com.example.data.calculation.*
import com.example.data.local.SajdahDatabase
import com.example.ui.theme.AppThemeStyle
import com.example.ui.theme.LiquidGlassPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ConcurrentHashMap

data class WidgetPrayerData(
    val language: String,
    val times: PrayerTimes,
    val timesTomorrow: PrayerTimes,
    val nextPrayerIndex: Int,
    val isNextTomorrowFajr: Boolean,
    val nextNameLocal: String,
    val countdownStr: String,
    val hijriStr: String,
    val transparency: Int,
    val locationName: String,
    val countdownThreshold: Int,
    val themeStyle: AppThemeStyle,
    val palette: LiquidGlassPalette
)

object WidgetHelper {
    private data class _Tuple(
        val lat: Double,
        val lng: Double,
        val method: CalculationMethod,
        val madhab: Madhab,
        val lang: String,
        val isDstEnabled: Boolean,
        val transparency: Int,
        val locationName: String,
        val countdownThreshold: Int,
        val themeStyle: AppThemeStyle,
        val palette: LiquidGlassPalette
    )

    fun getWidgetPrayerData(context: Context): WidgetPrayerData {
        val db = SajdahDatabase.getDatabase(context)
        val dao = db.sajdahDao()

        val tuple = runBlocking(Dispatchers.IO) {
            val latitude = dao.getPreference("pref_lat")?.value?.toDoubleOrNull() ?: 30.0444
            val longitude = dao.getPreference("pref_lng")?.value?.toDoubleOrNull() ?: 31.2357
            val methodStr = dao.getPreference("pref_calculation_method")?.value ?: CalculationMethod.EGYPT.name
            val madhabStr = dao.getPreference("pref_madhab")?.value ?: Madhab.SHAFI.name
            val lang = dao.getPreference("pref_language")?.value ?: "ar"
            val dst = dao.getPreference("pref_dst")?.value?.toBoolean() ?: false
            val transVal = dao.getPreference("pref_widget_transparency")?.value?.toIntOrNull() ?: 40
            val locName = dao.getPreference("pref_location_name")?.value ?: "القاهرة، مصر (الافتراضي)"
            val thresh = dao.getPreference("pref_countdown_threshold")?.value?.toIntOrNull() ?: 10
            val themeStyle = AppThemeStyle.fromKey(dao.getPreference("pref_theme_style")?.value)
            val palette = LiquidGlassPalette.fromKey(dao.getPreference("pref_liquid_glass_color")?.value)

            val method = try { CalculationMethod.valueOf(methodStr) } catch (e: Exception) { CalculationMethod.EGYPT }
            val mdb = try { Madhab.valueOf(madhabStr) } catch (e: Exception) { Madhab.SHAFI }

            _Tuple(latitude, longitude, method, mdb, lang, dst, transVal, locName, thresh, themeStyle, palette)
        }

        val lat = tuple.lat
        val lng = tuple.lng
        val calculationMethod = tuple.method
        val madhab = tuple.madhab
        val language = tuple.lang
        val isDstEnabled = tuple.isDstEnabled
        val transparency = tuple.transparency
        val locationName = tuple.locationName
        val threshold = tuple.countdownThreshold

        val calendar = Calendar.getInstance()
        var times = PrayerTimeCalculator.calculateTimes(Coordinates(lat, lng), calendar, calculationMethod, madhab)

        if (isDstEnabled) {
            val hourMs = 3600000L
            times = PrayerTimes(
                fajr = Date(times.fajr.time + hourMs),
                sunrise = Date(times.sunrise.time + hourMs),
                dhuhr = Date(times.dhuhr.time + hourMs),
                asr = Date(times.asr.time + hourMs),
                maghrib = Date(times.maghrib.time + hourMs),
                isha = Date(times.isha.time + hourMs)
            )
        }

        val tomorrowCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        var timesTomorrow = PrayerTimeCalculator.calculateTimes(Coordinates(lat, lng), tomorrowCal, calculationMethod, madhab)
        if (isDstEnabled) {
            val hourMs = 3600000L
            timesTomorrow = PrayerTimes(
                fajr = Date(timesTomorrow.fajr.time + hourMs),
                sunrise = Date(timesTomorrow.sunrise.time + hourMs),
                dhuhr = Date(timesTomorrow.dhuhr.time + hourMs),
                asr = Date(timesTomorrow.asr.time + hourMs),
                maghrib = Date(timesTomorrow.maghrib.time + hourMs),
                isha = Date(timesTomorrow.isha.time + hourMs)
            )
        }

        val now = Date()
        val pairs = listOf(
            "الفجر" to times.fajr,
            "الظهر" to times.dhuhr,
            "العصر" to times.asr,
            "المغرب" to times.maghrib,
            "العشاء" to times.isha
        )
        var nextNameLocal = if (language == "en") "Fajr" else "الفجر"
        var nextTimeRaw = times.fajr
        var nextPrayerIndex = 0
        var found = false
        for (idx in pairs.indices) {
            val pair = pairs[idx]
            if (pair.second.after(now)) {
                nextPrayerIndex = idx
                nextNameLocal = WidgetUpcomingHelper.prayerName(idx, language)
                nextTimeRaw = pair.second
                found = true
                break
            }
        }

        val isNextTomorrowFajr = !found
        if (isNextTomorrowFajr) {
            nextPrayerIndex = 0
            nextNameLocal = if (language == "en") "Fajr (Tomorrow)" else "الفجر (غداً)"
            nextTimeRaw = timesTomorrow.fajr
        }

        val countdownStr = WidgetUpcomingHelper.formatCountdown(nextTimeRaw.time, System.currentTimeMillis())

        var hijriStr = if (language == "en") "17 Muharram AH" else "١٧ محرم هـ"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val hijrahDate = java.time.chrono.HijrahDate.now()
                val chronoFormatter = java.time.format.DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag(language))
                val dateFormatted = hijrahDate.format(chronoFormatter)
                hijriStr = if (language == "en") {
                    "$dateFormatted AH"
                } else {
                    val withArabicDigits = dateFormatted
                        .replace("0", "٠")
                        .replace("1", "١")
                        .replace("2", "٢")
                        .replace("3", "٣")
                        .replace("4", "٤")
                        .replace("5", "٥")
                        .replace("6", "٦")
                        .replace("7", "٧")
                        .replace("8", "٨")
                        .replace("9", "٩")
                    "$withArabicDigits هـ"
                }
            } catch (_: Exception) {}
        }

        return WidgetPrayerData(
            language = language,
            times = times,
            timesTomorrow = timesTomorrow,
            nextPrayerIndex = nextPrayerIndex,
            isNextTomorrowFajr = isNextTomorrowFajr,
            nextNameLocal = nextNameLocal,
            countdownStr = countdownStr,
            hijriStr = hijriStr,
            transparency = transparency,
            locationName = locationName,
            countdownThreshold = threshold,
            themeStyle = tuple.themeStyle,
            palette = tuple.palette
        )
    }

    fun accentColorArgb(data: WidgetPrayerData): Int {
        return if (data.themeStyle == AppThemeStyle.LIQUID_GLASS) {
            data.palette.primary.toArgb()
        } else {
            0xFF38BDF8.toInt()
        }
    }

    /**
     * Resolves the exact live launcher dimensions (widthDp, heightDp) of a specific widget instance
     * using OPTION_APPWIDGET_SIZES (API 31+) or MIN/MAX width/height options so bitmaps always
     * render at the exact 1:1 aspect ratio without stretching corners or strokes.
     */
    fun resolveWidgetSizeDp(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        defaultWidthDp: Float,
        defaultHeightDp: Float
    ): Pair<Float, Float> {
        val opts = try {
            appWidgetManager.getAppWidgetOptions(appWidgetId)
        } catch (_: Exception) {
            null
        } ?: return defaultWidthDp to defaultHeightDp

        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            val sizes: ArrayList<SizeF>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                opts.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
            } else {
                opts.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES)
            }
            if (!sizes.isNullOrEmpty()) {
                val chosen = when {
                    sizes.size == 1 -> sizes[0]
                    isLandscape -> sizes.maxByOrNull { it.width } ?: sizes[0]
                    else -> sizes.minByOrNull { it.width } ?: sizes[0]
                }
                if (chosen.width > 24f && chosen.height > 24f) {
                    return chosen.width to chosen.height
                }
            }
        }

        val minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val maxW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        val minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        val maxH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)

        val widthDp = if (isLandscape) {
            when {
                maxW > 24 -> maxW.toFloat()
                minW > 24 -> minW.toFloat()
                else -> defaultWidthDp
            }
        } else {
            when {
                minW > 24 -> minW.toFloat()
                maxW > 24 -> maxW.toFloat()
                else -> defaultWidthDp
            }
        }
        val heightDp = if (isLandscape) {
            when {
                minH > 24 -> minH.toFloat()
                maxH > 24 -> maxH.toFloat()
                else -> defaultHeightDp
            }
        } else {
            when {
                maxH > 24 -> maxH.toFloat()
                minH > 24 -> minH.toFloat()
                else -> defaultHeightDp
            }
        }
        return widthDp to heightDp
    }

    /**
     * Applies either Classic Cosmic drawables or dynamically rendered Obsidian Smoked Glass
     * bitmaps (matching the active 5-palette mood-board theme at the exact live dp aspect ratio)
     * to a widget's backplane or inner bento ImageView.
     */
    fun applyThemedSurface(
        views: RemoteViews,
        viewId: Int,
        data: WidgetPrayerData,
        isBento: Boolean,
        widthDp: Float = 240f,
        heightDp: Float = 110f,
        cornerRadiusDp: Float = if (isBento) 14f else 22f
    ) {
        val alpha255 = (((100 - data.transparency).coerceIn(15, 100)) * 255) / 100
        if (data.themeStyle != AppThemeStyle.LIQUID_GLASS) {
            views.setImageViewResource(viewId, if (isBento) R.drawable.bento_bg else R.drawable.widget_bg)
            views.setInt(viewId, "setImageAlpha", alpha255)
            return
        }

        val bitmap = createObsidianGlassBitmap(
            palette = data.palette,
            isBento = isBento,
            widthDp = widthDp,
            heightDp = heightDp,
            cornerRadiusDp = cornerRadiusDp
        )
        views.setImageViewBitmap(viewId, bitmap)
        views.setInt(viewId, "setImageAlpha", alpha255)
    }

    private fun withAlpha(argb: Int, alphaFraction: Float): Int {
        val a = (alphaFraction.coerceIn(0f, 1f) * 255f).toInt()
        return Color.argb(a, Color.red(argb), Color.green(argb), Color.blue(argb))
    }

    private fun createObsidianGlassBitmap(
        palette: LiquidGlassPalette,
        isBento: Boolean,
        widthDp: Float,
        heightDp: Float,
        cornerRadiusDp: Float
    ): Bitmap {
        val maxPixels = if (isBento) 64_000 else 92_000
        val (w, h, pxPerDp) = WidgetUpcomingHelper.computeProportionalBitmapSize(
            widthDp = widthDp,
            heightDp = heightDp,
            maxPixels = maxPixels
        )
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val strokePx = (1.15f * pxPerDp).coerceIn(1.4f, 3.0f)
        val inset = strokePx * 0.5f + 0.5f
        val rect = RectF(inset, inset, w - inset, h - inset)
        val maxRadius = minOf(rect.width(), rect.height()) * 0.36f
        val radius = (cornerRadiusDp * pxPerDp).coerceAtMost(maxRadius)

        val clipPath = Path().apply {
            addRoundRect(rect, radius, radius, Path.Direction.CW)
        }

        val primary = palette.primary.toArgb()
        val secondary = palette.secondary.toArgb()
        val tertiary = palette.tertiary.toArgb()
        val glassCore = palette.glassCore.toArgb()
        val baseDark = palette.backgroundBase.toArgb()

        canvas.save()
        canvas.clipPath(clipPath)

        // 1. Sleek smoked obsidian base gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, rect.top, 0f, rect.bottom,
                intArrayOf(
                    withAlpha(glassCore, if (isBento) 0.94f else 0.88f),
                    withAlpha(baseDark, if (isBento) 0.96f else 0.92f)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        // 2. Localized top-left accent bloom
        val bloomRadius = maxOf(w, h) * (if (isBento) 0.78f else 0.62f)
        val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.18f,
                h * 0.06f,
                bloomRadius,
                intArrayOf(
                    withAlpha(primary, if (isBento) 0.46f else 0.24f),
                    withAlpha(secondary, if (isBento) 0.20f else 0.10f),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, bloomPaint)

        // 3. Soft trailing secondary counter-glow
        val counterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.88f,
                h * 0.92f,
                maxOf(w, h) * 0.55f,
                intArrayOf(
                    withAlpha(tertiary, if (isBento) 0.24f else 0.15f),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, counterPaint)

        // 4. Frosted top glass mist sheen
        val mistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, rect.top, 0f, rect.top + rect.height() * 0.34f,
                intArrayOf(Color.argb(if (isBento) 32 else 20, 255, 255, 255), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, mistPaint)

        // 5. Symmetrical top specular light beam kept strictly between the top corner arcs
        val beamStart = (rect.left + radius * 0.75f).coerceAtMost(w * 0.35f)
        val beamEnd = (rect.right - radius * 0.75f).coerceAtLeast(w * 0.65f)
        if (beamEnd > beamStart + 6f) {
            val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx * 1.15f
                strokeCap = Paint.Cap.ROUND
                shader = LinearGradient(
                    beamStart, rect.top, beamEnd, rect.top,
                    intArrayOf(
                        Color.TRANSPARENT,
                        withAlpha(primary, if (isBento) 0.82f else 0.55f),
                        Color.argb(if (isBento) 235 else 180, 255, 255, 255),
                        withAlpha(secondary, if (isBento) 0.68f else 0.40f),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawLine(beamStart, rect.top + strokePx * 0.6f, beamEnd, rect.top + strokePx * 0.6f, beamPaint)
        }

        canvas.restore()

        // 6. Crisp uniform beveled smoked-glass border (identical thickness on all 4 sides)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            shader = LinearGradient(
                0f, rect.top, 0f, rect.bottom,
                intArrayOf(
                    Color.argb(if (isBento) 84 else 58, 255, 255, 255),
                    withAlpha(primary, if (isBento) 0.44f else 0.28f),
                    Color.argb(18, 255, 255, 255),
                    Color.argb(110, 0, 0, 0)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        return bmp
    }

    fun getPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(
            context,
            111,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class PrayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId, forceFullUpdate = true)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAppWidget(context, appWidgetManager, appWidgetId, forceFullUpdate = true)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (id in appWidgetIds) {
            WidgetUpcomingHelper.clearSlideIndex(context, id)
            lastRenderFingerprint.remove(id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val appWidgetManager = AppWidgetManager.getInstance(context)
        when (intent.action) {
            ACTION_WIDGET_UPDATE -> {
                val thisWidget = ComponentName(context, PrayerWidgetProvider::class.java)
                val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
                for (appWidgetId in allWidgetIds) {
                    updateAppWidget(context, appWidgetManager, appWidgetId, forceFullUpdate = false)
                }
            }
            ACTION_SLIDE_NEXT -> {
                val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    WidgetUpcomingHelper.stepSlideIndex(context, appWidgetId, +1, 5)
                    updateAppWidget(context, appWidgetManager, appWidgetId, forceFullUpdate = true)
                }
            }
            ACTION_SLIDE_PREV -> {
                val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    WidgetUpcomingHelper.stepSlideIndex(context, appWidgetId, -1, 5)
                    updateAppWidget(context, appWidgetManager, appWidgetId, forceFullUpdate = true)
                }
            }
            ACTION_SLIDE_RESET -> {
                val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    WidgetUpcomingHelper.setSlideIndex(context, appWidgetId, 0, 5)
                    updateAppWidget(context, appWidgetManager, appWidgetId, forceFullUpdate = true)
                }
            }
            ACTION_SELECT_SLIDE -> {
                val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                val targetIndex = intent.getIntExtra(EXTRA_SLIDE_INDEX, 0)
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    WidgetUpcomingHelper.setSlideIndex(context, appWidgetId, targetIndex, 5)
                    updateAppWidget(context, appWidgetManager, appWidgetId, forceFullUpdate = true)
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_UPDATE = "com.example.ACTION_WIDGET_UPDATE"
        const val ACTION_SLIDE_NEXT = "com.example.ACTION_WIDGET_3X2_SLIDE_NEXT"
        const val ACTION_SLIDE_PREV = "com.example.ACTION_WIDGET_3X2_SLIDE_PREV"
        const val ACTION_SLIDE_RESET = "com.example.ACTION_WIDGET_3X2_SLIDE_RESET"
        const val ACTION_SELECT_SLIDE = "com.example.ACTION_WIDGET_3X2_SELECT_SLIDE"
        const val EXTRA_SLIDE_INDEX = "extra_widget_slide_index"

        private val lastRenderFingerprint = ConcurrentHashMap<Int, String>()

        fun hasInstalledWidgets(context: Context): Boolean {
            return try {
                val appWidgetManager = AppWidgetManager.getInstance(context) ?: return false
                val providers = listOf(
                    PrayerWidgetProvider::class.java,
                    PrayerWidgetProvider1x1::class.java,
                    PrayerWidgetProvider2x1::class.java,
                    PrayerWidgetProvider3x1::class.java,
                    PrayerWidgetProvider4x1::class.java,
                    PrayerWidgetProvider5x1::class.java,
                    PrayerWidgetProvider5x1Schedule::class.java
                )
                providers.any { providerClass ->
                    val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, providerClass))
                    ids != null && ids.isNotEmpty()
                }
            } catch (_: Exception) {
                false
            }
        }

        fun triggerWidgetUpdate(context: Context) {
            try {
                val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
                val providers = listOf(
                    PrayerWidgetProvider::class.java to ACTION_WIDGET_UPDATE,
                    PrayerWidgetProvider1x1::class.java to "com.example.ACTION_WIDGET_UPDATE_1X1",
                    PrayerWidgetProvider2x1::class.java to "com.example.ACTION_WIDGET_UPDATE_2X1",
                    PrayerWidgetProvider3x1::class.java to "com.example.ACTION_WIDGET_UPDATE_3X1",
                    PrayerWidgetProvider4x1::class.java to "com.example.ACTION_WIDGET_UPDATE_4X1",
                    PrayerWidgetProvider5x1::class.java to "com.example.ACTION_WIDGET_UPDATE_5X1",
                    PrayerWidgetProvider5x1Schedule::class.java to PrayerWidgetProvider5x1Schedule.ACTION_UPDATE
                )
                for ((providerClass, actionName) in providers) {
                    val component = ComponentName(context, providerClass)
                    val ids = appWidgetManager.getAppWidgetIds(component)
                    if (ids != null && ids.isNotEmpty()) {
                        context.sendBroadcast(Intent(actionName).apply {
                            this.component = component
                        })
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        private fun buildActionPendingIntent(
            context: Context,
            action: String,
            appWidgetId: Int,
            requestCodeOffset: Int
        ): PendingIntent {
            val intent = Intent(context, PrayerWidgetProvider::class.java).apply {
                this.action = action
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            return PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + requestCodeOffset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            forceFullUpdate: Boolean
        ) {
            val data = WidgetHelper.getWidgetPrayerData(context)
            val now = Date()
            val upcomingSlots = WidgetUpcomingHelper.computeUpcomingSchedule(
                timesToday = data.times,
                timesTomorrow = data.timesTomorrow,
                now = now,
                language = data.language
            )
            val slideIndex = WidgetUpcomingHelper.getSlideIndex(context, appWidgetId, upcomingSlots.size)
            val activeSlot = upcomingSlots.getOrNull(slideIndex)
            val countdownForSlide = if (activeSlot != null) {
                WidgetUpcomingHelper.formatCountdown(activeSlot.time.time, now.time)
            } else {
                data.countdownStr
            }

            val (widgetW, widgetH) = WidgetHelper.resolveWidgetSizeDp(
                context = context,
                appWidgetManager = appWidgetManager,
                appWidgetId = appWidgetId,
                defaultWidthDp = 220f,
                defaultHeightDp = 175f
            )

            val fingerprint = buildString {
                append(data.language).append('|')
                append(data.themeStyle.name).append('|')
                append(data.palette.name).append('|')
                append(data.transparency).append('|')
                append(data.nextPrayerIndex).append('|')
                append(data.isNextTomorrowFajr).append('|')
                append(data.hijriStr).append('|')
                append(data.times.fajr.time).append('|')
                append(slideIndex).append('|')
                append(widgetW.toInt()).append('x').append(widgetH.toInt())
            }

            val layoutRes = if (data.language == "ar") R.layout.widget_prayer_rtl else R.layout.widget_prayer

            // Fast path on 1-second ticks: update only the countdown so the scrollable ListView stays silky & undisturbed
            if (!forceFullUpdate && lastRenderFingerprint[appWidgetId] == fingerprint) {
                val partialViews = RemoteViews(context.packageName, layoutRes)
                partialViews.setTextViewText(R.id.widget_countdown, countdownForSlide)
                appWidgetManager.partiallyUpdateAppWidget(appWidgetId, partialViews)
                return
            }

            lastRenderFingerprint[appWidgetId] = fingerprint
            val views = RemoteViews(context.packageName, layoutRes)

            WidgetHelper.applyThemedSurface(
                views = views,
                viewId = R.id.widget_backplane,
                data = data,
                isBento = false,
                widthDp = widgetW,
                heightDp = widgetH,
                cornerRadiusDp = 22f
            )
            WidgetHelper.applyThemedSurface(
                views = views,
                viewId = R.id.widget_bento_bg,
                data = data,
                isBento = true,
                widthDp = (widgetW - 24f).coerceAtLeast(120f),
                heightDp = 62f,
                cornerRadiusDp = 14f
            )

            val accent = WidgetHelper.accentColorArgb(data)
            views.setTextColor(R.id.widget_title, accent)
            views.setTextColor(
                R.id.widget_next_prayer_title,
                if (data.themeStyle == AppThemeStyle.LIQUID_GLASS) accent else 0xFFCBD5E1.toInt()
            )
            views.setTextColor(R.id.widget_countdown, if (slideIndex == 0) 0xFFFFFFFF.toInt() else accent)

            val titleText = if (data.language == "en") "Wa Zakker" else "صلاتي وأذكاري"
            val slideStatusText = when {
                activeSlot == null || activeSlot.isImmediateNext -> {
                    if (data.language == "en") "UPCOMING ADHAN" else "الأذان القادم"
                }
                activeSlot.isTomorrow -> {
                    if (data.language == "en") "TOMORROW" else "صلاة الغد"
                }
                else -> {
                    if (data.language == "en") "NEXT PRAYER" else "الصلاة التالية"
                }
            }

            views.setTextViewText(R.id.widget_title, titleText)
            views.setTextViewText(R.id.widget_hijri, data.hijriStr)
            views.setTextViewText(R.id.widget_next_prayer_title, slideStatusText)
            views.setTextViewText(R.id.widget_slide_indicator, "${slideIndex + 1}/${upcomingSlots.size.coerceAtLeast(1)}")

            val formatter = SimpleDateFormat("h:mm a", Locale.forLanguageTag(data.language))
            if (activeSlot != null) {
                val nameDisplay = if (activeSlot.isTomorrow) {
                    if (data.language == "en") "${activeSlot.nameLocal} (Tmrw)" else "${activeSlot.nameLocal} (غداً)"
                } else {
                    activeSlot.nameLocal
                }
                views.setTextViewText(R.id.widget_next_prayer_name, nameDisplay)
                views.setTextViewText(R.id.widget_slide_prayer_time, "• ${formatter.format(activeSlot.time)}")
            } else {
                views.setTextViewText(R.id.widget_next_prayer_name, data.nextNameLocal)
                views.setTextViewText(R.id.widget_slide_prayer_time, "")
            }
            views.setTextViewText(R.id.widget_countdown, countdownForSlide)

            // Interactive slide controls (Prev / Next / Reset-to-Next)
            views.setOnClickPendingIntent(
                R.id.widget_btn_slide_prev,
                buildActionPendingIntent(context, ACTION_SLIDE_PREV, appWidgetId, 1)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_slide_next,
                buildActionPendingIntent(context, ACTION_SLIDE_NEXT, appWidgetId, 2)
            )
            views.setOnClickPendingIntent(
                R.id.widget_slide_indicator,
                buildActionPendingIntent(context, ACTION_SLIDE_RESET, appWidgetId, 3)
            )

            // Open main app on header tap
            val appIntent = WidgetHelper.getPendingIntent(context)
            views.setOnClickPendingIntent(R.id.widget_header, appIntent)
            views.setOnClickPendingIntent(R.id.widget_title, appIntent)

            // Bind touch-scrollable ListView of upcoming prayers
            val serviceIntent = Intent(context, PrayerWidgetRemoteViewsService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                setData(Uri.parse(toUri(Intent.URI_INTENT_SCHEME)))
            }
            @Suppress("DEPRECATION")
            views.setRemoteAdapter(R.id.widget_upcoming_list, serviceIntent)

            // Explicit mutable PendingIntent template for tapping rows in the scrollable list
            val itemClickIntent = Intent(context, PrayerWidgetProvider::class.java).apply {
                action = ACTION_SELECT_SLIDE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val itemClickTemplate = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 4,
                itemClickIntent,
                mutableFlag
            )
            views.setPendingIntentTemplate(R.id.widget_upcoming_list, itemClickTemplate)

            appWidgetManager.updateAppWidget(appWidgetId, views)
            @Suppress("DEPRECATION")
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_upcoming_list)
        }
    }
}

class PrayerWidgetProvider1x1 : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.example.ACTION_WIDGET_UPDATE_1X1") {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, PrayerWidgetProvider1x1::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            onUpdate(context, appWidgetManager, allWidgetIds)
        }
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val data = WidgetHelper.getWidgetPrayerData(context)
        val layoutRes = if (data.language == "ar") R.layout.widget_prayer_1x1_rtl else R.layout.widget_prayer_1x1
        val views = RemoteViews(context.packageName, layoutRes)

        val (widgetW, widgetH) = WidgetHelper.resolveWidgetSizeDp(context, appWidgetManager, appWidgetId, 80f, 80f)
        WidgetHelper.applyThemedSurface(
            views = views,
            viewId = R.id.widget_backplane,
            data = data,
            isBento = true,
            widthDp = widgetW,
            heightDp = widgetH,
            cornerRadiusDp = 20f
        )
        val accent = WidgetHelper.accentColorArgb(data)
        views.setTextColor(R.id.widget_1x1_title, accent)

        if (data.language == "en") {
            views.setTextViewText(R.id.widget_1x1_title, "Prayer")
        } else {
            views.setTextViewText(R.id.widget_1x1_title, "صلاتي")
        }

        views.setTextViewText(R.id.widget_1x1_name, data.nextNameLocal)

        val shortCountdown = if (data.countdownStr.length >= 5) {
            data.countdownStr.substring(0, 5)
        } else {
            data.countdownStr
        }
        views.setTextViewText(R.id.widget_1x1_countdown, shortCountdown)

        views.setOnClickPendingIntent(R.id.widget_1x1_title, WidgetHelper.getPendingIntent(context))
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}

class PrayerWidgetProvider2x1 : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.example.ACTION_WIDGET_UPDATE_2X1") {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, PrayerWidgetProvider2x1::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            onUpdate(context, appWidgetManager, allWidgetIds)
        }
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val data = WidgetHelper.getWidgetPrayerData(context)
        val layoutRes = if (data.language == "ar") R.layout.widget_prayer_2x1_rtl else R.layout.widget_prayer_2x1
        val views = RemoteViews(context.packageName, layoutRes)

        val (widgetW, widgetH) = WidgetHelper.resolveWidgetSizeDp(context, appWidgetManager, appWidgetId, 160f, 80f)
        val innerH = (widgetH - 16f).coerceAtLeast(40f)
        val bentoW = ((widgetW - 24f) * (1.2f / 2.2f)).coerceAtLeast(60f)

        WidgetHelper.applyThemedSurface(
            views = views,
            viewId = R.id.widget_backplane,
            data = data,
            isBento = false,
            widthDp = widgetW,
            heightDp = widgetH,
            cornerRadiusDp = 22f
        )
        WidgetHelper.applyThemedSurface(
            views = views,
            viewId = R.id.widget_2x1_bento_bg,
            data = data,
            isBento = true,
            widthDp = bentoW,
            heightDp = innerH,
            cornerRadiusDp = 14f
        )

        val accent = WidgetHelper.accentColorArgb(data)
        views.setTextColor(R.id.widget_2x1_title, accent)
        views.setTextColor(R.id.widget_2x1_countdown, accent)

        if (data.language == "en") {
            views.setTextViewText(R.id.widget_2x1_title, "Salah")
            views.setTextViewText(R.id.widget_2x1_next_label, "Upcoming Adhan")
        } else {
            views.setTextViewText(R.id.widget_2x1_title, "صلاتي وأذكاري")
            views.setTextViewText(R.id.widget_2x1_next_label, "الأذان القادم")
        }

        views.setTextViewText(R.id.widget_2x1_name, data.nextNameLocal)
        views.setTextViewText(R.id.widget_2x1_countdown, data.countdownStr)
        views.setTextViewText(R.id.widget_2x1_hijri, data.hijriStr)

        views.setOnClickPendingIntent(R.id.widget_2x1_title, WidgetHelper.getPendingIntent(context))
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}

class PrayerWidgetProvider3x1 : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.example.ACTION_WIDGET_UPDATE_3X1") {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, PrayerWidgetProvider3x1::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            onUpdate(context, appWidgetManager, allWidgetIds)
        }
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val data = WidgetHelper.getWidgetPrayerData(context)
        val layoutRes = if (data.language == "ar") R.layout.widget_prayer_3x1_rtl else R.layout.widget_prayer_3x1
        val views = RemoteViews(context.packageName, layoutRes)

        val (widgetW, widgetH) = WidgetHelper.resolveWidgetSizeDp(context, appWidgetManager, appWidgetId, 240f, 80f)
        val innerH = (widgetH - 12f).coerceAtLeast(40f)

        WidgetHelper.applyThemedSurface(
            views = views,
            viewId = R.id.widget_backplane,
            data = data,
            isBento = false,
            widthDp = widgetW,
            heightDp = widgetH,
            cornerRadiusDp = 22f
        )
        WidgetHelper.applyThemedSurface(
            views = views,
            viewId = R.id.widget_3x1_bento_bg,
            data = data,
            isBento = true,
            widthDp = 80f,
            heightDp = innerH,
            cornerRadiusDp = 16f
        )

        val accent = WidgetHelper.accentColorArgb(data)
        views.setTextColor(R.id.widget_3x1_countdown, accent)

        if (data.language == "en") {
            views.setTextViewText(R.id.widget_3x1_lbl_fajr, "Fajr")
            views.setTextViewText(R.id.widget_3x1_lbl_dhuhr, "Dhuhr")
            views.setTextViewText(R.id.widget_3x1_lbl_asr, "Asr")
            views.setTextViewText(R.id.widget_3x1_lbl_maghrib, "Maghrib")
            views.setTextViewText(R.id.widget_3x1_lbl_isha, "Isha")
        } else {
            views.setTextViewText(R.id.widget_3x1_lbl_fajr, "فجر")
            views.setTextViewText(R.id.widget_3x1_lbl_dhuhr, "ظهر")
            views.setTextViewText(R.id.widget_3x1_lbl_asr, "عصر")
            views.setTextViewText(R.id.widget_3x1_lbl_maghrib, "مغرب")
            views.setTextViewText(R.id.widget_3x1_lbl_isha, "عشاء")
        }

        val formatter = SimpleDateFormat("hh:mm", Locale.forLanguageTag(data.language))
        views.setTextViewText(R.id.widget_3x1_time_fajr, formatter.format(data.times.fajr))
        views.setTextViewText(R.id.widget_3x1_time_dhuhr, formatter.format(data.times.dhuhr))
        views.setTextViewText(R.id.widget_3x1_time_asr, formatter.format(data.times.asr))
        views.setTextViewText(R.id.widget_3x1_time_maghrib, formatter.format(data.times.maghrib))
        views.setTextViewText(R.id.widget_3x1_time_isha, formatter.format(data.times.isha))

        views.setTextViewText(R.id.widget_3x1_name, data.nextNameLocal)
        views.setTextViewText(R.id.widget_3x1_countdown, data.countdownStr)

        views.setOnClickPendingIntent(R.id.widget_3x1_name, WidgetHelper.getPendingIntent(context))
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}

class PrayerWidgetProvider4x1 : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.example.ACTION_WIDGET_UPDATE_4X1") {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, PrayerWidgetProvider4x1::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            onUpdate(context, appWidgetManager, allWidgetIds)
        }
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val data = WidgetHelper.getWidgetPrayerData(context)
        val layoutRes = if (data.language == "ar") R.layout.widget_prayer_4x1_rtl else R.layout.widget_prayer_4x1
        val views = RemoteViews(context.packageName, layoutRes)

        val (widgetW, widgetH) = WidgetHelper.resolveWidgetSizeDp(context, appWidgetManager, appWidgetId, 300f, 80f)
        val innerH = (widgetH - 16f).coerceAtLeast(40f)

        WidgetHelper.applyThemedSurface(
            views = views,
            viewId = R.id.widget_backplane,
            data = data,
            isBento = false,
            widthDp = widgetW,
            heightDp = widgetH,
            cornerRadiusDp = 22f
        )
        WidgetHelper.applyThemedSurface(
            views = views,
            viewId = R.id.widget_4x1_bento_bg,
            data = data,
            isBento = true,
            widthDp = 95f,
            heightDp = innerH,
            cornerRadiusDp = 14f
        )

        val accent = WidgetHelper.accentColorArgb(data)
        views.setTextColor(R.id.widget_4x1_countdown, accent)

        if (data.language == "en") {
            views.setTextViewText(R.id.widget_4x1_lbl_fajr, "Fajr")
            views.setTextViewText(R.id.widget_4x1_lbl_dhuhr, "Dhuhr")
            views.setTextViewText(R.id.widget_4x1_lbl_asr, "Asr")
            views.setTextViewText(R.id.widget_4x1_lbl_maghrib, "Maghrib")
            views.setTextViewText(R.id.widget_4x1_lbl_isha, "Isha")
        } else {
            views.setTextViewText(R.id.widget_4x1_lbl_fajr, "الفجر")
            views.setTextViewText(R.id.widget_4x1_lbl_dhuhr, "الظهر")
            views.setTextViewText(R.id.widget_4x1_lbl_asr, "العصر")
            views.setTextViewText(R.id.widget_4x1_lbl_maghrib, "المغرب")
            views.setTextViewText(R.id.widget_4x1_lbl_isha, "العشاء")
        }

        val formatter = SimpleDateFormat("hh:mm a", Locale.forLanguageTag(data.language))
        views.setTextViewText(R.id.widget_4x1_time_fajr, formatter.format(data.times.fajr))
        views.setTextViewText(R.id.widget_4x1_time_dhuhr, formatter.format(data.times.dhuhr))
        views.setTextViewText(R.id.widget_4x1_time_asr, formatter.format(data.times.asr))
        views.setTextViewText(R.id.widget_4x1_time_maghrib, formatter.format(data.times.maghrib))
        views.setTextViewText(R.id.widget_4x1_time_isha, formatter.format(data.times.isha))

        views.setTextViewText(R.id.widget_4x1_name, data.nextNameLocal)
        views.setTextViewText(R.id.widget_4x1_countdown, data.countdownStr)

        views.setOnClickPendingIntent(R.id.widget_4x1_name, WidgetHelper.getPendingIntent(context))
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}

class PrayerWidgetProvider5x1 : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.example.ACTION_WIDGET_UPDATE_5X1") {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, PrayerWidgetProvider5x1::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            onUpdate(context, appWidgetManager, allWidgetIds)
        }
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val data = WidgetHelper.getWidgetPrayerData(context)
        val layoutRes = if (data.language == "ar") R.layout.widget_prayer_5x1_rtl else R.layout.widget_prayer_5x1
        val views = RemoteViews(context.packageName, layoutRes)

        val (widgetW, widgetH) = WidgetHelper.resolveWidgetSizeDp(context, appWidgetManager, appWidgetId, 340f, 80f)
        WidgetHelper.applyThemedSurface(
            views = views,
            viewId = R.id.widget_backplane,
            data = data,
            isBento = false,
            widthDp = widgetW,
            heightDp = widgetH,
            cornerRadiusDp = 22f
        )
        WidgetHelper.applyThemedSurface(
            views = views,
            viewId = R.id.widget_5x1_bento_bg,
            data = data,
            isBento = true,
            widthDp = widgetW,
            heightDp = widgetH,
            cornerRadiusDp = 22f
        )

        val accent = WidgetHelper.accentColorArgb(data)
        views.setTextColor(R.id.widget_5x1_countdown, accent)
        if (data.themeStyle == AppThemeStyle.LIQUID_GLASS) {
            views.setInt(R.id.widget_5x1_icon, "setColorFilter", accent)
        } else {
            views.setInt(R.id.widget_5x1_icon, "setColorFilter", 0xFF38BDF8.toInt())
        }

        // Show Next Prayer Name
        if (data.language == "en") {
            views.setTextViewText(R.id.widget_5x1_name, "Upcoming: ${data.nextNameLocal}")
        } else {
            views.setTextViewText(R.id.widget_5x1_name, "الصلاة القادمة: ${data.nextNameLocal}")
        }

        // Show Area District Name
        views.setTextViewText(R.id.widget_5x1_subtitle, data.locationName)

        // Show Countdown with Negative sign (e.g., -01:15:20)
        val negCountdown = if (data.countdownStr != "--:--:--") {
            "-${data.countdownStr}"
        } else {
            "--:--:--"
        }
        views.setTextViewText(R.id.widget_5x1_countdown, negCountdown)

        // Click handlers to open Main App
        val pendingIntent = WidgetHelper.getPendingIntent(context)
        views.setOnClickPendingIntent(R.id.widget_backplane, pendingIntent)
        views.setOnClickPendingIntent(R.id.widget_5x1_bento_bg, pendingIntent)
        views.setOnClickPendingIntent(R.id.widget_5x1_name, pendingIntent)
        views.setOnClickPendingIntent(R.id.widget_5x1_subtitle, pendingIntent)
        views.setOnClickPendingIntent(R.id.widget_5x1_countdown, pendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
