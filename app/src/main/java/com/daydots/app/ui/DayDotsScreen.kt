package com.daydots.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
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
import com.daydots.app.core.DayDots
import com.daydots.app.core.DaysInput
import com.daydots.app.core.DaysInputValidator
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.time.ZonedDateTime

val Ink = Color(0xFF050505)
val Line = Color(0xFFE6E6E6)
val Muted = Color(0xFF9E9E9E)
val ErrorText = Color(0xFFFF8A80)

@Composable
fun DayDotsScreen(
    days: List<Int>,
    now: ZonedDateTime,
    onAdd: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onDragFinished: () -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf<Int?>(null) }
    val today = now.toLocalDate()

    Box(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                val canEdit = editing || days.isNotEmpty()
                TextButton(
                    onClick = { editing = !editing },
                    enabled = canEdit,
                    modifier = Modifier.testTag("editButton"),
                ) { Text(if (editing) "Done" else "Edit", fontSize = 18.sp, color = if (canEdit) Line else Muted) }
            }

            // The bordered table from the sketch.
            Column(
                Modifier.weight(1f, fill = false).fillMaxWidth()
                    .border(BorderStroke(1.5.dp, Line), RoundedCornerShape(6.dp)),
            ) {
                Text(
                    "Current Date",
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    textAlign = TextAlign.Center, fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
                )
                HorizontalDivider(color = Line)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(DayDots.formatDayMonth(today), fontSize = 20.sp, modifier = Modifier.testTag("headerDate"))
                    Text(DayDots.formatTime(now.toLocalTime()), fontSize = 20.sp, modifier = Modifier.testTag("headerTime"))
                }
                HorizontalDivider(color = Line)
                TableRow(
                    left = { Text("Days", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
                    right = { Text("Use By Date", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
                )
                HorizontalDivider(color = Line)

                val listState = rememberLazyListState()
                val reorderState = rememberReorderableLazyListState(listState) { from, to ->
                    onMove(from.key as Int, to.key as Int)
                }
                LazyColumn(Modifier.weight(1f, fill = false).testTag("dayList"), state = listState) {
                    items(days, key = { it }) { d ->
                        ReorderableItem(reorderState, key = d) { dragging ->
                            Surface(color = if (dragging) Color(0xFF1E1E1E) else Ink, contentColor = Line) {
                                Column {
                                    TableRow(
                                        modifier = Modifier.testTag("row_$d"),
                                        left = {
                                            if (editing) {
                                                IconButton(
                                                    onClick = {},
                                                    modifier = Modifier.draggableHandle(onDragStopped = { onDragFinished() }),
                                                ) { Icon(Icons.Filled.DragHandle, contentDescription = "Drag $d") }
                                            }
                                            Text(
                                                "$d", fontSize = 22.sp, textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(1f).testTag("days_$d"),
                                            )
                                            if (editing) Spacer(Modifier.width(48.dp))
                                        },
                                        right = {
                                            if (editing) Spacer(Modifier.width(48.dp))
                                            Text(
                                                DayDots.formatDayMonth(DayDots.useByDate(today, d)),
                                                fontSize = 22.sp, textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(1f).testTag("date_$d"),
                                            )
                                            if (editing) {
                                                IconButton(onClick = { confirmDelete = d }) {
                                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete $d", tint = ErrorText)
                                                }
                                            }
                                        },
                                    )
                                    HorizontalDivider(color = Line.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
                if (days.isEmpty()) {
                    Text(
                        "Tap + to add a number of days",
                        Modifier.fillMaxWidth().padding(16.dp), color = Muted, textAlign = TextAlign.Center,
                    )
                }
            }

            if (!editing) {
                Spacer(Modifier.height(20.dp))
                OutlinedIconButton(
                    onClick = { showAdd = true },
                    modifier = Modifier.size(64.dp).testTag("addButton"),
                    shape = CircleShape,
                    border = BorderStroke(2.dp, Line),
                ) { Icon(Icons.Filled.Add, contentDescription = "Add", modifier = Modifier.size(36.dp), tint = Line) }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showAdd) {
        AddDaysDialog(existing = days, onDismiss = { showAdd = false }, onAdd = { onAdd(it); showAdd = false })
    }
    confirmDelete?.let { d ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = Ink,
            titleContentColor = Line,
            textContentColor = Line,
            modifier = Modifier.border(BorderStroke(1.5.dp, Line), RoundedCornerShape(28.dp)),
            title = { Text("Delete row?") },
            text = { Text("Remove $d ${if (d == 1) "day" else "days"} from the list?") },
            confirmButton = {
                TextButton(onClick = { onDelete(d); confirmDelete = null }, modifier = Modifier.testTag("confirmDelete")) {
                    Text("Delete", color = ErrorText)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel", color = Line) } },
        )
    }
}

@Composable
private fun TableRow(
    modifier: Modifier = Modifier,
    left: @Composable RowScope.() -> Unit,
    right: @Composable RowScope.() -> Unit,
) {
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) { left() }
        VerticalDivider(Modifier.fillMaxHeight(), color = Line)
        Row(
            Modifier.weight(1f).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) { right() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDaysDialog(existing: List<Int>, onDismiss: () -> Unit, onAdd: (Int) -> Unit) {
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
        Surface(color = Ink, contentColor = Line, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.5.dp, Line)) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("How many Days", fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = text,
                        // Keep what was typed so the checks can explain any mistake.
                        onValueChange = { new -> text = new.take(6); error = null },
                        singleLine = true,
                        isError = error != null,
                        textStyle = TextStyle(fontSize = 22.sp, textAlign = TextAlign.Center, color = Line),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        modifier = Modifier.width(110.dp).focusRequester(focus).testTag("daysField"),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("Day", fontSize = 22.sp)
                }
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = ErrorText, textAlign = TextAlign.Center, modifier = Modifier.testTag("daysError"))
                }
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, modifier = Modifier.testTag("addCancel")) {
                        Text("Cancel", color = Line, fontSize = 16.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { submit() }, modifier = Modifier.testTag("addConfirm")) {
                        Text("Add", color = Line, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
}
