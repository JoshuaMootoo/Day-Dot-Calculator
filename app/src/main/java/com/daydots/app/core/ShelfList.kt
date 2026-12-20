package com.daydots.app.core

/** The shelf-life list on the phone: which season it is, and its items in order. */
data class ShelfList(val title: String, val items: List<ShelfItem>) {
    val sections: List<String> get() = items.map { it.section }.distinct()
    val isEmpty: Boolean get() = items.isEmpty()

    /** Adds [item], or replaces the one with the same id. It goes at the end of its section. */
    fun withItem(item: ShelfItem): ShelfList {
        val index = items.indexOfFirst { it.id == item.id }
        if (index >= 0 && items[index].section == item.section) {
            return copy(items = items.toMutableList().also { it[index] = item })
        }
        val others = items.filter { it.id != item.id }
        val end = others.indexOfLast { it.section == item.section }
        return copy(items = if (end < 0) others + item else others.toMutableList().also { it.add(end + 1, item) })
    }

    fun without(id: String): ShelfList = copy(items = items.filter { it.id != id })

    /** Takes out every item whose id is in [ids]; ids not in the list are ignored. */
    fun withoutAll(ids: Collection<String>): ShelfList {
        val gone = ids.toSet()
        return copy(items = items.filter { it.id !in gone })
    }

    /** An id for a new item that nothing else in the list uses. */
    fun freeId(section: String, name: String): String {
        val base = ShelfItem.idFor(section, name)
        val used = items.map { it.id }.toSet()
        return generateSequence(1) { it + 1 }.map { if (it == 1) base else "$base-$it" }.first { it !in used }
    }

    companion object {
        /** A list with nothing in it. */
        val EMPTY = ShelfList("", emptyList())
    }
}

/** How a new sheet differs from the current list. Items are matched by name. */
class SheetChanges(private val old: ShelfList, new: List<ShelfItem>) {
    private val oldByName = old.items.associateBy { key(it.name) }
    private val newNames = new.map { key(it.name) }.toSet()

    val added: Int = new.count { isNew(it) }
    val changed: Int = new.count { before(it) != null }
    val removed: List<ShelfItem> = old.items.filter { key(it.name) !in newNames }

    fun isNew(item: ShelfItem): Boolean = key(item.name) !in oldByName

    /** The old version, if this item is still there but with a different shelf life. */
    fun before(item: ShelfItem): ShelfItem? =
        oldByName[key(item.name)]?.takeIf { it.life != item.life || it.delivered != item.delivered }

    companion object {
        fun key(name: String): String = name.lowercase().filter(Char::isLetterOrDigit)
    }
}

/** How the list is written to storage: one item per line, fields separated by tabs. */
object ShelfListCodec {
    fun encode(list: ShelfList): String = (listOf(escape(list.title)) + list.items.map { i ->
        listOf(i.id, i.section, i.name, encodeLife(i.delivered), encodeLife(i.life), i.note.orEmpty())
            .joinToString("\t", transform = ::escape)
    }).joinToString("\n")

    /** Null when the text is missing or damaged, so the built-in list is used instead. */
    fun decode(text: String?): ShelfList? {
        val lines = text?.split("\n") ?: return null
        val items = lines.drop(1).map { line ->
            val f = line.split("\t").map(::unescape)
            if (f.size != 6) return null
            ShelfItem(
                id = f[0], section = f[1], name = f[2],
                delivered = decodeLife(f[3]) ?: return null, life = decodeLife(f[4]) ?: return null,
                note = f[5].ifEmpty { null },
            )
        }
        return ShelfList(unescape(lines.first()), items)
    }

    private fun encodeLife(life: ShelfLife): String = when (life) {
        is ShelfLife.Days -> "days:${life.days}"
        is ShelfLife.Hours -> "hours:${life.hours}"
        is ShelfLife.Months -> "months:${life.months}"
        ShelfLife.EndOfDay -> "endofday:"
        ShelfLife.MadeInStore -> "made:"
        is ShelfLife.SeePack -> "pack:${life.dateKind}"
        is ShelfLife.Other -> "other:${life.text}"
    }

    private fun decodeLife(text: String): ShelfLife? {
        val value = text.substringAfter(':')
        return when (text.substringBefore(':')) {
            "days" -> value.toIntOrNull()?.let { ShelfLife.Days(it) }
            "hours" -> value.toIntOrNull()?.let { ShelfLife.Hours(it) }
            "months" -> value.toIntOrNull()?.let { ShelfLife.Months(it) }
            "endofday" -> ShelfLife.EndOfDay
            "made" -> ShelfLife.MadeInStore
            "pack" -> ShelfLife.SeePack(value)
            "other" -> ShelfLife.Other(value)
            else -> null
        }
    }

    private fun escape(s: String) = s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "")
    private fun unescape(s: String) = Regex("\\\\(.)").replace(s) {
        when (it.groupValues[1]) { "t" -> "\t"; "n" -> "\n"; else -> it.groupValues[1] }
    }
}
