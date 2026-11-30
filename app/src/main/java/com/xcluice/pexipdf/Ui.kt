package com.xcluice.pexipdf

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.composed
import kotlinx.coroutines.delay

/** Spring press feedback, no ripple / highlight. */
fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) 0.94f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "press"
    )
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

@Composable
fun PxButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null,
    primary: Boolean = true, enabled: Boolean = true
) {
    val c = Px.c
    val bg = if (primary) c.ink else c.surface
    val fg = if (primary) c.onInk else c.text
    Row(
        modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .then(if (primary) Modifier else Modifier.border(1.dp, c.border, RoundedCornerShape(16.dp)))
            .tap(enabled, onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun PxChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = Px.c
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) c.ink else c.surface)
            .border(1.dp, if (selected) c.ink else c.border, RoundedCornerShape(12.dp))
            .tap(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(text, color = if (selected) c.onInk else c.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
fun IconTap(icon: ImageVector, onClick: () -> Unit, tint: Color = Px.c.text, size: Dp = 40.dp, bg: Color = Px.c.surface) {
    Box(
        Modifier.size(size).clip(CircleShape).background(bg).border(1.dp, Px.c.border, CircleShape).tap(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f)) }
}

@Composable
fun ScreenTitle(title: String, sub: String? = null) {
    Column(Modifier.padding(top = 6.dp, bottom = 4.dp)) {
        Text(title, color = Px.c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        if (sub != null) Text(sub, color = Px.c.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
fun ToastHost(st: AppState) {
    val msg = st.toast
    LaunchedEffect(msg) {
        if (msg != null) { delay(2200); if (st.toast == msg) st.toast = null }
    }
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 96.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = msg != null,
            enter = slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
            exit = slideOutVertically { it / 2 } + fadeOut()
        ) {
            val c = Px.c
            Box(
                Modifier.padding(horizontal = 24.dp).clip(RoundedCornerShape(16.dp)).background(c.ink).padding(horizontal = 18.dp, vertical = 12.dp)
            ) { Text(msg ?: "", color = c.onInk, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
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
            Modifier.clip(RoundedCornerShape(26.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(26.dp)).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val t = rememberInfiniteTransition(label = "spin")
            val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "rot")
            val prog by animateFloatAsState(st.busyProgress, tween(250), label = "prog")
            val track = c.border
            val ink = c.ink
            val accent = c.accent
            Canvas(Modifier.size(72.dp)) {
                val stroke = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
                val inset = 6.dp.toPx()
                val s = Size(size.width - inset * 2, size.height - inset * 2)
                drawArc(track, 0f, 360f, false, Offset(inset, inset), s, style = stroke)
                if (prog > 0.01f) drawArc(ink, -90f, 360f * prog, false, Offset(inset, inset), s, style = stroke)
                else drawArc(accent, rot, 90f, false, Offset(inset, inset), s, style = stroke)
            }
            Spacer(Modifier.height(16.dp))
            Text(st.busyLabel, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (prog > 0.01f) Text("${(prog * 100).toInt()}%", color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
fun ResultDialog(st: AppState, out: OutFile, onOpen: (() -> Unit)?, onDismiss: () -> Unit) {
    val c = Px.c
    val ctx = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.clip(RoundedCornerShape(26.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(26.dp)).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(c.green.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Check, null, tint = c.green, modifier = Modifier.size(24.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text("Ready", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(out.name + " · " + Engine.fmtSize(out.file.length()), color = c.muted, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PxButton("Save", {
                    val ok = Engine.saveToDownloads(ctx, out.file, out.name, out.mime)
                    st.showToast(if (ok) "Saved to Downloads/PexiPDF" else "Couldn't save — try Share")
                }, Modifier.weight(1f), Icons.Outlined.Download)
                PxButton("Share", { Engine.share(ctx, out.file, out.mime) }, Modifier.weight(1f), Icons.Outlined.Share, primary = false)
            }
            if (onOpen != null) PxButton("Open in reader", onOpen, Modifier.fillMaxWidth(), Icons.Outlined.PictureAsPdf, primary = false)
            PxButton("Done", onDismiss, Modifier.fillMaxWidth(), primary = false)
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(text, color = Px.c.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 2.dp, top = 6.dp))
}

@Composable
fun Fill(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Px.c.bg)) { content() }
}

