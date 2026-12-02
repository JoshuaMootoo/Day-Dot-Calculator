package com.daydots.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.daydots.app.core.DayDots
import com.daydots.app.data.DayListStore
import com.daydots.app.ui.phoneNow
import com.daydots.app.widget.DayRowsFactory
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Two-step check that the list survives the app being fully stopped.
 * Run with -e phase seed, force-stop the app, then run with -e phase verify.
 * Skipped in normal test runs.
 */
@RunWith(AndroidJUnit4::class)
class RestartPersistenceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val phase = InstrumentationRegistry.getArguments().getString("phase")

    @Test fun seed() {
        assumeTrue(phase == "seed")
        val store = DayListStore.get(context)
        store.read().forEach { store.delete(it) }
        listOf(3, 14, 1, 90, 7).forEach { store.add(it) }
        store.move(7, 3)      // drag 7 to the top
        store.delete(90)      // delete one
        assertEquals(listOf(7, 3, 14, 1), store.read())
    }

    @Test fun verify() {
        assumeTrue(phase == "verify")
        assertEquals(listOf(7, 3, 14, 1), DayListStore.get(context).read())
        val now = phoneNow()
        val factory = DayRowsFactory(context).apply { onCreate() }
        assertEquals(4, factory.count)
        assertEquals("7" to DayDots.formatWeekdayDate(DayDots.useByDate(now, 7)), factory.rowText(0))
        assertEquals("1" to DayDots.formatWeekdayDate(DayDots.useByDate(now, 1)), factory.rowText(3))
    }
}
