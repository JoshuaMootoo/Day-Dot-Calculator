package com.daydots.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daydots.app.core.LifeKind
import com.daydots.app.core.ShelfItem

/**
 * Adds or changes one shelf-life item. [item] is null when adding.
 * [onSave] gets the item with its id unchanged (blank for a new one).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditor(
    item: ShelfItem?,
    sections: List<String>,
    onSave: (ShelfItem) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val p = LocalPalette.current
    var name by rememberSaveable { mutableStateOf(item?.name.orEmpty()) }
    var section by rememberSaveable { mutableStateOf(item?.section ?: sections.firstOrNull() ?: "My items") }
    var note by rememberSaveable { mutableStateOf(item?.note.orEmpty()) }
    var openedKind by rememberSaveable { mutableStateOf(item?.let { LifeKind.of(it.life) } ?: LifeKind.DAYS) }
    var openedText by rememberSaveable { mutableStateOf(item?.let { LifeKind.textOf(it.life) }.orEmpty()) }
    var deliveredKind by rememberSaveable { mutableStateOf(item?.let { LifeKind.of(it.delivered) } ?: LifeKind.DAYS) }
    var deliveredText by rememberSaveable { mutableStateOf(item?.let { LifeKind.textOf(it.delivered) }.orEmpty()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    fun submit() {
        val opened = openedKind.build(openedText)
        val delivered = deliveredKind.build(deliveredText)
        error = when {
            name.isBlank() -> "Enter a name."
            section.isBlank() -> "Enter a section."
            opened == null -> "Once opened: ${openedKind.problem}"
            delivered == null -> "Delivered: ${deliveredKind.problem}"
            else -> null
        }
        if (opened != null && delivered != null && error == null) {
            onSave(
                ShelfItem(
                    section = section.trim(), name = name.trim(), delivered = delivered, life = opened,
                    note = note.trim().ifEmpty { null }, id = item?.id.orEmpty(),
                ),
            )
        }
    }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(color = p.dialog, contentColor = p.dialogText, shape = CardShape, shadowElevation = 12.dp) {
            Column(Modifier.padding(22.dp).verticalScroll(rememberScrollState())) {
                Text(if (item == null) "Add item" else "Edit item", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Field("Name", name, "itemName") { name = it }
                SectionField(section, sections) { section = it }
                LifeField("Once opened", "opened", openedKind, openedText, { openedKind = it }) { openedText = it }
                LifeField("Delivered to store", "delivered", deliveredKind, deliveredText, { deliveredKind = it }) { deliveredText = it }
                Field("Note (optional)", note, "itemNote", singleLine = false) { note = it }
                error?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, color = p.danger, modifier = Modifier.testTag("itemError"))
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (onDelete != null) {
                        // Two taps, so an item can't be removed by accident.
                        TextButton(
                            onClick = { if (confirmDelete) onDelete() else confirmDelete = true },
                            modifier = Modifier.testTag("itemDelete"),
                        ) { Text(if (confirmDelete) "Really delete?" else "Delete", color = p.danger, fontWeight = FontWeight.SemiBold) }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textButton, fontWeight = FontWeight.SemiBold) }
                    Button(
                        onClick = { submit() }, shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = p.primaryButton, contentColor = p.primaryButtonText),
                        modifier = Modifier.testTag("itemSave"),
                    ) { Text("Save", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Spacer(Modifier.height(12.dp))
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun fieldColours() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
    focusedTextColor = TextDark, unfocusedTextColor = TextDark,
    focusedBorderColor = Gold, unfocusedBorderColor = TextMuted, cursorColor = CafeGreen,
)

@Composable
private fun Field(label: String, value: String, tag: String, singleLine: Boolean = true, onChange: (String) -> Unit) {
    Label(label)
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = singleLine, maxLines = if (singleLine) 1 else 4,
        shape = RoundedCornerShape(12.dp), colors = fieldColours(), modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

/** Type a section, or pick one already in the list. */
@Composable
private fun SectionField(value: String, sections: List<String>, onChange: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Label("Section")
    Box {
        OutlinedTextField(
            value = value, onValueChange = onChange, maxLines = 3,
            shape = RoundedCornerShape(12.dp), colors = fieldColours(),
            trailingIcon = {
                IconButton(onClick = { open = true }) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Pick a section", tint = TextDark)
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("itemSection"),
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            sections.forEach { s ->
                DropdownMenuItem(text = { Text(s, color = TextDark) }, onClick = { onChange(s); open = false })
            }
        }
    }
}

/** A shelf life: a kind (days, hours, date on pack...) and, where it needs one, a number. */
@Composable
private fun LifeField(
    label: String,
    tag: String,
    kind: LifeKind,
    text: String,
    onKind: (LifeKind) -> Unit,
    onText: (String) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    Label(label)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (kind.needsText) {
            OutlinedTextField(
                value = text, onValueChange = { onText(if (kind.isNumber) it.take(4) else it) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = if (kind.isNumber) KeyboardType.Number else KeyboardType.Text),
                shape = RoundedCornerShape(12.dp), colors = fieldColours(),
                modifier = (if (kind.isNumber) Modifier.width(84.dp) else Modifier.weight(1f)).testTag("${tag}Value"),
            )
        }
        Box {
            val p = LocalPalette.current
            OutlinedButton(onClick = { open = true }, modifier = Modifier.testTag("${tag}Kind")) {
                Text(kind.label, color = p.dialogText)
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = p.dialogText)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                LifeKind.entries.forEach { k ->
                    DropdownMenuItem(
                        text = { Text(k.label, color = TextDark) },
                        onClick = { onKind(k); open = false },
                        modifier = Modifier.testTag("${tag}Kind_${k.name}"),
                    )
                }
            }
        }
    }
}
