package com.daydots.app.core

/** A small made-up list for tests. Real sheets are work documents and are never kept in this project. */
object SampleShelfList {
    private fun item(section: String, name: String, delivered: ShelfLife, opened: ShelfLife, note: String? = null) =
        ShelfItem(section, name, delivered, opened, note)

    val list = ShelfList(
        "Sample FY30",
        listOf(
            item("Ambient · Cakes", "Lemon cake", ShelfLife.Days(3), ShelfLife.Hours(24)),
            item("Ambient · Cakes", "Fruit loaf", ShelfLife.Days(4), ShelfLife.EndOfDay),
            item("Ambient · Cakes", "Nut bar", ShelfLife.Days(14), ShelfLife.SeePack("best before")),
            item("Chilled · Drinks", "Plain milk", ShelfLife.Days(6), ShelfLife.Days(2)),
            item("Chilled · Drinks", "Pear syrup", ShelfLife.Days(40), ShelfLife.Months(9), "Keep the lid on"),
            item("Chilled · Drinks", "Iced mix", ShelfLife.MadeInStore, ShelfLife.Days(7)),
        ),
    )
}
