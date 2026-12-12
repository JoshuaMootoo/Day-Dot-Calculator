package com.daydots.app.core

import kotlin.math.abs

/** One row read from a sheet. [check] says why it should be looked at, if anything seems odd. */
data class ParsedItem(val item: ShelfItem, val check: String? = null)

sealed interface SheetResult {
    data class Sheet(val title: String, val items: List<ParsedItem>) : SheetResult
    /** The PDF has no table in the expected layout (or is only a picture). */
    data object NotRecognised : SheetResult
}

/**
 * Turns the words of a shelf-life PDF into items. Expects the usual layout:
 * Product | Minimum shelf life delivered to store | Shelf life on display / once opened,
 * with section bands in between. No Android code here, so it can be unit tested.
 */
object SheetParser {
    /** Words on one line that belong together (one cell's worth). */
    private class Segment(val words: List<SheetWord>) {
        val text = words.joinToString(" ") { it.text }
        val left = words.minOf { it.left }
        val right = words.maxOf { it.right }
        val centreX = (left + right) / 2
        val centreY = (words.minOf { it.top } + words.maxOf { it.bottom }) / 2
    }

    private class Columns(val product: Float, val delivered: Float, val opened: Float, val bottom: Float) {
        fun of(s: Segment): Int = listOf(product, delivered, opened)
            .withIndex().minBy { abs(it.value - s.centreX) }.index
    }

    fun parse(words: List<SheetWord>): SheetResult {
        val pages = words.groupBy { it.page }.toSortedMap().values.map { segments(it) }
        val items = pages.flatMap { parsePage(it) }
        if (items.isEmpty()) return SheetResult.NotRecognised
        val title = pages.asSequence().flatten().map { it.text }
            .firstOrNull { Regex("FY\\s?\\d\\d").containsMatchIn(it) && it.contains("shelf life", ignoreCase = true) }
            ?.replace(Regex("(?i)shelf life|^\\s*UK\\b"), "")?.trim()?.let(::tidyTitle)
        return SheetResult.Sheet(title ?: "Imported sheet", withUniqueIds(items))
    }

    // ---- Finding lines, columns and rows ----

    private fun segments(words: List<SheetWord>): List<Segment> {
        val height = words.map { it.height }.sorted()[words.size / 2]
        val lines = mutableListOf<MutableList<SheetWord>>()
        words.sortedBy { it.centreY }.forEach { word ->
            val line = lines.lastOrNull()
            if (line != null && abs(line.map { it.centreY }.average() - word.centreY) < height * 0.55) line += word
            else lines += mutableListOf(word)
        }
        return lines.flatMap { line ->
            val parts = mutableListOf<MutableList<SheetWord>>()
            line.sortedBy { it.left }.forEach { word ->
                val part = parts.lastOrNull()
                if (part != null && word.left - part.last().right < height * 1.2f) part += word
                else parts += mutableListOf(word)
            }
            parts.map(::Segment)
        }
    }

    private fun findColumns(page: List<Segment>): Columns? {
        val product = page.firstOrNull { it.text.equals("PRODUCT", ignoreCase = true) } ?: return null
        fun near(s: Segment) = abs(s.centreY - product.centreY) < 25
        val delivered = page.firstOrNull { near(it) && it.text.contains("DELIVERED", ignoreCase = true) } ?: return null
        val opened = page.firstOrNull { near(it) && it.text.contains("ONCE OPENED", ignoreCase = true) } ?: return null
        val bottom = page.filter { near(it) && (it === product || it === delivered || it === opened || isHeaderTail(it)) }
            .maxOf { s -> s.words.maxOf { it.bottom } }
        return Columns(product.centreX, delivered.centreX, opened.centreX, bottom)
    }

    private fun isHeaderTail(s: Segment) = s.text.contains("INCLUDES DISPLAY LIFE", ignoreCase = true)

    /** A band across the table, such as "CAKES - AMBIENT STORAGE - AMBIENT DISPLAY". */
    private fun isSection(s: Segment, column: Int) = column == 1 && Regex("\\s[-–]\\s").containsMatchIn(s.text) &&
        Regex("(?i)storage|display|opened|chilled").containsMatchIn(s.text)

    private fun isFooter(s: Segment) = s.words.size == 1 && s.text.contains('_')

    private fun parsePage(page: List<Segment>): List<ParsedItem> {
        val columns = findColumns(page) ?: return emptyList()
        val place = page.filter { it.centreY < columns.bottom }.map { it.text }
            .firstNotNullOfOrNull { Regex("(?i)^(ambient|chilled)\\b.*display").find(it)?.groupValues?.get(1) }
            ?.lowercase()?.replaceFirstChar(Char::uppercase)
        val body = page.filter { it.centreY > columns.bottom && !isFooter(it) && !isHeaderTail(it) }

        val result = mutableListOf<ParsedItem>()
        var section = place ?: "Other"
        var rows = mutableListOf<Segment>()
        body.sortedBy { it.centreY }.forEach { segment ->
            if (isSection(segment, columns.of(segment))) {
                result += parseRows(section, rows, columns)
                rows = mutableListOf()
                section = listOfNotNull(place, sectionName(segment.text)).joinToString(" · ")
            } else {
                rows += segment
            }
        }
        result += parseRows(section, rows, columns)
        return result
    }

    /**
     * Splits one section into rows. Every row has exactly one line in the
     * "delivered" column, and the other two cells are centred on it, so the
     * lines of each column are shared out to best match those centres.
     */
    private fun parseRows(section: String, body: List<Segment>, columns: Columns): List<ParsedItem> {
        val anchors = body.filter { columns.of(it) == 1 }.sortedBy { it.centreY }
        if (anchors.isEmpty()) return emptyList()
        val centres = anchors.map { it.centreY }
        val names = shareOut(linesOf(body.filter { columns.of(it) == 0 }), centres)
        val opened = shareOut(linesOf(body.filter { columns.of(it) == 2 }), centres)

        return anchors.mapIndexed { i, anchor ->
            val name = tidyName(names[i].lines.flatten().joinToString(" ") { it.text })
            val deliveredValue = readValue(anchor.text)
            val openedValue = readValue(cellText(opened[i].lines, columns.opened))
            val off = maxOf(names[i].offset, opened[i].offset)
            val check = when {
                name.isBlank() -> "The name is missing"
                openedValue.life is ShelfLife.Other || deliveredValue.life is ShelfLife.Other -> "Not a normal shelf life"
                off > 6f -> "Please check this row lines up with the sheet"
                else -> null
            }
            ParsedItem(ShelfItem(section, name, deliveredValue.life, openedValue.life, openedValue.note), check)
        }
    }

    private fun linesOf(segments: List<Segment>): List<List<Segment>> {
        val lines = mutableListOf<MutableList<Segment>>()
        segments.sortedBy { it.centreY }.forEach { s ->
            val line = lines.lastOrNull()
            if (line != null && abs(line.first().centreY - s.centreY) < 3f) line += s else lines += mutableListOf(s)
        }
        return lines.map { line -> line.sortedBy { it.left } }
    }

    private class Share(val lines: List<List<Segment>>, val offset: Float)

    /** Gives each row a run of neighbouring lines so that each run is centred on its row. */
    private fun shareOut(lines: List<List<Segment>>, centres: List<Float>): List<Share> {
        val n = lines.size
        val y = lines.map { it.first().centreY }
        fun cost(from: Int, to: Int, row: Int): Float =
            if (from == to) EMPTY_CELL else abs((y[from] + y[to - 1]) / 2 - centres[row])

        // best[r][k]: lowest total for the first r rows using the first k lines.
        val best = Array(centres.size + 1) { FloatArray(n + 1) { Float.MAX_VALUE } }
        val from = Array(centres.size + 1) { IntArray(n + 1) }
        best[0][0] = 0f
        for (r in 1..centres.size) for (k in 0..n) for (j in 0..k) {
            if (best[r - 1][j] == Float.MAX_VALUE) continue
            val total = best[r - 1][j] + cost(j, k, r - 1)
            if (total < best[r][k]) { best[r][k] = total; from[r][k] = j }
        }
        val shares = arrayOfNulls<Share>(centres.size)
        var k = n
        for (r in centres.size downTo 1) {
            val j = from[r][k]
            shares[r - 1] = Share(lines.subList(j, k), if (j == k) 0f else cost(j, k, r - 1))
            k = j
        }
        // Stray text below the table (page marks and the like) is not part of the last row.
        var last = shares.last()!!
        while (last.lines.size > 1 && last.offset > 6f) {
            val shorter = last.lines.dropLast(1)
            val offset = abs((shorter.first().first().centreY + shorter.last().first().centreY) / 2 - centres.last())
            if (offset >= last.offset) break
            last = Share(shorter, offset)
        }
        shares[shares.lastIndex] = last
        return shares.map { it!! }
    }

    private const val EMPTY_CELL = 200f

    /** Joins a cell's lines. A cell split in two (Day 1 | Day 2) is read left side first. */
    private fun cellText(lines: List<List<Segment>>, centre: Float): String {
        val (middle, sides) = lines.flatten().partition { abs(it.centreX - centre) < 12 }
        val (left, right) = sides.partition { it.centreX < centre }
        return (middle + left + right).joinToString(" ") { it.text }
    }

    // ---- Reading values and tidying names ----

    data class Value(val life: ShelfLife, val note: String?)

    private val amount = Regex("(?i)(\\d+)\\s*(hours?|hrs?|days?|weeks?|months?)\\b")
    private val endOfDay = Regex("(?i)end of day")
    private val onPack = Regex("(?i)refer to (best before|use by)( date)?( on (outer )?pack(aging)?)?")
    private val madeInStore = Regex("(?i)made in store")

    /** Reads a shelf-life cell. The first thing it says is the value; anything after becomes a note. */
    fun readValue(text: String): Value {
        val clean = text.trim().replace(Regex("\\s+"), " ")
        val match = listOfNotNull(amount.find(clean), endOfDay.find(clean), onPack.find(clean), madeInStore.find(clean))
            .minByOrNull { it.range.first } ?: return Value(ShelfLife.Other(clean.ifEmpty { "Not given" }), null)
        val word = match.value.lowercase()
        val number = match.groupValues.getOrNull(1)?.toIntOrNull()
        val life = when {
            number != null -> {
                val unit = match.groupValues[2].lowercase()
                when {
                    unit.startsWith("h") -> ShelfLife.Hours(number)
                    unit.startsWith("w") -> ShelfLife.Days(number * 7)
                    unit.startsWith("m") -> ShelfLife.Months(number)
                    else -> ShelfLife.Days(number)
                }
            }
            word.startsWith("end") -> ShelfLife.EndOfDay
            word.startsWith("made") -> ShelfLife.MadeInStore
            else -> ShelfLife.SeePack(match.groupValues[1].lowercase())
        }
        return Value(life, tidyNote(clean.removeRange(match.range)))
    }

    private fun tidyNote(rest: String): String? {
        var note = rest.trim().trim('-', '–', '/', ' ')
        if (note.startsWith("(") && note.indexOf(')') == note.lastIndex) note = note.drop(1).dropLast(1)
        note = note.replace(Regex("\\s*\\bDay (\\d)\\b:?\\s*"), ". Day $1: ").trimStart('.', ' ')
        return note.trim().replaceFirstChar(Char::uppercase).ifEmpty { null }
    }

    private val keepCapitals = setOf("UHT", "RTD", "LTO", "BAU", "GF", "PB", "SF", "VE", "BLT", "UK", "PSL", "BBQ")
    private val properNames = setOf(
        "teavana", "frappuccino", "starbucks", "refresha", "bridor", "christmas", "easter", "valentine",
        "victoria", "greek", "mexican", "marmite", "pepsi", "poppi", "santa", "biscoff", "lotus", "york",
    )

    /** "LEMON CAKE" becomes "Lemon cake"; names that already use small letters are left alone. */
    fun tidyName(raw: String): String {
        val words = raw.trim().replace(Regex("\\s+"), " ").replace(" ,", ",").split(" ").map { word ->
            Regex("[\\p{L}]+(?:['’][\\p{L}]+)?").replace(word) { m ->
                val w = m.value
                when {
                    w.any { it.isLowerCase() } || w in keepCapitals -> w
                    w.length <= 2 && word.any { it.isDigit() } -> if (w == "ML") "ml" else w
                    w.lowercase() in properNames -> w.lowercase().replaceFirstChar(Char::uppercase)
                    else -> w.lowercase()
                }
            }
        }
        return words.joinToString(" ").replaceFirstChar(Char::uppercase)
    }

    private fun sectionName(raw: String): String {
        val parts = raw.trim().split(Regex("\\s+[-–]\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        val rest = parts.drop(1).joinToString(", ") { it.lowercase() }
        return tidyName(parts.first()) + if (rest.isEmpty()) "" else " ($rest)"
    }

    private fun tidyTitle(raw: String): String = raw.replace(Regex("\\s+"), " ").split(" ").joinToString(" ") { word ->
        if (word.startsWith("FY")) word
        else word.split("/").joinToString("/") { it.lowercase().replaceFirstChar(Char::uppercase) }
    }

    private fun withUniqueIds(items: List<ParsedItem>): List<ParsedItem> {
        val seen = mutableSetOf<String>()
        return items.map { parsed ->
            var id = parsed.item.id
            var n = 2
            while (!seen.add(id)) id = parsed.item.id + "-" + n++
            if (id == parsed.item.id) parsed else parsed.copy(item = parsed.item.copy(id = id))
        }
    }
}
