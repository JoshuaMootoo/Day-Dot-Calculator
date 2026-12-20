package com.daydots.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.daydots.app.core.SampleShelfList
import com.daydots.app.data.ShelfListStore
import com.daydots.app.data.ShelfVisibilityStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShelfLifeScreenTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val store get() = ShelfVisibilityStore.get(context)
    private val milk = SampleShelfList.list.items.single { it.name == "Plain milk" }

    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before @After fun startFresh() {
        ShelfListStore.get(context).import(SampleShelfList.list)
        store.setAllShown(store.read(), true)
    }

    @Test fun switchSwapsBetweenOnceOpenedAndDelivered() {
        compose.onNodeWithTag("shelfButton").performClick()
        compose.onNodeWithTag("shelfList").performScrollToNode(hasTestTag("shelfRow_${milk.id}"))
        compose.onNodeWithTag("shelfUseBy_${milk.id}").assertIsDisplayed()
        compose.onNodeWithTag("shelfDelivered_${milk.id}").assertDoesNotExist()

        compose.onNodeWithTag("modeDelivered").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("shelfDelivered_${milk.id}").assertIsDisplayed()
        compose.onNodeWithTag("shelfUseBy_${milk.id}").assertDoesNotExist()

        compose.onNodeWithTag("modeOpened").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("shelfUseBy_${milk.id}").assertIsDisplayed()

        // Leaving and coming back always opens on "Once opened".
        compose.onNodeWithTag("modeDelivered").performClick()
        compose.onNodeWithTag("shelfBack").performClick()
        compose.onNodeWithTag("shelfButton").performClick()
        compose.onNodeWithTag("shelfList").performScrollToNode(hasTestTag("shelfRow_${milk.id}"))
        compose.onNodeWithTag("shelfUseBy_${milk.id}").assertIsDisplayed()
    }

    @Test fun choosingHidesAndShowsItemsAndIsSaved() {
        compose.onNodeWithTag("shelfButton").performClick()
        compose.onNodeWithTag("shelfList").performScrollToNode(hasTestTag("shelfRow_${milk.id}"))
        compose.onNodeWithTag("shelfRow_${milk.id}").assertIsDisplayed()

        // Hide plain milk.
        compose.onNodeWithTag("chooseButton").performClick()
        compose.onNodeWithTag("shelfList").performScrollToNode(hasTestTag("shelfCheck_${milk.id}"))
        compose.onNodeWithTag("shelfCheck_${milk.id}").performClick()
        compose.onNodeWithTag("chooseButton").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("shelfRow_${milk.id}").assertDoesNotExist()

        // Saved, as a fresh start would read it.
        val raw = context.getSharedPreferences("day_dots", Context.MODE_PRIVATE).getStringSet("shelf_hidden", null)
        assertEquals(setOf(milk.id), raw)

        // Hide all shows the empty message; show all brings everything back.
        compose.onNodeWithTag("chooseButton").performClick()
        compose.onNodeWithTag("hideAll").performClick()
        compose.onNodeWithTag("chooseButton").performClick()
        compose.onNodeWithTag("shelfEmpty").assertIsDisplayed()
        compose.onNodeWithTag("chooseButton").performClick()
        compose.onNodeWithTag("showAll").performClick()
        compose.onNodeWithTag("chooseButton").performClick()
        assertTrue(store.read().isEmpty())

        compose.onNodeWithTag("shelfBack").performClick()
        compose.onNodeWithTag("editButton").assertIsDisplayed()
    }

    @Test fun selectSeveralAndDeleteThemAtOnce() {
        val lists = ShelfListStore.get(context)
        val cakes = SampleShelfList.list.items.filter { it.section == "Ambient · Cakes" }
        compose.onNodeWithTag("shelfButton").performClick()
        compose.onNodeWithTag("chooseButton").performClick()
        compose.onNodeWithTag("selectToDelete").performClick()
        compose.onNodeWithTag("deleteSelected").assertIsNotEnabled()

        // Tick a whole section by its heading, plus one more item; untick one again.
        compose.onNodeWithTag("selectSection_Ambient · Cakes").performClick()
        compose.onNodeWithTag("shelfList").performScrollToNode(hasTestTag("selectCheck_${milk.id}"))
        compose.onNodeWithTag("selectCheck_${milk.id}").performClick()
        compose.onNodeWithTag("shelfList").performScrollToNode(hasTestTag("shelfRow_${cakes[0].id}"))
        compose.onNodeWithTag("shelfRow_${cakes[0].id}").performClick()
        compose.onNodeWithTag("deleteSelected").assertIsEnabled().performClick()

        // Cancelling the question deletes nothing.
        compose.onNodeWithTag("confirmDeleteSelected").assertIsDisplayed()
        compose.onNodeWithTag("cancelDeleteSelected").performClick()
        compose.onNodeWithTag("confirmDeleteSelected").assertDoesNotExist()
        assertEquals(SampleShelfList.list.items.size, lists.read().items.size)
        compose.onNodeWithTag("deleteSelected").performClick()
        compose.onNodeWithTag("confirmDeleteSelected").performClick()
        compose.waitForIdle()

        val left = lists.read().items.map { it.id }
        assertEquals(SampleShelfList.list.items.size - 3, left.size)
        assertTrue(cakes[0].id in left)
        assertTrue(cakes.drop(1).none { it.id in left } && milk.id !in left)
        // Back to the normal Edit screen afterwards.
        compose.onNodeWithTag("selectToDelete").assertIsDisplayed()
        compose.onNodeWithTag("cancelSelect").assertDoesNotExist()
    }
}
