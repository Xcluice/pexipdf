package com.xcluice.pexipdf

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(st: AppState, dark: Boolean) {
    val c = Px.c
    val scope = rememberCoroutineScope()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionLabel("PDF Output")
        PxCard(Modifier.fillMaxWidth()) {
            Column {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Compress output", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Optimize PDF size automatically", color = c.muted, fontSize = 11.5.sp)
                    }
                    Switch(
                        checked = st.compressDefault,
                        onCheckedChange = { st.setCompress(it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = Color.White)
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = c.border)
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Default page size", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PxChip("A4", st.fitA4Default) { st.setFitA4(true) }
                        PxChip("Fit to image", !st.fitA4Default) { st.setFitA4(false) }
                    }
                }
            }
        }

        SectionLabel("Appearance")
        PxCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Dark Mode", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("White theme is default; toggle dark anytime", color = c.muted, fontSize = 11.5.sp)
                    }
                    Switch(
                        checked = dark,
                        onCheckedChange = { st.setTheme(if (it) 2 else 1) },
                        colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = Color.White)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PxChip("Light", st.themeMode == 1) { st.setTheme(1) }
                    PxChip("Dark", st.themeMode == 2) { st.setTheme(2) }
                    PxChip("System", st.themeMode == 0) { st.setTheme(0) }
                }
            }
        }

        SectionLabel("App & Updates")
        PxCard(Modifier.fillMaxWidth()) {
            Column {
                SettingsRow(
                    title = "Check for Updates",
                    sub = "Installed version v${BuildConfig.VERSION_NAME}",
                    icon = Icons.Outlined.SystemUpdate,
                    dotColor = c.green
                ) {
                    scope.launch {
                        val r = Updater.check()
                        if (r is UpdateState.Required) {
                            st.showToast("Update ${r.version} available", ToastType.INFO)
                        } else {
                            st.showToast("You're on the latest version", ToastType.SUCCESS)
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = c.border)
                SettingsRow(
                    title = "About PexiPDF",
                    sub = "100% offline native PDF studio by Xcluice",
                    icon = Icons.Outlined.Info,
                    dotColor = c.accent
                ) {
                    st.showAbout = true
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(title: String, sub: String, icon: ImageVector, dotColor: Color, onClick: () -> Unit) {
    val c = Px.c
    Row(
        Modifier
            .fillMaxWidth()
            .tap(pressedScale = 0.982f, durationMs = 160, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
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
                Icon(icon, null, tint = c.text, modifier = Modifier.size(18.dp))
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(c.surface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, color = c.muted, fontSize = 11.5.sp, modifier = Modifier.padding(top = 1.dp))
        }
        Text("›", color = c.muted, fontSize = 20.sp, fontWeight = FontWeight.Medium)
    }
}
