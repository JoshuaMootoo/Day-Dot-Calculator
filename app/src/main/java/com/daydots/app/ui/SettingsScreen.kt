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
import com.daydots.app.data.AppTheme

@Composable
fun SettingsScreen(
    appTheme: AppTheme,
    onPickApp: (AppTheme) -> Unit,
    onBack: () -> Unit,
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
