package com.daydots.app.data

import android.content.Context
import android.content.SharedPreferences
import com.daydots.app.core.DayListCodec
import com.daydots.app.widget.DayDotsWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The saved list of day counts, in the user's own order. Every change is
 * written to disk straight away and the home screen widget is told to refresh.
 * Shared by the app and the widget.
 */
class DayListStore private constructor(private val context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _days = MutableStateFlow(read())
    val days: StateFlow<List<Int>> = _days.asStateFlow()

    fun read(): List<Int> = DayListCodec.decode(prefs.getString(KEY_DAYS, null))

    /** Re-read from disk (used when the app comes back to the front). */
    fun reload() { _days.value = read() }

    @Synchronized
    fun add(days: Int) {
        val current = read()
        if (days in current) return
        save(current + days)
    }

    @Synchronized
    fun delete(days: Int) = save(read() - days)

    @Synchronized
    fun move(fromDays: Int, toDays: Int) = save(DayListCodec.move(read(), fromDays, toDays), notifyWidget = false)

    /** Called when a drag finishes, so the widget updates once, not on every step. */
    fun dragFinished() = DayDotsWidget.refreshAll(context)

    private fun save(list: List<Int>, notifyWidget: Boolean = true) {
        prefs.edit().putString(KEY_DAYS, DayListCodec.encode(list)).commit()
        _days.value = list
        if (notifyWidget) DayDotsWidget.refreshAll(context)
    }

    companion object {
        const val PREFS_NAME = "day_dots"
        private const val KEY_DAYS = "days"

        @Volatile private var instance: DayListStore? = null
        fun get(context: Context): DayListStore =
            instance ?: synchronized(this) {
                instance ?: DayListStore(context.applicationContext).also { instance = it }
            }
    }
}
