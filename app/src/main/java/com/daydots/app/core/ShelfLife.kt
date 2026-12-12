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

/**
 * The list the app starts with: the Holiday FY27 sheet (ambient and chilled), exactly
 * as importing its PDF would read it. Later seasons are imported in the app.
 */
object ShelfLifeCatalog {
    private fun days(n: Int) = ShelfLife.Days(n)
    private fun hours(n: Int) = ShelfLife.Hours(n)
    private fun months(n: Int) = ShelfLife.Months(n)
    private val endOfDay = ShelfLife.EndOfDay
    private val bestBefore = ShelfLife.SeePack("best before")
    private val useByOnPack = ShelfLife.SeePack("use by")
    private val madeInStore = ShelfLife.MadeInStore

    /** One row: name, delivered column, once opened column, optional note. */
    private class Row(val name: String, val delivered: ShelfLife, val opened: ShelfLife, val note: String? = null)

    private fun row(name: String, delivered: ShelfLife, opened: ShelfLife, note: String? = null) =
        Row(name, delivered, opened, note)

    private fun section(title: String, vararg rows: Row) =
        rows.map { ShelfItem(title, it.name, it.delivered, it.opened, it.note) }

    val items: List<ShelfItem> = listOf(
        section(
            "Ambient · Made in store bakery (frozen storage, ambient display)",
            row("Bake in store pastries & premium pastries", days(29), endOfDay, "Baked ambient (Refer to best before date on outer packaging - frozen unbaked)"),
            row("Loaded bake in store cookies", days(29), hours(24), "Baked ambient (Refer to best before date on outer packaging - frozen unbaked)"),
        ),
        section(
            "Ambient · Bakery (ambient storage, ambient display)",
            row("Pastries (Bridor) (Pain au Chocolat, Butter Croissant, Almond Croissant)", days(2), days(2), "Day 1: Display until 11:00am, store in food safe container & Day Dot. Day 2: Sell by 11:00am or markout"),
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
            row("Caramelised biscuit chocolate bar", days(29), bestBefore),
            row("Santa bearista gingerbread cookie", days(29), bestBefore),
            row("Mini chocolate chip panettone", days(29), bestBefore),
            row("Popcorn – salted/sweet & salted", days(29), bestBefore),
            row("Other packaged impulse (e.g. Biscuits/ Crisps)", days(29), bestBefore),
        ),
        section(
            "Ambient · Beverage components (ambient storage, ambient once opened display)",
            row("Teavana green (for iced tea)", madeInStore, hours(12), "Ambient"),
            row("Mocha sauce", madeInStore, hours(24), "Ambient"),
            row("Frappuccino roast", madeInStore, hours(48), "Ambient"),
            row("Starbucks® Refresha™ fruit inclusions", days(29), days(3), "In airtight container"),
            row("Toffee nut sprinkles", days(29), days(7)),
            row("Cookies & cream powder", days(29), days(7)),
            row("Bar mocha powder", days(29), days(7)),
            row("Matcha powder", days(29), days(7)),
            row("Protein powder blend", days(29), days(14)),
            row("Cold foam powder", days(29), days(14)),
            row("Caramel drizzle", days(29), days(14)),
            row("Peppermint topping", days(29), days(14)),
            row("White chocolate mocha sauce", days(29), days(14)),
            row("All syrups (core & LTO)", days(29), days(30)),
            row("Frappuccino syrup base (coffee/crème)", days(29), days(30)),
            row("Nutmeg", days(29), months(4)),
            row("Cinnamon", days(29), months(5)),
            row("Sugar", days(29), months(6)),
        ),
        section(
            "Ambient · Freshly baked components (ambient storage, ambient once opened display)",
            row("Neutral glaze", days(29), bestBefore),
            row("Icing sugar", days(29), bestBefore),
            row("Sea salt", days(29), bestBefore),
        ),
        section(
            "Chilled · Fresh & prepared (chilled storage, chilled display)",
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
            row("Core hot eat toasties, paninis, croissants, breakfast rolls, ciabattas & wraps", days(4), useByOnPack),
            row("Greek style yogurt with berries & granola", days(4), useByOnPack),
            row("Classic porridge (gluten free)", days(5), useByOnPack),
            row("Egg bites / egg white bites", days(7), useByOnPack),
        ),
        section(
            "Chilled · Freshly baked/filled components (frozen storage, ambient once opened)",
            row("Blackberry puck", days(29), endOfDay),
        ),
        section(
            "Chilled · RTD (ambient storage, chilled display)",
            row("Still / sparkling water", days(29), bestBefore),
        ),
        section(
            "Chilled · Ready to drink (RTD) (chilled storage, chilled display)",
            row("RTD (fruit juices /lemonades / juice shots / juice based drinks)", days(7), bestBefore),
        ),
        section(
            "Chilled · Beverage/food components (chilled storage, chilled opened)",
            row("Dairy milk", days(8), days(3)),
            row("UHT whipping cream 1L", days(29), days(3)),
            row("Vegan soya whip topping", days(29), days(5)),
            row("Whipped cream canister 700ml", days(29), useByOnPack),
            row("Butter portions", days(29), useByOnPack),
        ),
        section(
            "Chilled · Beverage components (ambient storage, chilled opened)",
            row("Refresha beverage bases", days(29), days(3), "24 hours ambient"),
            row("Eggnog", days(29), days(3)),
            row("Coconut/ almond / oat / soya dairy alternatives", days(29), days(5)),
            row("Strawberry sauce", days(29), days(5), "24 hours ambient"),
            row("Chai concentrate", days(29), days(5), "24 hours ambient"),
            row("Lemonade", days(29), days(5), "24 hours ambient"),
        ),
        section(
            "Chilled · Freshly baked components (ambient storage, chilled opened)",
            row("Apple filling", days(29), days(7)),
        ),
        section(
            "Chilled · Beverage components (made in store, stored chilled)",
            row("Vegan whipped topping - made up in canister", madeInStore, hours(24)),
            row("Cream cold foam", madeInStore, hours(24)),
            row("Prepared whipped creams (core & LTO)", madeInStore, hours(24)),
            row("Cold brew", madeInStore, days(7)),
        ),
    ).flatten()

    val list = ShelfList("Holiday FY27", items)
}
