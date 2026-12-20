package com.daydots.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uses a small made-up sheet laid out like the real ones. */
class SheetParserTest {
    private val words = mutableListOf<SheetWord>()

    /** Puts centred text on the page, the way the sheets do. */
    private fun put(centre: Float, y: Float, text: String, page: Int = 0) {
        var x = centre - text.length * 2f
        text.split(" ").forEach { w ->
            words += SheetWord(page, w, x, y - 4, x + w.length * 4f, y + 4)
            x += (w.length + 1) * 4f
        }
    }

    private fun row(y: Float, name: String, delivered: String, opened: String, page: Int = 0) {
        put(100f, y, name, page); put(300f, y, delivered, page); if (opened.isNotEmpty()) put(500f, y, opened, page)
    }

    private fun header(title: String, place: String, page: Int) {
        put(300f, 20f, title, page); put(300f, 40f, place, page)
        put(100f, 80f, "PRODUCT", page); put(300f, 75f, "MINIMUM SHELF LIFE DELIVERED TO STORE", page)
        put(300f, 85f, "(INCLUDES DISPLAY LIFE)", page); put(500f, 80f, "SHELF LIFE ON DISPLAY / ONCE OPENED", page)
    }

    private fun sheet(): SheetResult.Sheet {
        header("UK WINTER/SPRING FY30 SHELF LIFE", "AMBIENT DISPLAY", 0)
        put(300f, 100f, "CAKES - AMBIENT STORAGE - AMBIENT DISPLAY")
        // A tall row split into Day 1 | Day 2, as on the real sheets.
        put(100f, 145f, "SPLIT BUNS"); put(100f, 155f, "(Plain, Iced)"); put(300f, 150f, "2 days")
        put(500f, 115f, "2 days")
        put(450f, 125f, "Day 1"); put(450f, 145f, "Show until 11:00am,"); put(450f, 165f, "then box"); put(450f, 185f, "and label")
        put(550f, 135f, "Day 2"); put(550f, 155f, "Sell by"); put(550f, 175f, "11:00am")
        row(205f, "LEMON CAKE", "3 days", "24 hours")
        row(220f, "FRUIT LOAF", "4 days", "End of day")
        row(235f, "NUT BAR", "14 days", "Refer to best before date on pack")
        put(300f, 250f, "FRUIT - AMBIENT STORAGE - AMBIENT DISPLAY")
        row(265f, "PEARS", "Follow the pear guide", "")
        put(700f, 800f, "WIN30_MISC_0001")
        header("UK WINTER/SPRING FY30 SHELF LIFE", "CHILLED DISPLAY", 1)
        put(300f, 100f, "DRINKS - MADE IN STORE - STORED CHILLED", 1)
        row(115f, "UHT SHAKE 2L", "made in store", "3 days (keep cold)", 1)
        row(130f, "SPICE MIX (CORE & LTO)", "40 days", "6 months", 1)
        put(100f, 400f, "xxxx", 1)
        return SheetParser.parse(words) as SheetResult.Sheet
    }

    private fun SheetResult.Sheet.named(name: String) = items.single { it.item.name == name }

    @Test fun readsTitleSectionsAndEveryRow() {
        val s = sheet()
        assertEquals("Winter/Spring FY30", s.title)
        assertEquals(
            listOf("Split buns (Plain, Iced)", "Lemon cake", "Fruit loaf", "Nut bar", "Pears", "UHT shake 2L", "Spice mix (core & LTO)"),
            s.items.map { it.item.name },
        )
        assertEquals("Ambient · Cakes (ambient storage, ambient display)", s.named("Lemon cake").item.section)
        assertEquals("Chilled · Drinks (made in store, stored chilled)", s.named("UHT shake 2L").item.section)
    }

    @Test fun readsBothColumns() {
        val s = sheet()
        assertEquals(ShelfLife.Days(3), s.named("Lemon cake").item.delivered)
        assertEquals(ShelfLife.Hours(24), s.named("Lemon cake").item.life)
        assertEquals(ShelfLife.EndOfDay, s.named("Fruit loaf").item.life)
        assertEquals(ShelfLife.SeePack("best before"), s.named("Nut bar").item.life)
        assertEquals(ShelfLife.MadeInStore, s.named("UHT shake 2L").item.delivered)
        assertEquals("Keep cold", s.named("UHT shake 2L").item.note)
        assertEquals(ShelfLife.Months(6), s.named("Spice mix (core & LTO)").item.life)
    }

    @Test fun readsARowSplitIntoTwoDays() {
        val buns = sheet().named("Split buns (Plain, Iced)")
        assertEquals(ShelfLife.Days(2), buns.item.life)
        assertEquals("Day 1: Show until 11:00am, then box and label. Day 2: Sell by 11:00am", buns.item.note)
        assertNull(buns.check)
    }

    @Test fun flagsOnlyRowsThatNeedChecking() {
        val s = sheet()
        assertEquals(listOf("Pears"), s.items.filter { it.check != null }.map { it.item.name })
        assertEquals(ShelfLife.Other("Follow the pear guide"), s.named("Pears").item.delivered)
    }

    @Test fun otherPdfsAreNotRecognised() {
        assertEquals(SheetResult.NotRecognised, SheetParser.parse(emptyList()))
        put(100f, 50f, "Shelf Life Requirements"); put(100f, 70f, "Peach Juice"); put(300f, 70f, "5 days")
        assertEquals(SheetResult.NotRecognised, SheetParser.parse(words))
    }

    @Test fun firstValueWinsAndTheRestIsANote() {
        val v = SheetParser.readValue("2 days (unwrapped) / Refer to best before date on pack (wrapped)")
        assertEquals(ShelfLife.Days(2), v.life)
        assertNotNull(v.note)
        assertEquals(ShelfLife.Hours(48), SheetParser.readValue("48 hrs").life)
        assertEquals(ShelfLife.Days(14), SheetParser.readValue("2 weeks").life)
        assertEquals(SheetParser.Value(ShelfLife.SeePack("use by"), null), SheetParser.readValue("Refer to use by date on pack "))
    }
}

class ShelfListTest {
    private fun item(name: String, section: String = "A", life: ShelfLife = ShelfLife.Days(2), note: String? = null) =
        ShelfItem(section, name, ShelfLife.Days(5), life, note)

    private val list = ShelfList("Test", listOf(item("One"), item("Two"), item("Three", "B")))

    @Test fun addsAtTheEndOfItsSection() =
        assertEquals(listOf("One", "Two", "New", "Three"), list.withItem(item("New")).items.map { it.name })

    @Test fun editsInPlaceAndMovesBetweenSections() {
        val one = list.items[0]
        assertEquals(listOf("Uno", "Two", "Three"), list.withItem(one.copy(name = "Uno")).items.map { it.name })
        assertEquals(listOf("Two", "Three", "One"), list.withItem(one.copy(section = "B")).items.map { it.name })
    }

    @Test fun deletesSeveralAtOnceAndKeepsTheRestInOrder() {
        val (one, _, three) = list.items
        assertEquals(listOf("Two"), list.withoutAll(listOf(one.id, three.id)).items.map { it.name })
        assertEquals("Test", list.withoutAll(listOf(one.id)).title)
        // Unknown ids and an empty selection change nothing.
        assertEquals(list, list.withoutAll(listOf("not-there")))
        assertEquals(list, list.withoutAll(emptyList()))
        assertTrue(list.withoutAll(list.items.map { it.id }).isEmpty)
    }

    @Test fun newItemsNeverShareAnId() {
        val id = list.freeId("A", "One")
        assertTrue(list.items.none { it.id == id })
    }

    @Test fun savedListReadsBackTheSame() {
        val tricky = ShelfList(
            "Odd \\ title", listOf(
                item("Tab\there", "Line\nbreak", ShelfLife.Other("a:b\\n"), "note"), item("H", life = ShelfLife.Hours(4)),
                item("M", life = ShelfLife.Months(6)), item("E", life = ShelfLife.EndOfDay), item("P", life = ShelfLife.SeePack("use by")),
                item("S", life = ShelfLife.MadeInStore),
            ),
        )
        assertEquals(tricky, ShelfListCodec.decode(ShelfListCodec.encode(tricky)))
        assertEquals(SampleShelfList.list, ShelfListCodec.decode(ShelfListCodec.encode(SampleShelfList.list)))
        assertEquals(ShelfList.EMPTY, ShelfListCodec.decode(ShelfListCodec.encode(ShelfList.EMPTY)))
        assertNull(ShelfListCodec.decode(null))
        assertNull(ShelfListCodec.decode("Title\nnot an item"))
    }

    @Test fun comparesSheetsByName() {
        val new = listOf(item("ONE", "C"), item("Two", life = ShelfLife.Days(9)), item("Four"))
        val c = SheetChanges(list, new)
        assertEquals(1, c.added)
        assertEquals(1, c.changed)
        assertEquals(listOf("Three"), c.removed.map { it.name })
        assertEquals(ShelfLife.Days(2), c.before(new[1])?.life)
    }

    @Test fun editorAcceptsOnlySensibleValues() {
        assertEquals(ShelfLife.Days(7), LifeKind.DAYS.build(" 7 "))
        listOf("", "0", "-1", "2.5", "1000", "abc").forEach { assertNull(it, LifeKind.DAYS.build(it)) }
        assertNull(LifeKind.OTHER.build("  "))
        SampleShelfList.list.items.flatMap { listOf(it.life, it.delivered) }.forEach { life ->
            assertEquals(life, LifeKind.of(life).build(LifeKind.textOf(life)))
        }
    }
}
