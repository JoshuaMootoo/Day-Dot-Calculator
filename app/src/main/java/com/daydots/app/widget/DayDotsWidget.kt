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
import com.daydots.app.data.AppTheme
import com.daydots.app.data.ThemeStore
import com.daydots.app.ui.phoneNow

/** The home screen widget. Shows the same list as the app, read-only. */
class DayDotsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        DayDotsWidget.refreshAll(context)
    }

    override fun onEnabled(context: Context) = DayDotsWidget.refreshAll(context)

    override fun onDisabled(context: Context) = DayDotsWidget.cancelMidnight(context)
}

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

    private fun ids(context: Context): IntArray =
        AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, DayDotsWidgetProvider::class.java))

    /** Redraw every Day Dots widget and set the alarm for the next midnight. */
    fun refreshAll(context: Context) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val ids = ids(app)
        if (ids.isEmpty()) {
            cancelMidnight(app)
            return
        }
        for (id in ids) manager.updateAppWidget(id, buildViews(app, id))
        @Suppress("DEPRECATION")
        manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list)
        scheduleMidnight(app)
    }

    private fun buildViews(context: Context, widgetId: Int): RemoteViews {
        val layout = when (ThemeStore.get(context).readWidget()) {
            AppTheme.CREAM -> R.layout.widget_day_dots
            AppTheme.GREEN -> R.layout.widget_day_dots_green
        }
        val views = RemoteViews(context.packageName, layout)

        val serviceIntent = Intent(context, DayDotsWidgetService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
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

    /** Next local midnight (plus a couple of seconds), using the phone's time zone. */
    fun nextMidnightMillis(): Long {
        val now = phoneNow()
        return now.toLocalDate().plusDays(1).atStartOfDay(now.zone).plusSeconds(2).toInstant().toEpochMilli()
    }

    fun scheduleMidnight(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val at = nextMidnightMillis()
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
