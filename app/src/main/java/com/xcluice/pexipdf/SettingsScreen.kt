package com.xcluice.pexipdf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(st: AppState) {
    val c = Px.c
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenTitle("Settings")
        PxCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Theme", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PxChip("System", st.themeMode == 0) { st.setTheme(0) }
                    PxChip("Light", st.themeMode == 1) { st.setTheme(1) }
                    PxChip("Dark", st.themeMode == 2) { st.setTheme(2) }
                }
            }
        }
        PxCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Compress new PDFs", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Smaller files when creating from photos", color = c.muted, fontSize = 12.sp)
                }
                Switch(checked = st.compressDefault, onCheckedChange = { st.setCompress(it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = c.ink, checkedThumbColor = c.onInk))
            }
        }
        PxCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("PexiPDF ${BuildConfig.VERSION_NAME}", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Made by Xcluice. Everything runs on your phone, no internet needed.", color = c.muted, fontSize = 12.sp)
                PxButton("Check for updates", {
                    scope.launch {
                        val r = Updater.check()
                        st.showToast(if (r is UpdateState.Required) "Update ${r.version} available" else "You're up to date")
                    }
                }, Modifier.fillMaxWidth(), primary = false)
            }
        }
    }
}
