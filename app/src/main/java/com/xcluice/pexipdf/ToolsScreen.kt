package com.xcluice.pexipdf

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MergeType
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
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

private class ToolInfo(
    val id: ToolId,
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val mime: Array<String>,
    val multi: Boolean
)

private val TOOLS = listOf(
    ToolInfo(ToolId.COMPRESS_PDF, "Compress PDF", "Shrink file size offline", Icons.Outlined.Compress, arrayOf("application/pdf"), false),
    ToolInfo(ToolId.MERGE, "Merge PDFs", "Combine multiple PDFs into one", Icons.Outlined.MergeType, arrayOf("application/pdf"), true),
    ToolInfo(ToolId.EXTRACT, "Extract Pages", "Keep only selected page ranges", Icons.Outlined.ContentCut, arrayOf("application/pdf"), false),
    ToolInfo(ToolId.PDF_IMAGES, "PDF to Images", "Export every page as JPG or PNG", Icons.Outlined.Image, arrayOf("application/pdf"), false)
)

@Composable
fun ToolsScreen(st: AppState) {
    val c = Px.c
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            SectionLabel("Toolkit")
            ScreenTitle("PDF Tools", "100% offline processing on your device")
        }

        SectionLabel("PDF Utilities")
        PxCard(Modifier.fillMaxWidth()) {
            Column {
                ToolRow(
                    title = "Compress PDF",
                    sub = "Shrink file size with light, balanced, or strong presets",
                    icon = Icons.Outlined.Compress,
                    tint = c.accent
                ) { st.overlay = Overlay.Tool(ToolId.COMPRESS_PDF) }
                HorizontalDivider(thickness = 1.dp, color = c.border, modifier = Modifier.padding(start = 66.dp))
                ToolRow(
                    title = "Merge PDFs",
                    sub = "Join multiple PDF documents into a single file",
                    icon = Icons.Outlined.MergeType,
                    tint = c.indigo
                ) { st.overlay = Overlay.Tool(ToolId.MERGE) }
                HorizontalDivider(thickness = 1.dp, color = c.border, modifier = Modifier.padding(start = 66.dp))
                ToolRow(
                    title = "Extract Pages",
                    sub = "Pull specific pages or ranges into a new PDF",
                    icon = Icons.Outlined.ContentCut,
                    tint = c.amber
                ) { st.overlay = Overlay.Tool(ToolId.EXTRACT) }
            }
        }

        SectionLabel("Image & Create Tools")
        PxCard(Modifier.fillMaxWidth()) {
            Column {
                ToolRow(
                    title = "PDF to Images",
                    sub = "Export every PDF page as JPG or PNG inside a ZIP",
                    icon = Icons.Outlined.Image,
                    tint = c.green
                ) { st.overlay = Overlay.Tool(ToolId.PDF_IMAGES) }
                HorizontalDivider(thickness = 1.dp, color = c.border, modifier = Modifier.padding(start = 66.dp))
                ToolRow(
                    title = "Camera Scan",
                    sub = "Capture full-resolution pages with CameraX",
                    icon = Icons.Outlined.PhotoCamera,
                    tint = c.green
                ) { st.overlay = Overlay.Camera }
                HorizontalDivider(thickness = 1.dp, color = c.border, modifier = Modifier.padding(start = 66.dp))
                ToolRow(
                    title = "Rich Note to PDF",
                    sub = "Type formatted notes and export crisp vector PDF",
                    icon = Icons.Outlined.Description,
                    tint = c.amber
                ) { st.overlay = Overlay.Note }
            }
        }
    }
}

@Composable
private fun ToolRow(title: String, sub: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    val c = Px.c
    Row(
        Modifier
            .fillMaxWidth()
            .tap(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 1.dp))
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = c.muted, modifier = Modifier.size(20.dp))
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
    var level by remember { mutableIntStateOf(1) }
    var fmt by remember { mutableIntStateOf(0) }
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
        if (inputs.isEmpty()) {
            st.showToast("Pick a file first", ToastType.ERROR)
            return
        }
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
                        withContext(Dispatchers.Default) {
                            Engine.rebuildPdf(ctx, listOf(inputs.first() to null), f, dpi, q, prog)
                        }
                        val before = ctx.contentResolver.openAssetFileDescriptor(inputs.first(), "r")?.use { it.length } ?: 0L
                        note = if (before > 0) "${Engine.fmtSize(before)} → ${Engine.fmtSize(f.length())}" else null
                        out = OutFile(f, f.name, "application/pdf")
                    }
                    ToolId.MERGE -> {
                        val f = File(dir, "merged.pdf")
                        withContext(Dispatchers.Default) {
                            Engine.rebuildPdf(ctx, inputs.map { it to null }, f, 150, 85, prog)
                        }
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
                }
                st.busy = false
                st.showToast("Done!", ToastType.SUCCESS)
            } catch (e: Throwable) {
                st.busy = false
                st.showToast("Failed: " + (e.message ?: "unknown error").take(70), ToastType.ERROR)
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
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
                    names.take(6).forEach {
                        Text(it, color = c.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                    if (names.size > 6) Text("+ ${names.size - 6} more", color = c.muted, fontSize = 12.sp)
                }
                PxButton(
                    if (inputs.isEmpty()) "Choose file" else "Change",
                    { picker.launch(info.mime) },
                    Modifier.fillMaxWidth(),
                    Icons.Outlined.Folder,
                    primary = inputs.isEmpty()
                )
            }
        }

        when (id) {
            ToolId.COMPRESS_PDF -> Options("Strength", listOf("Light", "Balanced", "Strong"), level) { level = it }
            ToolId.PDF_IMAGES -> Options("Format", listOf("JPG", "PNG"), fmt) { fmt = it }
            ToolId.EXTRACT -> OutlinedTextField(
                value = range,
                onValueChange = { range = it },
                singleLine = true,
                label = { Text("Pages, e.g. 1-3, 5") },
                modifier = Modifier.fillMaxWidth()
            )
            else -> {}
        }
        if (id == ToolId.COMPRESS_PDF || id == ToolId.MERGE || id == ToolId.EXTRACT) {
            Text(
                "Pages are re-rendered as images, so text won't be selectable in the new PDF.",
                color = c.muted,
                fontSize = 12.sp
            )
        }

        PxButton("Start", { run() }, Modifier.fillMaxWidth(), accent = true, enabled = inputs.isNotEmpty())

        val t = text
        if (t != null) {
            PxCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(t, color = c.text, fontSize = 13.sp)
                    PxButton(
                        "Copy text",
                        { clipboard.setText(AnnotatedString(t)); st.showToast("Copied", ToastType.SUCCESS) },
                        Modifier.fillMaxWidth(),
                        primary = false
                    )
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
                            st.showToast(
                                if (ok) "Saved to Downloads/PexiPDF" else "Couldn't save — try Share",
                                if (ok) ToastType.SUCCESS else ToastType.ERROR
                            )
                        }, Modifier.weight(1f))
                        PxButton("Share", { Engine.share(ctx, o.file, o.mime) }, Modifier.weight(1f), primary = false)
                    }
                    if (o.mime == "application/pdf") {
                        PxButton(
                            "Open in Viewer",
                            { st.openReader(Uri.fromFile(o.file), o.name) },
                            Modifier.fillMaxWidth(),
                            Icons.Outlined.PictureAsPdf,
                            primary = false
                        )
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
