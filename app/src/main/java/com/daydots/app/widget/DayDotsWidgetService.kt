package com.daydots.app.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.daydots.app.R
import com.daydots.app.core.DayDots
import com.daydots.app.data.AppTheme
import com.daydots.app.data.DayListStore
import com.daydots.app.ui.phoneNow
import java.time.LocalDate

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
    private var today: LocalDate = LocalDate.now()
    private val rowLayout: Int = when (theme) {
        AppTheme.CREAM -> R.layout.widget_row
        AppTheme.GREEN -> R.layout.widget_row_green
    }

    override fun onCreate() = onDataSetChanged()

    override fun onDataSetChanged() {
        days = DayListStore.get(context).read()
        today = phoneNow().toLocalDate()
    }

    override fun getCount() = days.size

    /** The texts shown in one row, exposed for tests. */
    fun rowText(position: Int): Pair<String, String> {
        val d = days[position]
        return "$d" to DayDots.formatDayMonth(DayDots.useByDate(today, d))
    }

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, rowLayout)
        if (position !in days.indices) return views
        val (left, right) = rowText(position)
        views.setTextViewText(R.id.row_days, left)
        views.setTextViewText(R.id.row_date, right)
        views.setOnClickFillInIntent(R.id.row_root, Intent())
        return views
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount() = 1
    override fun getItemId(position: Int) = days.getOrElse(position) { position }.toLong()
    override fun hasStableIds() = true
    override fun onDestroy() {}
}
