@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.xcluice.pexipdf

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.transformer.Effects
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object VideoTools {

    /** Hardware-accelerated, fully on-device. heightP = 0 keeps the original size. */
    suspend fun run(
        ctx: Context, input: Uri, out: File, heightP: Int, bitrate: Int, audioOnly: Boolean,
        onProgress: (Float) -> Unit
    ) {
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine<Unit> { cont ->
                val handler = Handler(Looper.getMainLooper())
                val holder = ProgressHolder()
                var transformer: Transformer? = null
                var finished = false

                val videoEffects = if (!audioOnly && heightP > 0) listOf(Presentation.createForHeight(heightP)) else emptyList()
                val edited = EditedMediaItem.Builder(MediaItem.fromUri(input))
                    .setRemoveVideo(audioOnly)
                    .setEffects(Effects(emptyList(), videoEffects))
                    .build()

                val builder = Transformer.Builder(ctx)
                if (audioOnly) {
                    builder.setAudioMimeType(MimeTypes.AUDIO_AAC)
                } else {
                    builder.setVideoMimeType(MimeTypes.VIDEO_H264)
                    builder.setEncoderFactory(
                        DefaultEncoderFactory.Builder(ctx)
                            .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(bitrate).build())
                            .build()
                    )
                }
                val t = builder.addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        finished = true
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        finished = true
                        if (cont.isActive) cont.resumeWithException(exportException)
                    }
                }).build()
                transformer = t

                val poll = object : Runnable {
                    override fun run() {
                        if (finished) return
                        if (t.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) onProgress(holder.progress / 100f)
                        handler.postDelayed(this, 250)
                    }
                }
                cont.invokeOnCancellation {
                    finished = true
                    handler.post { try { transformer?.cancel() } catch (_: Throwable) {} }
                }
                out.delete()
                t.start(edited, out.absolutePath)
                handler.postDelayed(poll, 250)
            }
        }
    }
}
