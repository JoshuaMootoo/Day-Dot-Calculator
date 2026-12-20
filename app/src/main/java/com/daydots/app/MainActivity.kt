package com.daydots.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daydots.app.data.DayColourStore
import com.daydots.app.data.DayListStore
import com.daydots.app.data.ShelfListStore
import com.daydots.app.data.ShelfVisibilityStore
import com.daydots.app.data.ThemeStore
import com.daydots.app.ui.CafeGreen
import com.daydots.app.ui.Cream
import com.daydots.app.ui.DangerRed
import com.daydots.app.ui.DayDotsScreen
import com.daydots.app.ui.HouseGreen
import com.daydots.app.ui.ImportReviewScreen
import com.daydots.app.ui.ImportViewModel
import com.daydots.app.ui.LocalPalette
import com.daydots.app.ui.MintGreen
import com.daydots.app.ui.SettingsScreen
import com.daydots.app.ui.ShelfLifeScreen
import com.daydots.app.ui.TextDark
import com.daydots.app.ui.palette
import com.daydots.app.ui.rememberPhoneNow
import com.daydots.app.widget.DayDotsWidget

class MainActivity : ComponentActivity() {
    private val sheetImport: ImportViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Dark green background, so keep the status bar icons light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val store = DayListStore.get(this)
        val themes = ThemeStore.get(this)
        val dayColourStore = DayColourStore.get(this)
        val shelfStore = ShelfVisibilityStore.get(this)
        val shelfList = ShelfListStore.get(this)
        setContent {
            val theme by themes.appTheme.collectAsStateWithLifecycle()
            val dayColours by dayColourStore.colours.collectAsStateWithLifecycle()
            var showSettings by rememberSaveable { mutableStateOf(false) }
            var showShelfLife by rememberSaveable { mutableStateOf(false) }
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = CafeGreen, onPrimary = Cream, secondaryContainer = MintGreen,
                    background = HouseGreen, surface = Cream, onSurface = TextDark, error = DangerRed,
                ),
            ) {
                CompositionLocalProvider(LocalPalette provides theme.palette()) {
                    Surface(Modifier.fillMaxSize(), color = HouseGreen, contentColor = Cream) {
                        val importing by sheetImport.state.collectAsStateWithLifecycle()
                        val shelf by shelfList.list.collectAsStateWithLifecycle()
                        val pickPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                            if (uri != null) sheetImport.read(uri)
                        }
                        val import = importing
                        if (import != null) {
                            BackHandler { sheetImport.close() }
                            ImportReviewScreen(
                                state = import,
                                current = shelf,
                                onChange = sheetImport::change,
                                onRemove = sheetImport::remove,
                                onSave = { shelfList.import(it); sheetImport.close() },
                                onCancel = sheetImport::close,
                            )
                        } else if (showShelfLife) {
                            BackHandler { showShelfLife = false }
                            val hidden by shelfStore.hidden.collectAsStateWithLifecycle()
                            val previousTitle by shelfList.previousTitle.collectAsStateWithLifecycle()
                            ShelfLifeScreen(
                                now = rememberPhoneNow(),
                                list = shelf,
                                hidden = hidden,
                                dayColours = dayColours,
                                previousTitle = previousTitle,
                                onSaveItem = shelfList::saveItem,
                                // Forget a deleted item's hidden tick, so a new item that
                                // gets the same id later doesn't start out hidden.
                                onDeleteItem = { shelfList.delete(it); shelfStore.setShown(it, true) },
                                onDeleteItems = { shelfList.deleteAll(it); shelfStore.setAllShown(it, true) },
                                onImport = { pickPdf.launch(arrayOf("application/pdf")) },
                                onUndoImport = shelfList::undoImport,
                                onSetShown = shelfStore::setShown,
                                onSetAllShown = shelfStore::setAllShown,
                                onBack = { showShelfLife = false },
                            )
                        } else if (showSettings) {
                            BackHandler { showSettings = false }
                            SettingsScreen(
                                appTheme = theme,
                                onPickApp = themes::setApp,
                                onBack = { showSettings = false },
                                dayColours = dayColours,
                                onPickDayColour = dayColourStore::set,
                                onResetDayColours = dayColourStore::resetToDefaults,
                            )
                        } else {
                            val days by store.days.collectAsStateWithLifecycle()
                            val now = rememberPhoneNow()
                            DayDotsScreen(
                                days = days,
                                now = now,
                                dayColours = dayColours,
                                onAdd = store::add,
                                onDelete = store::delete,
                                onMove = store::move,
                                onDragFinished = store::dragFinished,
                                onOpenSettings = { showSettings = true },
                                onOpenShelfLife = { showShelfLife = true },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Opening the app is a good moment to make sure the widget and its
        // midnight alarm are up to date.
        DayDotsWidget.refreshAll(this)
    }
}
