package com.daydots.app.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZonedDateTime

/** How long an item lasts once opened / on display, as written on the shelf-life sheets. */
sealed interface ShelfLife {
    data class Days(val days: Int) : ShelfLife
    data class Hours(val hours: Int) : ShelfLife
    data class Months(val months: Int) : ShelfLife
    data object EndOfDay : ShelfLife
    /** No fixed time: use the date printed on the pack ("best before" or "use by"). */
    data class SeePack(val dateKind: String) : ShelfLife
}

/** What the use-by cell shows for an item. */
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
}

data class ShelfItem(
    val section: String,
    val name: String,
    val life: ShelfLife,
    /** Extra wording from the sheet, shown small under the name. */
    val note: String? = null,
) {
    /** Stable id used to remember which items are shown. */
    val id: String = (section + "|" + name).lowercase().replace(Regex("[^a-z0-9|]+"), "-").trim('-')
}

object ShelfLifeRules {
    /**
     * Use-by for an item, worked out from [now] with the same rule as the main list:
     * days and months count whole calendar days from today (1 day = tomorrow);
     * hours count real hours from now.
     */
    fun useBy(now: ZonedDateTime, life: ShelfLife): UseBy = when (life) {
        is ShelfLife.Days -> UseBy.OnDate(now.toLocalDate().plusDays(life.days.toLong()))
        is ShelfLife.Months -> UseBy.OnDate(now.toLocalDate().plusMonths(life.months.toLong()))
        is ShelfLife.Hours -> UseBy.OnDateAt(now.plusHours(life.hours.toLong()).toLocalDateTime())
        ShelfLife.EndOfDay -> UseBy.EndOfDay(now.toLocalDate())
        is ShelfLife.SeePack -> UseBy.SeePack("See ${life.dateKind} date on pack")
    }

    /** The shelf life in words, e.g. "3 days", "24 hours", "End of day". */
    fun describe(life: ShelfLife): String = when (life) {
        is ShelfLife.Days -> if (life.days == 1) "1 day" else "${life.days} days"
        is ShelfLife.Hours -> "${life.hours} hours"
        is ShelfLife.Months -> if (life.months == 1) "1 month" else "${life.months} months"
        ShelfLife.EndOfDay -> "End of day"
        is ShelfLife.SeePack -> "Use ${life.dateKind} date on pack"
    }
}

/**
 * Items typed up from the Holiday FY27 shelf-life sheets (ambient and chilled),
 * using the "shelf life on display / once opened" column, in the sheets' order.
 */
object ShelfLifeCatalog {
    private const val BB = "best before"
    private const val UB = "use by"

    private fun days(n: Int) = ShelfLife.Days(n)
    private fun hours(n: Int) = ShelfLife.Hours(n)
    private fun months(n: Int) = ShelfLife.Months(n)
    private val endOfDay = ShelfLife.EndOfDay
    private val bestBefore = ShelfLife.SeePack(BB)
    private val useByOnPack = ShelfLife.SeePack(UB)

    private fun section(title: String, vararg items: Pair<String, ShelfLife>) =
        items.map { (name, life) -> ShelfItem(title, name, life) }

    private fun section(title: String, items: List<ShelfItem>) = items.map { it.copy(section = title) }

    val items: List<ShelfItem> = listOf(
        // ---------------- AMBIENT DISPLAY ----------------
        section(
            "Ambient · Made in store bakery (frozen storage)",
            listOf(
                ShelfItem("", "Bake in store pastries & premium pastries", endOfDay,
                    "Once baked. Frozen unbaked: see best before date on outer packaging"),
                ShelfItem("", "Loaded bake in store cookies", hours(24),
                    "Once baked. Frozen unbaked: see best before date on outer packaging"),
            ),
        ),
        section(
            "Ambient · Bakery",
            listOf(
                ShelfItem("", "Pastries (Bridor): pain au chocolat, butter croissant, almond croissant", days(2),
                    "Day 1: display until 11:00am, then store in a food safe container and day dot. Day 2: sell by 11:00am or mark out"),
                ShelfItem("", "Red velvet scroll", hours(24)),
                ShelfItem("", "Muffins", hours(24)),
                ShelfItem("", "Luxury fruit toast", endOfDay),
                ShelfItem("", "Cinnamon buns in tray", days(2)),
                ShelfItem("", "Chocolate orange cake cube", days(2)),
                ShelfItem("", "Sticky toffee pecan cake", days(2)),
                ShelfItem("", "Carrot cake", days(3)),
                ShelfItem("", "Loaded choc chunk / choc & hazelnut cookie", days(2)),
                ShelfItem("", "Christmas tree brownie", days(3)),
                ShelfItem("", "Cake pops", days(3)),
                ShelfItem("", "Loaf cakes", days(2)),
                ShelfItem("", "Chocolate caramel shortbread", days(4)),
                ShelfItem("", "Gluten free granola bar", bestBefore),
                ShelfItem("", "Caramelised biscuit chocolate bar", bestBefore),
                ShelfItem("", "Santa bearista gingerbread cookie", bestBefore),
                ShelfItem("", "Mini chocolate chip panettone", bestBefore),
                ShelfItem("", "Popcorn (salted / sweet)", bestBefore),
                ShelfItem("", "Other packaged impulse", bestBefore),
            ),
        ),
        section(
            "Ambient · Beverage components (ambient once opened)",
            listOf(
                ShelfItem("", "Teavana green (for iced tea)", hours(12), "Made in store, ambient"),
                ShelfItem("", "Mocha sauce", hours(24), "Made in store, ambient"),
                ShelfItem("", "Frappuccino roast", hours(48), "Made in store, ambient"),
                ShelfItem("", "Refresha fruit inclusions", days(3), "In an airtight container"),
                ShelfItem("", "Toffee nut sprinkles", days(7)),
                ShelfItem("", "Cookies & cream powder", days(7)),
                ShelfItem("", "Bar mocha powder", days(7)),
                ShelfItem("", "Matcha powder", days(7)),
                ShelfItem("", "Protein powder blend", days(14)),
                ShelfItem("", "Cold foam powder", days(14)),
                ShelfItem("", "Caramel drizzle", days(14)),
                ShelfItem("", "Peppermint topping", days(14)),
                ShelfItem("", "White chocolate mocha sauce", days(14)),
                ShelfItem("", "All syrups (core & LTO)", days(30)),
                ShelfItem("", "Frappuccino syrup base (coffee / crème)", days(30)),
                ShelfItem("", "Nutmeg", months(4)),
                ShelfItem("", "Cinnamon", months(5)),
                ShelfItem("", "Sugar", months(6)),
            ),
        ),
        section(
            "Ambient · Freshly baked components (ambient once opened)",
            "Neutral glaze" to bestBefore,
            "Icing sugar" to bestBefore,
            "Sea salt" to bestBefore,
        ),
        // ---------------- CHILLED DISPLAY ----------------
        section(
            "Chilled · Fresh & prepared",
            "Festive deli flatbread" to useByOnPack,
            "Free range egg mayo sandwich" to useByOnPack,
            "Chicken & bacon caesar flatbread" to useByOnPack,
            "Egg & spinach protein pot" to useByOnPack,
            "Mango, strawberry & blueberry fruit pot" to useByOnPack,
            "All day breakfast bagel" to useByOnPack,
            "Signature mac & cheese" to useByOnPack,
            "Mango & passionfruit overnight oats" to useByOnPack,
            "Signature tiramisu pot" to useByOnPack,
            "Festive feast toastie" to useByOnPack,
            "Pigs under blanket roll" to useByOnPack,
            "Hot honey halloumi & avocado muffin" to useByOnPack,
            "Core hot eat: toasties, paninis, croissants, breakfast rolls, ciabattas & wraps" to useByOnPack,
            "Greek style yogurt with berries & granola" to useByOnPack,
            "Classic porridge (gluten free)" to useByOnPack,
            "Egg bites / egg white bites" to useByOnPack,
        ),
        section(
            "Chilled · Freshly baked / filled components (ambient once opened)",
            "Blackberry puck" to endOfDay,
        ),
        section(
            "Chilled · Ready to drink",
            "Still / sparkling water" to bestBefore,
            "Fruit juices, lemonades, juice shots & juice based drinks" to bestBefore,
        ),
        section(
            "Chilled · Beverage / food components (chilled opened)",
            "Dairy milk" to days(3),
            "UHT whipping cream" to days(3),
            "Vegan soya whip topping" to days(5),
            "Whipped cream canister 700ml" to useByOnPack,
            "Butter portions" to useByOnPack,
        ),
        section(
            "Chilled · Beverage components (ambient storage, chilled opened)",
            listOf(
                ShelfItem("", "Refresha beverage bases", days(3), "24 hours if kept ambient"),
                ShelfItem("", "Eggnog", days(3)),
                ShelfItem("", "Coconut / almond / oat / soya dairy alternatives", days(5)),
                ShelfItem("", "Strawberry sauce", days(5), "24 hours if kept ambient"),
                ShelfItem("", "Chai concentrate", days(5), "24 hours if kept ambient"),
                ShelfItem("", "Lemonade", days(5), "24 hours if kept ambient"),
            ),
        ),
        section(
            "Chilled · Freshly baked components (chilled opened)",
            "Apple filling" to days(7),
        ),
        section(
            "Chilled · Made in store, stored chilled",
            "Vegan whipped topping (made up in canister)" to hours(24),
            "Cream cold foam" to hours(24),
            "Prepared whipped creams (core & LTO)" to hours(24),
            "Cold brew" to days(7),
        ),
    ).flatten()

    val sections: List<String> = items.map { it.section }.distinct()
}
