package com.daydots.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

class DayDotsTest {
    private val london: ZoneId = ZoneId.of("Europe/London")
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)
    private fun at(y: Int, m: Int, day: Int, h: Int, min: Int = 0) = ZonedDateTime.of(y, m, day, h, min, 0, 0, london)

    // Use by = calendar date of (now + days x 24 hours).
    @Test fun oneDayIsTomorrow() = assertEquals(d(2026, 3, 11), DayDots.useByDate(at(2026, 3, 10, 15), 1))
    @Test fun sevenDays() = assertEquals(d(2026, 3, 17), DayDots.useByDate(at(2026, 3, 10, 15), 7))
    @Test fun monthRollover() = assertEquals(d(2026, 5, 3), DayDots.useByDate(at(2026, 4, 28, 15), 5))
    @Test fun yearRollover() = assertEquals(d(2027, 1, 4), DayDots.useByDate(at(2026, 12, 29, 15), 6))
    @Test fun leapDayIncluded() = assertEquals(d(2028, 2, 29), DayDots.useByDate(at(2028, 2, 27, 15), 2))
    @Test fun pastLeapDay() = assertEquals(d(2028, 3, 1), DayDots.useByDate(at(2028, 2, 28, 15), 2))
    @Test fun nonLeapYear() = assertEquals(d(2027, 3, 1), DayDots.useByDate(at(2027, 2, 28, 15), 1))
    @Test fun maxDays() = assertEquals(d(2027, 3, 10), DayDots.useByDate(at(2026, 3, 10, 15), 365))

    // Near midnight: one minute either side of 12:00 am.
    @Test fun oneMinuteBeforeMidnight() = assertEquals(d(2026, 3, 11), DayDots.useByDate(at(2026, 3, 10, 23, 59), 1))
    @Test fun exactlyMidnight() = assertEquals(d(2026, 3, 12), DayDots.useByDate(at(2026, 3, 11, 0, 0), 1))

    // Clock changes don't shift anything: each day moves the date by one,
    // and every row changes at midnight.
    // UK clocks go forward at 1:00 am on 29 March 2026 ...
    @Test fun clocksGoForward() = assertEquals(d(2026, 3, 29), DayDots.useByDate(at(2026, 3, 28, 23, 30), 1))
    @Test fun spanningClocksGoingForward() = assertEquals(d(2026, 4, 9), DayDots.useByDate(at(2026, 3, 10, 23, 30), 30))

    // ... and back at 2:00 am on 25 October 2026.
    @Test fun clocksGoBack() = assertEquals(d(2026, 10, 26), DayDots.useByDate(at(2026, 10, 25, 0, 30), 1))
    @Test fun spanningClocksGoingBack() = assertEquals(d(2026, 11, 3), DayDots.useByDate(at(2026, 10, 4, 0, 30), 30))

    // The widget refreshes at the next midnight, even on clock-change nights.
    @Test fun nextChangeIsMidnight() = assertEquals(
        at(2026, 3, 11, 0).toInstant(),
        DayDots.nextDateChange(at(2026, 3, 10, 15)),
    )

    @Test fun nextChangeOnClocksGoForwardNightIsMidnight() = assertEquals(
        at(2026, 3, 29, 0).toInstant(),
        DayDots.nextDateChange(at(2026, 3, 28, 22, 30)),
    )

    @Test fun datesOnlyChangeAtMidnight() {
        val days = listOf(1, 2, 7, 30, 365)
        val midnight = at(2026, 3, 29, 0) // night the clocks go forward
        val evening = days.map { DayDots.useByDate(at(2026, 3, 28, 18), it) }
        val before = days.map { DayDots.useByDate(midnight.minusSeconds(1), it) }
        val after = days.map { DayDots.useByDate(midnight, it) }
        assertEquals(evening, before)
        assertTrue(before.zip(after).all { (b, a) -> a == b.plusDays(1) })
    }

    @Test fun formatDayMonthPadsZeros() = assertEquals("05/03", DayDots.formatDayMonth(d(2026, 3, 5)))
    @Test fun formatYearRollover() = assertEquals("03/01", DayDots.formatDayMonth(d(2027, 1, 3)))

    // Day of the week, shown before each date.
    @Test fun weekdayWednesday() = assertEquals("Wed 09/12", DayDots.formatWeekdayDate(d(2026, 12, 9), Locale.UK))
    @Test fun weekdaySunday() = assertEquals("Sun 03/01", DayDots.formatWeekdayDate(d(2027, 1, 3), Locale.UK))
    @Test fun weekdayLeapDay() = assertEquals("Tue 29/02", DayDots.formatWeekdayDate(d(2028, 2, 29), Locale.UK))
    @Test fun oneDayFromWednesdayIsThursday() = assertEquals(
        "Thu 03/12", DayDots.formatWeekdayDate(DayDots.useByDate(at(2026, 12, 2, 14, 43), 1), Locale.UK),
    )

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
