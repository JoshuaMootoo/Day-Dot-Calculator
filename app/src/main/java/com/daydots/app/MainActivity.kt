package com.daydots.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daydots.app.data.DayListStore
import com.daydots.app.ui.DayDotsScreen
import com.daydots.app.ui.Ink
import com.daydots.app.ui.Line
import com.daydots.app.ui.rememberPhoneNow
import com.daydots.app.widget.DayDotsWidget

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = DayListStore.get(this)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Ink, surface = Ink, onBackground = Line, onSurface = Line, primary = Line,
                ),
            ) {
                Surface(Modifier.fillMaxSize(), color = Ink, contentColor = Line) {
                    val days by store.days.collectAsStateWithLifecycle()
                    val now = rememberPhoneNow()
                    DayDotsScreen(
                        days = days,
                        now = now,
                        onAdd = store::add,
                        onDelete = store::delete,
                        onMove = store::move,
                        onDragFinished = store::dragFinished,
                    )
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
