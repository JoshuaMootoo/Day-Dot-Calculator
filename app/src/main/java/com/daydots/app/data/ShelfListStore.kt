package com.daydots.app.data

import android.content.Context
import com.daydots.app.core.SheetChanges
import com.daydots.app.core.ShelfItem
import com.daydots.app.core.ShelfLifeCatalog
import com.daydots.app.core.ShelfList
import com.daydots.app.core.ShelfListCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The shelf-life list itself. Starts as the built-in list, and can be edited by
 * hand or replaced by importing a new season's PDF. Saved straight away.
 */
class ShelfListStore private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences(DayListStore.PREFS_NAME, Context.MODE_PRIVATE)

    private val _list = MutableStateFlow(read())
    val list: StateFlow<ShelfList> = _list.asStateFlow()

    /** The season that "Undo import" would bring back, if there is one. */
    private val _previousTitle = MutableStateFlow(ShelfListCodec.decode(prefs.getString(KEY_PREVIOUS, null))?.title)
    val previousTitle: StateFlow<String?> = _previousTitle.asStateFlow()

    fun read(): ShelfList = ShelfListCodec.decode(prefs.getString(KEY_LIST, null)) ?: ShelfLifeCatalog.list

    @Synchronized
    fun saveItem(item: ShelfItem) = save(read().withItem(item))

    @Synchronized
    fun delete(id: String) = save(read().without(id))

    /** Deletes several items in one go, saved once. */
    @Synchronized
    fun deleteAll(ids: Collection<String>) = save(read().withoutAll(ids))

    /** Replaces the whole list. Items that were hidden stay hidden if they are on the new sheet. */
    @Synchronized
    fun import(new: ShelfList) {
        val old = read()
        val hidden = ShelfVisibilityStore.get(context)
        val hiddenNames = old.items.filter { it.id in hidden.read() }.map { SheetChanges.key(it.name) }.toSet()
        // Nothing worth going back to if the list was empty.
        val previous = old.takeUnless { it.isEmpty }
        prefs.edit().putString(KEY_PREVIOUS, previous?.let(ShelfListCodec::encode)).commit()
        _previousTitle.value = previous?.title
        save(new)
        hidden.setAllShown(new.items.map { it.id }, true)
        hidden.setAllShown(new.items.filter { SheetChanges.key(it.name) in hiddenNames }.map { it.id }, false)
    }

    /** Puts back the list from before the last import. */
    @Synchronized
    fun undoImport() {
        val previous = ShelfListCodec.decode(prefs.getString(KEY_PREVIOUS, null)) ?: return
        save(previous)
        prefs.edit().remove(KEY_PREVIOUS).commit()
        _previousTitle.value = null
    }

    private fun save(list: ShelfList) {
        prefs.edit().putString(KEY_LIST, ShelfListCodec.encode(list)).commit()
        _list.value = list
    }

    companion object {
        private const val KEY_LIST = "shelf_list"
        private const val KEY_PREVIOUS = "shelf_list_previous"

        @Volatile private var instance: ShelfListStore? = null
        fun get(context: Context): ShelfListStore =
            instance ?: synchronized(this) {
                instance ?: ShelfListStore(context.applicationContext).also { instance = it }
            }
    }
}
