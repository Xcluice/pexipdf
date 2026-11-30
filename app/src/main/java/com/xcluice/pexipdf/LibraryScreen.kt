package com.xcluice.pexipdf

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.util.LruCache
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class DevicePdf(val uri: Uri, val name: String, val size: Long, val folder: String, val modified: Long = 0L)

private data class PdfThumb(val bitmap: Bitmap, val pageCount: Int)

private object ThumbCache {
    val cache = object : LruCache<String, PdfThumb>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: PdfThumb): Int = value.bitmap.byteCount
    }
}

private fun hasFullAccess(ctx: android.content.Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
    else ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

private fun queryPdfs(ctx: android.content.Context): List<DevicePdf> {
    val seen = HashSet<String>()
    val list = ArrayList<DevicePdf>()
    try {
        val col = MediaStore.Files.getContentUri("external")
        val cols = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED
        )
        val sel = "${MediaStore.Files.FileColumns.MIME_TYPE} = ? OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?"
        ctx.contentResolver.query(
            col, cols, sel, arrayOf("application/pdf", "%.pdf"),
            "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
        )?.use { c ->
            while (c.moveToNext() && list.size < 180) {
                val name = c.getString(1) ?: continue
                val size = c.getLong(2)
                val mod = c.getLong(3) * 1000L
                if (!seen.add("${name.lowercase()}_$size")) continue
                list.add(DevicePdf(android.content.ContentUris.withAppendedId(col, c.getLong(0)), name, size, "Device", mod))
            }
        }
    } catch (_: Throwable) {}
    if (hasFullAccess(ctx)) {
        val ext = Environment.getExternalStorageDirectory()
        listOf(
            "Download",
            "Download/PexiPDF",
            "Documents",
            "WhatsApp/Media/WhatsApp Documents",
            "Telegram/Telegram Documents"
        ).forEach { rel ->
            val d = File(ext, rel)
            d.listFiles()?.forEach { f ->
                if (f.isFile && f.name.endsWith(".pdf", true) && seen.add("${f.name.lowercase()}_${f.length()}")) {
                    list.add(DevicePdf(Uri.fromFile(f), f.name, f.length(), d.name, f.lastModified()))
                }
            }
        }
    }
    return list
}

private fun loadThumb(ctx: android.content.Context, uri: Uri): PdfThumb? {
    val key = uri.toString()
    ThumbCache.cache.get(key)?.let { return it }
    return try {
        val d = Engine.PdfDoc.open(ctx, uri)
        try {
            if (d.pageCount <= 0) null
            else {
                val bmp = d.renderWidth(0, 220)
                PdfThumb(bmp, d.pageCount).also { ThumbCache.cache.put(key, it) }
            }
        } finally {
            d.close()
        }
    } catch (_: Throwable) {
        null
    }
}

private val SORT_LABELS = listOf("Recent", "A–Z", "Size")

@Composable
fun LibraryScreen(st: AppState) {
    val c = Px.c
    val ctx = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var device by remember { mutableStateOf<List<DevicePdf>>(emptyList()) }
    var access by remember { mutableStateOf(hasFullAccess(ctx)) }
    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableIntStateOf(0) } // 0 = Recent, 1 = A-Z, 2 = Size

    val legacyPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val owner = ctx as ComponentActivity
    DisposableEffect(owner) {
        val ob = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) refresh++ }
        owner.lifecycle.addObserver(ob)
        onDispose { owner.lifecycle.removeObserver(ob) }
    }
    LaunchedEffect(refresh) {
        access = hasFullAccess(ctx)
        device = withContext(Dispatchers.IO) { queryPdfs(ctx) }
    }

    val filtered = remember(device, query, sortMode) {
        val q = query.trim().lowercase()
        val base = if (q.isEmpty()) device else device.filter { it.name.lowercase().contains(q) || it.folder.lowercase().contains(q) }
        when (sortMode) {
            1 -> base.sortedBy { it.name.lowercase() }
            2 -> base.sortedByDescending { it.size }
            else -> base.sortedByDescending { it.modified }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (st.libraryGrid) 2 else 1),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!access) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.surface)
                        .border(1.dp, c.border, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Show all PDFs on device", color = c.text, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Allow storage access to list PDFs from Downloads & WhatsApp",
                            color = c.muted,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.ink)
                            .tap(pressedScale = 0.94f) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    try {
                                        ctx.startActivity(
                                            Intent(
                                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                                Uri.parse("package:${ctx.packageName}")
                                            )
                                        )
                                    } catch (_: Throwable) {
                                        ctx.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                                    }
                                } else {
                                    legacyPerm.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("Allow", color = c.onInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Exact #pv-dev-head: On this device + count + Sort cycle pill + Grid/List + Refresh
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    SectionLabel("On this device")
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.surface2)
                            .border(1.dp, c.border, RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("${filtered.size}", color = c.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.surface)
                            .border(1.dp, c.border, RoundedCornerShape(999.dp))
                            .tap(pressedScale = 0.94f) { sortMode = (sortMode + 1) % SORT_LABELS.size }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(SORT_LABELS[sortMode], color = c.text, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    IconTap(
                        icon = if (st.libraryGrid) Icons.Outlined.ViewList else Icons.Outlined.GridView,
                        onClick = { st.setLibraryGridMode(!st.libraryGrid) },
                        size = 34.dp
                    )
                    IconTap(
                        icon = Icons.Outlined.Refresh,
                        onClick = { refresh++; st.showToast("Refreshed PDF list", ToastType.INFO) },
                        size = 34.dp
                    )
                }
            }
        }

        // Exact .pv-filter-wrap
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surface)
                    .border(1.dp, c.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Search, null, tint = c.muted, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("Filter PDFs by name or folder…", color = c.muted, fontSize = 13.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = c.text, fontSize = 13.sp),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        Icons.Outlined.Close,
                        null,
                        tint = c.muted,
                        modifier = Modifier.size(17.dp).tap { query = "" }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                PxCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, null, tint = c.muted, modifier = Modifier.size(30.dp))
                        Text(
                            if (query.isNotEmpty()) "No PDFs match \"$query\"" else "No PDFs found on device yet",
                            color = c.muted,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else if (st.libraryGrid) {
            items(filtered, key = { "dg" + it.uri }) { p ->
                PdfGridCard(p) { st.openReader(p.uri, p.name) }
            }
        } else {
            items(filtered, key = { "dl" + it.uri }) { p ->
                PdfListRow(p.uri, p.name, p.folder.ifBlank { "Device" }, p.size) {
                    st.openReader(p.uri, p.name)
                }
            }
        }
    }
}

@Composable
private fun PdfListRow(uri: Uri, name: String, meta: String, size: Long?, onClick: () -> Unit) {
    val c = Px.c
    val ctx = LocalContext.current
    val thumb by produceState<PdfThumb?>(ThumbCache.cache.get(uri.toString()), uri) {
        if (value == null) value = withContext(Dispatchers.IO) { loadThumb(ctx, uri) }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(18.dp))
            .tap(pressedScale = 0.98f, onClick = onClick)
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(42.dp)
                .height(54.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.surface2)
                .border(1.dp, c.border, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            val t = thumb
            if (t != null) {
                Image(t.bitmap.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Icon(Icons.Outlined.PictureAsPdf, null, tint = c.accent, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                name,
                color = c.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val pagesTxt = thumb?.let { "${it.pageCount}p" }
            val sub = listOfNotNull(
                meta.takeIf { it.isNotBlank() },
                size?.let { Engine.fmtSize(it) },
                pagesTxt
            ).joinToString(" · ")
            Text(sub, color = c.muted, fontSize = 11.5.sp, maxLines = 1)
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = c.muted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PdfGridCard(p: DevicePdf, onClick: () -> Unit) {
    val c = Px.c
    val ctx = LocalContext.current
    val thumb by produceState<PdfThumb?>(ThumbCache.cache.get(p.uri.toString()), p.uri) {
        if (value == null) value = withContext(Dispatchers.IO) { loadThumb(ctx, p.uri) }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(18.dp))
            .tap(pressedScale = 0.96f, onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.82f)
                .clip(RoundedCornerShape(12.dp))
                .background(c.surface2),
            contentAlignment = Alignment.Center
        ) {
            val t = thumb
            if (t != null) {
                Image(t.bitmap.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(c.ink.copy(alpha = 0.82f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("${t.pageCount}p", color = c.onInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Icon(Icons.Outlined.PictureAsPdf, null, tint = c.accent, modifier = Modifier.size(28.dp))
            }
        }
        Column {
            Text(
                p.name,
                color = c.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                Engine.fmtSize(p.size),
                color = c.muted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 1.dp)
            )
        }
    }
}
