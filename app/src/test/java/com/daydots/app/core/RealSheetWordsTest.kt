package com.daydots.app.core

import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Runs the sheet reader over words taken from real PDFs and writes out what it
 * read, for comparing with the sheets. The folder is given by DAYDOTS_SHEET_WORDS;
 * real sheets are work documents and are never kept in this project.
 */
class RealSheetWordsTest {
    @Test fun writeOutEverySheet() {
        val folder = System.getenv("DAYDOTS_SHEET_WORDS")?.let(::File)
        assumeTrue(folder != null && folder.isDirectory)
        folder!!.listFiles { f -> f.extension == "tsv" }!!.sorted().forEach { file ->
            val words = file.readLines().filter { it.isNotBlank() }.map { line ->
                val c = line.split("\t", limit = 6)
                SheetWord(c[0].trimStart('﻿').toInt(), c[5], c[1].toFloat(), c[2].toFloat(), c[3].toFloat(), c[4].toFloat())
            }
            val out = when (val result = SheetParser.parse(words)) {
                SheetResult.NotRecognised -> "NOT RECOGNISED"
                is SheetResult.Sheet -> "# ${result.title} (${result.items.size})\n" + result.items.groupBy { it.item.section }
                    .entries.joinToString("\n") { (section, items) ->
                        "## $section\n" + items.joinToString("\n") { (i, check) ->
                            listOfNotNull(i.name, ShelfLifeRules.describe(i.delivered), ShelfLifeRules.describe(i.life), i.note, check?.let { "!! $it" })
                                .joinToString(" | ")
                        }
                    }
            }
            File(folder, file.nameWithoutExtension + ".out.txt").writeText(out)
        }
    }
}
