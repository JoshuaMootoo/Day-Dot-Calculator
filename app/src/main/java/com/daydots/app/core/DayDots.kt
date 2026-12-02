package com.daydots.app.core

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pure date maths and formatting for Day Dots. No Android code here, so it can
 * be unit tested with fixed dates.
 */
object DayDots {
    const val MIN_DAYS = 1
    const val MAX_DAYS = 365

    private val dayMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM", Locale.ROOT)

    /** Today counts as day 1, so "1 day" is used by today. */
    fun useByDate(today: LocalDate, days: Int): LocalDate {
        require(days in MIN_DAYS..MAX_DAYS) { "days must be $MIN_DAYS..$MAX_DAYS" }
        return today.plusDays((days - 1).toLong())
    }

    /** dd/MM, e.g. 05/03. */
    fun formatDayMonth(date: LocalDate): String = date.format(dayMonth)

    /**
     * 12-hour time such as "9:05 am" or "12:00 pm". The am/pm words come from the
     * phone's language and are shown in lowercase.
     */
    fun formatTime(time: LocalTime, locale: Locale = Locale.getDefault()): String {
        val text = time.format(DateTimeFormatter.ofPattern("h:mm a", locale))
        return text.lowercase(locale)
    }
}

/** Result of checking what the user typed into the "How many Days" box. */
sealed interface DaysInput {
    data class Valid(val days: Int) : DaysInput
    data class Invalid(val message: String) : DaysInput
}

object DaysInputValidator {
    fun validate(text: String, existing: List<Int>): DaysInput {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return DaysInput.Invalid("Please enter a number of days.")
        if (!trimmed.all { it in '0'..'9' }) return DaysInput.Invalid("Use whole numbers only (no letters, dots or minus signs).")
        val days = trimmed.trimStart('0').ifEmpty { "0" }.let { if (it.length > 4) null else it.toInt() }
        if (days == null || days < DayDots.MIN_DAYS || days > DayDots.MAX_DAYS) {
            return DaysInput.Invalid("Enter a number from ${DayDots.MIN_DAYS} to ${DayDots.MAX_DAYS}.")
        }
        if (days in existing) {
            return DaysInput.Invalid("$days ${if (days == 1) "day is" else "days are"} already in the list.")
        }
        return DaysInput.Valid(days)
    }
}

/** How the saved list is written to storage: "7,1,30". */
object DayListCodec {
    fun encode(days: List<Int>): String = days.joinToString(",")
    fun decode(text: String?): List<Int> {
        if (text.isNullOrBlank()) return emptyList()
        return text.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in DayDots.MIN_DAYS..DayDots.MAX_DAYS }
            .distinct()
    }

    fun move(days: List<Int>, from: Int, to: Int): List<Int> {
        val i = days.indexOf(from)
        val j = days.indexOf(to)
        if (i < 0 || j < 0 || i == j) return days
        return days.toMutableList().apply { add(j, removeAt(i)) }
    }
}
