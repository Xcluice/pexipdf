package com.xcluice.pexipdf

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var state: AppState

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        state = AppState(applicationContext)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 7)

        lifecycleScope.launch { Updater.check() }
        handleIntent(intent)

        setContent {
            val update by Updater.state.collectAsState()
            PexiTheme(state.themeMode) { dark ->
                val view = LocalView.current
                SideEffect {
                    val w = (view.context as Activity).window
                    val ic = WindowCompat.getInsetsController(w, view)
                    ic.isAppearanceLightStatusBars = !dark
                    ic.isAppearanceLightNavigationBars = !dark
                }
                when (val u = update) {
                    is UpdateState.Required -> ForceUpdateScreen(u)
                    else -> Root(state)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(i: Intent?) {
        if (i == null) return
        val uri: Uri? = when (i.action) {
            Intent.ACTION_VIEW -> i.data
            Intent.ACTION_SEND -> if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else @Suppress("DEPRECATION") i.getParcelableExtra(Intent.EXTRA_STREAM)
            else -> null
        }
        if (uri != null) state.openReader(uri, Engine.displayName(this, uri))
    }
}

@Composable
private fun Root(st: AppState) {
    val c = Px.c
    var splash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(1150); splash = false }

    BackHandler(enabled = st.overlay == null && st.tab != 0) { st.tab = 0 }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
            AnimatedContent(
                targetState = st.tab,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 7 * dir } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(200)) { -it / 9 * dir } + fadeOut(tween(140)))
                },
                label = "tabs"
            ) { tab ->
                when (tab) {
                    0 -> HomeScreen(st)
                    1 -> LibraryScreen(st)
                    2 -> ToolsScreen(st)
                    else -> SettingsScreen(st)
                }
            }
        }

        AnimatedVisibility(
            visible = st.overlay == null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) { BottomNav(st) }

        AnimatedContent(
            targetState = st.overlay,
            transitionSpec = {
                (slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 10 } + fadeIn(tween(240))) togetherWith
                    fadeOut(tween(160))
            },
            label = "overlay"
        ) { ov ->
            when (ov) {
                null -> Box(Modifier.fillMaxSize())
                Overlay.Camera -> CameraScreen(st) { st.overlay = null }
                Overlay.Note -> Box(Modifier.fillMaxSize().background(c.bg)) { NoteScreen(st) { st.overlay = null } }
                is Overlay.Reader -> ReaderScreen(st, ov.uri, ov.name) { st.overlay = null }
                is Overlay.Tool -> ToolScreen(st, ov.id) { st.overlay = null }
            }
        }

        ToastHost(st)
        BusyOverlay(st)

        AnimatedVisibility(visible = splash, enter = fadeIn(tween(0)), exit = fadeOut(tween(350))) {
            Box(Modifier.fillMaxSize().background(c.bg), contentAlignment = Alignment.Center) { SplashMark() }
        }
    }
}

@Composable
private fun SplashMark() {
    val c = Px.c
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    val p = t.value
    val ink = c.ink
    val paper = c.onInk
    val accent = c.accent
    Canvas(Modifier.size(120.dp).graphicsLayer { val s = 0.7f + 0.3f * p; scaleX = s; scaleY = s; alpha = (p * 2f).coerceAtMost(1f) }) {
        val w = size.width
        drawRoundRect(ink, Offset.Zero, size, CornerRadius(w * 0.225f))
        // back sheet
        val bp = (p * 1.4f).coerceAtMost(1f)
        drawRoundRect(Color(0xFF606060), Offset(w * 0.30f, w * 0.18f + (1f - bp) * w * 0.12f), Size(w * 0.44f, w * 0.56f), CornerRadius(w * 0.045f), alpha = bp)
        // front sheet
        val fp = ((p - 0.15f) * 1.5f).coerceIn(0f, 1f)
        drawRoundRect(paper, Offset(w * 0.25f, w * 0.26f + (1f - fp) * w * 0.16f), Size(w * 0.44f, w * 0.56f), CornerRadius(w * 0.045f), alpha = fp)
        // text lines grow in
        val lp = ((p - 0.45f) * 2f).coerceIn(0f, 1f)
        listOf(0.30f, 0.22f, 0.26f).forEachIndexed { i, len ->
            drawRoundRect(
                if (i == 0) ink else Color(0xFF969696),
                Offset(w * 0.32f, w * (0.46f + i * 0.095f)), Size(w * len * lp, w * 0.032f), CornerRadius(w * 0.016f)
            )
        }
        // accent dot pops
        val dp2 = ((p - 0.7f) * 3.3f).coerceIn(0f, 1f)
        drawCircle(accent, w * 0.062f * dp2, Offset(w * 0.595f, w * 0.725f))
    }
}

@Composable
private fun BottomNav(st: AppState) {
    val c = Px.c
    Row(
        Modifier.navigationBarsPadding().padding(bottom = 14.dp)
            .clip(RoundedCornerShape(28.dp)).background(c.ink).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        NavItem("Home", Icons.Outlined.Home, st.tab == 0) { st.tab = 0 }
        NavItem("Reader", Icons.Outlined.PictureAsPdf, st.tab == 1) { st.tab = 1 }
        NavItem("Tools", Icons.Outlined.GridView, st.tab == 2) { st.tab = 2 }
        NavItem("Settings", Icons.Outlined.Settings, st.tab == 3) { st.tab = 3 }
    }
}

@Composable
private fun NavItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val c = Px.c
    val bg = if (selected) c.onInk.copy(alpha = 0.16f) else Color.Transparent
    Row(
        Modifier.clip(RoundedCornerShape(22.dp)).background(bg).tap(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = c.onInk.copy(alpha = if (selected) 1f else 0.6f), modifier = Modifier.size(22.dp))
        AnimatedVisibility(visible = selected, enter = fadeIn(tween(200)) + androidx.compose.animation.expandHorizontally(), exit = fadeOut(tween(100)) + androidx.compose.animation.shrinkHorizontally()) {
            Row {
                Spacer(Modifier.width(8.dp))
                Text(label, color = c.onInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}
