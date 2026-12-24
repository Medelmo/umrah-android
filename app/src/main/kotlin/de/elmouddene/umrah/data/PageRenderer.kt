package de.elmouddene.umrah.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.os.ProxyFileDescriptorCallback
import android.os.storage.StorageManager
import android.system.ErrnoException
import android.system.OsConstants
import de.elmouddene.umrah.core.MimeTypes
import java.io.Closeable
import java.io.IOException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class PasswordProtectedException : Exception("the PDF needs a password")
class UnreadableDocumentException(cause: Throwable? = null) : Exception("the file cannot be displayed", cause)

/** Zeigt ein Dokument direkt aus dem Speicher. Es entsteht keine unverschluesselte Datei. Nicht threadsicher. */
sealed interface PageSource : Closeable {
    val pageCount: Int
    fun render(page: Int, targetWidth: Int): Bitmap

    companion object {
        fun open(context: Context, bytes: ByteArray, mimeType: String): PageSource =
            if (mimeType == MimeTypes.PDF) PdfPages(context, bytes) else ImagePage(bytes)
    }
}

private class PdfPages(context: Context, private val bytes: ByteArray) : PageSource {
    private val thread = HandlerThread("pdf-memory").apply { start() }
    private val fd: ParcelFileDescriptor
    private val pdf: PdfRenderer

    init {
        var opened: ParcelFileDescriptor? = null
        try {
            opened = context.getSystemService(StorageManager::class.java).openProxyFileDescriptor(
                ParcelFileDescriptor.MODE_READ_ONLY,
                object : ProxyFileDescriptorCallback() {
                    override fun onGetSize(): Long = bytes.size.toLong()
                    override fun onRead(offset: Long, size: Int, data: ByteArray): Int {
                        if (offset < 0) throw ErrnoException("read", OsConstants.EINVAL)
                        if (offset >= bytes.size) return 0
                        val n = min(size, bytes.size - offset.toInt())
                        bytes.copyInto(data, 0, offset.toInt(), offset.toInt() + n)
                        return n
                    }
                    override fun onRelease() { thread.quitSafely() }
                },
                Handler(thread.looper),
            )
            fd = opened
            pdf = PdfRenderer(fd)
            if (pdf.pageCount == 0) { pdf.close(); throw IOException("no pages") }
        } catch (e: SecurityException) {
            release(opened); throw PasswordProtectedException()
        } catch (e: IOException) {
            release(opened); throw UnreadableDocumentException(e)
        }
    }

    private fun release(opened: ParcelFileDescriptor?) {
        if (opened == null) thread.quitSafely() else runCatching { opened.close() }
    }

    override val pageCount get() = pdf.pageCount

    override fun render(page: Int, targetWidth: Int): Bitmap = pdf.openPage(page).use { p ->
        val scale = min(targetWidth / p.width.toFloat(), MAX_SIDE / max(p.width, p.height).toFloat())
        val bmp = Bitmap.createBitmap(max(1, (p.width * scale).roundToInt()), max(1, (p.height * scale).roundToInt()), Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        bmp
    }

    override fun close() { pdf.close() }
}

private class ImagePage(private val bytes: ByteArray) : PageSource {
    private val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }

    init {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw UnreadableDocumentException()
    }

    override val pageCount = 1

    override fun render(page: Int, targetWidth: Int): Bitmap {
        val opts = BitmapFactory.Options().apply {
            inSampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / inSampleSize > MAX_SIDE) inSampleSize *= 2
        }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: throw UnreadableDocumentException()
        val degrees = runCatching {
            when (ExifInterface(bytes.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)
        if (degrees == 0f) return bmp
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(degrees) }, true)
    }

    override fun close() = Unit
}

private const val MAX_SIDE = 3500
