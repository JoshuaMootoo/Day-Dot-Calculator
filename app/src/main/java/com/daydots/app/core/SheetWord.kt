package com.daydots.app.core

/** One word on a PDF page, with its position in points from the top left. */
data class SheetWord(
    val page: Int,
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val centreX: Float get() = (left + right) / 2
    val centreY: Float get() = (top + bottom) / 2
    val height: Float get() = bottom - top
}
