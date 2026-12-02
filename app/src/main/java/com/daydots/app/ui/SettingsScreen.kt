package com.daydots.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daydots.app.core.DayColours
import com.daydots.app.data.AppTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import java.time.DayOfWeek
import java.time.format.TextStyle as DayNameStyle
import java.util.Locale

@Composable
fun SettingsScreen(
    appTheme: AppTheme,
    onPickApp: (AppTheme) -> Unit,
    onBack: () -> Unit,
    dayColours: Map<DayOfWeek, Int> = DayColours.DEFAULTS,
    onPickDayColour: (DayOfWeek, Int) -> Unit = { _, _ -> },
    onResetDayColours: () -> Unit = {},
) {
    Box(
        Modifier.fillMaxSize().background(HouseGreen).windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settingsBack")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Cream)
                }
                Spacer(Modifier.width(4.dp))
                Text("Settings", color = Cream, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ThemeSection("APP THEME", "Colours of the Day Dots app.", "appTheme", appTheme, onPickApp)
                Spacer(Modifier.height(24.dp))
                DayColourSection(dayColours, onPickDayColour, onResetDayColours)
                Spacer(Modifier.height(24.dp))
                Text(
                    "WIDGET", color = MintGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp, modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Pick \"Day Dots Cream\" or \"Day Dots Green\" when you add the widget to your home screen.",
                    color = Cream.copy(alpha = 0.8f), fontSize = 15.sp, modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ThemeSection(
    title: String,
    subtitle: String,
    tagPrefix: String,
    current: AppTheme,
    onPick: (AppTheme) -> Unit,
) {
    Spacer(Modifier.height(20.dp))
    Text(
        title, color = MintGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        letterSpacing = 2.sp, modifier = Modifier.padding(start = 4.dp),
    )
    Spacer(Modifier.height(4.dp))
    Text(subtitle, color = Cream.copy(alpha = 0.8f), fontSize = 15.sp, modifier = Modifier.padding(start = 4.dp))
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        AppTheme.entries.forEach { theme ->
            ThemeOption(
                theme = theme, selected = theme == current, onClick = { onPick(theme) },
                modifier = Modifier.weight(1f).testTag("${tagPrefix}_${theme.name}"),
            )
        }
    }
}

@Composable
private fun ThemeOption(theme: AppTheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = theme.palette()
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .border(BorderStroke(if (selected) 3.dp else 1.dp, if (selected) Gold else MintGreen.copy(alpha = 0.3f)), shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // A tiny preview of the table in this theme.
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.card)) {
            Box(Modifier.fillMaxWidth().height(22.dp).background(p.band))
            Row(Modifier.fillMaxWidth().background(p.columnHeader).padding(vertical = 4.dp)) {
                Text("Days", color = p.columnHeaderText, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("Use By", color = p.columnHeaderText, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            }
            listOf("1" to "02/12", "7" to "08/12").forEach { (a, b) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Text(a, color = p.rowText, fontSize = 13.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text(b, color = p.dateText, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
                HorizontalDivider(color = p.rowLine)
            }
            Spacer(Modifier.height(6.dp))
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selected) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Gold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(theme.label, color = Cream, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(theme.description, color = Cream.copy(alpha = 0.7f), fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

private fun dayName(day: DayOfWeek): String = day.getDisplayName(DayNameStyle.FULL, Locale.getDefault())

/** One row per day of the week; tap a row to pick that day's sticker colour. */
@Composable
private fun DayColourSection(
    colours: Map<DayOfWeek, Int>,
    onPick: (DayOfWeek, Int) -> Unit,
    onReset: () -> Unit,
) {
    var editingDay by rememberSaveable { mutableStateOf<DayOfWeek?>(null) }
    Text(
        "USE BY DATE COLOURS", color = MintGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        letterSpacing = 2.sp, modifier = Modifier.padding(start = 4.dp),
    )
    Spacer(Modifier.height(4.dp))
    Text(
        "Each use-by date is coloured by its day of the week, like the discard stickers. Tap a day to change its colour.",
        color = Cream.copy(alpha = 0.8f), fontSize = 15.sp, modifier = Modifier.padding(start = 4.dp),
    )
    Spacer(Modifier.height(14.dp))
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .border(BorderStroke(1.dp, MintGreen.copy(alpha = 0.3f)), shape),
    ) {
        DayOfWeek.entries.forEachIndexed { i, day ->
            val argb = colours[day] ?: DayColours.DEFAULTS.getValue(day)
            Row(
                Modifier.fillMaxWidth()
                    .clickable(onClick = { editingDay = day })
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("dayColour_${day.name}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(dayName(day), color = Cream, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                // A small sticker preview in that colour.
                Box(
                    Modifier.width(96.dp).height(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(argb))
                        .border(1.dp, Cream.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        day.getDisplayName(DayNameStyle.SHORT, Locale.getDefault()).removeSuffix("."),
                        color = Color(DayColours.textOn(argb)), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (i < DayOfWeek.entries.size - 1) HorizontalDivider(color = MintGreen.copy(alpha = 0.15f))
        }
    }
    Spacer(Modifier.height(6.dp))
    TextButton(onClick = onReset, modifier = Modifier.testTag("resetDayColours")) {
        Text("Reset to default colours", color = MintGreen, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }

    editingDay?.let { day ->
        val current = colours[day] ?: DayColours.DEFAULTS.getValue(day)
        AlertDialog(
            onDismissRequest = { editingDay = null },
            containerColor = Cream,
            titleContentColor = TextDark,
            shape = CardShape,
            title = { Text("${dayName(day)} colour", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DayColours.CHOICES.chunked(4).forEach { rowColours ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            rowColours.forEach { c ->
                                val selected = c == current
                                Box(
                                    Modifier.size(48.dp).clip(CircleShape).background(Color(c))
                                        .border(if (selected) 3.dp else 1.dp, if (selected) Gold else TextMuted, CircleShape)
                                        .clickable(role = Role.RadioButton) { onPick(day, c); editingDay = null }
                                        .semantics { this.selected = selected }
                                        .testTag("colourChoice_%08X".format(c)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color(DayColours.textOn(c)))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { editingDay = null }) { Text("Cancel", color = CafeGreen, fontWeight = FontWeight.SemiBold) }
            },
        )
    }
}
