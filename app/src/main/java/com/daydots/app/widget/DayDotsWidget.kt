package com.daydots.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import com.daydots.app.MainActivity
import com.daydots.app.R
import com.daydots.app.core.DayDots
import com.daydots.app.data.AppTheme
import com.daydots.app.data.DayListStore
import com.daydots.app.ui.phoneNow

/**
 * The home screen widgets. Shows the same list as the app, read-only.
 * There are two in the widget list, one per theme, so the look is chosen when
 * the widget is added.
 */
open class BaseDayDotsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        DayDotsWidget.refreshAll(context)
    }

    override fun onEnabled(context: Context) = DayDotsWidget.refreshAll(context)

    // Only stops the midnight alarm once no Day Dots widget of either kind is left.
    override fun onDisabled(context: Context) = DayDotsWidget.refreshAll(context)
}

/** "Day Dots Cream" in the widget list. (Name kept so widgets already placed keep working.) */
class DayDotsWidgetProvider : BaseDayDotsWidgetProvider()

/** "Day Dots Green" in the widget list. */
class DayDotsGreenWidgetProvider : BaseDayDotsWidgetProvider()

/**
 * Wakes the widget after midnight, a restart, an app update, or a clock /
 * time zone change, so the use-by dates are recalculated.
 */
class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        DayDotsWidget.refreshAll(context)
    }
}

object DayDotsWidget {
    const val ACTION_MIDNIGHT = "com.daydots.app.action.MIDNIGHT_REFRESH"

    const val EXTRA_THEME = "com.daydots.app.extra.THEME"

    /** Which theme each kind of widget uses. */
    private val providers = listOf(
        DayDotsWidgetProvider::class.java to AppTheme.CREAM,
        DayDotsGreenWidgetProvider::class.java to AppTheme.GREEN,
    )

    /** Redraw every Day Dots widget and set the alarm for the next midnight. */
    fun refreshAll(context: Context) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        var any = false
        for ((provider, theme) in providers) {
            val ids = manager.getAppWidgetIds(ComponentName(app, provider))
            if (ids.isEmpty()) continue
            any = true
            for (id in ids) manager.updateAppWidget(id, buildViews(app, id, theme))
            @Suppress("DEPRECATION")
            manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list)
        }
        if (any) scheduleMidnight(app) else cancelMidnight(app)
    }

    private fun buildViews(context: Context, widgetId: Int, theme: AppTheme): RemoteViews {
        val layout = when (theme) {
            AppTheme.CREAM -> R.layout.widget_day_dots
            AppTheme.GREEN -> R.layout.widget_day_dots_green
        }
        val views = RemoteViews(context.packageName, layout)

        val serviceIntent = Intent(context, DayDotsWidgetService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            putExtra(EXTRA_THEME, theme.name)
            data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
        }
        @Suppress("DEPRECATION")
        views.setRemoteAdapter(R.id.widget_list, serviceIntent)
        views.setEmptyView(R.id.widget_list, R.id.widget_empty)

        // Tapping anywhere opens the app.
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val openPending = PendingIntent.getActivity(
            context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, openPending)
        views.setOnClickPendingIntent(R.id.widget_header, openPending)
        views.setOnClickPendingIntent(R.id.widget_empty, openPending)
        // Rows in a list need a "template" that each row fills in.
        val templateFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
        views.setPendingIntentTemplate(
            R.id.widget_list, PendingIntent.getActivity(context, 1, open, templateFlags),
        )
        return views
    }

    private fun midnightIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, WidgetRefreshReceiver::class.java).setAction(ACTION_MIDNIGHT),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /**
     * The next moment any row's use-by date changes (usually midnight, but an
     * hour either side near a clock change), plus a couple of seconds.
     */
    fun nextRefreshMillis(context: Context): Long =
        DayDots.nextDateChange(phoneNow(), DayListStore.get(context).read())
            .plusSeconds(2).toEpochMilli()

    fun scheduleMidnight(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val at = nextRefreshMillis(context)
        val pending = midnightIntent(context)
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        try {
            if (exactAllowed) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            } else {
                // Without exact-alarm permission Android may run this a little late.
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            }
        } catch (e: SecurityException) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    fun cancelMidnight(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(midnightIntent(context))
    }
}
