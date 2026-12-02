package com.daydots.app.data

import android.content.Context
import com.daydots.app.core.DayColours
import com.daydots.app.widget.DayDotsWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.DayOfWeek

/**
 * The colour of each day of the week in the Use By Date column. Saved straight
 * away, kept between launches, and shared by the app and both widgets.
 */
class DayColourStore private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences(DayListStore.PREFS_NAME, Context.MODE_PRIVATE)

    private val _colours = MutableStateFlow(read())
    val colours: StateFlow<Map<DayOfWeek, Int>> = _colours.asStateFlow()

    fun read(): Map<DayOfWeek, Int> = DayOfWeek.entries.associateWith { day ->
        DayColours.decode(prefs.getString(key(day), null)) ?: DayColours.DEFAULTS.getValue(day)
    }

    @Synchronized
    fun set(day: DayOfWeek, colour: Int) {
        prefs.edit().putString(key(day), DayColours.encode(colour)).commit()
        changed()
    }

    @Synchronized
    fun resetToDefaults() {
        prefs.edit().apply { DayOfWeek.entries.forEach { remove(key(it)) } }.commit()
        changed()
    }

    private fun changed() {
        _colours.value = read()
        DayDotsWidget.refreshAll(context)
    }

    companion object {
        fun key(day: DayOfWeek) = "day_colour_${day.name}"

        @Volatile private var instance: DayColourStore? = null
        fun get(context: Context): DayColourStore =
            instance ?: synchronized(this) {
                instance ?: DayColourStore(context.applicationContext).also { instance = it }
            }
    }
}
