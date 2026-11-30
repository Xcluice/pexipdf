package com.xcluice.pexipdf

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.MergeType
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun HomeScreen(st: AppState) {
    val c = Px.c
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(60)) { uris ->
        st.addUris(uris)
    }
    val pick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    var showCreate by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var compress by remember { mutableStateOf(st.compressDefault) }
    var fitA4 by remember { mutableStateOf(true) }

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 185.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // STUDIO + 100% OFFLINE header strip
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionLabel("Studio")
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(c.surface)
                            .border(1.dp, c.border, RoundedCornerShape(99.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(c.green))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "100% OFFLINE",
                            color = c.muted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }

            // Hero Card: Create or Merge PDF
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(c.ink)
                        .tap(onClick = pick)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.onInk.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, null, tint = c.onInk, modifier = Modifier.size(23.dp))
                        }
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(c.onInk.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "JPG · PNG · PDF",
                                color = c.onInk.copy(alpha = 0.85f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                    Column {
                        Text("Create or Merge PDF", color = c.onInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Pick photos, arrange pages, and export one clean PDF",
                            color = c.onInk.copy(alpha = 0.72f),
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
            }

            // QUICK ACTIONS 2x2 grid
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Quick Actions")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile(
                            title = "Camera Scan",
                            sub = "Sharp full-res pages",
                            icon = Icons.Outlined.PhotoCamera,
                            dotColor = c.green,
                            modifier = Modifier.weight(1f)
                        ) { st.overlay = Overlay.Camera }
                        QuickActionTile(
                            title = "Rich Note",
                            sub = "Write & export PDF",
                            icon = Icons.Outlined.Description,
                            dotColor = c.amber,
                            modifier = Modifier.weight(1f)
                        ) { st.overlay = Overlay.Note }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile(
                            title = "Compress PDF",
                            sub = "Shrink file size fast",
                            icon = Icons.Outlined.Compress,
                            dotColor = c.accent,
                            modifier = Modifier.weight(1f)
                        ) { st.overlay = Overlay.Tool(ToolId.COMPRESS_PDF) }
                        QuickActionTile(
                            title = "Merge PDFs",
                            sub = "Combine multiple files",
                            icon = Icons.Outlined.MergeType,
                            dotColor = c.indigo,
                            modifier = Modifier.weight(1f)
                        ) { st.overlay = Overlay.Tool(ToolId.MERGE) }
                    }
                }
            }

            // Active Pages Queue
            if (st.pages.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "PAGES · ${st.pages.size}",
                                color = c.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconTap(Icons.Outlined.Add, { pick() }, size = 34.dp)
                            IconTap(Icons.Outlined.DeleteSweep, { st.clearPages() }, tint = c.accent, size = 34.dp)
                        }
                        AnimatedVisibility(
                            visible = st.selected != null,
                            enter = fadeIn(tween(160)) + expandVertically(tween(180)),
                            exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val sel = st.selected
                                IconTap(Icons.Filled.KeyboardArrowLeft, { sel?.let { st.move(it, -1) } }, size = 38.dp)
                                IconTap(Icons.Filled.KeyboardArrowRight, { sel?.let { st.move(it, 1) } }, size = 38.dp)
                                IconTap(
                                    Icons.Outlined.RotateRight,
                                    { sel?.let { id -> st.update(id) { it.copy(rotation = (it.rotation + 90) % 360) } } },
                                    size = 38.dp
                                )
                                IconTap(
                                    Icons.Outlined.Delete,
                                    { sel?.let { st.remove(it) } },
                                    tint = c.accent,
                                    size = 38.dp
                                )
                            }
                        }
                    }
                }
                items(st.pages, key = { it.id }) { p ->
                    PageCell(p, index = st.pages.indexOf(p) + 1, selected = st.selected == p.id) {
                        st.selected = if (st.selected == p.id) null else p.id
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = st.pages.isNotEmpty(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 94.dp, start = 20.dp, end = 20.dp),
            enter = fadeIn(tween(180)) + expandVertically(tween(200)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
        ) {
            PxButton(
                text = "Create PDF · ${st.pages.size} page${if (st.pages.size == 1) "" else "s"}",
                onClick = {
                    name = "PexiPDF_" + java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US).format(java.util.Date())
                    compress = st.compressDefault
                    showCreate = true
                },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Outlined.PictureAsPdf,
                accent = true
            )
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = c.surface,
            title = { Text("Create PDF", color = c.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text("File name") }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Compress", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Smaller file, still sharp", color = c.muted, fontSize = 12.sp)
                        }
                        Switch(
                            checked = compress,
                            onCheckedChange = { compress = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = Color.White)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PxChip("A4 pages", fitA4) { fitA4 = true }
                        PxChip("Image size", !fitA4) { fitA4 = false }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showCreate = false
                    val items = st.pages.toList()
                    val fileName = Engine.safeName(name.ifBlank { "PexiPDF" }).removeSuffix(".pdf") + ".pdf"
                    st.busy = true
                    st.busyLabel = "Creating PDF…"
                    st.busyProgress = 0f
                    scope.launch {
                        try {
                            val out = File(Engine.outDir(ctx), fileName)
                            withContext(Dispatchers.Default) {
                                Engine.imagesToPdf(ctx, items, out, compress, fitA4) { st.busyProgress = it }
                            }
                            st.busy = false
                            st.result = OutFile(out, fileName, "application/pdf")
                        } catch (e: Throwable) {
                            st.busy = false
                            st.showToast("Couldn't create PDF: " + (e.message ?: "unknown error").take(60), ToastType.ERROR)
                        }
                    }
                }) { Text("Create", color = c.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancel", color = c.muted) }
            }
        )
    }

    val res = st.result
    if (res != null && res.mime == "application/pdf" && st.overlay !is Overlay.Tool) {
        ResultDialog(
            st,
            res,
            onOpen = {
                st.result = null
                st.openReader(android.net.Uri.fromFile(res.file), res.name)
            },
            onDismiss = { st.result = null }
        )
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    sub: String,
    icon: ImageVector,
    dotColor: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val c = Px.c
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(22.dp))
            .tap(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(dotColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = dotColor, modifier = Modifier.size(20.dp))
            }
            Box(
                Modifier
                    .padding(top = 2.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Column {
            Text(title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(sub, color = c.muted, fontSize = 11.5.sp, modifier = Modifier.padding(top = 2.dp), maxLines = 1)
        }
    }
}

@Composable
private fun PageCell(p: PageItem, index: Int, selected: Boolean, onClick: () -> Unit) {
    val c = Px.c
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, p.uri) {
        value = withContext(Dispatchers.IO) { Engine.decodeBitmap(ctx, p.uri, 360) }
    }
    val rot by animateFloatAsState(p.rotation.toFloat(), tween(220, easing = FastOutSlowInEasing), label = "rot")
    val sc by animateFloatAsState(if (selected) 0.95f else 1f, tween(140, easing = FastOutSlowInEasing), label = "sel")
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.75f)
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface2)
            .border(if (selected) 2.dp else 1.dp, if (selected) c.accent else c.border, RoundedCornerShape(14.dp))
            .tap(onClick = onClick)
    ) {
        val b = bmp
        if (b != null) {
            Image(
                b.asImageBitmap(),
                null,
                Modifier.fillMaxSize().padding(4.dp).graphicsLayer { rotationZ = rot },
                contentScale = ContentScale.Fit
            )
        }
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) c.accent else c.ink.copy(alpha = 0.85f))
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                "$index",
                color = if (selected) Color.White else c.onInk,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}
