package com.xcluice.pexipdf

import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

private val SepiaMatrix = ColorMatrix(
    floatArrayOf(
        0.96f, 0.04f, 0f, 0f, 0f,
        0.02f, 0.90f, 0f, 0f, 0f,
        0f, 0.02f, 0.78f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )
)

/** Pro PDF Reader matching index.html #pv-stage: top progress track, compact toolbar, skeleton loader, floating bottom dock, tap-to-hide immersive mode. */
@Composable
fun ReaderScreen(st: AppState, uri: Uri, name: String, onClose: () -> Unit) {
    val c = Px.c
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    BackHandler { onClose() }

    val holder = remember { arrayOfNulls<Engine.PdfDoc>(1) }
    var doc by remember { mutableStateOf<Engine.PdfDoc?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    // 0 = Original, 1 = Sepia, 2 = Dark
    var readTheme by remember { mutableIntStateOf(if (c.dark) 2 else 0) }
    var immersive by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offX by remember { mutableFloatStateOf(0f) }
    var pageRot by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    val currentPage by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    val pageCount = doc?.pageCount ?: 1
    val progress by animateFloatAsState(
        targetValue = if (doc != null && pageCount > 0) (currentPage + 1f) / pageCount else 0f,
        animationSpec = tween(200, easing = PexiEase),
        label = "pv_prog"
    )

    val stageBg = when (readTheme) {
        1 -> Color(0xFFEDE4D3)
        2 -> Color(0xFF0A0A0C)
        else -> Color(0xFFE9E9EC)
    }

    LaunchedEffect(uri) {
        try {
            val d = withContext(Dispatchers.IO) { Engine.PdfDoc.open(ctx, uri) }
            holder[0] = d
            doc = d
        } catch (e: Throwable) {
            error = "This PDF couldn't be opened. It may be password-protected or damaged."
        }
    }
    DisposableEffect(Unit) {
        onDispose { holder[0]?.close(); holder[0] = null }
    }

    Column(Modifier.fillMaxSize().background(stageBg).statusBarsPadding()) {
        // .pv-prog-track (2.5dp crimson progress bar)
        Box(Modifier.fillMaxWidth().height(2.5.dp).background(c.border)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(c.accent))
        }

        // .pv-toolbar (hides smoothly in immersive mode)
        AnimatedVisibility(
            visible = !immersive,
            enter = slideInVertically(tween(240, easing = PexiEase)) { -it } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(220, easing = PexiEase)) { -it } + fadeOut(tween(180))
        ) {
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        name,
                        color = c.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 4.dp)
                    )
                    // #pv-page-pill
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.accentSoft)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            if (doc != null) "${currentPage + 1} / $pageCount" else "…",
                            color = c.accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconTap(
                        icon = if (readTheme == 2) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        onClick = {
                            readTheme = (readTheme + 1) % 3
                            val lbl = listOf("Original theme", "Sepia theme", "Dark reading")[readTheme]
                            st.showToast(lbl, ToastType.INFO)
                        },
                        size = 34.dp
                    )
                    IconTap(Icons.Outlined.Close, onClose, size = 34.dp)
                }
                HorizontalDivider(thickness = 1.dp, color = c.border)
            }
        }

        // Main PDF stage
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val d = doc
            if (d == null) {
                if (error != null) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(c.surface)
                                .border(1.dp, c.border, RoundedCornerShape(24.dp))
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier.size(48.dp).clip(CircleShape).background(c.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Lock, null, tint = c.accent, modifier = Modifier.size(24.dp))
                            }
                            Text("Can't open PDF", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(error!!, color = c.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                            PxButton("Go back", onClose, Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    PdfLoadingSkeleton(readTheme == 2)
                }
            } else {
                BoxWithConstraints(
                    Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { immersive = !immersive }
                ) {
                    val wPx = with(LocalDensity.current) { maxWidth.toPx() }
                    val renderW = (wPx * 1.6f).toInt().coerceAtMost(1700)
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = 10.dp, bottom = 94.dp, start = 8.dp, end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxSize()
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
                            PdfPage(d, i, renderW, readTheme, pageRot)
                        }
                    }
                }

                // .pv-dock floating bottom control pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = !immersive,
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp),
                    enter = slideInVertically(tween(260, easing = PexiEase)) { it } + fadeIn(tween(220)),
                    exit = slideOutVertically(tween(220, easing = PexiEase)) { it } + fadeOut(tween(180))
                ) {
                    Row(
                        Modifier
                            .shadow(10.dp, RoundedCornerShape(999.dp))
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.barBg)
                            .border(1.dp, c.borderStrong, RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        DockBtn(Icons.Outlined.ChevronLeft) {
                            if (currentPage > 0) scope.launch { listState.animateScrollToItem(currentPage - 1) }
                        }
                        DockBtn(Icons.Outlined.ChevronRight) {
                            if (currentPage < d.pageCount - 1) scope.launch { listState.animateScrollToItem(currentPage + 1) }
                        }
                        DockSep()
                        DockBtn(Icons.Outlined.Remove) {
                            scale = (scale - 0.25f).coerceIn(1f, 4f)
                            if (scale == 1f) offX = 0f
                        }
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .tap(pressedScale = 0.92f) { scale = 1f; offX = 0f }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "${(scale * 100).toInt()}%",
                                color = c.text,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        DockBtn(Icons.Outlined.Add) {
                            scale = (scale + 0.25f).coerceIn(1f, 4f)
                        }
                        DockSep()
                        DockBtn(Icons.Outlined.RotateRight) {
                            pageRot = (pageRot + 90) % 360
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockBtn(icon: ImageVector, onClick: () -> Unit) {
    val c = Px.c
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .tap(pressedScale = 0.90f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = c.text, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun DockSep() {
    Box(
        Modifier
            .padding(horizontal = 3.dp)
            .width(1.dp)
            .height(18.dp)
            .background(Px.c.border)
    )
}

@Composable
private fun PdfPage(d: Engine.PdfDoc, i: Int, renderW: Int, readTheme: Int, rotationDeg: Int) {
    val key = "${d.id}:$i:$renderW"
    val bmp by produceState<Bitmap?>(PageCache.cache.get(key), d, i, renderW) {
        if (value == null) {
            val b = withContext(Dispatchers.Default) { d.renderWidth(i, renderW) }
            PageCache.cache.put(key, b)
            value = b
        }
    }
    val alpha by animateFloatAsState(if (bmp != null) 1f else 0f, tween(180, easing = PexiEase), label = "pgfade")
    val rot by animateFloatAsState(rotationDeg.toFloat(), tween(220, easing = PexiEase), label = "pgrot")
    val filter = when (readTheme) {
        1 -> ColorFilter.colorMatrix(SepiaMatrix)
        2 -> ColorFilter.colorMatrix(InvertMatrix)
        else -> null
    }
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f / d.aspects[i])
            .clip(RoundedCornerShape(6.dp))
            .background(if (readTheme == 2) Color(0xFF141418) else Color.White)
    ) {
        val b = bmp
        if (b != null) {
            Image(
                b.asImageBitmap(),
                null,
                Modifier.fillMaxSize().graphicsLayer {
                    this.alpha = alpha
                    rotationZ = rot
                },
                contentScale = ContentScale.FillWidth,
                colorFilter = filter
            )
        }
    }
}
