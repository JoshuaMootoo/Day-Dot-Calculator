package com.daydots.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.daydots.app.core.DayDots
import com.daydots.app.core.DayListCodec
import com.daydots.app.data.DayListStore
import com.daydots.app.ui.phoneNow
import com.daydots.app.widget.DayRowsFactory
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DayDotsDeviceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val store get() = DayListStore.get(context)

    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before fun clear() {
        store.read().forEach { store.delete(it) }
        compose.waitForIdle()
    }

    private fun addDays(text: String) {
        compose.onNodeWithTag("addButton").performClick()
        compose.onNodeWithTag("daysField").performTextReplacement(text)
        compose.onNodeWithTag("addConfirm").performClick()
        compose.waitForIdle()
    }

    @Test fun addValidateEditDeleteAndWidgetMatches() {
        addDays("1"); addDays("7"); addDays("30")
        assertEquals(listOf(1, 7, 30), store.read())

        val now = phoneNow()
        compose.onNodeWithTag("date_7").assertTextEquals(DayDots.formatWeekdayDate(DayDots.useByDate(now, 7)))
        compose.onNodeWithTag("date_1").assertTextEquals(DayDots.formatWeekdayDate(DayDots.useByDate(now, 1)))

        // Invalid input is explained and nothing is added.
        compose.onNodeWithTag("addButton").performClick()
        compose.onNodeWithTag("daysField").performTextInput("7")
        compose.onNodeWithTag("addConfirm").performClick()
        compose.onNodeWithText("7 days are already in the list.").assertIsDisplayed()
        compose.onNodeWithTag("daysField").performTextReplacement("0")
        compose.onNodeWithTag("addConfirm").performClick()
        compose.onNodeWithText("Enter a number from 1 to 365.").assertIsDisplayed()
        compose.onNodeWithTag("daysField").performTextReplacement("400")
        compose.onNodeWithTag("addConfirm").performClick()
        compose.onNodeWithText("Enter a number from 1 to 365.").assertIsDisplayed()
        compose.onNodeWithTag("addCancel").performClick()
        assertEquals(listOf(1, 7, 30), store.read())

        // Edit mode: + hidden, delete needs confirmation.
        compose.onNodeWithTag("editButton").performClick()
        compose.onNodeWithTag("addButton").assertDoesNotExist()
        compose.onNodeWithContentDescription("Drag 7").assertIsDisplayed()
        compose.onNodeWithContentDescription("Delete 7").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(listOf(1, 7, 30), store.read())
        compose.onNodeWithContentDescription("Delete 7").performClick()
        compose.onNodeWithTag("confirmDelete").performClick()
        compose.waitForIdle()
        assertEquals(listOf(1, 30), store.read())

        // Reorder (the same call the drag handle makes) and check it was saved.
        store.move(30, 1)
        assertEquals(listOf(30, 1), store.read())
        compose.onNodeWithTag("editButton").performClick()
        compose.onNodeWithTag("addButton").assertIsDisplayed()

        // Saved on disk, exactly as a fresh app start would read it.
        val raw = context.getSharedPreferences(DayListStore.PREFS_NAME, Context.MODE_PRIVATE).getString("days", null)
        assertEquals(listOf(30, 1), DayListCodec.decode(raw))

        // The widget reads the same list, order and dates.
        val factory = DayRowsFactory(context).apply { onCreate() }
        assertEquals(2, factory.count)
        assertEquals("30" to DayDots.formatWeekdayDate(DayDots.useByDate(now, 30)), factory.rowText(0))
        assertEquals("1" to DayDots.formatWeekdayDate(DayDots.useByDate(now, 1)), factory.rowText(1))
    }
}
