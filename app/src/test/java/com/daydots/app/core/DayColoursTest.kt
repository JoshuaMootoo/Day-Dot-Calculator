package com.daydots.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class DayColoursTest {
    @Test fun everyDayHasADefaultColour() = assertEquals(7, DayColours.DEFAULTS.size)

    @Test fun defaultsMatchTheStickers() {
        // Wed 02/12/2026 is red, Mon 07/12/2026 is blue, Sun 06/12/2026 is black.
        assertEquals(0xFFE0303A.toInt(), DayColours.colourFor(LocalDate.of(2026, 12, 2), DayColours.DEFAULTS))
        assertEquals(0xFF1E73D2.toInt(), DayColours.colourFor(LocalDate.of(2026, 12, 7), DayColours.DEFAULTS))
        assertEquals(0xFF1C1C1C.toInt(), DayColours.colourFor(LocalDate.of(2026, 12, 6), DayColours.DEFAULTS))
    }

    @Test fun customColourIsUsed() {
        val custom = DayColours.DEFAULTS + (DayOfWeek.WEDNESDAY to 0xFF8E44AD.toInt())
        assertEquals(0xFF8E44AD.toInt(), DayColours.colourFor(LocalDate.of(2026, 12, 2), custom))
    }

    @Test fun missingDayFallsBackToDefault() =
        assertEquals(0xFF1E73D2.toInt(), DayColours.colourFor(LocalDate.of(2026, 12, 7), emptyMap()))

    @Test fun darkTextOnYellowAndWhite() {
        assertEquals(DayColours.DARK_TEXT, DayColours.textOn(DayColours.DEFAULTS.getValue(DayOfWeek.TUESDAY)))
        assertEquals(DayColours.DARK_TEXT, DayColours.textOn(0xFFFFFFFF.toInt()))
    }

    @Test fun whiteTextOnDarkColours() {
        for (day in listOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY)) {
            assertEquals(day.name, DayColours.LIGHT_TEXT, DayColours.textOn(DayColours.DEFAULTS.getValue(day)))
        }
    }

    @Test fun textIsReadableOnEveryColour() {
        for (c in DayColours.CHOICES + DayColours.DEFAULTS.values) {
            assertTrue("%08X".format(c), DayColours.contrast(c, DayColours.textOn(c)) >= 3.0)
        }
    }

    @Test fun encodeAndDecode() {
        assertEquals("#E0303A", DayColours.encode(0xFFE0303A.toInt()))
        assertEquals(0xFFE0303A.toInt(), DayColours.decode("#E0303A"))
        assertNull(DayColours.decode(null))
        assertNull(DayColours.decode("red"))
        assertNull(DayColours.decode("#GGGGGG"))
    }
}
