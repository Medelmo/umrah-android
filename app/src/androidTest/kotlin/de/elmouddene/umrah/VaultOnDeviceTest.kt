package de.elmouddene.umrah

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import de.elmouddene.umrah.core.MimeTypes
import de.elmouddene.umrah.core.SealBrokenException
import de.elmouddene.umrah.data.PageSource
import de.elmouddene.umrah.data.UnreadableDocumentException
import de.elmouddene.umrah.data.VaultHolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

fun samplePdf(pages: Int = 2): ByteArray {
    val pdf = PdfDocument()
    repeat(pages) { i ->
        val p = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, i + 1).create())
        p.canvas.drawText("MUSTER ${i + 1}", 90f, 200f, Paint().apply { textSize = 70f; color = Color.BLACK })
        p.canvas.drawRect(90f, 300f, 390f, 600f, Paint().apply { color = Color.BLACK })
        pdf.finishPage(p)
    }
    return ByteArrayOutputStream().also { pdf.writeTo(it); pdf.close() }.toByteArray()
}

/** Prueft auf einem echten Android, was sich auf dem PC nicht pruefen laesst: Keystore und PDF-Anzeige aus dem Speicher. */
@RunWith(AndroidJUnit4::class)
class VaultOnDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val base = File(context.noBackupFilesDir, "test-${UUID.randomUUID()}").apply { mkdirs() }
    private val alias = "test_${base.name}"

    @After fun cleanUp() { base.deleteRecursively() }

    @Test fun keystoreVaultSurvivesReopening() {
        val pdf = samplePdf()
        val e = VaultHolder(base, alias).open().add(pdf, "Muster")
        val again = VaultHolder(base, alias).open()
        assertEquals("Muster", again.documents.single().title)
        assertArrayEquals(pdf, again.read(e.id))
    }

    @Test fun missingKeyNeverStartsEmpty() {
        VaultHolder(base, alias).open().add(samplePdf(), "Muster")
        File(base, "vault.key").delete()
        assertThrows(SealBrokenException::class.java) { VaultHolder(base, alias).open() }
        assertTrue(VaultHolder(base, alias).setAsideAndRestart(1).documents.isEmpty())
        assertTrue(File(base, "unreadable-1/vault/index.sealed").isFile)
    }

    @Test fun pdfRendersFromMemory() {
        PageSource.open(context, samplePdf(3), MimeTypes.PDF).use {
            assertEquals(3, it.pageCount)
            val b: Bitmap = it.render(2, 1190)
            assertEquals(1190, b.width)
            assertEquals(Color.BLACK, b.getPixel(480, 900))
            assertEquals(Color.WHITE, b.getPixel(20, 20))
        }
    }

    @Test fun brokenPdfIsRefused() {
        assertThrows(UnreadableDocumentException::class.java) {
            PageSource.open(context, "%PDF-1.7 kaputt".toByteArray(), MimeTypes.PDF).close()
        }
    }
}
