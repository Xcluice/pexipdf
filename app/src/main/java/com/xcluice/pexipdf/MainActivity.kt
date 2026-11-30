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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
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
                    else -> Root(state, dark)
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
private fun Root(st: AppState, dark: Boolean) {
    val c = Px.c
    val slidePx = with(LocalDensity.current) { 12.dp.roundToPx() }
    var splash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(420); splash = false }

    BackHandler(enabled = st.overlay == null && st.tab != 0) { st.tab = 0 }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        // #aurora subtle dotted canvas behind all screens
        AuroraDotBackground()

        Column(Modifier.fillMaxSize()) {
            PexiTopBar(st, dark)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                // Exact tabInRight / tabInLeft 180ms cubic-bezier(0.2, 0, 0, 1)
                AnimatedContent(
                    targetState = st.tab,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(tween(180, easing = PexiEase)) { slidePx * dir } +
                            fadeIn(tween(180, easing = PexiEase))) togetherWith
                            (slideOutHorizontally(tween(140, easing = PexiEase)) { -slidePx * dir } +
                                fadeOut(tween(120)))
                    },
                    label = "tabs"
                ) { tab ->
                    when (tab) {
                        0 -> HomeScreen(st)
                        1 -> LibraryScreen(st)
                        2 -> ToolsScreen(st)
                        else -> SettingsScreen(st, dark)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = st.overlay == null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(220, easing = PexiEase)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(180, easing = PexiEase)) { it } + fadeOut(tween(140))
        ) {
            BottomNav(st, dark)
        }

        AnimatedContent(
            targetState = st.overlay,
            transitionSpec = {
                (slideInVertically(tween(220, easing = PexiEase)) { it / 16 } + fadeIn(tween(180, easing = PexiEase))) togetherWith
                    fadeOut(tween(140))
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

        if (st.showAbout) {
            AboutDialog { st.showAbout = false }
        }

        ToastHost(st)
        BusyOverlay(st)

        AnimatedVisibility(visible = splash, enter = fadeIn(tween(0)), exit = fadeOut(tween(220))) {
            Box(Modifier.fillMaxSize().background(c.bg), contentAlignment = Alignment.Center) { SplashMark() }
        }
    }
}

@Composable
private fun SplashMark() {
    val c = Px.c
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(360, easing = PexiEase)) }
    val p = t.value
    val accent = Color(0xFFC81E1E)
    val paper = Color.White
    val ink = c.ink
    Canvas(
        Modifier
            .size(96.dp)
            .graphicsLayer {
                val s = 0.88f + 0.12f * p
                scaleX = s; scaleY = s
                alpha = (p * 2.2f).coerceAtMost(1f)
            }
    ) {
        val w = size.width
        drawRoundRect(accent, Offset.Zero, size, CornerRadius(w * 0.24f))
        val bp = (p * 1.4f).coerceAtMost(1f)
        drawRoundRect(
            paper.copy(alpha = 0.35f),
            Offset(w * 0.31f, w * 0.19f + (1f - bp) * w * 0.08f),
            Size(w * 0.42f, w * 0.54f),
            CornerRadius(w * 0.05f),
            alpha = bp
        )
        val fp = ((p - 0.12f) * 1.5f).coerceIn(0f, 1f)
        drawRoundRect(
            paper,
            Offset(w * 0.25f, w * 0.26f + (1f - fp) * w * 0.10f),
            Size(w * 0.42f, w * 0.54f),
            CornerRadius(w * 0.05f),
            alpha = fp
        )
        val lp = ((p - 0.4f) * 2f).coerceIn(0f, 1f)
        listOf(0.28f, 0.20f, 0.24f).forEachIndexed { i, len ->
            drawRoundRect(
                if (i == 0) accent else ink.copy(alpha = 0.35f),
                Offset(w * 0.32f, w * (0.45f + i * 0.095f)),
                Size(w * len * lp, w * 0.032f),
                CornerRadius(w * 0.016f)
            )
        }
    }
}

private data class NavTab(val label: String, val icon: ImageVector)

private val NAV_TABS = listOf(
    NavTab("Home", Icons.Outlined.Home),
    NavTab("Viewer", Icons.Outlined.PictureAsPdf),
    NavTab("Tools", Icons.Outlined.GridView),
    NavTab("Settings", Icons.Outlined.Settings)
)

/** Exact index.html Floating Glass Bottom Bar with sliding crimson pill & active icon lift. */
@Composable
private fun BottomNav(st: AppState, dark: Boolean) {
    val c = Px.c
    Box(
        Modifier
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
            .widthIn(max = 440.dp)
            .fillMaxWidth()
            .height(60.dp)
            .shadow(if (dark) 14.dp else 8.dp, RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(c.barBg)
            .border(1.dp, c.borderStrong, RoundedCornerShape(999.dp))
            .padding(5.dp)
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val tabWidth = maxWidth / NAV_TABS.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * st.tab,
                animationSpec = tween(durationMillis = 220, easing = PexiEase),
                label = "nav_pill"
            )
            // #bnav-indicator
            Box(
                Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.accentSoft)
                    .border(1.dp, Color(0x33E5484D), RoundedCornerShape(999.dp))
            )
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                NAV_TABS.forEachIndexed { idx, item ->
                    val selected = st.tab == idx
                    val tint = if (selected) c.accent else c.muted
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.05f else 1f,
                        animationSpec = tween(180, easing = PexiEase),
                        label = "bnav_sc"
                    )
                    val iconLift by animateFloatAsState(
                        targetValue = if (selected) -1.5f else 0f,
                        animationSpec = tween(180, easing = PexiEase),
                        label = "bnav_lift"
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .tap(pressedScale = 0.94f, durationMs = 120) { st.tab = idx },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            Modifier
                                .width(32.dp)
                                .height(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    translationY = iconLift
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(19.dp))
                        }
                        Text(
                            item.label,
                            color = tint,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            letterSpacing = 0.1.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
