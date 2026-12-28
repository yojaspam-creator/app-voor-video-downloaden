package nl.fidyo.app.ui.home

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import nl.fidyo.app.core.Stream

private const val FRAMES = 7

/** Beeldjes uit de hele video. Tik of sleep om dat moment te bekijken; buiten het gekozen stuk is het donkerder. */
@Composable
internal fun FrameStrip(
    video: Stream,
    durationMs: Int,
    chosen: IntRange,
    positionMs: Int,
    onSeek: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val frames = remember(video) { mutableStateMapOf<Int, ImageBitmap>() }
    LaunchedEffect(video) { loadFrames(video, durationMs) { index, frame -> frames[index] = frame } }
    val seek by rememberUpdatedState(onSeek)
    Row(
        modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            // De schuif eronder doet hetzelfde en is wel te bedienen met TalkBack.
            .clearAndSetSemantics {}
            .pointerInput(durationMs) {
                detectTapGestures { seek((it.x / size.width * durationMs).toInt().coerceIn(0, durationMs)) }
            }
            .pointerInput(durationMs) {
                detectHorizontalDragGestures { change, _ ->
                    seek((change.position.x / size.width * durationMs).toInt().coerceIn(0, durationMs))
                }
            }
            .drawWithContent {
                drawContent()
                fun x(time: Int) = size.width * time / durationMs
                val shade = Color.Black.copy(alpha = 0.55f)
                drawRect(shade, size = Size(x(chosen.first), size.height))
                drawRect(shade, Offset(x(chosen.last), 0f), Size(size.width - x(chosen.last), size.height))
                val line = 3.dp.toPx()
                val at = (x(positionMs) - line / 2).coerceIn(0f, size.width - line)
                drawRect(Color.White, Offset(at, 0f), Size(line, size.height))
            },
    ) {
        repeat(FRAMES) { index ->
            Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceVariant)) {
                frames[index]?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            }
        }
    }
}

/** Ontbreekt een beeldje, dan blijft dat vakje leeg; kiezen kan ook zonder. */
private suspend fun loadFrames(video: Stream, durationMs: Int, onFrame: (Int, ImageBitmap) -> Unit) {
    val retriever = MediaMetadataRetriever()
    try {
        withContext(Dispatchers.IO) { retriever.setDataSource(video.url, video.headers) }
        repeat(FRAMES) { index ->
            val frame = withContext(Dispatchers.IO) {
                ensureActive()
                retriever.frame((index + 0.5) / FRAMES * durationMs * 1000)
            }
            if (frame != null) onFrame(index, frame.asImageBitmap())
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("FrameStrip", "Beeldjes niet beschikbaar", e)
    } finally {
        withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) { runCatching { retriever.release() } }
    }
}

private fun MediaMetadataRetriever.frame(timeUs: Double): Bitmap? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        getScaledFrameAtTime(timeUs.toLong(), MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 160, 160)
    } else {
        getFrameAtTime(timeUs.toLong(), MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
    }
