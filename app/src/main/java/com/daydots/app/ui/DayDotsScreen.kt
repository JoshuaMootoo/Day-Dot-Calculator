package com.daydots.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daydots.app.core.DayColours
import com.daydots.app.core.DayDots
import com.daydots.app.core.DaysInput
import com.daydots.app.core.DaysInputValidator
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.time.DayOfWeek
import java.time.ZonedDateTime

val CardShape = RoundedCornerShape(24.dp)

@Composable
fun DayDotsScreen(
    days: List<Int>,
    now: ZonedDateTime,
    dayColours: Map<DayOfWeek, Int> = DayColours.DEFAULTS,
    onAdd: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onDragFinished: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenShelfLife: () -> Unit = {},
) {
    val p = LocalPalette.current
    var editing by rememberSaveable { mutableStateOf(false) }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf<Int?>(null) }
    val today = now.toLocalDate()

    Box(
        Modifier.fillMaxSize().background(p.screen).windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: app name, settings gear, Edit / Done.
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Day Dots", color = Cream, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp, modifier = Modifier.weight(1f),
                )
                if (!editing) {
                    IconButton(onClick = onOpenShelfLife, modifier = Modifier.testTag("shelfButton")) {
                        Icon(Icons.Outlined.Inventory2, contentDescription = "Shelf life list", tint = MintGreen)
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("settingsButton")) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = MintGreen)
                    }
                    Spacer(Modifier.width(4.dp))
                }
                val canEdit = editing || days.isNotEmpty()
                Button(
                    onClick = { editing = !editing },
                    enabled = canEdit,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (editing) Gold else MintGreen,
                        contentColor = TextDark,
                        disabledContainerColor = MintGreen.copy(alpha = 0.25f),
                        disabledContentColor = Cream.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier.testTag("editButton"),
                ) { Text(if (editing) "Done" else "Edit", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            }
            Spacer(Modifier.height(8.dp))

            // One rounded card, as in the sketch: date header, then the table.
            Column(
                Modifier.weight(1f, fill = false).fillMaxWidth()
                    .shadow(12.dp, CardShape, clip = false)
                    .background(p.card, CardShape)
                    .clip(CardShape),
            ) {
                Column(Modifier.fillMaxWidth().background(p.band).padding(horizontal = 22.dp, vertical = 18.dp)) {
                    Text(
                        "CURRENT DATE", color = p.bandLabel, fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp,
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        Text(
                            DayDots.formatWeekdayDate(today), color = p.bandText, fontSize = 30.sp, maxLines = 1,
                            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).testTag("headerDate"),
                        )
                        Text(
                            DayDots.formatTime(now.toLocalTime()), color = p.bandText, fontSize = 24.sp,
                            fontWeight = FontWeight.Medium, modifier = Modifier.testTag("headerTime"),
                        )
                    }
                }
                TableRow(
                    modifier = Modifier.background(p.columnHeader),
                    dividerColor = p.columnDivider,
                    left = { Text("Days", color = p.columnHeaderText, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                    right = { Text("Use By Date", color = p.columnHeaderText, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                )

                val listState = rememberLazyListState()
                val reorderState = rememberReorderableLazyListState(listState) { from, to ->
                    onMove(from.key as Int, to.key as Int)
                }
                LazyColumn(Modifier.weight(1f, fill = false).testTag("dayList"), state = listState) {
                    items(days, key = { it }) { d ->
                        ReorderableItem(reorderState, key = d) { dragging ->
                            Surface(
                                color = if (dragging) p.dragging else p.card,
                                contentColor = p.rowText,
                                shadowElevation = if (dragging) 8.dp else 0.dp,
                            ) {
                                Column {
                                    val useBy = DayDots.useByDate(now, d)
                                    val stickerArgb = DayColours.colourFor(useBy, dayColours)
                                    val stickerText = Color(DayColours.textOn(stickerArgb))
                                    TableRow(
                                        modifier = Modifier.testTag("row_$d"),
                                        rightBackground = Color(stickerArgb),
                                        dividerColor = p.rowLine,
                                        left = {
                                            if (editing) {
                                                IconButton(
                                                    onClick = {},
                                                    modifier = Modifier.draggableHandle(onDragStopped = { onDragFinished() }),
                                                ) { Icon(Icons.Filled.DragHandle, contentDescription = "Drag $d", tint = p.muted) }
                                            }
                                            Text(
                                                "$d", fontSize = 22.sp, fontWeight = FontWeight.Medium,
                                                color = p.rowText, textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(1f).testTag("days_$d"),
                                            )
                                            if (editing) Spacer(Modifier.width(48.dp))
                                        },
                                        right = {
                                            // e.g. "Wed 09/12"; slightly smaller in edit mode to leave room for the bin.
                                            Text(
                                                DayDots.formatWeekdayDate(useBy),
                                                fontSize = if (editing) 18.sp else 22.sp, fontWeight = FontWeight.Bold,
                                                maxLines = 1, softWrap = false,
                                                color = stickerText, textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(1f).testTag("date_$d"),
                                            )
                                            if (editing) {
                                                IconButton(onClick = { confirmDelete = d }) {
                                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete $d", tint = stickerText)
                                                }
                                            }
                                        },
                                    )
                                    HorizontalDivider(color = p.rowLine)
                                }
                            }
                        }
                    }
                }
                if (days.isEmpty()) {
                    Text(
                        "Tap + to add a number of days",
                        Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 16.dp),
                        color = p.muted, fontSize = 16.sp, textAlign = TextAlign.Center,
                    )
                }
            }

            if (!editing) {
                Spacer(Modifier.height(24.dp))
                FloatingActionButton(
                    onClick = { showAdd = true },
                    shape = CircleShape,
                    containerColor = CafeGreen,
                    contentColor = Color.White,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                    modifier = Modifier.size(72.dp).testTag("addButton"),
                ) {
                    Box(Modifier.fillMaxSize().padding(3.dp), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = CircleShape, color = Color.Transparent,
                            border = BorderStroke(2.dp, Gold), modifier = Modifier.fillMaxSize(),
                        ) {}
                        Icon(Icons.Filled.Add, contentDescription = "Add", modifier = Modifier.size(38.dp))
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showAdd) {
        AddDaysDialog(existing = days, onDismiss = { showAdd = false }, onAdd = { onAdd(it); showAdd = false })
    }
    confirmDelete?.let { d ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = p.dialog,
            titleContentColor = p.dialogText,
            textContentColor = p.dialogText,
            shape = CardShape,
            title = { Text("Delete row?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove $d ${if (d == 1) "day" else "days"} from the list?", fontSize = 16.sp) },
            confirmButton = {
                Button(
                    onClick = { onDelete(d); confirmDelete = null },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
                    modifier = Modifier.testTag("confirmDelete"),
                ) { Text("Delete", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("Cancel", color = p.textButton, fontWeight = FontWeight.SemiBold) }
            },
        )
    }
}

@Composable
private fun TableRow(
    modifier: Modifier = Modifier,
    dividerColor: Color,
    rightBackground: Color = Color.Transparent,
    left: @Composable RowScope.() -> Unit,
    right: @Composable RowScope.() -> Unit,
) {
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) { left() }
        VerticalDivider(Modifier.fillMaxHeight(), color = dividerColor)
        // The Use By Date cell is filled with the day's sticker colour.
        Row(
            Modifier.weight(1f).fillMaxHeight().background(rightBackground).padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) { right() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDaysDialog(existing: List<Int>, onDismiss: () -> Unit, onAdd: (Int) -> Unit) {
    val p = LocalPalette.current
    var text by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }

    fun submit() {
        when (val r = DaysInputValidator.validate(text, existing)) {
            is DaysInput.Valid -> onAdd(r.days)
            is DaysInput.Invalid -> error = r.message
        }
    }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(color = p.dialog, contentColor = p.dialogText, shape = CardShape, shadowElevation = 12.dp) {
            Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("How many Days", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = p.dialogText)
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = text,
                        // Keep what was typed so the checks can explain any mistake.
                        onValueChange = { new -> text = new.take(6); error = null },
                        singleLine = true,
                        isError = error != null,
                        shape = RoundedCornerShape(14.dp),
                        textStyle = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = TextDark),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Gold, unfocusedBorderColor = TextMuted,
                            cursorColor = CafeGreen, focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White, errorBorderColor = DangerRed,
                            errorContainerColor = Color.White,
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        modifier = Modifier.width(112.dp).focusRequester(focus).testTag("daysField"),
                    )
                    Spacer(Modifier.width(14.dp))
                    Text("Day", fontSize = 22.sp, fontWeight = FontWeight.Medium, color = p.dialogText)
                }
                error?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, color = p.danger, textAlign = TextAlign.Center, modifier = Modifier.testTag("daysError"))
                }
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss, modifier = Modifier.testTag("addCancel")) {
                        Text("Cancel", color = p.textButton, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { submit() },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = p.primaryButton, contentColor = p.primaryButtonText),
                        modifier = Modifier.testTag("addConfirm"),
                    ) { Text("Add", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
}
