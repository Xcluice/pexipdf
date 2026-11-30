package com.xcluice.pexipdf

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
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
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            SectionLabel("Preferences")
            ScreenTitle("Settings")
        }

        SectionLabel("Appearance")
        PxCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Dark Mode", color = c.text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("Switch between white and dark theme", color = c.muted, fontSize = 12.sp)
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

        SectionLabel("PDF Output")
        PxCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Compress new PDFs", color = c.text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Smaller files when creating from photos", color = c.muted, fontSize = 12.sp)
                }
                Switch(
                    checked = st.compressDefault,
                    onCheckedChange = { st.setCompress(it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = Color.White)
                )
            }
        }

        SectionLabel("App & Updates")
        PxCard(Modifier.fillMaxWidth()) {
            Column {
                SettingsActionRow(
                    title = "Check for Updates",
                    sub = "Installed version v${BuildConfig.VERSION_NAME}",
                    icon = Icons.Outlined.SystemUpdate,
                    tint = c.green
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
                HorizontalDivider(thickness = 1.dp, color = c.border, modifier = Modifier.padding(start = 64.dp))
                SettingsActionRow(
                    title = "About PexiPDF",
                    sub = "100% offline native PDF studio by Xcluice",
                    icon = Icons.Outlined.Info,
                    tint = c.accent
                ) {
                    st.showAbout = true
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(title: String, sub: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    val c = Px.c
    Row(
        Modifier
            .fillMaxWidth()
            .tap(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, color = c.muted, fontSize = 12.sp)
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = c.muted, modifier = Modifier.size(20.dp))
    }
}
