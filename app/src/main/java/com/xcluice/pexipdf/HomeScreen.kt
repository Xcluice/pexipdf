package com.xcluice.pexipdf

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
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
    var fitA4 by remember { mutableStateOf(st.fitA4Default) }

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 185.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // .section-row: STUDIO + 100% OFFLINE
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionLabel("Studio")
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.surface)
                            .border(1.dp, c.border, RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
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

            // .hero-card: Create or Merge PDF
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 154.dp)
                        .shadow(10.dp, RoundedCornerShape(26.dp))
                        .clip(RoundedCornerShape(26.dp))
                        .background(c.ink)
                        .border(1.dp, c.ink, RoundedCornerShape(26.dp))
                        .tap(pressedScale = 0.975f, durationMs = 200, onClick = pick)
                        .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(Color(0x2E808080))
                                .border(1.dp, Color(0x57808080), RoundedCornerShape(15.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, null, tint = c.onInk, modifier = Modifier.size(24.dp))
                        }
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x2E808080))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "JPG · PNG · PDF",
                                color = c.onInk,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Column {
                        Text("Create or Merge PDF", color = c.onInk, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Tap to browse photos & documents on your device",
                            color = c.onInk.copy(alpha = 0.72f),
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
            }

            // .tool-grid: QUICK ACTIONS 2x2
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    SectionLabel("Quick Actions")
                    Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        QuickActionTile(
                            title = "Camera Scan",
                            sub = "Capture pages fast",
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
                    Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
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

            // #preview-section: Active Pages Queue
            if (st.pages.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Pages · ${st.pages.size}",
                                color = c.text,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(c.ink)
                                    .tap(pressedScale = 0.94f) { pick() }
                                    .padding(horizontal = 13.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.Add, null, tint = c.onInk, modifier = Modifier.size(15.dp))
                                Text("Add", color = c.onInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallActionChip("Reverse") { st.reversePages() }
                            SmallActionChip("Clear", tint = c.accent) { st.clearPages() }
                        }
                        AnimatedVisibility(
                            visible = st.selected != null,
                            enter = fadeIn(tween(160)) + expandVertically(tween(180)),
                            exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(top = 2.dp),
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

            // .marquee infinite scrolling feature ribbon
            item(span = { GridItemSpan(maxLineSpan) }) {
                FeatureMarquee(Modifier.padding(top = 4.dp))
            }
        }

        // Floating Generate PDF CTA button when pages exist
        AnimatedVisibility(
            visible = st.pages.isNotEmpty(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 86.dp, start = 18.dp, end = 18.dp),
            enter = fadeIn(tween(180, easing = PexiEase)) + expandVertically(tween(200, easing = PexiEase)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
        ) {
            PxButton(
                text = "Generate PDF · ${st.pages.size} page${if (st.pages.size == 1) "" else "s"}",
                onClick = {
                    name = "PexiPDF_" + java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US).format(java.util.Date())
                    compress = st.compressDefault
                    fitA4 = st.fitA4Default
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
            title = { Text("Generate PDF", color = c.text, fontWeight = FontWeight.Bold) },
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
                            Text("Compress output", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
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
                        PxChip("Fit to image", !fitA4) { fitA4 = false }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showCreate = false
                    val items = st.pages.toList()
                    val fileName = Engine.safeName(name.ifBlank { "PexiPDF" }).removeSuffix(".pdf") + ".pdf"
                    st.busy = true
                    st.busyLabel = "Generating PDF…"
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
                }) { Text("Generate", color = c.accent, fontWeight = FontWeight.Bold) }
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
private fun SmallActionChip(label: String, tint: Color = Px.c.text, onClick: () -> Unit) {
    val c = Px.c
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(999.dp))
            .tap(pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, color = tint, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Exact .tool card with .t-ico-wrap sunken icon box + corner status dot with surface cutout ring. */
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
            .heightIn(min = 110.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(22.dp))
            .tap(pressedScale = 0.95f, durationMs = 180, onClick = onClick)
            .padding(15.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(Modifier.size(38.dp)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surface2)
                    .border(1.dp, c.border, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = c.text, modifier = Modifier.size(19.dp))
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(c.surface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Spacer(Modifier.height(10.dp))
        Column {
            Text(title, color = c.text, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(sub, color = c.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp), maxLines = 1)
        }
    }
}

private val MARQUEE_ITEMS = listOf(
    "100% offline",
    "Instant",
    "Compress PDF",
    "Merge PDFs",
    "Extract pages",
    "PDF → Images",
    "Camera scan",
    "Rich Note",
    "Pro Reader",
    "Zero cloud"
)

/** Smooth infinite horizontal feature marquee matching index.html .marquee */
@Composable
private fun FeatureMarquee(modifier: Modifier = Modifier) {
    val c = Px.c
    val dots = listOf(c.accent, c.green, c.amber)
    var halfWidthPx by remember { mutableIntStateOf(0) }
    val transition = rememberInfiniteTransition(label = "marquee")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Restart),
        label = "marq_x"
    )

    Box(modifier.fillMaxWidth().clipToBounds().padding(vertical = 2.dp)) {
        Row(
            Modifier.graphicsLayer {
                if (halfWidthPx > 0) translationX = -progress * halfWidthPx
            }
        ) {
            Row(
                Modifier.onSizeChanged { halfWidthPx = it.width },
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MARQUEE_ITEMS.forEachIndexed { i, label ->
                    MarqueeChip(label, dots[i % 3])
                }
                Spacer(Modifier.width(0.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MARQUEE_ITEMS.forEachIndexed { i, label ->
                    MarqueeChip(label, dots[i % 3])
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .width(24.dp)
                .height(32.dp)
                .background(Brush.horizontalGradient(listOf(c.bg, Color.Transparent)))
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .width(24.dp)
                .height(32.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, c.bg)))
        )
    }
}

@Composable
private fun MarqueeChip(label: String, dot: Color) {
    val c = Px.c
    Row(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(999.dp))
            .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(dot))
        Text(label, color = c.muted, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun PageCell(p: PageItem, index: Int, selected: Boolean, onClick: () -> Unit) {
    val c = Px.c
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, p.uri) {
        value = withContext(Dispatchers.IO) { Engine.decodeBitmap(ctx, p.uri, 360) }
    }
    val rot by animateFloatAsState(p.rotation.toFloat(), tween(220, easing = PexiEase), label = "rot")
    val sc by animateFloatAsState(if (selected) 0.95f else 1f, tween(140, easing = PexiEase), label = "sel")
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.75f)
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface2)
            .border(if (selected) 2.dp else 1.dp, if (selected) c.accent else c.border, RoundedCornerShape(14.dp))
            .tap(pressedScale = 0.96f, onClick = onClick)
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
