package com.daydots.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class DayDotsTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

    @Test fun oneDayIsToday() = assertEquals(d(2026, 3, 10), DayDots.useByDate(d(2026, 3, 10), 1))
    @Test fun sevenDays() = assertEquals(d(2026, 3, 16), DayDots.useByDate(d(2026, 3, 10), 7))
    @Test fun monthRollover() = assertEquals(d(2026, 5, 2), DayDots.useByDate(d(2026, 4, 28), 5))
    @Test fun yearRollover() = assertEquals(d(2027, 1, 3), DayDots.useByDate(d(2026, 12, 29), 6))
    @Test fun leapDayIncluded() = assertEquals(d(2028, 2, 29), DayDots.useByDate(d(2028, 2, 27), 3))
    @Test fun pastLeapDay() = assertEquals(d(2028, 3, 1), DayDots.useByDate(d(2028, 2, 28), 3))
    @Test fun nonLeapYear() = assertEquals(d(2027, 3, 1), DayDots.useByDate(d(2027, 2, 28), 2))
    @Test fun maxDays() = assertEquals(d(2027, 3, 9), DayDots.useByDate(d(2026, 3, 10), 365))

    @Test fun formatDayMonthPadsZeros() = assertEquals("05/03", DayDots.formatDayMonth(d(2026, 3, 5)))
    @Test fun formatYearRollover() = assertEquals("03/01", DayDots.formatDayMonth(d(2027, 1, 3)))

    @Test fun midnightIs12am() = assertEquals("12:00 am", DayDots.formatTime(LocalTime.of(0, 0), Locale.UK))
    @Test fun noonIs12pm() = assertEquals("12:00 pm", DayDots.formatTime(LocalTime.of(12, 0), Locale.UK))
    @Test fun usLocaleLowercased() = assertEquals("12:00 pm", DayDots.formatTime(LocalTime.of(12, 0), Locale.US))
    @Test fun afternoon() = assertEquals("9:05 pm", DayDots.formatTime(LocalTime.of(21, 5), Locale.UK))
    @Test fun morningNoLeadingZero() = assertEquals("9:05 am", DayDots.formatTime(LocalTime.of(9, 5), Locale.UK))
}

class DaysInputValidatorTest {
    private fun v(t: String, e: List<Int> = emptyList()) = DaysInputValidator.validate(t, e)

    @Test fun acceptsRange() {
        assertEquals(DaysInput.Valid(1), v("1"))
        assertEquals(DaysInput.Valid(365), v("365"))
        assertEquals(DaysInput.Valid(7), v(" 07 "))
    }
    @Test fun rejectsBad() {
        listOf("", " ", "0", "366", "-3", "2.5", "abc", "99999999999").forEach {
            assertTrue("should reject '$it'", v(it) is DaysInput.Invalid)
        }
    }
    @Test fun rejectsDuplicate() {
        val r = v("7", listOf(1, 7))
        assertTrue(r is DaysInput.Invalid)
        assertEquals("7 days are already in the list.", (r as DaysInput.Invalid).message)
    }
}

class DayListCodecTest {
    @Test fun roundTripKeepsOrder() {
        val list = listOf(30, 1, 7)
        assertEquals(list, DayListCodec.decode(DayListCodec.encode(list)))
    }
    @Test fun emptyStartsEmpty() {
        assertEquals(emptyList<Int>(), DayListCodec.decode(null))
        assertEquals(emptyList<Int>(), DayListCodec.decode(""))
    }
    @Test fun ignoresJunk() = assertEquals(listOf(3, 5), DayListCodec.decode("3,x,5,3,0,999"))
    @Test fun moveDown() = assertEquals(listOf(2, 3, 1, 4), DayListCodec.move(listOf(1, 2, 3, 4), 1, 3))
    @Test fun moveUp() = assertEquals(listOf(4, 1, 2, 3), DayListCodec.move(listOf(1, 2, 3, 4), 4, 1))
}
