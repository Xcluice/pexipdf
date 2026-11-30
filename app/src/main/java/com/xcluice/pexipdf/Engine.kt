package com.xcluice.pexipdf

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class OutFile(val file: File, val name: String, val mime: String)

object Engine {

    fun outDir(ctx: Context): File = File(ctx.cacheDir, "shared").apply { mkdirs() }

    fun fmtSize(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", bytes / 1048576.0)
    }

    fun displayName(ctx: Context, uri: Uri): String {
        if (uri.scheme == "file") return uri.lastPathSegment ?: "file"
        return try {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: (uri.lastPathSegment ?: "file")
        } catch (_: Throwable) {
            uri.lastPathSegment ?: "file"
        }
    }

    fun baseName(name: String): String = name.substringBeforeLast('.', name).ifBlank { "file" }

    fun safeName(name: String): String = name.replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().ifBlank { "file" }

    private fun exifRotation(ctx: Context, uri: Uri): Int {
        return try {
            ctx.contentResolver.openInputStream(uri)?.use { s ->
                when (ExifInterface(s).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (_: Throwable) {
            0
        }
    }

    /** Decode an image so its longest side is at most [maxSide], honouring EXIF rotation. */
    fun decodeBitmap(ctx: Context, uri: Uri, maxSide: Int): Bitmap? {
        return try {
            val cr = ctx.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            var bmp = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
            val rot = exifRotation(ctx, uri)
            val scale = maxSide.toFloat() / max(bmp.width, bmp.height)
            if (scale < 1f || rot != 0) {
                val m = Matrix()
                if (scale < 1f) m.postScale(scale, scale)
                if (rot != 0) m.postRotate(rot.toFloat())
                val nb = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                if (nb !== bmp) bmp.recycle()
                bmp = nb
            }
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    fun rotate(b: Bitmap, deg: Int): Bitmap {
        if (deg % 360 == 0) return b
        val m = Matrix().apply { postRotate(deg.toFloat()) }
        return Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
    }

    private fun flattenWhite(b: Bitmap): Bitmap {
        if (!b.hasAlpha()) return b
        val o = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(o)
        c.drawColor(Color.WHITE)
        c.drawBitmap(b, 0f, 0f, null)
        return o
    }

    fun toJpeg(b: Bitmap, quality: Int): ByteArray {
        val flat = flattenWhite(b)
        val bos = ByteArrayOutputStream(256 * 1024)
        flat.compress(Bitmap.CompressFormat.JPEG, quality, bos)
        if (flat !== b) flat.recycle()
        return bos.toByteArray()
    }

    // ---------- Minimal PDF writer (JPEG pages, tiny files, no extra libs) ----------

    class PdfJpegWriter(private val out: OutputStream) {
        private var pos = 0L
        private val offsets = ArrayList<Long>()
        private val pageIds = ArrayList<Int>()
        private var nextId = 3

        init {
            write("%PDF-1.4\n")
        }

        private fun write(s: String) = write(s.toByteArray(Charsets.ISO_8859_1))
        private fun write(b: ByteArray) {
            out.write(b)
            pos += b.size
        }

        private fun begin(id: Int) {
            while (offsets.size < id) offsets.add(0L)
            offsets[id - 1] = pos
            write("$id 0 obj\n")
        }

        private fun f(v: Float) = String.format(Locale.US, "%.2f", v)

        fun addPage(jpeg: ByteArray, wPx: Int, hPx: Int, pageW: Float, pageH: Float, x: Float, y: Float, w: Float, h: Float) {
            val pid = nextId++
            val cid = nextId++
            val iid = nextId++
            begin(iid)
            write("<< /Type /XObject /Subtype /Image /Width $wPx /Height $hPx /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpeg.size} >>\nstream\n")
            write(jpeg)
            write("\nendstream\nendobj\n")
            val content = "q ${f(w)} 0 0 ${f(h)} ${f(x)} ${f(y)} cm /Im0 Do Q".toByteArray(Charsets.ISO_8859_1)
            begin(cid)
            write("<< /Length ${content.size} >>\nstream\n")
            write(content)
            write("\nendstream\nendobj\n")
            begin(pid)
            write("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${f(pageW)} ${f(pageH)}] /Resources << /XObject << /Im0 $iid 0 R >> >> /Contents $cid 0 R >>\nendobj\n")
            pageIds.add(pid)
        }

        fun finish() {
            begin(2)
            write("<< /Type /Pages /Count ${pageIds.size} /Kids [${pageIds.joinToString(" ") { "$it 0 R" }}] >>\nendobj\n")
            begin(1)
            write("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
            val xref = pos
            val total = offsets.size + 1
            write("xref\n0 $total\n0000000000 65535 f \n")
            for (o in offsets) write(String.format(Locale.US, "%010d 00000 n \n", o))
            write("trailer\n<< /Size $total /Root 1 0 R >>\nstartxref\n$xref\n%%EOF\n")
            out.flush()
        }
    }

    /** Places an image on a page. fitA4 => A4 page (portrait/landscape follows image); otherwise page = image shape. */
    fun addImagePage(w: PdfJpegWriter, jpeg: ByteArray, wPx: Int, hPx: Int, fitA4: Boolean) {
        if (fitA4) {
            var pw = 595.28f
            var ph = 841.89f
            if (wPx > hPx) { val t = pw; pw = ph; ph = t }
            val s = min(pw / wPx, ph / hPx)
            val iw = wPx * s
            val ih = hPx * s
            w.addPage(jpeg, wPx, hPx, pw, ph, (pw - iw) / 2f, (ph - ih) / 2f, iw, ih)
        } else {
            val s = 842f / max(wPx, hPx)
            val pw = wPx * s
            val ph = hPx * s
            w.addPage(jpeg, wPx, hPx, pw, ph, 0f, 0f, pw, ph)
        }
    }

    fun imagesToPdf(
        ctx: Context, pages: List<PageItem>, out: File, compress: Boolean, fitA4: Boolean,
        onProgress: (Float) -> Unit
    ) {
        FileOutputStream(out).buffered(64 * 1024).use { os ->
            val w = PdfJpegWriter(os)
            val maxSide = if (compress) 1600 else 2600
            val q = if (compress) 70 else 90
            pages.forEachIndexed { i, p ->
                val bmp = decodeBitmap(ctx, p.uri, maxSide) ?: throw IllegalStateException("Could not read ${p.name}")
                val rb = rotate(bmp, p.rotation)
                val jpeg = toJpeg(rb, q)
                addImagePage(w, jpeg, rb.width, rb.height, fitA4)
                if (rb !== bmp) rb.recycle()
                bmp.recycle()
                onProgress((i + 1f) / pages.size)
            }
            w.finish()
        }
    }

    // ---------- PDF reading ----------

    class PdfDoc private constructor(private val pfd: ParcelFileDescriptor, private val renderer: PdfRenderer) {
        val pageCount: Int = renderer.pageCount
        val aspects = FloatArray(pageCount) { 1.414f }
        val ptSizes = Array(pageCount) { intArrayOf(595, 842) }
        val id: String = System.identityHashCode(this).toString()

        init {
            for (i in 0 until pageCount) {
                synchronized(this) {
                    val p = renderer.openPage(i)
                    aspects[i] = p.height.toFloat() / p.width.toFloat()
                    ptSizes[i] = intArrayOf(p.width, p.height)
                    p.close()
                }
            }
        }

        fun renderWidth(i: Int, widthPx: Int): Bitmap = synchronized(this) {
            val p = renderer.openPage(i)
            try {
                val w = max(widthPx, 16)
                val h = max((p.height.toFloat() * w / p.width).roundToInt(), 16)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            } finally {
                p.close()
            }
        }

        fun renderDpi(i: Int, dpi: Int): Bitmap {
            val wPt = ptSizes[i][0]
            val w = min((wPt * dpi / 72f).roundToInt(), 2400)
            return renderWidth(i, w)
        }

        fun close() {
            try { synchronized(this) { renderer.close() } } catch (_: Throwable) {}
            try { pfd.close() } catch (_: Throwable) {}
        }

        companion object {
            fun open(ctx: Context, uri: Uri): PdfDoc {
                var pfd: ParcelFileDescriptor? = null
                try {
                    pfd = ctx.contentResolver.openFileDescriptor(uri, "r")
                    if (pfd != null) return PdfDoc(pfd, PdfRenderer(pfd))
                } catch (_: Throwable) {
                    try { pfd?.close() } catch (_: Throwable) {}
                }
                // Fallback: copy into cache (non-seekable sources)
                val tmp = File(ctx.cacheDir, "open_${System.nanoTime()}.pdf")
                ctx.contentResolver.openInputStream(uri)?.use { i -> FileOutputStream(tmp).use { o -> i.copyTo(o) } }
                    ?: throw IllegalStateException("Can't open this file")
                val p2 = ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY)
                return PdfDoc(p2, PdfRenderer(p2))
            }
        }
    }

    fun parseRanges(spec: String, n: Int): List<Int> {
        val out = LinkedHashSet<Int>()
        for (part in spec.split(',', ';', ' ')) {
            val t = part.trim()
            if (t.isEmpty()) continue
            if (t.contains('-')) {
                val a = t.substringBefore('-').trim().toIntOrNull() ?: continue
                val b = t.substringAfter('-').trim().toIntOrNull() ?: continue
                for (p in min(a, b)..max(a, b)) if (p in 1..n) out.add(p - 1)
            } else {
                val p = t.toIntOrNull() ?: continue
                if (p in 1..n) out.add(p - 1)
            }
        }
        return out.toList()
    }

    /** Re-render pages of one or more PDFs into a new (JPEG-based) PDF. */
    fun rebuildPdf(
        ctx: Context, sources: List<Pair<Uri, List<Int>?>>, out: File, dpi: Int, quality: Int,
        onProgress: (Float) -> Unit
    ) {
        val docs = sources.map { PdfDoc.open(ctx, it.first) }
        try {
            val total = docs.indices.sumOf { i -> sources[i].second?.size ?: docs[i].pageCount }.coerceAtLeast(1)
            var done = 0
            FileOutputStream(out).buffered(64 * 1024).use { os ->
                val w = PdfJpegWriter(os)
                docs.forEachIndexed { di, d ->
                    val idx = sources[di].second ?: (0 until d.pageCount).toList()
                    for (pi in idx) {
                        val bmp = d.renderDpi(pi, dpi)
                        val jpeg = toJpeg(bmp, quality)
                        val ptW = d.ptSizes[pi][0].toFloat()
                        val ptH = d.ptSizes[pi][1].toFloat()
                        w.addPage(jpeg, bmp.width, bmp.height, ptW, ptH, 0f, 0f, ptW, ptH)
                        bmp.recycle()
                        done++
                        onProgress(done.toFloat() / total)
                    }
                }
                w.finish()
            }
        } finally {
            docs.forEach { it.close() }
        }
    }

    fun pdfToImagesZip(ctx: Context, uri: Uri, out: File, png: Boolean, onProgress: (Float) -> Unit) {
        val d = PdfDoc.open(ctx, uri)
        try {
            ZipOutputStream(FileOutputStream(out).buffered(64 * 1024)).use { z ->
                for (i in 0 until d.pageCount) {
                    val bmp = d.renderDpi(i, 150)
                    val name = String.format(Locale.US, "page_%03d.%s", i + 1, if (png) "png" else "jpg")
                    z.putNextEntry(ZipEntry(name))
                    if (png) bmp.compress(Bitmap.CompressFormat.PNG, 100, z) else z.write(toJpeg(bmp, 88))
                    z.closeEntry()
                    bmp.recycle()
                    onProgress((i + 1f) / d.pageCount)
                }
            }
        } finally {
            d.close()
        }
    }

    // ---------- OCR (on-device, bundled model) ----------

    suspend fun ocr(bmp: Bitmap): String = suspendCancellableCoroutine { cont ->
        val rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        rec.process(InputImage.fromBitmap(bmp, 0))
            .addOnSuccessListener { r -> rec.close(); if (cont.isActive) cont.resume(r.text) }
            .addOnFailureListener { rec.close(); if (cont.isActive) cont.resume("") }
    }

    // ---------- Saving / sharing ----------

    fun saveToDownloads(ctx: Context, f: File, name: String, mime: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/PexiPDF")
                }
                val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
                ctx.contentResolver.openOutputStream(uri)?.use { o -> f.inputStream().use { it.copyTo(o) } }
                true
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "PexiPDF")
                dir.mkdirs()
                val dest = File(dir, name)
                f.inputStream().use { i -> FileOutputStream(dest).use { o -> i.copyTo(o) } }
                MediaScannerConnection.scanFile(ctx, arrayOf(dest.absolutePath), arrayOf(mime), null)
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun share(ctx: Context, f: File, mime: String) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(i, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(chooser)
    }

    // ---------- Text note -> PDF (vector text) ----------

    fun textToPdf(title: String, body: String, textSizePt: Float, out: File) {
        val doc = android.graphics.pdf.PdfDocument()
        val pw = 595
        val ph = 842
        val margin = 52
        val width = pw - margin * 2
        val pageH = ph - margin * 2
        val sb = android.text.SpannableStringBuilder()
        if (title.isNotBlank()) {
            val s = sb.length
            sb.append(title.trim())
            sb.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), s, sb.length, 0)
            sb.setSpan(android.text.style.RelativeSizeSpan(1.5f), s, sb.length, 0)
            sb.append("\n\n")
        }
        sb.append(body)
        val tp = android.text.TextPaint().apply { color = Color.BLACK; textSize = textSizePt; isAntiAlias = true }
        val layout = android.text.StaticLayout.Builder.obtain(sb, 0, sb.length, tp, width)
            .setLineSpacing(0f, 1.25f).build()
        var line = 0
        var pageNo = 1
        while (line < layout.lineCount || pageNo == 1) {
            val top = if (line < layout.lineCount) layout.getLineTop(line) else 0
            var last = line
            while (last < layout.lineCount && layout.getLineBottom(last) - top <= pageH) last++
            if (last == line) last = line + 1
            val page = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(pw, ph, pageNo).create())
            val c = page.canvas
            c.save()
            c.translate(margin.toFloat(), margin.toFloat())
            c.clipRect(0, 0, width, pageH)
            c.translate(0f, -top.toFloat())
            layout.draw(c)
            c.restore()
            doc.finishPage(page)
            line = last
            pageNo++
            if (line >= layout.lineCount) break
        }
        FileOutputStream(out).use { doc.writeTo(it) }
        doc.close()
    }
}
