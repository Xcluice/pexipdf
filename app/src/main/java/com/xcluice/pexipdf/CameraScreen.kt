package com.xcluice.pexipdf

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.FlipCameraAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun CameraScreen(st: AppState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val owner = ctx as ComponentActivity
    val c = Px.c
    BackHandler { onClose() }

    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }

    if (!granted) {
        Box(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Camera access needed", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Allow the camera to scan pages.", color = c.muted, fontSize = 13.sp)
                PxButton("Allow camera", { launcher.launch(Manifest.permission.CAMERA) })
                PxButton("Back", onClose, primary = false)
            }
        }
        return
    }

    var lens by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var torch by remember { mutableStateOf(false) }
    var shots by remember { mutableIntStateOf(0) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var focusAt by remember { mutableStateOf<Offset?>(null) }
    val flash = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build()
    }
    val previewView = remember {
        PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FIT_CENTER; implementationMode = PreviewView.ImplementationMode.COMPATIBLE }
    }

    DisposableEffect(lens) {
        val future = ProcessCameraProvider.getInstance(ctx)
        var provider: ProcessCameraProvider? = null
        future.addListener({
            try {
                val p = future.get()
                provider = p
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                p.unbindAll()
                camera = p.bindToLifecycle(owner, CameraSelector.Builder().requireLensFacing(lens).build(), preview, imageCapture)
            } catch (_: Throwable) {
                st.showToast("Camera unavailable")
            }
        }, ContextCompat.getMainExecutor(ctx))
        onDispose { try { provider?.unbindAll() } catch (_: Throwable) {} }
    }
    LaunchedEffect(torch, camera) { try { camera?.cameraControl?.enableTorch(torch) } catch (_: Throwable) {} }
    LaunchedEffect(focusAt) { if (focusAt != null) { kotlinx.coroutines.delay(900); focusAt = null } }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures { off ->
                    focusAt = off
                    try {
                        val pt = previewView.meteringPointFactory.createPoint(off.x, off.y)
                        camera?.cameraControl?.startFocusAndMetering(FocusMeteringAction.Builder(pt).build())
                    } catch (_: Throwable) {}
                }
            }
        )
        focusAt?.let { f ->
            Box(Modifier.offset { IntOffset((f.x - 36.dp.toPx()).toInt(), (f.y - 36.dp.toPx()).toInt()) }.size(72.dp).border(2.dp, Color.White, CircleShape))
        }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = flash.value }.background(Color.White))

        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconTap(Icons.Outlined.Close, onClose, tint = Color.White, bg = Color.Black.copy(alpha = 0.45f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconTap(if (torch) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff, { torch = !torch }, tint = Color.White, bg = Color.Black.copy(alpha = 0.45f))
                IconTap(Icons.Outlined.FlipCameraAndroid, {
                    lens = if (lens == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                }, tint = Color.White, bg = Color.Black.copy(alpha = 0.45f))
            }
        }

        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 28.dp, vertical = 26.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                Text("$shots", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                Modifier.size(78.dp).clip(CircleShape).border(4.dp, Color.White, CircleShape).padding(7.dp).clip(CircleShape).background(Color.White).tap {
                    val dir = File(ctx.cacheDir, "camera").apply { mkdirs() }
                    val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
                    scope.launch { flash.snapTo(0.7f); flash.animateTo(0f, tween(220)) }
                    imageCapture.takePicture(
                        ImageCapture.OutputFileOptions.Builder(file).build(),
                        ContextCompat.getMainExecutor(ctx),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                st.addUris(listOf(Uri.fromFile(file)))
                                shots++
                            }
                            override fun onError(exception: ImageCaptureException) {
                                st.showToast("Capture failed")
                            }
                        }
                    )
                }
            )
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(Color.White).tap(onClick = onClose),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Outlined.Check, null, tint = Color.Black, modifier = Modifier.size(26.dp)) }
        }
    }
}
