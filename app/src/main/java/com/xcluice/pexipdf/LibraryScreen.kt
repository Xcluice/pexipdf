package com.xcluice.pexipdf

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.activity.ComponentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class DevicePdf(val uri: Uri, val name: String, val size: Long, val folder: String)

private fun hasFullAccess(ctx: android.content.Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
    else ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

private fun queryPdfs(ctx: android.content.Context): List<DevicePdf> {
    val seen = HashSet<String>()
    val list = ArrayList<DevicePdf>()
    try {
        val col = MediaStore.Files.getContentUri("external")
        val cols = arrayOf(
            MediaStore.Files.FileColumns._ID, MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE, MediaStore.Files.FileColumns.DATE_MODIFIED
        )
        val sel = "${MediaStore.Files.FileColumns.MIME_TYPE} = ? OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?"
        ctx.contentResolver.query(col, cols, sel, arrayOf("application/pdf", "%.pdf"), "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC")?.use { c ->
            while (c.moveToNext() && list.size < 150) {
                val name = c.getString(1) ?: continue
                val size = c.getLong(2)
                if (!seen.add("${name.lowercase()}_$size")) continue
                list.add(DevicePdf(android.content.ContentUris.withAppendedId(col, c.getLong(0)), name, size, ""))
            }
        }
    } catch (_: Throwable) {}
    if (hasFullAccess(ctx)) {
        val ext = Environment.getExternalStorageDirectory()
        listOf("Download", "Download/PexiPDF", "Documents", "WhatsApp/Media/WhatsApp Documents", "Telegram/Telegram Documents").forEach { rel ->
            val d = File(ext, rel)
            d.listFiles()?.forEach { f ->
                if (f.isFile && f.name.endsWith(".pdf", true) && seen.add("${f.name.lowercase()}_${f.length()}")) {
                    list.add(DevicePdf(Uri.fromFile(f), f.name, f.length(), d.name))
                }
            }
        }
    }
    return list
}

@Composable
fun LibraryScreen(st: AppState) {
    val c = Px.c
    val ctx = LocalContext.current
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Throwable) {}
            st.openReader(uri, Engine.displayName(ctx, uri))
        }
    }
    var refresh by remember { mutableIntStateOf(0) }
    var device by remember { mutableStateOf<List<DevicePdf>>(emptyList()) }
    var access by remember { mutableStateOf(hasFullAccess(ctx)) }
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

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenTitle("Reader", "Smooth, offline PDF reading") }
        item { PxButton("Open a PDF", { opener.launch(arrayOf("application/pdf")) }, Modifier.fillMaxWidth(), Icons.Outlined.Folder) }

        if (!access) {
            item {
                PxCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Show all PDFs on this phone", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Allow file access so PDFs from Downloads, WhatsApp and Telegram appear here.", color = c.muted, fontSize = 12.sp)
                        PxButton("Allow access", {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                try {
                                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${ctx.packageName}")))
                                } catch (_: Throwable) {
                                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                                }
                            } else legacyPerm.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }, primary = false)
                    }
                }
            }
        }

        if (st.recents.isNotEmpty()) {
            item { SectionLabel("Recent") }
            items(st.recents, key = { "r" + it.first }) { r ->
                PdfRow(r.second, "Recent", null) { st.openReader(Uri.parse(r.first), r.second) }
            }
        }
        item { SectionLabel(if (device.isEmpty()) "On this device" else "On this device · ${device.size}") }
        if (device.isEmpty()) {
            item { Text("No PDFs found yet.", color = c.muted, fontSize = 13.sp, modifier = Modifier.padding(4.dp)) }
        }
        items(device, key = { "d" + it.uri }) { p ->
            PdfRow(p.name, p.folder.ifBlank { "Device" }, p.size) { st.openReader(p.uri, p.name) }
        }
    }
}

@Composable
private fun PdfRow(name: String, meta: String, size: Long?, onClick: () -> Unit) {
    val c = Px.c
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(18.dp)).tap(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.surface2), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.PictureAsPdf, null, tint = c.accent, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (size != null) meta + " · " + Engine.fmtSize(size) else meta, color = c.muted, fontSize = 11.5.sp, maxLines = 1)
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = c.muted, modifier = Modifier.size(20.dp))
    }
}
