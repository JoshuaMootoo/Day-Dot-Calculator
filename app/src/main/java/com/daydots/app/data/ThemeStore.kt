package com.daydots.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A look for the app (in Settings) or for a widget (chosen when adding it). */
enum class AppTheme(val label: String, val description: String) {
    CREAM("Cream", "Cream table with green dates"),
    GREEN("Green", "Green table with white text"),
}

/** The app's theme, chosen in Settings. Saved straight away and kept between launches. */
class ThemeStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences(DayListStore.PREFS_NAME, Context.MODE_PRIVATE)

    private val _app = MutableStateFlow(read())
    val appTheme: StateFlow<AppTheme> = _app.asStateFlow()

    private fun read(): AppTheme =
        prefs.getString(KEY_APP, null)?.let { name -> AppTheme.entries.firstOrNull { it.name == name } } ?: AppTheme.CREAM

    fun setApp(theme: AppTheme) {
        prefs.edit().putString(KEY_APP, theme.name).commit()
        _app.value = theme
    }

    companion object {
        private const val KEY_APP = "theme_app"

        @Volatile private var instance: ThemeStore? = null
        fun get(context: Context): ThemeStore =
            instance ?: synchronized(this) {
                instance ?: ThemeStore(context.applicationContext).also { instance = it }
            }
    }
}
