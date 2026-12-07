package com.daydots.app

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextClock
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Home screens refuse widget layouts that use views not allowed in widgets. */
@RunWith(AndroidJUnit4::class)
class WidgetLayoutTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun inflate(layout: Int): View {
        var view: View? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            view = RemoteViews(context.packageName, layout).apply(context, FrameLayout(context))
        }
        return view!!
    }

    @Test fun widgetLayoutsInflateAsRemoteViews() {
        listOf(
            R.layout.widget_day_dots, R.layout.widget_row,
            R.layout.widget_day_dots_green, R.layout.widget_row_green,
        ).forEach { inflate(it) }
    }

    @Test fun bothWidgetsShowLiveDateAndTimeAtTheTop() {
        listOf(R.layout.widget_day_dots, R.layout.widget_day_dots_green).forEach { layout ->
            val root = inflate(layout)
            val date = root.findViewById<TextClock>(R.id.widget_clock_date)
            val time = root.findViewById<TextClock>(R.id.widget_clock_time)
            assertEquals("EEE dd/MM", date.format12Hour.toString())
            assertEquals("EEE dd/MM", date.format24Hour.toString())
            assertEquals("h:mm a", time.format12Hour.toString())
            assertEquals("h:mm a", time.format24Hour.toString())
        }
    }
}
