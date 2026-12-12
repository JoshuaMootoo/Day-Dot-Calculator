package com.daydots.app.data

import android.graphics.pdf.PdfRenderer
import android.graphics.pdf.models.selection.SelectionBoundary
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.annotation.RequiresApi
import com.daydots.app.core.SheetWord

/**
 * Reads the words and their positions from a PDF, using Android's own PDF
 * reader (Android 15 and newer). Nothing leaves the phone.
 */
object PdfSheetReader {
    val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    fun readWords(file: ParcelFileDescriptor): List<SheetWord> = PdfRenderer(file).use { pdf ->
        (0 until pdf.pageCount).flatMap { index ->
            pdf.openPage(index).use { page -> pageWords(page, index) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun pageWords(page: PdfRenderer.Page, index: Int): List<SheetWord> {
        val text = page.textContents.joinToString("") { it.text }
        return Regex("\\S+").findAll(text).mapNotNull { word ->
            val selected = page.selectContent(
                SelectionBoundary(word.range.first), SelectionBoundary(word.range.last + 1),
            ) ?: return@mapNotNull null
            val boxes = selected.selectedTextContents.flatMap { it.bounds }
            if (boxes.isEmpty()) return@mapNotNull null
            SheetWord(
                page = index, text = word.value,
                left = boxes.minOf { it.left }, top = boxes.minOf { it.top },
                right = boxes.maxOf { it.right }, bottom = boxes.maxOf { it.bottom },
            )
        }.toList()
    }
}
