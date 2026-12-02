package com.daydots.app

import android.content.Context
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.daydots.app.data.AppTheme
import com.daydots.app.data.ThemeStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeSettingsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val themes get() = ThemeStore.get(context)

    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @After fun reset() {
        themes.setApp(AppTheme.CREAM)
        themes.setWidget(AppTheme.CREAM)
    }

    @Test fun appAndWidgetThemesArePickedSeparatelyAndSaved() {
        compose.onNodeWithTag("settingsButton").performClick()
        compose.onNodeWithTag("appTheme_CREAM").assertIsSelected()

        compose.onNodeWithTag("appTheme_GREEN").performClick()
        compose.waitForIdle()
        assertEquals(AppTheme.GREEN, themes.appTheme.value)
        assertEquals(AppTheme.CREAM, themes.readWidget()) // widget unchanged

        compose.onNodeWithTag("widgetTheme_GREEN").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(AppTheme.GREEN, themes.readWidget())

        // Saved on disk, as a fresh app start would read it.
        val raw = context.getSharedPreferences("day_dots", Context.MODE_PRIVATE)
        assertEquals("GREEN", raw.getString("theme_app", null))
        assertEquals("GREEN", raw.getString("theme_widget", null))

        compose.onNodeWithTag("settingsBack").performClick()
        compose.onNodeWithTag("addButton").assertExists()
    }
}
