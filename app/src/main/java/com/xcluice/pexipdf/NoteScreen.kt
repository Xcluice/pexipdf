package com.xcluice.pexipdf

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun NoteScreen(st: AppState, onClose: () -> Unit) {
    val c = Px.c
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    BackHandler { onClose() }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var size by remember { mutableFloatStateOf(13f) }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTap(Icons.Outlined.Close, onClose)
            ScreenTitle("Text note")
        }
        OutlinedTextField(value = title, onValueChange = { title = it }, singleLine = true, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = body, onValueChange = { body = it }, label = { Text("Write here") },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PxChip("Small", size == 11f) { size = 11f }
            PxChip("Medium", size == 13f) { size = 13f }
            PxChip("Large", size == 16f) { size = 16f }
        }
        PxButton("Create PDF", {
            if (body.isBlank() && title.isBlank()) { st.showToast("Write something first"); return@PxButton }
            st.busy = true; st.busyLabel = "Creating PDF…"; st.busyProgress = 0f
            scope.launch {
                try {
                    val fileName = Engine.safeName(title.ifBlank { "Note" }) + ".pdf"
                    val out = File(Engine.outDir(ctx), fileName)
                    withContext(Dispatchers.Default) { Engine.textToPdf(title, body, size, out) }
                    st.busy = false
                    st.result = OutFile(out, fileName, "application/pdf")
                    onClose()
                } catch (e: Throwable) {
                    st.busy = false
                    st.showToast("Couldn't create PDF")
                }
            }
        }, Modifier.fillMaxWidth(), Icons.Outlined.PictureAsPdf)
    }
}
