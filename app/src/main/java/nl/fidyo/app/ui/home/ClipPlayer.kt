package nl.fidyo.app.ui.home

import android.content.Context
import android.net.Uri
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import kotlinx.coroutines.delay
import nl.fidyo.app.R
import nl.fidyo.app.core.PreviewStreams
import nl.fidyo.app.core.Stream
import nl.fidyo.app.core.Trim
import nl.fidyo.app.ui.formatTime
import nl.fidyo.app.ui.theme.DurationBackground
import nl.fidyo.app.ui.theme.DurationText
import nl.fidyo.app.ui.theme.FidyoType

/** Speelt de video of alleen het gekozen stuk, rechtstreeks van de site. Gebruik hem op de hoofdthread en sluit af met [release]. */
@OptIn(UnstableApi::class)
class ClipPlayer(private val context: Context, streams: PreviewStreams) {
    var playing by mutableStateOf(false)
        private set
    var loading by mutableStateOf(true)
        private set
    var failed by mutableStateOf(false)
        private set
    var ratio by mutableStateOf(16f / 9f)
        private set
    var positionMs by mutableStateOf(0)
        private set

    /** Null als de hele video speelt. */
    private var clip: Trim? = null
    private val player = ExoPlayer.Builder(context).build().apply {
        setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
            true,
        )
        addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                loading = state == Player.STATE_BUFFERING
                if (state == Player.STATE_ENDED) finishClip()
            }

            override fun onPlayWhenReadyChanged(ready: Boolean, reason: Int) {
                playing = ready
            }

            override fun onVideoSizeChanged(size: VideoSize) {
                if (size.height > 0) ratio = size.width * size.pixelWidthHeightRatio / size.height
            }

            override fun onPlayerError(error: PlaybackException) {
                failed = true
                pause()
            }
        })
        val video = source(streams.video)
        setMediaSource(streams.audio?.let { MergingMediaSource(video, source(it)) } ?: video)
        prepare()
    }

    private fun source(stream: Stream): MediaSource {
        val http = DefaultHttpDataSource.Factory().setDefaultRequestProperties(stream.headers)
        stream.headers.entries.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
            ?.let { http.setUserAgent(it.value) }
        return ProgressiveMediaSource.Factory(DefaultDataSource.Factory(context, http))
            .createMediaSource(MediaItem.fromUri(Uri.parse(stream.url)))
    }

    fun show(view: TextureView) = player.setVideoTextureView(view)

    /** Toont dit moment en wacht. */
    fun seek(milliseconds: Int) {
        pause()
        clip = null
        move(milliseconds)
    }

    fun pause() = player.pause()

    /** Speelt verder vanaf het moment in beeld, om het goede stuk te vinden. */
    fun toggle() {
        if (player.playWhenReady) return pause()
        clip = null
        if (player.playbackState == Player.STATE_ENDED) move(0)
        player.play()
    }

    /** Speelt alleen [chosen] en staat daarna weer aan het begin ervan. */
    fun play(chosen: Trim) {
        clip = chosen
        move(chosen.startMs)
        player.play()
    }

    /** Roep dit geregeld aan tijdens het spelen; stopt aan het einde van het stuk. */
    fun update() {
        positionMs = player.currentPosition.toInt()
        if (positionMs >= (clip ?: return).endMs) finishClip()
    }

    private fun finishClip() {
        val chosen = clip
        pause()
        if (chosen != null) seek(chosen.startMs)
    }

    private fun move(milliseconds: Int) {
        positionMs = milliseconds
        player.seekTo(milliseconds.toLong())
    }

    fun release() = player.release()
}

@Composable
internal fun ClipPreview(player: ClipPlayer, modifier: Modifier = Modifier) {
    LaunchedEffect(player.playing) {
        while (player.playing) {
            player.update()
            delay(40)
        }
    }
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(DurationBackground).heightIn(min = 110.dp),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            { TextureView(it).also(player::show) },
            Modifier.heightIn(max = 180.dp).aspectRatio(player.ratio, matchHeightConstraintsFirst = player.ratio < 1f),
        )
        if (player.loading) {
            CircularProgressIndicator(color = DurationText)
        } else {
            FilledIconButton(player::toggle, Modifier.size(52.dp), shape = CircleShape) {
                Icon(
                    painterResource(if (player.playing) R.drawable.ic_pause else R.drawable.ic_open),
                    stringResource(if (player.playing) R.string.pause else R.string.preview_play),
                )
            }
        }
        Text(
            formatTime(player.positionMs),
            style = FidyoType.label,
            color = DurationText,
            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                .background(DurationBackground, RoundedCornerShape(7.dp)).padding(horizontal = 6.dp, vertical = 3.dp),
        )
    }
}
