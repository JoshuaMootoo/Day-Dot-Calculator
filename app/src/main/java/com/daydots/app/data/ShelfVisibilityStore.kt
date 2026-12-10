package com.daydots.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Which shelf-life items are hidden from the Shelf life list. Everything is shown
 * until the user hides it. Saved straight away and kept between launches.
 */
class ShelfVisibilityStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences(DayListStore.PREFS_NAME, Context.MODE_PRIVATE)

    private val _hidden = MutableStateFlow(read())
    val hidden: StateFlow<Set<String>> = _hidden.asStateFlow()

    fun read(): Set<String> = prefs.getStringSet(KEY, emptySet())!!.toSet()

    @Synchronized
    fun setShown(id: String, shown: Boolean) = save(if (shown) read() - id else read() + id)

    @Synchronized
    fun setAllShown(ids: Collection<String>, shown: Boolean) =
        save(if (shown) read() - ids.toSet() else read() + ids)

    private fun save(hidden: Set<String>) {
        prefs.edit().putStringSet(KEY, HashSet(hidden)).commit()
        _hidden.value = hidden
    }

    companion object {
        private const val KEY = "shelf_hidden"

        @Volatile private var instance: ShelfVisibilityStore? = null
        fun get(context: Context): ShelfVisibilityStore =
            instance ?: synchronized(this) {
                instance ?: ShelfVisibilityStore(context.applicationContext).also { instance = it }
            }
    }
}
