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

    // UK clocks go forward at 1:00 am on 29 March 2026: 24 real hours after
    // 11:30 pm on the 28th is 12:30 am on the 30th.
    @Test fun clocksGoForward() = assertEquals(d(2026, 3, 30), DayDots.useByDate(at(2026, 3, 28, 23, 30), 1))

    // UK clocks go back at 2:00 am on 25 October 2026: 24 real hours after
    // 12:30 am on the 25th is 11:30 pm the same day.
    @Test fun clocksGoBack() = assertEquals(d(2026, 10, 25), DayDots.useByDate(at(2026, 10, 25, 0, 30), 1))

    // When the widget must next refresh.
    @Test fun nextChangeOnANormalDayIsMidnight() = assertEquals(
        at(2026, 3, 11, 0).toInstant(),
        DayDots.nextDateChange(at(2026, 3, 10, 15), listOf(1, 7)),
    )

    // 30 x 24 hours from 10 March crosses the clocks going forward, so the
    // 30-day row ticks over at 11:00 pm instead of midnight.
    @Test fun rowSpanningClocksGoingForwardChangesAt11pm() = assertEquals(
        at(2026, 3, 10, 23).toInstant(),
        DayDots.nextDateChange(at(2026, 3, 10, 15), listOf(1, 7, 30)),
    )

    @Test fun nextChangeBeforeClocksGoForwardIsAnHourEarly() = assertEquals(
        at(2026, 3, 28, 23).toInstant(),
        DayDots.nextDateChange(at(2026, 3, 28, 22, 30), listOf(1)),
    )

    @Test fun nextChangeWithEmptyListIsMidnight() = assertEquals(
        at(2026, 3, 11, 0).toInstant(),
        DayDots.nextDateChange(at(2026, 3, 10, 15), emptyList()),
    )

    @Test fun nextChangeReallyChangesTheDate() {
        listOf(at(2026, 3, 28, 22, 30), at(2026, 10, 24, 12), at(2026, 6, 1, 9)).forEach { now ->
            val days = listOf(1, 2, 7, 30, 365)
            val change = DayDots.nextDateChange(now, days).atZone(london)
            val before = days.map { DayDots.useByDate(change.minusSeconds(1), it) }
            val after = days.map { DayDots.useByDate(change, it) }
            assertTrue("no row changed at $change", before != after || change.toLocalDate() != now.toLocalDate())
            // Nothing changes between now and that moment.
            assertEquals(days.map { DayDots.useByDate(now, it) }, before)
        }
    }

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
