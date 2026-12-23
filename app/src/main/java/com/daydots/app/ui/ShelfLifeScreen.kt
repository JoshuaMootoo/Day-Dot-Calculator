package com.daydots.app.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.daydots.app.core.ShelfLifeRules
import com.daydots.app.core.ShelfList
import com.daydots.app.core.UseBy
import java.time.DayOfWeek
import java.time.ZonedDateTime

/**
 * The work shelf-life list: every item with its use-by date worked out from now.
 * "Edit" picks which items are shown, changes items, and imports a new sheet.
 * From there, "Select to delete" lets several items be ticked and deleted at once.
 */
@Composable
fun ShelfLifeScreen(
    now: ZonedDateTime,
    list: ShelfList,
    hidden: Set<String>,
    dayColours: Map<DayOfWeek, Int> = DayColours.DEFAULTS,
    previousTitle: String?,
    onSaveItem: (ShelfItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    onDeleteItems: (Collection<String>) -> Unit,
    onImport: () -> Unit,
    onUndoImport: () -> Unit,
    onSetShown: (id: String, shown: Boolean) -> Unit,
    onSetAllShown: (ids: Collection<String>, shown: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalPalette.current
    // Always opens on "Once opened", the column used for day dots.
    var showDelivered by rememberSaveable { mutableStateOf(false) }
    val onShowDelivered: (Boolean) -> Unit = { showDelivered = it }
    var choosing by rememberSaveable { mutableStateOf(false) }
    // The item being edited: its id, or "" for a new one.
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    // Picking items to delete (only from inside Edit), and which ones are ticked.
    var selecting by rememberSaveable { mutableStateOf(false) }
    var selectedIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    var confirmDeleteSelected by rememberSaveable { mutableStateOf(false) }
    val all = list.items
    val visible = if (choosing) all else all.filter { it.id !in hidden }
    // Ticks for items that have since gone don't count.
    val selected = selectedIds.toSet().intersect(all.map { it.id }.toSet())
    fun toggle(ids: Collection<String>, on: Boolean) {
        selectedIds = if (on) (selected + ids).toList() else (selected - ids.toSet()).toList()
    }
    fun stopSelecting() { selecting = false; selectedIds = emptyList(); confirmDeleteSelected = false }
    if (selecting) BackHandler { stopSelecting() }

    Box(
        Modifier.fillMaxSize().background(p.screen).windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            // Top bar: back, title and season, Edit / Done.
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("shelfBack")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Cream)
                }
                Column(Modifier.weight(1f)) {
                    Text("Shelf life", color = Cream, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    if (list.title.isNotBlank()) {
                        Text(list.title, color = MintGreen, fontSize = 14.sp, modifier = Modifier.testTag("shelfTitle"))
                    }
                }
                // Nothing to edit until there are items; the empty screen has its own buttons.
                if (selecting) Button(
                    onClick = { stopSelecting() },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = TextDark),
                    modifier = Modifier.testTag("cancelSelect"),
                ) { Text("Cancel", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
                else if (choosing || all.isNotEmpty()) Button(
                    onClick = { choosing = !choosing },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (choosing) Gold else MintGreen, contentColor = TextDark,
                    ),
                    modifier = Modifier.testTag("chooseButton"),
                ) { Text(if (choosing) "Done" else "Edit", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            }

            if (all.isEmpty()) {
                EmptyList(previousTitle, onImport = onImport, onAdd = { editing = "" }, onUndoImport = onUndoImport)
            } else if (selecting) {
                SelectTools(
                    selectedCount = selected.size, total = all.size,
                    onSelectAll = { toggle(all.map { it.id }, true) },
                    onClear = { selectedIds = emptyList() },
                    onDelete = { confirmDeleteSelected = true },
                )
            } else if (choosing) {
                EditTools(
                    shownCount = all.count { it.id !in hidden }, total = all.size, previousTitle = previousTitle,
                    onImport = onImport, onAdd = { editing = "" }, onUndoImport = onUndoImport,
                    onShowAll = { onSetAllShown(all.map { it.id }, true) },
                    onHideAll = { onSetAllShown(all.map { it.id }, false) },
                    onSelectToDelete = { selectedIds = emptyList(); selecting = true },
                )
            } else {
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
            }

            if (visible.isEmpty() && all.isNotEmpty()) {
                Text(
                    "No items shown. Tap Edit to pick the items you want.",
                    color = Cream.copy(alpha = 0.85f), fontSize = 16.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(24.dp).testTag("shelfEmpty"),
                )
            }

            LazyColumn(Modifier.fillMaxWidth().weight(1f).testTag("shelfList")) {
                visible.groupBy { it.section }.forEach { (section, sectionItems) ->
                    item(key = "header_$section") {
                        if (selecting) {
                            // Tap a heading to tick (or untick) everything under it.
                            val ids = sectionItems.map { it.id }
                            val allTicked = selected.containsAll(ids)
                            Row(
                                Modifier.fillMaxWidth().clickable { toggle(ids, !allTicked) }.testTag("selectSection_$section"),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Box(Modifier.weight(1f)) { SectionHeader(section) }
                                Text(
                                    if (allTicked) "Untick all" else "Tick all", color = Gold, fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(end = 8.dp, bottom = 6.dp),
                                )
                            }
                        } else {
                            SectionHeader(section)
                        }
                    }
                    items(sectionItems, key = { it.id }) { item ->
                        val shown = item.id !in hidden
                        if (selecting) {
                            val ticked = item.id in selected
                            ItemSummary(
                                item = item,
                                modifier = Modifier.clickable { toggle(listOf(item.id), !ticked) }
                                    .testTag("shelfRow_${item.id}"),
                                // Tapping only ticks here, so don't show the edit pencil.
                                showEdit = false,
                                start = {
                                    Checkbox(
                                        checked = ticked, onCheckedChange = { toggle(listOf(item.id), it) },
                                        colors = CheckboxDefaults.colors(checkedColor = DangerRed, uncheckedColor = p.muted),
                                        modifier = Modifier.testTag("selectCheck_${item.id}"),
                                    )
                                },
                            )
                        } else if (choosing) {
                            ItemSummary(
                                item = item,
                                modifier = Modifier.clickable { editing = item.id }.testTag("shelfRow_${item.id}"),
                                start = {
                                    Checkbox(
                                        checked = shown, onCheckedChange = { onSetShown(item.id, it) },
                                        colors = CheckboxDefaults.colors(checkedColor = CafeGreen, uncheckedColor = p.muted),
                                        modifier = Modifier.testTag("shelfCheck_${item.id}"),
                                    )
                                },
                            )
                        } else {
                            ShelfRow(item = item, now = now, dayColours = dayColours, showDelivered = showDelivered)
                        }
                        Spacer(Modifier.height(2.dp))
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (confirmDeleteSelected && selected.isNotEmpty()) {
        val count = selected.size
        AlertDialog(
            onDismissRequest = { confirmDeleteSelected = false },
            containerColor = p.dialog,
            titleContentColor = p.dialogText,
            textContentColor = p.dialogText,
            shape = CardShape,
            title = { Text("Delete ${itemsWord(count)}?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (count == all.size) "This empties your whole shelf life list. It can't be undone."
                    else "This takes ${itemsWord(count)} out of your shelf life list. It can't be undone.",
                    fontSize = 16.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = { onDeleteItems(selected); stopSelecting() },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
                    modifier = Modifier.testTag("confirmDeleteSelected"),
                ) { Text("Delete", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSelected = false }, modifier = Modifier.testTag("cancelDeleteSelected")) {
                    Text("Cancel", color = p.textButton, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    editing?.let { id ->
        val item = all.firstOrNull { it.id == id }
        if (item != null || id.isEmpty()) {
            ItemEditor(
                item = item, sections = list.sections,
                onSave = {
                    onSaveItem(if (it.id.isEmpty()) it.copy(id = list.freeId(it.section, it.name)) else it)
                    editing = null
                },
                onDelete = item?.let { { onDeleteItem(it.id); editing = null } },
                onDismiss = { editing = null },
            )
        }
    }
}

/** Shown until a sheet is imported or an item is added. */
@Composable
private fun EmptyList(previousTitle: String?, onImport: () -> Unit, onAdd: () -> Unit, onUndoImport: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(24.dp).testTag("shelfStart"), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Your shelf life list is empty", color = Cream, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(
            "Import this season's shelf life sheet from its PDF, or add items yourself.",
            color = Cream.copy(alpha = 0.85f), fontSize = 16.sp, lineHeight = 23.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onImport, shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = CafeGreen, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().testTag("importButton"),
        ) { Text("Import new sheet", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth().testTag("addItem")) { Text("Add item", color = MintGreen) }
        if (previousTitle != null) {
            TextButton(onClick = onUndoImport, modifier = Modifier.testTag("undoImport")) { Text("Bring back my previous list", color = Gold) }
        }
    }
}

/** The tools at the top while editing: import, add, undo, and show or hide everything. */
@Composable
private fun EditTools(
    shownCount: Int,
    total: Int,
    previousTitle: String?,
    onImport: () -> Unit,
    onAdd: () -> Unit,
    onUndoImport: () -> Unit,
    onShowAll: () -> Unit,
    onHideAll: () -> Unit,
    onSelectToDelete: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onImport, shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = CafeGreen, contentColor = Color.White),
            modifier = Modifier.weight(1.3f).testTag("importButton"),
        ) { Text("Import new sheet", fontWeight = FontWeight.SemiBold, maxLines = 1) }
        OutlinedButton(onClick = onAdd, modifier = Modifier.weight(1f).testTag("addItem")) { Text("Add item", color = MintGreen) }
    }
    if (previousTitle != null) {
        TextButton(onClick = onUndoImport, modifier = Modifier.testTag("undoImport")) {
            Text(if (previousTitle.isBlank()) "Undo import" else "Undo import (go back to $previousTitle)", color = Gold)
        }
    }
    Text(
        "Tick the items you want in your list, or tap one to change it. $shownCount of $total shown.",
        color = Cream.copy(alpha = 0.85f), fontSize = 14.sp,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = onShowAll, modifier = Modifier.weight(1f).testTag("showAll")) { Text("Show all", color = MintGreen) }
        OutlinedButton(onClick = onHideAll, modifier = Modifier.weight(1f).testTag("hideAll")) { Text("Hide all", color = MintGreen) }
    }
    OutlinedButton(onClick = onSelectToDelete, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp).testTag("selectToDelete")) {
        Text("Select items to delete", color = SoftRed, fontWeight = FontWeight.SemiBold)
    }
}

/** Readable on the dark screen in both themes. */
private val SoftRed = Color(0xFFFFB4AB)

private fun itemsWord(count: Int) = if (count == 1) "1 item" else "$count items"

/** The tools at the top while picking items to delete. */
@Composable
private fun SelectTools(
    selectedCount: Int,
    total: Int,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
    onDelete: () -> Unit,
) {
    Text(
        "Tap the items you want to delete, or tap a heading to tick everything under it. $selectedCount of $total ticked.",
        color = Cream.copy(alpha = 0.85f), fontSize = 14.sp,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp).testTag("selectCount"),
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = onSelectAll, modifier = Modifier.weight(1f).testTag("selectAll")) { Text("Tick all", color = MintGreen) }
        OutlinedButton(onClick = onClear, enabled = selectedCount > 0, modifier = Modifier.weight(1f).testTag("selectNone")) {
            Text("Untick all", color = if (selectedCount > 0) MintGreen else MintGreen.copy(alpha = 0.4f))
        }
    }
    Button(
        onClick = onDelete, enabled = selectedCount > 0, shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = DangerRed, contentColor = Color.White,
            disabledContainerColor = DangerRed.copy(alpha = 0.35f), disabledContentColor = Color.White.copy(alpha = 0.7f),
        ),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("deleteSelected"),
    ) {
        Text(if (selectedCount == 0) "Delete" else "Delete ${itemsWord(selectedCount)}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ShelfRow(
    item: ShelfItem,
    now: ZonedDateTime,
    dayColours: Map<DayOfWeek, Int>,
    showDelivered: Boolean,
) {
    val p = LocalPalette.current
    val rowModifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
        .clip(RoundedCornerShape(12.dp)).background(p.card)
        .testTag("shelfRow_${item.id}")

    // One box at a time: the column picked with the switch at the top.
    Row(rowModifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1.3f).padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 8.dp)) {
            Text(item.name, color = p.rowText, fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 21.sp)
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
        if (date != null && useBy !is UseBy.EndOfDay) {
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
