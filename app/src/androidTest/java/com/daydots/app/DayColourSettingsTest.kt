package com.daydots.app

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.daydots.app.core.DayColours
import com.daydots.app.core.DayDots
import com.daydots.app.data.DayColourStore
import com.daydots.app.data.DayListStore
import com.daydots.app.ui.phoneNow
import com.daydots.app.widget.DayRowsFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek

@RunWith(AndroidJUnit4::class)
class DayColourSettingsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val colours get() = DayColourStore.get(context)
    private val purple = 0xFF8E44AD.toInt()

    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @After fun reset() = colours.resetToDefaults()

    @Test fun dayColourIsPickedInSettingsSavedAndReset() {
        compose.onNodeWithTag("settingsButton").performClick()
        compose.onNodeWithTag("dayColour_WEDNESDAY").performScrollTo().performClick()
        compose.onNodeWithTag("colourChoice_%08X".format(purple)).performClick()
        compose.waitForIdle()
        assertEquals(purple, colours.colours.value[DayOfWeek.WEDNESDAY])
        val raw = context.getSharedPreferences("day_dots", Context.MODE_PRIVATE)
        assertEquals("#8E44AD", raw.getString("day_colour_WEDNESDAY", null))

        compose.onNodeWithTag("resetDayColours").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(DayColours.DEFAULTS, colours.colours.value)
        compose.onNodeWithTag("settingsBack").performClick()
    }

    @Test fun widgetRowsUseTheDayColours() {
        val store = DayListStore.get(context)
        store.read().forEach { store.delete(it) }
        store.add(1)
        colours.set(DayDots.useByDate(phoneNow(), 1).dayOfWeek, purple)
        val factory = DayRowsFactory(context).apply { onCreate() }
        assertEquals(purple, factory.rowColour(0))
        store.delete(1)
    }
}
