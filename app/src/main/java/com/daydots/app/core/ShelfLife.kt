package com.daydots.app.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZonedDateTime

/** A shelf life as written on the shelf-life sheets. */
sealed interface ShelfLife {
    data class Days(val days: Int) : ShelfLife
    data class Hours(val hours: Int) : ShelfLife
    data class Months(val months: Int) : ShelfLife
    data object EndOfDay : ShelfLife
    /** No fixed time: use the date printed on the pack ("best before" or "use by"). */
    data class SeePack(val dateKind: String) : ShelfLife
    /** Made in store, so nothing is delivered (the "delivered" column only). */
    data object MadeInStore : ShelfLife
    /** Anything else, shown as written. */
    data class Other(val text: String) : ShelfLife
}

/** What a use-by cell shows. */
sealed interface UseBy {
    /** A whole day, e.g. "Thu 11/12". */
    data class OnDate(val date: LocalDate) : UseBy
    /** A day plus a time, for items measured in hours. */
    data class OnDateAt(val dateTime: LocalDateTime) : UseBy {
        val date: LocalDate get() = dateTime.toLocalDate()
    }
    /** Today, until close. */
    data class EndOfDay(val date: LocalDate) : UseBy
    /** Check the pack. */
    data class SeePack(val text: String) : UseBy
    /** No date applies, e.g. "Made in store". */
    data class NoDate(val text: String) : UseBy
}

data class ShelfItem(
    val section: String,
    val name: String,
    /** "Minimum shelf life delivered to store (includes display life)". */
    val delivered: ShelfLife,
    /** "Shelf life on display / once opened": the one used for day dots. */
    val life: ShelfLife,
    /** Extra wording from the sheet, shown small under the name. */
    val note: String? = null,
    /** Stable id used to remember which items are shown; kept when the item is edited. */
    val id: String = idFor(section, name),
) {
    companion object {
        fun idFor(section: String, name: String): String =
            (section + "|" + name).lowercase().replace(Regex("[^a-z0-9|]+"), "-").trim('-')
    }
}

object ShelfLifeRules {
    /**
     * Use-by worked out from [now] with the same rule as the main list:
     * days and months count whole calendar days from today (1 day = tomorrow);
     * hours count real hours from now.
     */
    fun useBy(now: ZonedDateTime, life: ShelfLife): UseBy = when (life) {
        is ShelfLife.Days -> UseBy.OnDate(now.toLocalDate().plusDays(life.days.toLong()))
        is ShelfLife.Months -> UseBy.OnDate(now.toLocalDate().plusMonths(life.months.toLong()))
        is ShelfLife.Hours -> UseBy.OnDateAt(now.plusHours(life.hours.toLong()).toLocalDateTime())
        ShelfLife.EndOfDay -> UseBy.EndOfDay(now.toLocalDate())
        is ShelfLife.SeePack -> UseBy.SeePack("See ${life.dateKind} date on pack")
        ShelfLife.MadeInStore -> UseBy.NoDate("Made in store")
        is ShelfLife.Other -> UseBy.NoDate(life.text)
    }

    /** The shelf life in words, e.g. "3 days", "24 hours", "End of day". */
    fun describe(life: ShelfLife): String = when (life) {
        is ShelfLife.Days -> if (life.days == 1) "1 day" else "${life.days} days"
        is ShelfLife.Hours -> "${life.hours} hours"
        is ShelfLife.Months -> if (life.months == 1) "1 month" else "${life.months} months"
        ShelfLife.EndOfDay -> "End of day"
        is ShelfLife.SeePack -> "${life.dateKind.replaceFirstChar(Char::uppercase)} date on pack"
        ShelfLife.MadeInStore -> "Made in store"
        is ShelfLife.Other -> life.text
    }
}
