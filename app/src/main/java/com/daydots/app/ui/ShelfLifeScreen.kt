package com.daydots.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daydots.app.core.DayColours
import com.daydots.app.core.DayDots
import com.daydots.app.core.ShelfItem
import com.daydots.app.core.ShelfLife
import com.daydots.app.core.ShelfLifeCatalog
import com.daydots.app.core.ShelfLifeRules
import com.daydots.app.core.UseBy
import java.time.DayOfWeek
import java.time.ZonedDateTime

/**
 * The work shelf-life list: every item from the sheets with its use-by date
 * worked out from now. "Choose" picks which items are shown.
 */
@Composable
fun ShelfLifeScreen(
    now: ZonedDateTime,
    hidden: Set<String>,
    dayColours: Map<DayOfWeek, Int> = DayColours.DEFAULTS,
    onSetShown: (id: String, shown: Boolean) -> Unit,
    onSetAllShown: (ids: Collection<String>, shown: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalPalette.current
    // Always opens on "Once opened", the column used for day dots.
    var showDelivered by rememberSaveable { mutableStateOf(false) }
    val onShowDelivered: (Boolean) -> Unit = { showDelivered = it }
    var choosing by rememberSaveable { mutableStateOf(false) }
    val all = ShelfLifeCatalog.items
    val visible = if (choosing) all else all.filter { it.id !in hidden }

    Box(
        Modifier.fillMaxSize().background(p.screen).windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            // Top bar: back, title, Choose / Done.
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("shelfBack")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Cream)
                }
                Text(
                    "Shelf life", color = Cream, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { choosing = !choosing },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (choosing) Gold else MintGreen, contentColor = TextDark,
                    ),
                    modifier = Modifier.testTag("chooseButton"),
                ) { Text(if (choosing) "Done" else "Choose", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            }

            // Current date and time, the moment every use-by below is worked out from.
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.band)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    DayDots.formatWeekdayDate(now.toLocalDate()), color = p.bandText, fontSize = 22.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).testTag("shelfDate"),
                )
                Text(DayDots.formatTime(now.toLocalTime()), color = p.bandText, fontSize = 18.sp)
            }
            Spacer(Modifier.height(10.dp))

            // Switch between the sheet's two columns.
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(MintGreen.copy(alpha = 0.18f)).padding(4.dp),
            ) {
                listOf(false to "Once opened", true to "Delivered").forEach { (delivered, label) ->
                    val selected = showDelivered == delivered
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(50))
                            .background(if (selected) MintGreen else Color.Transparent)
                            .clickable { onShowDelivered(delivered) }
                            .padding(vertical = 10.dp)
                            .testTag(if (delivered) "modeDelivered" else "modeOpened"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label, color = if (selected) TextDark else Cream, fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))

            if (choosing) {
                Text(
                    "Tick the items you want in your list. ${all.size - hidden.size} of ${all.size} shown.",
                    color = Cream.copy(alpha = 0.85f), fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onSetAllShown(all.map { it.id }, true) },
                        modifier = Modifier.weight(1f).testTag("showAll"),
                    ) { Text("Show all", color = MintGreen) }
                    OutlinedButton(
                        onClick = { onSetAllShown(all.map { it.id }, false) },
                        modifier = Modifier.weight(1f).testTag("hideAll"),
                    ) { Text("Hide all", color = MintGreen) }
                }
            }

            if (visible.isEmpty()) {
                Text(
                    "No items shown. Tap Choose to pick the items you want.",
                    color = Cream.copy(alpha = 0.85f), fontSize = 16.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(24.dp).testTag("shelfEmpty"),
                )
            }

            LazyColumn(Modifier.fillMaxWidth().weight(1f).testTag("shelfList")) {
                visible.groupBy { it.section }.forEach { (section, sectionItems) ->
                    item(key = "header_$section") {
                        Text(
                            section.uppercase(), color = MintGreen, fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp,
                            modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 6.dp),
                        )
                    }
                    items(sectionItems, key = { it.id }) { item ->
                        val shown = item.id !in hidden
                        ShelfRow(
                            item = item, now = now, dayColours = dayColours,
                            choosing = choosing, shown = shown, showDelivered = showDelivered,
                            onToggle = { onSetShown(item.id, !shown) },
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun ShelfRow(
    item: ShelfItem,
    now: ZonedDateTime,
    dayColours: Map<DayOfWeek, Int>,
    choosing: Boolean,
    shown: Boolean,
    showDelivered: Boolean,
    onToggle: () -> Unit,
) {
    val p = LocalPalette.current
    val rowModifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
        .clip(RoundedCornerShape(12.dp)).background(p.card)
        .then(if (choosing) Modifier.clickable(onClick = onToggle) else Modifier)
        .alpha(if (choosing && !shown) 0.5f else 1f)
        .testTag("shelfRow_${item.id}")

    // One box at a time: the column picked with the switch at the top.
    Row(rowModifier, verticalAlignment = Alignment.CenterVertically) {
        if (choosing) {
            Checkbox(
                checked = shown, onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = CafeGreen, uncheckedColor = p.muted),
                modifier = Modifier.testTag("shelfCheck_${item.id}"),
            )
        }
        Column(Modifier.weight(1.3f).padding(start = if (choosing) 0.dp else 14.dp, top = 10.dp, bottom = 10.dp, end = 8.dp)) {
            Text(item.name, color = p.rowText, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            // The sheet's notes are about display / once opened, so only show them there.
            if (!showDelivered) item.note?.let { Text(it, color = p.muted, fontSize = 12.sp, lineHeight = 15.sp) }
        }
        if (showDelivered) {
            UseByCell(
                life = item.delivered, now = now, dayColours = dayColours,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("shelfDelivered_${item.id}"),
            )
        } else {
            UseByCell(
                life = item.life, now = now, dayColours = dayColours,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("shelfUseBy_${item.id}"),
            )
        }
    }
}

@Composable
private fun UseByCell(
    life: ShelfLife,
    now: ZonedDateTime,
    dayColours: Map<DayOfWeek, Int>,
    modifier: Modifier,
) {
    val p = LocalPalette.current
    val useBy = ShelfLifeRules.useBy(now, life)
    val date = when (useBy) {
        is UseBy.OnDate -> useBy.date
        is UseBy.OnDateAt -> useBy.date
        is UseBy.EndOfDay -> useBy.date
        is UseBy.SeePack, is UseBy.NoDate -> null
    }
    val background = date?.let { Color(DayColours.colourFor(it, dayColours)) } ?: p.rowLine.copy(alpha = 0.35f)
    val textColour = date?.let { Color(DayColours.textOn(DayColours.colourFor(it, dayColours))) } ?: p.rowText

    Column(
        modifier.background(background).padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // The shelf life itself, e.g. "3 days", above its use-by date.
        if (date != null) {
            Text(ShelfLifeRules.describe(life), color = textColour.copy(alpha = 0.85f), fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1)
        }
        when (useBy) {
            is UseBy.OnDate -> Text(
                DayDots.formatWeekdayDate(useBy.date), color = textColour, fontSize = 18.sp,
                fontWeight = FontWeight.Bold, maxLines = 1,
            )
            is UseBy.OnDateAt -> {
                Text(DayDots.formatWeekdayDate(useBy.date), color = textColour, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(DayDots.formatTime(useBy.dateTime.toLocalTime()), color = textColour, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            is UseBy.EndOfDay -> {
                Text(DayDots.formatWeekdayDate(useBy.date), color = textColour, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text("end of day", color = textColour, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            is UseBy.SeePack -> Text(
                useBy.text, color = textColour, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 17.sp,
            )
            is UseBy.NoDate -> Text(
                useBy.text, color = textColour, fontSize = 14.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium,
            )
        }
    }
}
