package com.daydots.app

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.activity.viewModels
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.daydots.app.core.ShelfLife
import com.daydots.app.core.ShelfList
import com.daydots.app.core.SampleShelfList
import com.daydots.app.data.PdfSheetReader
import com.daydots.app.data.ShelfListStore
import com.daydots.app.data.ShelfVisibilityStore
import com.daydots.app.ui.ImportState
import com.daydots.app.ui.ImportViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Imports a small made-up PDF, all the way from the file to the saved list, and edits by hand. */
@RunWith(AndroidJUnit4::class)
class ImportSheetTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val lists get() = ShelfListStore.get(context)
    private val hidden get() = ShelfVisibilityStore.get(context)

    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before @After fun startFresh() {
        lists.import(SampleShelfList.list)
        hidden.setAllShown(hidden.read(), true)
    }

    private fun pdf(draw: (put: (Float, Float, String) -> Unit) -> Unit): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(600, 800, 1).create())
        val paint = Paint().apply { textSize = 8f; textAlign = Paint.Align.CENTER }
        draw { x, y, text -> page.canvas.drawText(text, x, y, paint) }
        doc.finishPage(page)
        return File(context.cacheDir, "made-up.pdf").also { f -> f.outputStream().use(doc::writeTo); doc.close() }
    }

    private fun sheet() = pdf { put ->
        put(300f, 20f, "SUMMER FY30 SHELF LIFE"); put(300f, 40f, "CHILLED DISPLAY")
        put(100f, 80f, "PRODUCT"); put(300f, 75f, "MINIMUM SHELF LIFE DELIVERED TO STORE")
        put(300f, 86f, "(INCLUDES DISPLAY LIFE)"); put(500f, 80f, "SHELF LIFE ON DISPLAY / ONCE OPENED")
        put(300f, 105f, "DRINKS - CHILLED STORAGE - CHILLED OPENED")
        put(100f, 125f, "PLAIN MILK"); put(300f, 125f, "6 days"); put(500f, 125f, "4 days")
        put(100f, 145f, "MELON JUICE"); put(300f, 145f, "40 days"); put(500f, 145f, "5 days (keep cold)")
        put(100f, 165f, "PEARS"); put(300f, 165f, "Follow the pear guide")
    }

    private fun openEdit() {
        compose.onNodeWithTag("shelfButton").performClick()
        compose.onNodeWithTag("chooseButton").performClick()
    }

    private fun startImport(file: File) {
        val model: ImportViewModel by compose.activity.viewModels()
        compose.runOnUiThread { model.read(Uri.fromFile(file)) }
        compose.waitUntil(20_000) { model.state.value.let { it != null && it != ImportState.Reading } }
        compose.waitForIdle()
    }

    @Test fun importIsCheckedFixedSavedAndCanBeUndone() {
        assumeTrue(PdfSheetReader.supported)
        // Plain milk is hidden before the import, and should still be hidden after it.
        hidden.setShown(lists.read().items.single { it.name == "Plain milk" }.id, false)
        openEdit()
        startImport(sheet())

        compose.onNodeWithTag("importTitle").assertTextContains("Summer FY30")
        compose.onNodeWithTag("importSummary").assertTextContains("3 items", substring = true)
        compose.onNodeWithTag("importSummary").assertTextContains("2 new, 1 with a different shelf life", substring = true)
        assertEquals("Nothing changes before Save", "Sample FY30", lists.read().title)

        // Fix the row it couldn't make sense of.
        val pears = "chilled-drinks-chilled-storage-chilled-opened-|pears"
        compose.onNodeWithTag("importRow_$pears").performClick()
        compose.onNodeWithTag("openedValue").performScrollTo().performTextReplacement("Use your eyes")
        compose.onNodeWithTag("itemSave").performScrollTo().performClick()
        compose.onNodeWithTag("importSave").performClick()
        compose.waitForIdle()

        val saved = lists.read()
        assertEquals("Summer FY30", saved.title)
        assertEquals(listOf("Plain milk", "Melon juice", "Pears"), saved.items.map { it.name })
        assertEquals(ShelfLife.Days(4), saved.items[0].life)
        assertEquals("Keep cold", saved.items[1].note)
        assertEquals(ShelfLife.Other("Use your eyes"), saved.items[2].life)
        assertTrue(saved.items[0].id in hidden.read())
        assertTrue(saved.items[1].id !in hidden.read())

        // Saving goes back to the finished list; undo is under Edit.
        compose.onNodeWithTag("shelfTitle").assertTextContains("Summer FY30")
        compose.onNodeWithTag("chooseButton").performClick()
        compose.onNodeWithTag("undoImport").performClick()
        compose.waitForIdle()
        assertEquals(SampleShelfList.list, lists.read())
    }

    @Test fun startsEmptyAndOffersImport() {
        assumeTrue(PdfSheetReader.supported)
        lists.import(ShelfList.EMPTY)
        compose.onNodeWithTag("shelfButton").performClick()
        compose.onNodeWithTag("shelfStart").assertIsDisplayed()
        compose.onNodeWithTag("importButton").assertIsDisplayed()
        compose.onNodeWithTag("chooseButton").assertDoesNotExist()

        startImport(sheet())
        compose.onNodeWithTag("importSummary").assertTextContains("3 items.")
        compose.onNodeWithTag("importSave").performClick()
        compose.waitForIdle()
        assertEquals(3, lists.read().items.size)
        // There was no earlier list, so there is nothing to undo.
        compose.onNodeWithTag("chooseButton").performClick()
        compose.onNodeWithTag("undoImport").assertDoesNotExist()
    }

    @Test fun otherPdfChangesNothing() {
        assumeTrue(PdfSheetReader.supported)
        openEdit()
        startImport(pdf { put -> put(300f, 100f, "Just a letter about nothing") })
        compose.onNodeWithTag("importFailed").assertIsDisplayed()
        compose.onNodeWithTag("importCancel").performClick()
        assertEquals(SampleShelfList.list, lists.read())

        startImport(File(context.cacheDir, "broken.pdf").apply { writeText("not a pdf") })
        compose.onNodeWithTag("importFailed").assertIsDisplayed()
        assertEquals(SampleShelfList.list, lists.read())
    }

    @Test fun addEditAndDeleteByHand() {
        openEdit()
        compose.onNodeWithTag("addItem").performClick()
        compose.onNodeWithTag("itemSave").performScrollTo().performClick()
        compose.onNodeWithTag("itemError").assertTextContains("Enter a name.")
        compose.onNodeWithTag("itemName").performScrollTo().performTextReplacement("Test cake")
        compose.onNodeWithTag("openedValue").performScrollTo().performTextReplacement("3")
        compose.onNodeWithTag("deliveredValue").performScrollTo().performTextReplacement("9")
        compose.onNodeWithTag("itemSave").performScrollTo().performClick()
        compose.waitForIdle()
        val added = lists.read().items.single { it.name == "Test cake" }
        assertEquals(ShelfLife.Days(3), added.life)
        assertEquals(ShelfLife.Days(9), added.delivered)

        fun open() {
            compose.onNodeWithTag("shelfList").performScrollToNode(hasTestTag("shelfRow_${added.id}"))
            compose.onNodeWithTag("shelfRow_${added.id}").performClick()
        }
        open()
        compose.onNodeWithTag("openedKind").performScrollTo().performClick()
        compose.onNodeWithTag("openedKind_HOURS").performClick()
        compose.onNodeWithTag("itemSave").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(ShelfLife.Hours(3), lists.read().items.single { it.id == added.id }.life)

        open()
        compose.onNodeWithTag("itemDelete").performScrollTo().performClick()
        assertTrue(lists.read().items.any { it.id == added.id })
        compose.onNodeWithTag("itemDelete").performClick()
        compose.waitForIdle()
        assertEquals(SampleShelfList.list, lists.read())
    }
}
