package com.daydots.app

import android.content.Context
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.runner.RunWith

/** Home screens refuse widget layouts that use views not allowed in widgets. */
@RunWith(AndroidJUnit4::class)
class WidgetLayoutTest {
    @Test fun widgetLayoutsInflateAsRemoteViews() {
        val context: Context = ApplicationProvider.getApplicationContext()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val parent = FrameLayout(context)
            listOf(
                R.layout.widget_day_dots, R.layout.widget_row,
                R.layout.widget_day_dots_green, R.layout.widget_row_green,
            ).forEach { RemoteViews(context.packageName, it).apply(context, parent) }
        }
    }
}
