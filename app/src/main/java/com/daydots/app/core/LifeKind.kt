package com.daydots.app.core

/** The kinds of shelf life offered when editing an item by hand. */
enum class LifeKind(val label: String, val needsText: Boolean = false) {
    DAYS("days", true),
    HOURS("hours", true),
    MONTHS("months", true),
    END_OF_DAY("End of day"),
    BEST_BEFORE("Best before on pack"),
    USE_BY("Use by on pack"),
    MADE_IN_STORE("Made in store"),
    OTHER("Other", true);

    val isNumber: Boolean get() = needsText && this != OTHER

    /** What to tell the user when [build] gives null. */
    val problem: String get() = if (isNumber) "enter a whole number from 1 to $MAX." else "enter some text."

    /** The shelf life for what was typed, or null if it isn't valid. */
    fun build(text: String): ShelfLife? {
        val number = text.trim().takeIf { t -> t.isNotEmpty() && t.all { it in '0'..'9' } }?.toIntOrNull()?.takeIf { it in 1..MAX }
        return when (this) {
            DAYS -> number?.let { ShelfLife.Days(it) }
            HOURS -> number?.let { ShelfLife.Hours(it) }
            MONTHS -> number?.let { ShelfLife.Months(it) }
            END_OF_DAY -> ShelfLife.EndOfDay
            BEST_BEFORE -> ShelfLife.SeePack("best before")
            USE_BY -> ShelfLife.SeePack("use by")
            MADE_IN_STORE -> ShelfLife.MadeInStore
            OTHER -> text.trim().ifEmpty { null }?.let { ShelfLife.Other(it) }
        }
    }

    companion object {
        private const val MAX = 999

        fun of(life: ShelfLife): LifeKind = when (life) {
            is ShelfLife.Days -> DAYS
            is ShelfLife.Hours -> HOURS
            is ShelfLife.Months -> MONTHS
            ShelfLife.EndOfDay -> END_OF_DAY
            is ShelfLife.SeePack -> if (life.dateKind == "use by") USE_BY else BEST_BEFORE
            ShelfLife.MadeInStore -> MADE_IN_STORE
            is ShelfLife.Other -> OTHER
        }

        fun textOf(life: ShelfLife): String = when (life) {
            is ShelfLife.Days -> "${life.days}"
            is ShelfLife.Hours -> "${life.hours}"
            is ShelfLife.Months -> "${life.months}"
            is ShelfLife.Other -> life.text
            else -> ""
        }
    }
}
