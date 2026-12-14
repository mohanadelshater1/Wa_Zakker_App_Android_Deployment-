package com.example.receiver

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.R
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Second 5x1 Widget variant: displays all 5 daily prayers as vertical columns
 * (name stacked above time) across a 5x1 bar, placing a geometrically symmetrical
 * luminous themed highlight box strictly around the upcoming/next prayer.
 */
class PrayerWidgetProvider5x1Schedule : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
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
            lastRenderFingerprint.remove(id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, PrayerWidgetProvider5x1Schedule::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            for (appWidgetId in allWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId, forceFullUpdate = false)
            }
        }
    }

    companion object {
        const val ACTION_UPDATE = "com.example.ACTION_WIDGET_UPDATE_5X1_SCHEDULE"

        private val lastRenderFingerprint = ConcurrentHashMap<Int, String>()

        private val highlightViewIds = intArrayOf(
            R.id.widget_5x1_sched_hl_fajr,
            R.id.widget_5x1_sched_hl_dhuhr,
            R.id.widget_5x1_sched_hl_asr,
            R.id.widget_5x1_sched_hl_maghrib,
            R.id.widget_5x1_sched_hl_isha
        )

        private val labelViewIds = intArrayOf(
            R.id.widget_5x1_sched_lbl_fajr,
            R.id.widget_5x1_sched_lbl_dhuhr,
            R.id.widget_5x1_sched_lbl_asr,
            R.id.widget_5x1_sched_lbl_maghrib,
            R.id.widget_5x1_sched_lbl_isha
        )

        private val timeViewIds = intArrayOf(
            R.id.widget_5x1_sched_time_fajr,
            R.id.widget_5x1_sched_time_dhuhr,
            R.id.widget_5x1_sched_time_asr,
            R.id.widget_5x1_sched_time_maghrib,
            R.id.widget_5x1_sched_time_isha
        )

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            forceFullUpdate: Boolean = true
        ) {
            val data = WidgetHelper.getWidgetPrayerData(context)
            val (widgetW, widgetH) = WidgetHelper.resolveWidgetSizeDp(
                context = context,
                appWidgetManager = appWidgetManager,
                appWidgetId = appWidgetId,
                defaultWidthDp = 340f,
                defaultHeightDp = 76f
            )

            val fingerprint = buildString {
                append(data.language).append('|')
                append(data.themeStyle.name).append('|')
                append(data.palette.name).append('|')
                append(data.transparency).append('|')
                append(data.nextPrayerIndex).append('|')
                append(data.isNextTomorrowFajr).append('|')
                append(data.times.fajr.time).append('|')
                append(data.timesTomorrow.fajr.time).append('|')
                append(widgetW.toInt()).append('x').append(widgetH.toInt())
            }
            if (!forceFullUpdate && lastRenderFingerprint[appWidgetId] == fingerprint) {
                return
            }
            lastRenderFingerprint[appWidgetId] = fingerprint

            val layoutRes = if (data.language == "ar") {
                R.layout.widget_prayer_5x1_schedule_rtl
            } else {
                R.layout.widget_prayer_5x1_schedule
            }
            val views = RemoteViews(context.packageName, layoutRes)

            // Backplane styled with active theme & transparency at exact widget aspect ratio
            WidgetHelper.applyThemedSurface(
                views = views,
                viewId = R.id.widget_backplane,
                data = data,
                isBento = false,
                widthDp = widgetW,
                heightDp = widgetH,
                cornerRadiusDp = 22f
            )

            val accent = WidgetHelper.accentColorArgb(data)
            val nextIdx = data.nextPrayerIndex.coerceIn(0, 4)

            // Format times compactly so each vertical tile fits cleanly across 5x1
            val formatter = SimpleDateFormat("h:mm a", Locale.forLanguageTag(data.language))
            val prayerDates = if (data.isNextTomorrowFajr) {
                listOf(
                    data.timesTomorrow.fajr,
                    data.times.dhuhr,
                    data.times.asr,
                    data.times.maghrib,
                    data.times.isha
                )
            } else {
                listOf(
                    data.times.fajr,
                    data.times.dhuhr,
                    data.times.asr,
                    data.times.maghrib,
                    data.times.isha
                )
            }

            // Exact tile dimensions inside 6dp outer padding and 2dp horizontal margins per tile
            val tileWidthDp = ((widgetW - 12f - 20f) / 5f).coerceAtLeast(44f)
            val tileHeightDp = (widgetH - 12f).coerceAtLeast(44f)

            val highlightBitmap = WidgetUpcomingHelper.createHighlightBoxBitmap(
                themeStyle = data.themeStyle,
                palette = data.palette,
                widthDp = tileWidthDp,
                heightDp = tileHeightDp,
                cornerRadiusDp = 16f
            )

            for (i in 0..4) {
                views.setTextViewText(labelViewIds[i], WidgetUpcomingHelper.prayerName(i, data.language))
                views.setTextViewText(timeViewIds[i], formatter.format(prayerDates[i]))

                val isUpcoming = (i == nextIdx)
                if (isUpcoming) {
                    views.setViewVisibility(highlightViewIds[i], View.VISIBLE)
                    views.setImageViewBitmap(highlightViewIds[i], highlightBitmap)
                    views.setTextColor(labelViewIds[i], accent)
                    views.setTextColor(timeViewIds[i], 0xFFFFFFFF.toInt())
                } else {
                    views.setViewVisibility(highlightViewIds[i], View.GONE)
                    val isPassed = !data.isNextTomorrowFajr && i < nextIdx
                    views.setTextColor(labelViewIds[i], if (isPassed) 0xFF7B8BA3.toInt() else 0xFFCBD5E1.toInt())
                    views.setTextColor(timeViewIds[i], if (isPassed) 0xFF94A3B8.toInt() else 0xFFE2E8F0.toInt())
                }
            }

            val pendingIntent = WidgetHelper.getPendingIntent(context)
            views.setOnClickPendingIntent(R.id.widget_5x1_sched_root, pendingIntent)
            views.setOnClickPendingIntent(R.id.widget_backplane, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
