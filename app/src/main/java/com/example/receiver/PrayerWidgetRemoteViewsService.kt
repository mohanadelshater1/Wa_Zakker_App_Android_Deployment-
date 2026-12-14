package com.example.receiver

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * RemoteViewsService backing the touch-scrollable upcoming prayer times list inside the 3x2 widget.
 */
class PrayerWidgetRemoteViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        return UpcomingPrayerRemoteViewsFactory(applicationContext, appWidgetId)
    }
}

private class UpcomingPrayerRemoteViewsFactory(
    private val context: Context,
    private val appWidgetId: Int
) : RemoteViewsService.RemoteViewsFactory {

    private var slots: List<UpcomingPrayerSlot> = emptyList()
    private var language: String = "ar"
    private var accentArgb: Int = 0xFF38BDF8.toInt()
    private var selectedSlideIndex: Int = 0

    override fun onCreate() {
        loadData()
    }

    override fun onDataSetChanged() {
        loadData()
    }

    private fun loadData() {
        try {
            val data = WidgetHelper.getWidgetPrayerData(context)
            language = data.language
            accentArgb = WidgetHelper.accentColorArgb(data)
            slots = WidgetUpcomingHelper.computeUpcomingSchedule(
                timesToday = data.times,
                timesTomorrow = data.timesTomorrow,
                now = Date(),
                language = data.language
            )
            selectedSlideIndex = WidgetUpcomingHelper.getSlideIndex(context, appWidgetId, slots.size)
        } catch (_: Exception) {
            slots = emptyList()
        }
    }

    override fun onDestroy() {
        slots = emptyList()
    }

    override fun getCount(): Int = slots.size

    override fun getViewAt(position: Int): RemoteViews? {
        if (position < 0 || position >= slots.size) return null
        val slot = slots[position]
        val layoutRes = if (language == "ar") {
            R.layout.widget_prayer_list_item_rtl
        } else {
            R.layout.widget_prayer_list_item
        }
        val rv = RemoteViews(context.packageName, layoutRes)

        val formatter = SimpleDateFormat("h:mm a", Locale.forLanguageTag(language))
        val tomorrowSuffix = if (slot.isTomorrow) {
            if (language == "en") " (Tomorrow)" else " (غداً)"
        } else {
            ""
        }
        val nextTag = if (slot.isImmediateNext) {
            if (language == "en") " • Next" else " • القادمة"
        } else {
            ""
        }

        rv.setTextViewText(R.id.widget_list_item_name, "${slot.nameLocal}$tomorrowSuffix$nextTag")
        rv.setTextViewText(R.id.widget_list_item_time, formatter.format(slot.time))

        val isFocused = (position == selectedSlideIndex)
        if (isFocused) {
            rv.setViewVisibility(R.id.widget_list_item_bg, View.VISIBLE)
            rv.setViewVisibility(R.id.widget_list_item_dot, View.VISIBLE)
            rv.setTextColor(R.id.widget_list_item_dot, accentArgb)
            rv.setTextColor(R.id.widget_list_item_name, accentArgb)
            rv.setTextColor(R.id.widget_list_item_time, 0xFFFFFFFF.toInt())
        } else {
            rv.setViewVisibility(R.id.widget_list_item_bg, View.GONE)
            rv.setViewVisibility(R.id.widget_list_item_dot, View.GONE)
            rv.setTextColor(R.id.widget_list_item_name, 0xFFE2E8F0.toInt())
            rv.setTextColor(R.id.widget_list_item_time, 0xFFCBD5E1.toInt())
        }

        // Fill-in intent to select this prayer in the 3x2 Hero Slider when tapped
        val fillInIntent = Intent().apply {
            putExtra(PrayerWidgetProvider.EXTRA_SLIDE_INDEX, position)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        rv.setOnClickFillInIntent(R.id.widget_list_item_root, fillInIntent)

        return rv
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 2

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = true
}
