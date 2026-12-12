package com.daydots.app.ui

import android.app.Application
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.daydots.app.core.ParsedItem
import com.daydots.app.core.SheetParser
import com.daydots.app.core.SheetResult
import com.daydots.app.core.ShelfItem
import com.daydots.app.data.PdfSheetReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ImportState {
    data object Reading : ImportState
    data class Failed(val message: String) : ImportState
    data class Review(val title: String, val items: List<ParsedItem>) : ImportState
}

/** Reads a picked PDF and holds the result while it is being checked, even if the phone is folded. */
class ImportViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow<ImportState?>(null)
    val state: StateFlow<ImportState?> = _state.asStateFlow()
    private var job: Job? = null

    fun read(uri: Uri) {
        job?.cancel()
        _state.value = ImportState.Reading
        job = viewModelScope.launch { _state.value = withContext(Dispatchers.IO) { readSheet(uri) } }
    }

    private fun readSheet(uri: Uri): ImportState {
        if (!PdfSheetReader.supported) {
            return ImportState.Failed("Importing a PDF needs Android 15 or newer. You can still add and edit items by hand.")
        }
        // The PDF reader needs an ordinary file, and cloud files aren't, so use a temporary copy.
        val copy = File(getApplication<Application>().cacheDir, "import.pdf")
        return try {
            val input = getApplication<Application>().contentResolver.openInputStream(uri)
                ?: return ImportState.Failed("That file couldn't be opened.")
            input.use { from -> copy.outputStream().use { from.copyTo(it) } }
            val words = ParcelFileDescriptor.open(copy, ParcelFileDescriptor.MODE_READ_ONLY).let(PdfSheetReader::readWords)
            when (val result = SheetParser.parse(words)) {
                is SheetResult.Sheet -> ImportState.Review(result.title, result.items)
                SheetResult.NotRecognised -> ImportState.Failed(
                    "This PDF doesn't have the usual shelf life table (Product, Minimum shelf life delivered to store, " +
                        "Shelf life on display / once opened), so nothing was changed.",
                )
            }
        } catch (e: Exception) {
            ImportState.Failed("That PDF couldn't be read. It may be damaged or locked with a password. Nothing was changed.")
        } finally {
            copy.delete()
        }
    }

    fun change(item: ShelfItem) = edit { items -> items.map { if (it.item.id == item.id) ParsedItem(item) else it } }

    fun remove(id: String) = edit { items -> items.filter { it.item.id != id } }

    fun close() {
        job?.cancel()
        _state.value = null
    }

    private fun edit(change: (List<ParsedItem>) -> List<ParsedItem>) {
        val review = _state.value as? ImportState.Review ?: return
        _state.value = review.copy(items = change(review.items))
    }
}
