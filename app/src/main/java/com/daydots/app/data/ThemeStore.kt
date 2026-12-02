package com.daydots.app.data

import android.content.Context
import com.daydots.app.widget.DayDotsWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A look the user can pick in Settings. */
enum class AppTheme(val label: String, val description: String) {
    CREAM("Cream", "Cream table with green dates"),
    GREEN("Green", "Green table with white text"),
}

/**
 * The app's theme and the widget's theme are chosen separately in Settings.
 * Both are saved straight away and kept between launches.
 */
class ThemeStore private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences(DayListStore.PREFS_NAME, Context.MODE_PRIVATE)

    private val _app = MutableStateFlow(read(KEY_APP))
    val appTheme: StateFlow<AppTheme> = _app.asStateFlow()

    private val _widget = MutableStateFlow(read(KEY_WIDGET))
    val widgetTheme: StateFlow<AppTheme> = _widget.asStateFlow()

    fun readWidget(): AppTheme = read(KEY_WIDGET)

    private fun read(key: String): AppTheme =
        prefs.getString(key, null)?.let { name -> AppTheme.entries.firstOrNull { it.name == name } } ?: AppTheme.CREAM

    fun setApp(theme: AppTheme) {
        prefs.edit().putString(KEY_APP, theme.name).commit()
        _app.value = theme
    }

    /** The widget redraws in the new colours straight away. */
    fun setWidget(theme: AppTheme) {
        prefs.edit().putString(KEY_WIDGET, theme.name).commit()
        _widget.value = theme
        DayDotsWidget.refreshAll(context)
    }

    companion object {
        private const val KEY_APP = "theme_app"
        private const val KEY_WIDGET = "theme_widget"

        @Volatile private var instance: ThemeStore? = null
        fun get(context: Context): ThemeStore =
            instance ?: synchronized(this) {
                instance ?: ThemeStore(context.applicationContext).also { instance = it }
            }
    }
}
