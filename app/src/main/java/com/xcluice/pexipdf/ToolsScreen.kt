package com.xcluice.pexipdf

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MergeType
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TextSnippet
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private class ToolInfo(val id: ToolId, val title: String, val desc: String, val icon: ImageVector, val mime: Array<String>, val multi: Boolean)

private val TOOLS = listOf(
    ToolInfo(ToolId.COMPRESS_PDF, "Compress PDF", "Shrink file size", Icons.Outlined.Compress, arrayOf("application/pdf"), false),
    ToolInfo(ToolId.VIDEO, "Compress video", "Smaller, still crisp", Icons.Outlined.Movie, arrayOf("video/*"), false),
    ToolInfo(ToolId.PDF_IMAGES, "PDF to images", "Every page as a picture", Icons.Outlined.Image, arrayOf("application/pdf"), false),
    ToolInfo(ToolId.PDF_TEXT, "PDF to text", "Read text with OCR", Icons.Outlined.TextSnippet, arrayOf("application/pdf"), false),
    ToolInfo(ToolId.EXTRACT, "Extract pages", "Keep only some pages", Icons.Outlined.ContentCut, arrayOf("application/pdf"), false),
    ToolInfo(ToolId.MERGE, "Merge PDFs", "Join files into one", Icons.Outlined.MergeType, arrayOf("application/pdf"), true),
    ToolInfo(ToolId.IMG_CONVERT, "Image converter", "JPG, PNG, WEBP, resize", Icons.Outlined.Transform, arrayOf("image/*"), true),
    ToolInfo(ToolId.IMG_TEXT, "Image to text", "OCR, works offline", Icons.Outlined.TextSnippet, arrayOf("image/*"), false),
    ToolInfo(ToolId.AUDIO, "Video to audio", "Extract the soundtrack", Icons.Outlined.Audiotrack, arrayOf("video/*"), false)
)

@Composable
fun ToolsScreen(st: AppState) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp), verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { ScreenTitle("Tools", "Everything runs on your phone") }
        for (t in TOOLS) {
            item(key = t.id.name) {
                val c = Px.c
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(22.dp))
                        .tap { st.overlay = Overlay.Tool(t.id) }.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.surface2), contentAlignment = Alignment.Center) {
                        Icon(t.icon, null, tint = c.text, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(t.title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(t.desc, color = c.muted, fontSize = 11.5.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ToolScreen(st: AppState, id: ToolId, onClose: () -> Unit) {
    val c = Px.c
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val info = TOOLS.first { it.id == id }
    BackHandler { onClose() }

    var inputs by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var names by remember { mutableStateOf<List<String>>(emptyList()) }
    var level by remember { mutableIntStateOf(1) }       // compression / quality preset
    var fmt by remember { mutableIntStateOf(0) }         // output format index
    var size by remember { mutableIntStateOf(0) }        // resize preset
    var range by remember { mutableStateOf("1") }
    var text by remember { mutableStateOf<String?>(null) }
    var out by remember { mutableStateOf<OutFile?>(null) }
    var note by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            val u = if (info.multi) uris else uris.take(1)
            inputs = u
            names = u.map { Engine.displayName(ctx, it) }
            out = null; text = null; note = null
        }
    }

    fun run() {
        if (inputs.isEmpty()) { st.showToast("Pick a file first"); return }
        st.busy = true; st.busyProgress = 0f; st.busyLabel = "Working…"
        out = null; text = null; note = null
        scope.launch {
            try {
                val dir = Engine.outDir(ctx)
                val base = Engine.safeName(Engine.baseName(names.first()))
                val prog: (Float) -> Unit = { st.busyProgress = it }
                when (id) {
                    ToolId.COMPRESS_PDF -> {
                        val dpi = intArrayOf(150, 110, 80)[level]
                        val q = intArrayOf(85, 65, 45)[level]
                        val f = File(dir, base + "_compressed.pdf")
                        withContext(Dispatchers.Default) { Engine.rebuildPdf(ctx, listOf(inputs.first() to null), f, dpi, q, prog) }
                        val before = ctx.contentResolver.openAssetFileDescriptor(inputs.first(), "r")?.use { it.length } ?: 0L
                        note = if (before > 0) "${Engine.fmtSize(before)} → ${Engine.fmtSize(f.length())}" else null
                        out = OutFile(f, f.name, "application/pdf")
                    }
                    ToolId.MERGE -> {
                        val f = File(dir, "merged.pdf")
                        withContext(Dispatchers.Default) { Engine.rebuildPdf(ctx, inputs.map { it to null }, f, 150, 85, prog) }
                        out = OutFile(f, f.name, "application/pdf")
                    }
                    ToolId.EXTRACT -> {
                        val f = File(dir, base + "_extract.pdf")
                        withContext(Dispatchers.Default) {
                            val d = Engine.PdfDoc.open(ctx, inputs.first())
                            val pages = Engine.parseRanges(range, d.pageCount)
                            val n = d.pageCount
                            d.close()
                            if (pages.isEmpty()) throw IllegalStateException("No valid pages — this PDF has $n")
                            Engine.rebuildPdf(ctx, listOf(inputs.first() to pages), f, 150, 85, prog)
                        }
                        out = OutFile(f, f.name, "application/pdf")
                    }
                    ToolId.PDF_IMAGES -> {
                        val png = fmt == 1
                        val f = File(dir, base + "_images.zip")
                        withContext(Dispatchers.Default) { Engine.pdfToImagesZip(ctx, inputs.first(), f, png, prog) }
                        out = OutFile(f, f.name, "application/zip")
                    }
                    ToolId.PDF_TEXT -> {
                        val sb = StringBuilder()
                        withContext(Dispatchers.Default) {
                            val d = Engine.PdfDoc.open(ctx, inputs.first())
                            try {
                                for (i in 0 until d.pageCount) {
                                    val bmp = d.renderDpi(i, 170)
                                    sb.append(Engine.ocr(bmp).trim()).append("\n\n")
                                    bmp.recycle()
                                    prog((i + 1f) / d.pageCount)
                                }
                            } finally { d.close() }
                        }
                        text = sb.toString().trim()
                        val f = File(dir, base + ".txt")
                        f.writeText(text ?: "")
                        out = OutFile(f, f.name, "text/plain")
                    }
                    ToolId.IMG_TEXT -> {
                        st.busyLabel = "Reading text…"
                        val bmp = withContext(Dispatchers.IO) { Engine.decodeBitmap(ctx, inputs.first(), 2400) } ?: throw IllegalStateException("Can't read image")
                        text = Engine.ocr(bmp).trim().ifBlank { "No text found" }
                        bmp.recycle()
                    }
                    ToolId.IMG_CONVERT -> {
                        val maxSide = intArrayOf(4096, 1920, 1280, 720)[size]
                        val ext = arrayOf("jpg", "png", "webp")[fmt]
                        val files = ArrayList<File>()
                        withContext(Dispatchers.Default) {
                            inputs.forEachIndexed { i, u ->
                                val bmp = Engine.decodeBitmap(ctx, u, maxSide) ?: throw IllegalStateException("Can't read ${names[i]}")
                                val f = File(dir, Engine.safeName(Engine.baseName(names[i])) + "." + ext)
                                FileOutputStream(f).use { os ->
                                    when (fmt) {
                                        0 -> os.write(Engine.toJpeg(bmp, 90))
                                        1 -> bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, os)
                                        else -> @Suppress("DEPRECATION") bmp.compress(android.graphics.Bitmap.CompressFormat.WEBP, 90, os)
                                    }
                                }
                                bmp.recycle()
                                files.add(f)
                                prog((i + 1f) / inputs.size)
                            }
                        }
                        out = if (files.size == 1) OutFile(files[0], files[0].name, "image/" + (if (ext == "jpg") "jpeg" else ext))
                        else {
                            val z = File(dir, "converted_images.zip")
                            ZipOutputStream(FileOutputStream(z)).use { zo ->
                                files.forEach { f -> zo.putNextEntry(ZipEntry(f.name)); f.inputStream().use { it.copyTo(zo) }; zo.closeEntry() }
                            }
                            OutFile(z, z.name, "application/zip")
                        }
                    }
                    ToolId.VIDEO -> {
                        st.busyLabel = "Compressing video…"
                        val h = intArrayOf(720, 480, 360)[level]
                        val br = intArrayOf(2_500_000, 1_200_000, 700_000)[level]
                        val f = File(dir, base + "_compressed.mp4")
                        VideoTools.run(ctx, inputs.first(), f, h, br, false, prog)
                        val before = ctx.contentResolver.openAssetFileDescriptor(inputs.first(), "r")?.use { it.length } ?: 0L
                        note = if (before > 0) "${Engine.fmtSize(before)} → ${Engine.fmtSize(f.length())}" else null
                        out = OutFile(f, f.name, "video/mp4")
                    }
                    ToolId.AUDIO -> {
                        st.busyLabel = "Extracting audio…"
                        val f = File(dir, base + ".m4a")
                        VideoTools.run(ctx, inputs.first(), f, 0, 0, true, prog)
                        out = OutFile(f, f.name, "audio/mp4")
                    }
                }
                st.busy = false
            } catch (e: Throwable) {
                st.busy = false
                st.showToast("Failed: " + (e.message ?: "unknown error").take(70))
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTap(Icons.Outlined.Close, onClose)
            ScreenTitle(info.title, info.desc)
        }

        PxCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (inputs.isEmpty()) {
                    Text("No file selected", color = c.muted, fontSize = 13.sp)
                } else {
                    names.take(6).forEach { Text(it, color = c.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
                    if (names.size > 6) Text("+ ${names.size - 6} more", color = c.muted, fontSize = 12.sp)
                }
                PxButton(if (inputs.isEmpty()) "Choose file" else "Change", { picker.launch(info.mime) }, Modifier.fillMaxWidth(), Icons.Outlined.Folder, primary = inputs.isEmpty())
            }
        }

        when (id) {
            ToolId.COMPRESS_PDF -> Options("Strength", listOf("Light", "Balanced", "Strong"), level) { level = it }
            ToolId.VIDEO -> Options("Quality", listOf("720p", "480p", "360p"), level) { level = it }
            ToolId.PDF_IMAGES -> Options("Format", listOf("JPG", "PNG"), fmt) { fmt = it }
            ToolId.IMG_CONVERT -> {
                Options("Format", listOf("JPG", "PNG", "WEBP"), fmt) { fmt = it }
                Options("Size", listOf("Original", "1920 px", "1280 px", "720 px"), size) { size = it }
            }
            ToolId.EXTRACT -> OutlinedTextField(
                value = range, onValueChange = { range = it }, singleLine = true,
                label = { Text("Pages, e.g. 1-3, 5") }, modifier = Modifier.fillMaxWidth()
            )
            else -> {}
        }
        if (id == ToolId.COMPRESS_PDF || id == ToolId.MERGE || id == ToolId.EXTRACT) {
            Text("Pages are re-rendered as images, so text won't be selectable in the new PDF.", color = c.muted, fontSize = 12.sp)
        }

        PxButton("Start", { run() }, Modifier.fillMaxWidth(), enabled = inputs.isNotEmpty())

        val t = text
        if (t != null) {
            PxCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(t, color = c.text, fontSize = 13.sp)
                    PxButton("Copy text", { clipboard.setText(AnnotatedString(t)); st.showToast("Copied") }, Modifier.fillMaxWidth(), primary = false)
                }
            }
        }
        val o = out
        if (o != null) {
            PxCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Done · " + o.name, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(note ?: Engine.fmtSize(o.file.length()), color = c.muted, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PxButton("Save", {
                            val ok = Engine.saveToDownloads(ctx, o.file, o.name, o.mime)
                            st.showToast(if (ok) "Saved to Downloads/PexiPDF" else "Couldn't save — try Share")
                        }, Modifier.weight(1f))
                        PxButton("Share", { Engine.share(ctx, o.file, o.mime) }, Modifier.weight(1f), primary = false)
                    }
                    if (o.mime == "application/pdf") {
                        PxButton("Open in reader", { st.openReader(Uri.fromFile(o.file), o.name) }, Modifier.fillMaxWidth(), Icons.Outlined.PictureAsPdf, primary = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun Options(label: String, items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(label)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEachIndexed { i, s -> PxChip(s, i == selected) { onSelect(i) } }
        }
    }
}
