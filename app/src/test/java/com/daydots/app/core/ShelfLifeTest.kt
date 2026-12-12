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

    private fun useBy(life: ShelfLife) = ShelfLifeRules.useBy(now, life)

    @Test fun daysCountFromToday() = assertEquals(UseBy.OnDate(LocalDate.of(2026, 12, 13)), useBy(ShelfLife.Days(3)))
    @Test fun daysCrossTheNewYear() = assertEquals(UseBy.OnDate(LocalDate.of(2027, 1, 8)), useBy(ShelfLife.Days(29)))

    @Test fun hoursCountFromNow() =
        assertEquals(UseBy.OnDateAt(LocalDateTime.of(2026, 12, 11, 17, 44)), useBy(ShelfLife.Hours(24)))

    @Test fun twelveHoursCanRollPastMidnight() =
        assertEquals(UseBy.OnDateAt(LocalDateTime.of(2026, 12, 11, 5, 44)), useBy(ShelfLife.Hours(12)))

    @Test fun monthsCountCalendarMonths() =
        assertEquals(UseBy.OnDate(LocalDate.of(2027, 6, 10)), useBy(ShelfLife.Months(6)))

    @Test fun monthsAtEndOfMonthClamp() = assertEquals(
        UseBy.OnDate(LocalDate.of(2027, 2, 28)),
        ShelfLifeRules.useBy(ZonedDateTime.of(2026, 10, 31, 9, 0, 0, 0, london), ShelfLife.Months(4)),
    )

    @Test fun endOfDayIsToday() = assertEquals(UseBy.EndOfDay(LocalDate.of(2026, 12, 10)), useBy(ShelfLife.EndOfDay))

    @Test fun packItemsSayWhichDate() {
        assertEquals(UseBy.SeePack("See best before date on pack"), useBy(ShelfLife.SeePack("best before")))
        assertEquals(UseBy.SeePack("See use by date on pack"), useBy(ShelfLife.SeePack("use by")))
    }

    @Test fun someItemsHaveNoDate() {
        assertEquals(UseBy.NoDate("Made in store"), useBy(ShelfLife.MadeInStore))
        assertEquals(UseBy.NoDate("Ask a manager"), useBy(ShelfLife.Other("Ask a manager")))
    }

    @Test fun describesShelfLife() {
        assertEquals("1 day", ShelfLifeRules.describe(ShelfLife.Days(1)))
        assertEquals("14 days", ShelfLifeRules.describe(ShelfLife.Days(14)))
        assertEquals("24 hours", ShelfLifeRules.describe(ShelfLife.Hours(24)))
        assertEquals("6 months", ShelfLifeRules.describe(ShelfLife.Months(6)))
        assertEquals("End of day", ShelfLifeRules.describe(ShelfLife.EndOfDay))
        assertEquals("Made in store", ShelfLifeRules.describe(ShelfLife.MadeInStore))
        assertEquals("Use by date on pack", ShelfLifeRules.describe(ShelfLife.SeePack("use by")))
    }

    @Test fun builtInListIsComplete() {
        val items = ShelfLifeCatalog.list.items
        assertEquals("Holiday FY27", ShelfLifeCatalog.list.title)
        assertEquals(77, items.size) // 42 ambient + 35 chilled
        assertEquals(42, items.count { it.section.startsWith("Ambient") })
        assertEquals(77, items.map { it.id }.toSet().size)
        assertTrue(items.none { it.life is ShelfLife.Other || it.delivered is ShelfLife.Other || it.name.isBlank() })
        assertEquals(ShelfLifeCatalog.list, ShelfListCodec.decode(ShelfListCodec.encode(ShelfLifeCatalog.list)))
    }
}
