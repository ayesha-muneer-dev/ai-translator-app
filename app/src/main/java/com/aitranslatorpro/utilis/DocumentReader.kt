package com.aitranslatorpro.utilis

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.aitranslatorpro.main_feature.domain.repository.TextRecognitionRepository
import java.util.zip.ZipInputStream

/** Reads the text out of a TXT, DOCX or PDF file (PDF pages are read with text recognition). */
class DocumentReader(
    private val context: Context,
    private val recognizer: TextRecognitionRepository
) {
    class Unsupported : Exception()
    class TooBig : Exception()

    suspend fun read(uri: Uri): String {
        val resolver = context.contentResolver
        var name = ""
        var size = 0L
        resolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                name = c.getString(c.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)).orEmpty()
                size = c.getLong(c.getColumnIndexOrThrow(OpenableColumns.SIZE))
            }
        }
        if (size > MAX_BYTES) throw TooBig()
        val type = resolver.getType(uri).orEmpty()
        val lower = name.lowercase()
        return when {
            lower.endsWith(".txt") || type == "text/plain" ->
                resolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            lower.endsWith(".docx") -> readDocx(uri)
            lower.endsWith(".pdf") || type == "application/pdf" -> readPdf(uri)
            else -> throw Unsupported()
        }.trim()
    }

    private fun readDocx(uri: Uri): String {
        ZipInputStream(context.contentResolver.openInputStream(uri)!!).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == "word/document.xml") {
                    val xml = zip.readBytes().decodeToString()
                    return xml
                        .replace(Regex("</w:p>"), "\n")
                        .replace(Regex("<w:tab/>"), " ")
                        .replace(Regex("<[^>]+>"), "")
                        .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                        .replace("&quot;", "\"").replace("&apos;", "'")
                }
            }
        }
        throw Unsupported()
    }

    private suspend fun readPdf(uri: Uri): String {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: throw Unsupported()
        val out = StringBuilder()
        PdfRenderer(descriptor).use { renderer ->
            for (i in 0 until minOf(renderer.pageCount, MAX_PAGES)) {
                renderer.openPage(i).use { page ->
                    val scale = PAGE_WIDTH.toFloat() / page.width
                    val bitmap = Bitmap.createBitmap(
                        PAGE_WIDTH, (page.height * scale).toInt(), Bitmap.Config.ARGB_8888
                    )
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    out.append(recognizer.recognize(bitmap, 0)).append('\n')
                }
            }
        }
        return out.toString()
    }

    private companion object {
        const val MAX_BYTES = 25L * 1024 * 1024
        const val MAX_PAGES = 3
        const val PAGE_WIDTH = 1600
    }
}
