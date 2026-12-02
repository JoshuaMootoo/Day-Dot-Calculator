package com.daydots.app.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.daydots.app.R
import com.daydots.app.core.DayColours
import com.daydots.app.core.DayDots
import com.daydots.app.data.DayColourStore
import com.daydots.app.data.AppTheme
import com.daydots.app.data.DayListStore
import com.daydots.app.ui.phoneNow
import java.time.DayOfWeek
import java.time.ZonedDateTime

/** Supplies the rows for the widget's scrollable list. */
class DayDotsWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val theme = AppTheme.entries.firstOrNull { it.name == intent.getStringExtra(DayDotsWidget.EXTRA_THEME) }
            ?: AppTheme.CREAM
        return DayRowsFactory(applicationContext, theme)
    }
}

class DayRowsFactory(
    private val context: Context,
    theme: AppTheme = AppTheme.CREAM,
) : RemoteViewsService.RemoteViewsFactory {
    private var days: List<Int> = emptyList()
    private var now: ZonedDateTime = ZonedDateTime.now()
    private var colours: Map<DayOfWeek, Int> = DayColours.DEFAULTS
    private val rowLayout: Int = when (theme) {
        AppTheme.CREAM -> R.layout.widget_row
        AppTheme.GREEN -> R.layout.widget_row_green
    }

    override fun onCreate() = onDataSetChanged()

    override fun onDataSetChanged() {
        days = DayListStore.get(context).read()
        now = phoneNow()
        colours = DayColourStore.get(context).read()
    }

    override fun getCount() = days.size

    /** The texts shown in one row, exposed for tests. */
    fun rowText(position: Int): Pair<String, String> {
        val d = days[position]
        return "$d" to DayDots.formatWeekdayDate(DayDots.useByDate(now, d))
    }

    /** The sticker colour behind a row's use-by date, exposed for tests. */
    fun rowColour(position: Int): Int = DayColours.colourFor(DayDots.useByDate(now, days[position]), colours)

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, rowLayout)
        if (position !in days.indices) return views
        val (left, right) = rowText(position)
        views.setTextViewText(R.id.row_days, left)
        views.setTextViewText(R.id.row_date, right)
        // Colour the use-by date like that day's sticker, with readable text on top.
        val sticker = rowColour(position)
        views.setInt(R.id.row_date, "setBackgroundColor", sticker)
        views.setTextColor(R.id.row_date, DayColours.textOn(sticker))
        views.setOnClickFillInIntent(R.id.row_root, Intent())
        return views
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount() = 1
    override fun getItemId(position: Int) = days.getOrElse(position) { position }.toLong()
    override fun hasStableIds() = true
    override fun onDestroy() {}
}
