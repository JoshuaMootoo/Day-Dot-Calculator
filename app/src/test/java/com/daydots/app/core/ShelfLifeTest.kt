package com.daydots.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ShelfLifeTest {
    private val london = ZoneId.of("Europe/London")
    private val now = ZonedDateTime.of(2026, 12, 10, 17, 44, 0, 0, london) // Thu 10/12, 5:44 pm

    private fun item(name: String) = ShelfLifeCatalog.items.single { it.name == name }

    @Test fun daysCountFromToday() =
        assertEquals(UseBy.OnDate(LocalDate.of(2026, 12, 13)), ShelfLifeRules.useBy(now, item("Dairy milk").life))

    @Test fun hoursCountFromNow() =
        assertEquals(UseBy.OnDateAt(LocalDateTime.of(2026, 12, 11, 17, 44)), ShelfLifeRules.useBy(now, item("Muffins").life))

    @Test fun twelveHoursCanRollPastMidnight() =
        assertEquals(UseBy.OnDateAt(LocalDateTime.of(2026, 12, 11, 5, 44)),
            ShelfLifeRules.useBy(now, item("Teavana green (for iced tea)").life))

    @Test fun monthsCountCalendarMonths() =
        assertEquals(UseBy.OnDate(LocalDate.of(2027, 6, 10)), ShelfLifeRules.useBy(now, item("Sugar").life))

    @Test fun monthsAtEndOfMonthClamp() =
        assertEquals(UseBy.OnDate(LocalDate.of(2027, 2, 28)),
            ShelfLifeRules.useBy(ZonedDateTime.of(2026, 10, 31, 9, 0, 0, 0, london), item("Nutmeg").life))

    @Test fun endOfDayIsToday() =
        assertEquals(UseBy.EndOfDay(LocalDate.of(2026, 12, 10)), ShelfLifeRules.useBy(now, item("Luxury fruit toast").life))

    @Test fun packItemsSayWhichDate() {
        assertEquals(UseBy.SeePack("See best before date on pack"), ShelfLifeRules.useBy(now, item("Sea salt").life))
        assertEquals(UseBy.SeePack("See use by date on pack"), ShelfLifeRules.useBy(now, item("Butter portions").life))
    }

    @Test fun catalogHasBothSheetsAndUniqueIds() {
        val items = ShelfLifeCatalog.items
        assertEquals(items.size, items.map { it.id }.toSet().size)
        assertEquals(77, items.size) // 42 ambient + 35 chilled rows on the sheets
        assertTrue(ShelfLifeCatalog.list.sections.any { it.startsWith("Ambient") })
        assertTrue(ShelfLifeCatalog.list.sections.any { it.startsWith("Chilled") })
        assertTrue(items.none { it.section.isBlank() })
    }

    @Test fun spotChecksAgainstTheSheets() {
        assertEquals(ShelfLife.Days(30), item("All syrups (core & LTO)").life)
        assertEquals(ShelfLife.Days(7), item("Cold brew").life)
        assertEquals(ShelfLife.Hours(48), item("Frappuccino roast").life)
        assertEquals(ShelfLife.Months(5), item("Cinnamon").life)
        assertEquals(ShelfLife.EndOfDay, item("Blackberry puck").life)
        assertEquals("24 hours ambient", item("Chai concentrate").note)
    }

    @Test fun deliveredColumnAgainstTheSheets() {
        assertEquals(ShelfLife.Days(2), item("Red velvet scroll").delivered)
        assertEquals(ShelfLife.Days(3), item("Muffins").delivered)
        assertEquals(ShelfLife.Days(14), item("Gluten free granola bar").delivered)
        assertEquals(ShelfLife.Days(29), item("All syrups (core & LTO)").delivered)
        assertEquals(ShelfLife.Days(8), item("Dairy milk").delivered)
        assertEquals(ShelfLife.Days(7), item("Egg bites / egg white bites").delivered)
        assertEquals(ShelfLife.Days(7), item("RTD (fruit juices /lemonades / juice shots / juice based drinks)").delivered)
        assertEquals(ShelfLife.MadeInStore, item("Cold brew").delivered)
        assertEquals(ShelfLife.MadeInStore, item("Mocha sauce").delivered)
    }

    @Test fun deliveredDateCountsFromToday() =
        assertEquals(UseBy.OnDate(LocalDate.of(2027, 1, 8)), ShelfLifeRules.useBy(now, item("Sea salt").delivered))

    @Test fun madeInStoreHasNoDate() {
        assertEquals(UseBy.NoDate("Made in store"), ShelfLifeRules.useBy(now, ShelfLife.MadeInStore))
        assertEquals("Made in store", ShelfLifeRules.describe(ShelfLife.MadeInStore))
    }

    @Test fun describesShelfLife() {
        assertEquals("1 day", ShelfLifeRules.describe(ShelfLife.Days(1)))
        assertEquals("14 days", ShelfLifeRules.describe(ShelfLife.Days(14)))
        assertEquals("24 hours", ShelfLifeRules.describe(ShelfLife.Hours(24)))
        assertEquals("6 months", ShelfLifeRules.describe(ShelfLife.Months(6)))
        assertEquals("End of day", ShelfLifeRules.describe(ShelfLife.EndOfDay))
    }
}
