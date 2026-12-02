package com.daydots.app.core

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Day-of-week sticker colours for the Use By Date column, like the coloured
 * discard stickers used in coffee shops. Colours are stored as ARGB ints.
 * No Android code here, so it can be unit tested.
 */
object DayColours {
    /** Matches the sticker rolls: Mon blue, Tue yellow, Wed red, Thu brown, Fri green, Sat orange, Sun black. */
    val DEFAULTS: Map<DayOfWeek, Int> = mapOf(
        DayOfWeek.MONDAY to 0xFF1E73D2.toInt(),
        DayOfWeek.TUESDAY to 0xFFF6D20F.toInt(),
        DayOfWeek.WEDNESDAY to 0xFFE0303A.toInt(),
        DayOfWeek.THURSDAY to 0xFF6B4A3A.toInt(),
        DayOfWeek.FRIDAY to 0xFF5AA736.toInt(),
        DayOfWeek.SATURDAY to 0xFFF47B20.toInt(),
        DayOfWeek.SUNDAY to 0xFF1C1C1C.toInt(),
    )

    /** The colours offered when changing a day's colour in Settings. */
    val CHOICES: List<Int> = listOf(
        0xFF1E73D2, 0xFF6EC6F0, 0xFF1F3A93, 0xFF13A89E,
        0xFFF6D20F, 0xFFCBA258, 0xFFF47B20, 0xFFE0303A,
        0xFFE85A9B, 0xFF8E44AD, 0xFF6B4A3A, 0xFF5AA736,
        0xFF00704A, 0xFF9AA0A6, 0xFF1C1C1C, 0xFFFFFFFF,
    ).map { it.toInt() }

    const val DARK_TEXT: Int = 0xFF1C1C1C.toInt()
    const val LIGHT_TEXT: Int = 0xFFFFFFFF.toInt()

    fun colourFor(date: LocalDate, colours: Map<DayOfWeek, Int>): Int =
        colours[date.dayOfWeek] ?: DEFAULTS.getValue(date.dayOfWeek)

    /** White or near-black text, whichever is easier to read on [background]. */
    fun textOn(background: Int): Int =
        if (contrast(background, LIGHT_TEXT) >= contrast(background, DARK_TEXT)) LIGHT_TEXT else DARK_TEXT

    /** WCAG contrast ratio between two colours (1 to 21). */
    fun contrast(a: Int, b: Int): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun luminance(argb: Int): Double {
        fun channel(shift: Int): Double {
            val c = ((argb shr shift) and 0xFF) / 255.0
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    /** "#RRGGBB" for storage. */
    fun encode(argb: Int): String = "#%06X".format(argb and 0xFFFFFF)

    /** Reads "#RRGGBB"; anything else gives null so the default is used. */
    fun decode(text: String?): Int? {
        if (text == null || text.length != 7 || text[0] != '#') return null
        val rgb = text.substring(1).toIntOrNull(16) ?: return null
        return (0xFF000000.toInt()) or rgb
    }
}
