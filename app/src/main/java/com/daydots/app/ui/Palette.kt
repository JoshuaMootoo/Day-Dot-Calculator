package com.daydots.app.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.daydots.app.data.AppTheme

// Coffee-house colours: deep greens, cream and a warm gold.
val HouseGreen = Color(0xFF1E3932)
val CafeGreen = Color(0xFF00704A)
val DeepGreen = Color(0xFF006241)
val BandGreen = Color(0xFF00573A)
val LiftGreen = Color(0xFF1A7F5A)
val MintGreen = Color(0xFFD4E9E2)
val Cream = Color(0xFFF2F0EB)
val RowLine = Color(0xFFE0DCD2)
val Gold = Color(0xFFCBA258)
val TextDark = Color(0xFF1E3932)
val TextMuted = Color(0xFF6B7D77)
val DangerRed = Color(0xFFB3261E)

/** Every colour the screen uses, so a theme can swap them all at once. */
data class Palette(
    val screen: Color,
    val card: Color,
    val band: Color,
    val bandLabel: Color,
    val bandText: Color,
    val columnHeader: Color,
    val columnHeaderText: Color,
    val columnDivider: Color,
    val rowText: Color,
    val dateText: Color,
    val rowLine: Color,
    val muted: Color,
    val dragging: Color,
    val dialog: Color,
    val dialogText: Color,
    val primaryButton: Color,
    val primaryButtonText: Color,
    val textButton: Color,
    val danger: Color,
)

val CreamPalette = Palette(
    screen = HouseGreen, card = Cream, band = CafeGreen, bandLabel = MintGreen, bandText = Color.White,
    columnHeader = MintGreen, columnHeaderText = DeepGreen, columnDivider = CafeGreen.copy(alpha = 0.3f),
    rowText = TextDark, dateText = CafeGreen, rowLine = RowLine, muted = TextMuted, dragging = MintGreen,
    dialog = Cream, dialogText = TextDark, primaryButton = CafeGreen, primaryButtonText = Color.White,
    textButton = CafeGreen, danger = DangerRed,
)

val GreenPalette = Palette(
    screen = HouseGreen, card = CafeGreen, band = BandGreen, bandLabel = MintGreen, bandText = Color.White,
    columnHeader = LiftGreen, columnHeaderText = Color.White, columnDivider = Color.White.copy(alpha = 0.3f),
    rowText = Color.White, dateText = Color.White, rowLine = Color.White.copy(alpha = 0.18f),
    muted = MintGreen, dragging = LiftGreen, dialog = CafeGreen, dialogText = Color.White,
    primaryButton = Cream, primaryButtonText = DeepGreen, textButton = MintGreen, danger = Color(0xFFFFB4AB),
)

fun AppTheme.palette(): Palette = when (this) {
    AppTheme.CREAM -> CreamPalette
    AppTheme.GREEN -> GreenPalette
}

val LocalPalette = staticCompositionLocalOf { CreamPalette }
