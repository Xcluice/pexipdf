package com.xcluice.pexipdf

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlin.math.hypot

/** Crisp index.html-matched press scale (cubic-bezier(0.2, 0, 0, 1)), no ripple. */
fun Modifier.tap(
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    durationMs: Int = 120,
    onClick: () -> Unit
): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = tween(durationMillis = durationMs, easing = PexiEase),
        label = "press"
    )
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

/** Subtle #aurora dotted grid backdrop with radial fade from top center. */
@Composable
fun AuroraDotBackground(modifier: Modifier = Modifier) {
    val dotColor = Px.c.border
    Canvas(modifier.fillMaxSize()) {
        val step = 26.dp.toPx()
        val r = 1.1.dp.toPx()
        val cx = size.width * 0.5f
        val maxDist = size.height * 0.72f
        if (maxDist <= 0f) return@Canvas
        var y = step * 0.5f
        while (y < maxDist) {
            var x = step * 0.5f
            while (x < size.width) {
                val d = hypot((x - cx) * 0.75f, y)
                val fade = (1f - (d / maxDist)).coerceIn(0f, 1f)
                if (fade > 0.02f) {
                    drawCircle(
                        color = dotColor.copy(alpha = 0.44f * fade),
                        radius = r,
                        center = Offset(x, y)
                    )
                }
                x += step
            }
            y += step
        }
    }
}

private val TAGLINES = listOf(
    "Images & PDFs to PDF",
    "Scan · Merge · Compress",
    "Extract, split, convert",
    "Native. Crisp. Instant.",
    "Private. Offline. Free."
)

@Composable
fun PexiTopBar(st: AppState, dark: Boolean) {
    val c = Px.c
    var tagIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2800)
            tagIdx = (tagIdx + 1) % TAGLINES.size
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .background(c.surface)
            .statusBarsPadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(11.dp),
                        ambientColor = Color(0x47C81E1E),
                        spotColor = Color(0x47C81E1E)
                    )
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFFC81E1E))
                    .tap(pressedScale = 0.92f) { st.tab = 0 },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.PictureAsPdf,
                    contentDescription = "PexiPDF",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = c.text, fontWeight = FontWeight.SemiBold)) { append("Pexi") }
                            withStyle(SpanStyle(color = c.accent, fontWeight = FontWeight.SemiBold)) { append("PDF") }
                        },
                        fontFamily = FontFamily.Serif,
                        fontSize = 20.sp,
                        letterSpacing = (-0.4).sp,
                        maxLines = 1
                    )
                    Text(
                        text = "by Xcluice",
                        color = c.muted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                AnimatedContent(
                    targetState = TAGLINES[tagIdx],
                    transitionSpec = {
                        (slideInVertically(tween(420, easing = PexiEase)) { 14 } + fadeIn(tween(420, easing = PexiEase))) togetherWith
                            fadeOut(tween(150))
                    },
                    label = "tagline"
                ) { line ->
                    Text(
                        text = line,
                        color = c.muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (st.pages.isNotEmpty()) {
                    Row(
                        Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.accentSoft)
                            .tap(pressedScale = 0.94f) { st.tab = 0 }
                            .padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(c.accent))
                        Text(
                            "${st.pages.size} page${if (st.pages.size == 1) "" else "s"}",
                            color = c.accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                IconTap(
                    icon = if (dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    onClick = { st.setTheme(if (dark) 1 else 2) },
                    size = 36.dp,
                    bg = c.surface
                )
                IconTap(
                    icon = Icons.Outlined.Info,
                    onClick = { st.showAbout = true },
                    size = 36.dp,
                    bg = c.surface
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = c.border)
    }
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val c = Px.c
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .clip(RoundedCornerShape(26.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(26.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.surface2)
                    .border(1.dp, c.border, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFC81E1E)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Column {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = c.text, fontWeight = FontWeight.SemiBold)) { append("Pexi") }
                            withStyle(SpanStyle(color = c.accent, fontWeight = FontWeight.SemiBold)) { append("PDF") }
                        },
                        fontFamily = FontFamily.Serif,
                        fontSize = 20.sp
                    )
                    Box(
                        Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.accentSoft)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            "v${BuildConfig.VERSION_NAME} · by Xcluice",
                            color = c.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Text(
                "100% offline native PDF studio built in Kotlin and Jetpack Compose. Create, scan, read, compress, merge, and extract PDFs directly on your phone with zero cloud uploads.",
                color = c.muted,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            PxButton("Close", onDismiss, Modifier.fillMaxWidth(), primary = true)
        }
    }
}

@Composable
fun PxButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = true,
    accent: Boolean = false,
    enabled: Boolean = true
) {
    val c = Px.c
    val bg = when {
        accent -> c.accent
        primary -> c.ink
        else -> c.surface
    }
    val fg = when {
        accent -> Color.White
        primary -> c.onInk
        else -> c.text
    }
    Row(
        modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .then(if (primary || accent) Modifier else Modifier.border(1.dp, c.border, RoundedCornerShape(16.dp)))
            .tap(enabled = enabled, pressedScale = 0.97f, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            color = fg,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PxChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = Px.c
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) c.ink else c.surface)
            .border(1.dp, if (selected) c.ink else c.border, RoundedCornerShape(999.dp))
            .tap(pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text,
            color = if (selected) c.onInk else c.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun PxCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = Px.c
    Box(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(22.dp))
    ) { content() }
}

@Composable
fun IconTap(
    icon: ImageVector,
    onClick: () -> Unit,
    tint: Color = Px.c.text,
    size: Dp = 36.dp,
    bg: Color = Px.c.surface
) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, Px.c.border, CircleShape)
            .tap(pressedScale = 0.92f, durationMs = 120, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.48f))
    }
}

@Composable
fun ScreenTitle(title: String, sub: String? = null) {
    Column(Modifier.padding(top = 2.dp, bottom = 2.dp)) {
        Text(title, color = Px.c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        if (sub != null) Text(sub, color = Px.c.muted, fontSize = 12.5.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
fun ToastHost(st: AppState) {
    val msg = st.toast
    val type = st.toastType
    LaunchedEffect(msg) {
        if (msg != null) {
            delay(2300)
            if (st.toast == msg) st.toast = null
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(bottom = 86.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = msg != null,
            enter = slideInVertically(tween(200, easing = PexiEase)) { it / 2 } + fadeIn(tween(180, easing = PexiEase)),
            exit = slideOutVertically(tween(160, easing = PexiEase)) { it / 3 } + fadeOut(tween(140))
        ) {
            val c = Px.c
            val badgeBg = when (type) {
                ToastType.SUCCESS -> Color(0x3825855A)
                ToastType.ERROR -> Color(0x38C81E1E)
                ToastType.INFO -> c.onInk.copy(alpha = 0.14f)
            }
            val badgeFg = when (type) {
                ToastType.SUCCESS -> Color(0xFF4DB887)
                ToastType.ERROR -> Color(0xFFF06A6E)
                ToastType.INFO -> c.onInk
            }
            val icon = when (type) {
                ToastType.SUCCESS -> Icons.Outlined.Check
                ToastType.ERROR -> Icons.Outlined.ErrorOutline
                ToastType.INFO -> Icons.Outlined.Info
            }
            Row(
                Modifier
                    .padding(horizontal = 24.dp)
                    .shadow(10.dp, RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.ink)
                    .border(1.dp, c.onInk.copy(alpha = 0.10f), RoundedCornerShape(999.dp))
                    .padding(start = 9.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    Modifier.size(22.dp).clip(CircleShape).background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = badgeFg, modifier = Modifier.size(13.dp))
                }
                Text(
                    msg ?: "",
                    color = c.onInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Animated shimmer PDF page skeleton shown while opening a PDF in the native reader. */
@Composable
fun PdfLoadingSkeleton(night: Boolean) {
    val base = if (night) Color(0xFF1A1A1F) else Color(0xFFE3E3E7)
    val hi = if (night) Color(0xFF2B2B33) else Color(0xFFF6F6F8)
    val cardBg = if (night) Color(0xFF141417) else Color(0xFFFFFFFF)
    val transition = rememberInfiniteTransition(label = "pdf_skel")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer"
    )
    val brush = Brush.linearGradient(
        colors = listOf(base, hi, base),
        start = Offset(shift, 0f),
        end = Offset(shift + 340f, 260f)
    )

    Column(
        Modifier
            .fillMaxSize()
            .padding(top = 12.dp, start = 14.dp, end = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        repeat(2) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.74f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardBg)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.fillMaxWidth(0.55f).height(18.dp).clip(RoundedCornerShape(6.dp)).background(brush))
                Box(Modifier.fillMaxWidth(0.35f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(brush))
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(11.dp).clip(RoundedCornerShape(5.dp)).background(brush))
                Box(Modifier.fillMaxWidth(0.92f).height(11.dp).clip(RoundedCornerShape(5.dp)).background(brush))
                Box(Modifier.fillMaxWidth(0.84f).height(11.dp).clip(RoundedCornerShape(5.dp)).background(brush))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(10.dp)).background(brush))
            }
        }
    }
}

/** Rotating arc progress. */
@Composable
fun BusyOverlay(st: AppState) {
    if (!st.busy) return
    val c = Px.c
    Dialog(onDismissRequest = {}) {
        Column(
            Modifier
                .clip(RoundedCornerShape(26.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(26.dp))
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val t = rememberInfiniteTransition(label = "spin")
            val rot by t.animateFloat(
                0f, 360f,
                infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
                label = "rot"
            )
            val prog by animateFloatAsState(st.busyProgress, tween(200, easing = PexiEase), label = "prog")
            val track = c.border
            val accent = c.accent
            Canvas(Modifier.size(66.dp)) {
                val stroke = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
                val inset = 6.dp.toPx()
                val s = Size(size.width - inset * 2, size.height - inset * 2)
                drawArc(track, 0f, 360f, false, Offset(inset, inset), s, style = stroke)
                if (prog > 0.01f) drawArc(accent, -90f, 360f * prog, false, Offset(inset, inset), s, style = stroke)
                else drawArc(accent, rot, 95f, false, Offset(inset, inset), s, style = stroke)
            }
            Spacer(Modifier.height(16.dp))
            Text(st.busyLabel, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (prog > 0.01f) {
                Text("${(prog * 100).toInt()}%", color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
fun ResultDialog(st: AppState, out: OutFile, onOpen: (() -> Unit)?, onDismiss: () -> Unit) {
    val c = Px.c
    val ctx = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .clip(RoundedCornerShape(26.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(26.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(c.green.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Check, null, tint = c.green, modifier = Modifier.size(24.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text("PDF Ready", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        out.name + " · " + Engine.fmtSize(out.file.length()),
                        color = c.muted,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PxButton(
                    "Save",
                    {
                        val ok = Engine.saveToDownloads(ctx, out.file, out.name, out.mime)
                        st.showToast(
                            if (ok) "Saved to Downloads/PexiPDF" else "Couldn't save — try Share",
                            if (ok) ToastType.SUCCESS else ToastType.ERROR
                        )
                    },
                    Modifier.weight(1f),
                    Icons.Outlined.Download
                )
                PxButton(
                    "Share",
                    { Engine.share(ctx, out.file, out.mime) },
                    Modifier.weight(1f),
                    Icons.Outlined.Share,
                    primary = false
                )
            }
            if (onOpen != null) {
                PxButton("Read", onOpen, Modifier.fillMaxWidth(), Icons.Outlined.PictureAsPdf, primary = false)
            }
            PxButton("Done", onDismiss, Modifier.fillMaxWidth(), primary = false)
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        color = Px.c.muted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.1.sp,
        modifier = Modifier.padding(start = 2.dp)
    )
}

@Composable
fun Fill(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Px.c.bg)) { content() }
}
