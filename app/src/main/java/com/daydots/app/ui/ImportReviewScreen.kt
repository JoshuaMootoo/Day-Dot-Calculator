package com.daydots.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daydots.app.core.ParsedItem
import com.daydots.app.core.SheetChanges
import com.daydots.app.core.ShelfItem
import com.daydots.app.core.ShelfLifeRules
import com.daydots.app.core.ShelfList

/** Shows what was read from a PDF so it can be checked and corrected before it replaces the list. */
@Composable
fun ImportReviewScreen(
    state: ImportState,
    current: ShelfList,
    onChange: (ShelfItem) -> Unit,
    onRemove: (String) -> Unit,
    onSave: (ShelfList) -> Unit,
    onCancel: () -> Unit,
) {
    val review = state as? ImportState.Review
    var editing by rememberSaveable { mutableStateOf<String?>(null) }

    Box(
        Modifier.fillMaxSize().background(LocalPalette.current.screen).windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCancel, modifier = Modifier.testTag("importCancel")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancel import", tint = Cream)
                }
                Text(
                    "Check new sheet", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (review != null) {
                    Button(
                        onClick = { onSave(ShelfList(review.title, review.items.map { it.item })) },
                        enabled = review.items.isNotEmpty(), shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = TextDark),
                        modifier = Modifier.testTag("importSave"),
                    ) { Text("Save", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
            when (state) {
                ImportState.Reading -> Column(
                    Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = MintGreen)
                    Spacer(Modifier.height(16.dp))
                    Text("Reading the sheet...", color = Cream, fontSize = 16.sp)
                }
                is ImportState.Failed -> Text(
                    state.message, color = Cream, fontSize = 17.sp, textAlign = TextAlign.Center, lineHeight = 24.sp,
                    modifier = Modifier.fillMaxWidth().padding(24.dp).testTag("importFailed"),
                )
                is ImportState.Review -> ReviewList(state, current, onEdit = { editing = it })
            }
        }
    }

    review?.items?.firstOrNull { it.item.id == editing }?.let { parsed ->
        ItemEditor(
            item = parsed.item, sections = review.items.map { it.item.section }.distinct(),
            onSave = { onChange(it); editing = null },
            onDelete = { onRemove(parsed.item.id); editing = null },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun ReviewList(review: ImportState.Review, current: ShelfList, onEdit: (String) -> Unit) {
    val changes = remember(review, current) { SheetChanges(current, review.items.map { it.item }) }
    val toCheck = review.items.filter { it.check != null }

    LazyColumn(Modifier.fillMaxSize().testTag("importList")) {
        item {
            Column(Modifier.padding(4.dp)) {
                Text(review.title, color = Cream, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("importTitle"))
                Text(
                    if (current.isEmpty) "${review.items.size} items."
                    else "${review.items.size} items. Compared with your current list: ${changes.added} new, " +
                        "${changes.changed} with a different shelf life, ${changes.removed.size} no longer on the sheet.",
                    color = Cream.copy(alpha = 0.85f), fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.testTag("importSummary"),
                )
                Text(
                    "Check it against the PDF, tap anything that needs fixing, then tap Save. Nothing changes until you do.",
                    color = Cream.copy(alpha = 0.85f), fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        if (toCheck.isNotEmpty()) {
            header("Check these first (${toCheck.size})")
            items(toCheck, key = { "check_" + it.item.id }) { ReviewRow(it, changes, !current.isEmpty, onEdit) }
        }
        review.items.filter { it.check == null }.groupBy { it.item.section }.forEach { (section, rows) ->
            header(section)
            items(rows, key = { it.item.id }) { ReviewRow(it, changes, !current.isEmpty, onEdit) }
        }
        if (changes.removed.isNotEmpty()) {
            header("No longer on the sheet (${changes.removed.size})")
            item {
                Text(
                    changes.removed.joinToString("\n") { it.name }, color = Cream.copy(alpha = 0.75f),
                    fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

private fun LazyListScope.header(text: String) = item(key = "header_$text") { SectionHeader(text) }

@Composable
private fun ReviewRow(parsed: ParsedItem, changes: SheetChanges, compare: Boolean, onEdit: (String) -> Unit) {
    val before = changes.before(parsed.item)
    ItemSummary(
        item = parsed.item,
        badge = when {
            parsed.check != null -> parsed.check
            compare && changes.isNew(parsed.item) -> "New"
            before != null -> "Was: " + lifeSummary(before)
            else -> null
        },
        modifier = Modifier.clickable { onEdit(parsed.item.id) }.testTag("importRow_${parsed.item.id}"),
    )
    Spacer(Modifier.height(2.dp))
}

@Composable
fun SectionHeader(text: String) = Text(
    text.uppercase(), color = MintGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp, lineHeight = 17.sp,
    modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 6.dp),
)

fun lifeSummary(item: ShelfItem): String =
    "Opened: ${ShelfLifeRules.describe(item.life)} · Delivered: ${ShelfLifeRules.describe(item.delivered)}"

/** An item with both its shelf lives in words, for checking and editing. */
@Composable
fun ItemSummary(
    item: ShelfItem,
    modifier: Modifier = Modifier,
    badge: String? = null,
    start: @Composable () -> Unit = { Spacer(Modifier.size(14.dp)) },
    showEdit: Boolean = true,
) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.card).then(modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        start()
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(item.name.ifBlank { "(no name)" }, color = p.rowText, fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 21.sp)
            Text(lifeSummary(item), color = p.muted, fontSize = 13.sp, lineHeight = 17.sp)
            badge?.let { Text(it, color = p.dateText, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 17.sp) }
        }
        if (showEdit) Icon(Icons.Outlined.Edit, contentDescription = "Edit ${item.name}", tint = p.muted, modifier = Modifier.padding(14.dp).size(22.dp))
    }
}
