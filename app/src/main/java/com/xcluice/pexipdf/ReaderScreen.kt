package com.xcluice.pexipdf

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.util.LruCache

private object PageCache {
    val cache = object : LruCache<String, Bitmap>(72 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
}

private val InvertMatrix = ColorMatrix(
    floatArrayOf(
        -1f, 0f, 0f, 0f, 255f,
        0f, -1f, 0f, 0f, 255f,
        0f, 0f, -1f, 0f, 255f,
        0f, 0f, 0f, 1f, 0f
    )
)

@Composable
fun ReaderScreen(st: AppState, uri: Uri, name: String, onClose: () -> Unit) {
    val c = Px.c
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    BackHandler { onClose() }

    val holder = remember { arrayOfNulls<Engine.PdfDoc>(1) }
    var doc by remember { mutableStateOf<Engine.PdfDoc?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var night by remember { mutableStateOf(c.dark) }

    LaunchedEffect(uri) {
        try {
            val d = withContext(Dispatchers.IO) { Engine.PdfDoc.open(ctx, uri) }
            holder[0] = d
            doc = d
        } catch (e: Throwable) {
            error = "This PDF can't be opened (it may be locked or damaged)."
        }
    }
    DisposableEffect(Unit) {
        onDispose { holder[0]?.close(); holder[0] = null }
    }

    Box(Modifier.fillMaxSize().background(if (night) Color(0xFF0A0A0C) else Color(0xFFE9E9EC))) {
        val d = doc
        if (d == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (error != null) Text(error!!, color = c.muted, fontSize = 14.sp, modifier = Modifier.padding(32.dp))
                else CircularProgressIndicator(color = c.ink, strokeWidth = 3.dp)
            }
        } else {
            val listState = rememberLazyListState()
            var scale by remember { mutableFloatStateOf(1f) }
            var offX by remember { mutableFloatStateOf(0f) }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val wPx = with(LocalDensity.current) { maxWidth.toPx() }
                val renderW = (wPx * 1.6f).toInt().coerceAtMost(1700)
                LazyColumn(
                    state = listState,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 84.dp, bottom = 110.dp, start = 8.dp, end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                do {
                                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                                    if (ev.changes.size >= 2) {
                                        val z = ev.calculateZoom()
                                        val p = ev.calculatePan()
                                        scale = (scale * z).coerceIn(1f, 4f)
                                        val maxX = (size.width * (scale - 1f)) / 2f
                                        offX = (offX + p.x).coerceIn(-maxX, maxX)
                                        ev.changes.forEach { it.consume() }
                                    }
                                } while (ev.changes.any { it.pressed })
                            }
                        }
                        .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offX }
                ) {
                    items(d.pageCount) { i ->
                        PdfPage(d, i, renderW, night)
                    }
                }
            }

            // Top bar
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconTap(Icons.AutoMirrored.Filled.ArrowBack, onClose)
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(c.surface).padding(horizontal = 14.dp, vertical = 10.dp)
                ) { Text(name, color = c.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                IconTap(if (night) Icons.Outlined.LightMode else Icons.Outlined.DarkMode, { night = !night })
            }

            // Bottom page slider
            val current by remember { derivedStateOf { listState.firstVisibleItemIndex } }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surface).padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${current + 1} / ${d.pageCount}", color = c.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    if (d.pageCount > 1) {
                        Slider(
                            value = current.toFloat(), onValueChange = { v -> scope.launch { listState.scrollToItem(v.toInt().coerceIn(0, d.pageCount - 1)) } },
                            valueRange = 0f..(d.pageCount - 1).toFloat(),
                            colors = SliderDefaults.colors(thumbColor = c.ink, activeTrackColor = c.ink, inactiveTrackColor = c.border),
                            modifier = Modifier.weight(1f).padding(start = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPage(d: Engine.PdfDoc, i: Int, renderW: Int, night: Boolean) {
    val key = "${d.id}:$i:$renderW"
    val bmp by produceState<Bitmap?>(PageCache.cache.get(key), d, i, renderW) {
        if (value == null) {
            val b = withContext(Dispatchers.Default) { d.renderWidth(i, renderW) }
            PageCache.cache.put(key, b)
            value = b
        }
    }
    val alpha by animateFloatAsState(if (bmp != null) 1f else 0f, tween(220), label = "pgfade")
    Box(Modifier.fillMaxWidth().aspectRatio(1f / d.aspects[i]).background(Color.White)) {
        val b = bmp
        if (b != null) {
            Image(
                b.asImageBitmap(), null, Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha },
                contentScale = ContentScale.FillWidth,
                colorFilter = if (night) ColorFilter.colorMatrix(InvertMatrix) else null
            )
        }
    }
}
