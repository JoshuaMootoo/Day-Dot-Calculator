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
) {
    /** Stable id used to remember which items are shown. */
    val id: String = (section + "|" + name).lowercase().replace(Regex("[^a-z0-9|]+"), "-").trim('-')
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
    }

    /** The shelf life in words, e.g. "3 days", "24 hours", "End of day". */
    fun describe(life: ShelfLife): String = when (life) {
        is ShelfLife.Days -> if (life.days == 1) "1 day" else "${life.days} days"
        is ShelfLife.Hours -> "${life.hours} hours"
        is ShelfLife.Months -> if (life.months == 1) "1 month" else "${life.months} months"
        ShelfLife.EndOfDay -> "End of day"
        is ShelfLife.SeePack -> "Use ${life.dateKind} date on pack"
        ShelfLife.MadeInStore -> "Made in store"
    }
}

/**
 * Items typed up from the Holiday FY27 shelf-life sheets (ambient and chilled),
 * with both columns, in the sheets' order.
 */
object ShelfLifeCatalog {
    private fun days(n: Int) = ShelfLife.Days(n)
    private fun hours(n: Int) = ShelfLife.Hours(n)
    private fun months(n: Int) = ShelfLife.Months(n)
    private val endOfDay = ShelfLife.EndOfDay
    private val bestBefore = ShelfLife.SeePack("best before")
    private val useByOnPack = ShelfLife.SeePack("use by")
    private val madeInStore = ShelfLife.MadeInStore
    private val d29 = days(29)

    /** One row: name, delivered column, once opened column, optional note. */
    private class Row(val name: String, val delivered: ShelfLife, val opened: ShelfLife, val note: String? = null)

    private fun row(name: String, delivered: ShelfLife, opened: ShelfLife, note: String? = null) =
        Row(name, delivered, opened, note)

    private fun section(title: String, vararg rows: Row) =
        rows.map { ShelfItem(title, it.name, it.delivered, it.opened, it.note) }

    val items: List<ShelfItem> = listOf(
        // ---------------- AMBIENT DISPLAY ----------------
        section(
            "Ambient · Made in store bakery (frozen storage)",
            row("Bake in store pastries & premium pastries", d29, endOfDay,
                "Once baked. Frozen unbaked: see best before date on outer packaging"),
            row("Loaded bake in store cookies", d29, hours(24),
                "Once baked. Frozen unbaked: see best before date on outer packaging"),
        ),
        section(
            "Ambient · Bakery",
            row("Pastries (Bridor): pain au chocolat, butter croissant, almond croissant", days(2), days(2),
                "Day 1: display until 11:00am, then store in a food safe container and day dot. Day 2: sell by 11:00am or mark out"),
            row("Red velvet scroll", days(2), hours(24)),
            row("Muffins", days(3), hours(24)),
            row("Luxury fruit toast", days(4), endOfDay),
            row("Cinnamon buns in tray", days(4), days(2)),
            row("Chocolate orange cake cube", days(5), days(2)),
            row("Sticky toffee pecan cake", days(5), days(2)),
            row("Carrot cake", days(6), days(3)),
            row("Loaded choc chunk / choc & hazelnut cookie", days(7), days(2)),
            row("Christmas tree brownie", days(8), days(3)),
            row("Cake pops", days(8), days(3)),
            row("Loaf cakes", days(8), days(2)),
            row("Chocolate caramel shortbread", days(14), days(4)),
            row("Gluten free granola bar", days(14), bestBefore),
            row("Caramelised biscuit chocolate bar", d29, bestBefore),
            row("Santa bearista gingerbread cookie", d29, bestBefore),
            row("Mini chocolate chip panettone", d29, bestBefore),
            row("Popcorn (salted / sweet)", d29, bestBefore),
            row("Other packaged impulse", d29, bestBefore),
        ),
        section(
            "Ambient · Beverage components (ambient once opened)",
            row("Teavana green (for iced tea)", madeInStore, hours(12), "Ambient"),
            row("Mocha sauce", madeInStore, hours(24), "Ambient"),
            row("Frappuccino roast", madeInStore, hours(48), "Ambient"),
            row("Refresha fruit inclusions", d29, days(3), "In an airtight container"),
            row("Toffee nut sprinkles", d29, days(7)),
            row("Cookies & cream powder", d29, days(7)),
            row("Bar mocha powder", d29, days(7)),
            row("Matcha powder", d29, days(7)),
            row("Protein powder blend", d29, days(14)),
            row("Cold foam powder", d29, days(14)),
            row("Caramel drizzle", d29, days(14)),
            row("Peppermint topping", d29, days(14)),
            row("White chocolate mocha sauce", d29, days(14)),
            row("All syrups (core & LTO)", d29, days(30)),
            row("Frappuccino syrup base (coffee / crème)", d29, days(30)),
            row("Nutmeg", d29, months(4)),
            row("Cinnamon", d29, months(5)),
            row("Sugar", d29, months(6)),
        ),
        section(
            "Ambient · Freshly baked components (ambient once opened)",
            row("Neutral glaze", d29, bestBefore),
            row("Icing sugar", d29, bestBefore),
            row("Sea salt", d29, bestBefore),
        ),
        // ---------------- CHILLED DISPLAY ----------------
        section(
            "Chilled · Fresh & prepared",
            row("Festive deli flatbread", days(2), useByOnPack),
            row("Free range egg mayo sandwich", days(2), useByOnPack),
            row("Chicken & bacon caesar flatbread", days(2), useByOnPack),
            row("Egg & spinach protein pot", days(2), useByOnPack),
            row("Mango, strawberry & blueberry fruit pot", days(3), useByOnPack),
            row("All day breakfast bagel", days(3), useByOnPack),
            row("Signature mac & cheese", days(3), useByOnPack),
            row("Mango & passionfruit overnight oats", days(3), useByOnPack),
            row("Signature tiramisu pot", days(4), useByOnPack),
            row("Festive feast toastie", days(4), useByOnPack),
            row("Pigs under blanket roll", days(4), useByOnPack),
            row("Hot honey halloumi & avocado muffin", days(4), useByOnPack),
            row("Core hot eat: toasties, paninis, croissants, breakfast rolls, ciabattas & wraps", days(4), useByOnPack),
            row("Greek style yogurt with berries & granola", days(4), useByOnPack),
            row("Classic porridge (gluten free)", days(5), useByOnPack),
            row("Egg bites / egg white bites", days(7), useByOnPack),
        ),
        section(
            "Chilled · Freshly baked / filled components (ambient once opened)",
            row("Blackberry puck", d29, endOfDay),
        ),
        section(
            "Chilled · Ready to drink",
            row("Still / sparkling water", d29, bestBefore),
            row("Fruit juices, lemonades, juice shots & juice based drinks", days(7), bestBefore),
        ),
        section(
            "Chilled · Beverage / food components (chilled opened)",
            row("Dairy milk", days(8), days(3)),
            row("UHT whipping cream", d29, days(3)),
            row("Vegan soya whip topping", d29, days(5)),
            row("Whipped cream canister 700ml", d29, useByOnPack),
            row("Butter portions", d29, useByOnPack),
        ),
        section(
            "Chilled · Beverage components (ambient storage, chilled opened)",
            row("Refresha beverage bases", d29, days(3), "24 hours if kept ambient"),
            row("Eggnog", d29, days(3)),
            row("Coconut / almond / oat / soya dairy alternatives", d29, days(5)),
            row("Strawberry sauce", d29, days(5), "24 hours if kept ambient"),
            row("Chai concentrate", d29, days(5), "24 hours if kept ambient"),
            row("Lemonade", d29, days(5), "24 hours if kept ambient"),
        ),
        section(
            "Chilled · Freshly baked components (chilled opened)",
            row("Apple filling", d29, days(7)),
        ),
        section(
            "Chilled · Made in store, stored chilled",
            row("Vegan whipped topping (made up in canister)", madeInStore, hours(24)),
            row("Cream cold foam", madeInStore, hours(24)),
            row("Prepared whipped creams (core & LTO)", madeInStore, hours(24)),
            row("Cold brew", madeInStore, days(7)),
        ),
    ).flatten()

    val sections: List<String> = items.map { it.section }.distinct()
}
