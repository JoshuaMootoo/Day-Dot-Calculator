package com.daydots.app

import android.content.Context
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.daydots.app.data.PdfSheetReader
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Reads real shelf-life PDFs from /data/local/tmp/sheets on the test device and
 * writes the words found to the app's cache. The PDFs are work documents, so they
 * are never kept in this project; the test is skipped when they aren't there.
 */
@RunWith(AndroidJUnit4::class)
class RealSheetsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun shell(command: String): ByteArray =
        ParcelFileDescriptor.AutoCloseInputStream(
            InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command),
        ).use { it.readBytes() }

    @Test fun dumpWords() {
        val names = String(shell("ls /data/local/tmp/sheets")).lines().map { it.trim() }.filter { it.endsWith(".pdf") }
        assumeTrue(names.isNotEmpty() && PdfSheetReader.supported)
        names.forEach { name ->
            val pdf = File(context.cacheDir, name).apply { writeBytes(shell("cat /data/local/tmp/sheets/$name")) }
            val words = PdfSheetReader.readWords(ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY))
            File(context.cacheDir, name.removeSuffix(".pdf") + ".tsv").writeText(
                words.joinToString("\n") { "${it.page}\t${it.left}\t${it.top}\t${it.right}\t${it.bottom}\t${it.text}" },
            )
        }
    }
}
