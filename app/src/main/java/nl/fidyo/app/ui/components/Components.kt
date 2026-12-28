package nl.fidyo.app.ui.components

import android.animation.ValueAnimator
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import nl.fidyo.app.R
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.ui.theme.FidyoType
import nl.fidyo.app.ui.theme.LocalFidyoLook

/** Afstand van de inhoud tot de zijkanten van het scherm. */
val PagePadding = 20.dp

/** Op tablets en in liggende stand blijft de inhoud goed leesbaar in plaats van uitgerekt. */
val MaxContentWidth = 560.dp

@Composable
fun ScreenHeader(title: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(start = PagePadding, end = PagePadding, top = 24.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = FidyoType.screenTitle,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Mark()
    }
}

/** Kop boven een groep, met optioneel een icoon ervoor. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp),
            )
        }
        Text(
            text,
            style = FidyoType.section,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** Zachte schaduw onder kaarten; in het donkere thema doet het vlak zelf dat werk. */
@Composable
fun Modifier.softShadow(shape: Shape): Modifier = if (LocalFidyoLook.current.dark) {
    this
} else {
    dropShadow(shape, Shadow(radius = 16.dp, color = ShadowColor, offset = DpOffset(0.dp, 5.dp)))
}

private val ShadowColor = Color(0x14403AA0)

@Composable
fun FidyoCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(21.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth().softShadow(shape),
    ) {
        Column(content = content)
    }
}

/** De gekleurde kaart van de download die nu loopt. */
@Composable
fun ActiveCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val look = LocalFidyoLook.current
    val shape = RoundedCornerShape(24.dp)
    CompositionLocalProvider(LocalContentColor provides look.onActive) {
        Column(
            modifier.fillMaxWidth().softShadow(shape).background(Brush.linearGradient(look.active), shape),
            content = content,
        )
    }
}

/** Voortgangsbalk op [ActiveCard]. */
@Composable
fun ActiveTrack(fraction: Float?, modifier: Modifier = Modifier) {
    val color = LocalFidyoLook.current.onActive
    ProgressTrack(fraction, modifier, height = 10.dp, color = color, track = color.copy(alpha = 0.28f))
}

/** Toont de thumbnail, of een icoon als die ontbreekt of niet meer te laden is. */
@Composable
fun Thumbnail(
    url: String?,
    format: MediaFormat,
    radius: Dp,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (format == MediaFormat.MP3) R.drawable.ic_audio else R.drawable.ic_video),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** Voortgangsbalk; zonder [fraction] beweegt er een segment door de balk. */
@Composable
fun ProgressTrack(
    fraction: Float?,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    val start: Float
    val length: Float
    if (fraction != null) {
        start = 0f
        length = animateFloatAsState(fraction, tween(180), label = "voortgang").value
    } else {
        length = SEGMENT
        start = if (ValueAnimator.areAnimatorsEnabled()) movingSegment() else (1 - SEGMENT) / 2
    }
    Canvas(
        modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(height / 2))
            .then(if (fraction != null) Modifier.progressSemantics(fraction) else Modifier.progressSemantics()),
    ) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        if (length > 0) {
            drawRoundRect(
                color,
                topLeft = Offset(start * size.width, 0f),
                size = Size((length * size.width).coerceAtLeast(size.height), size.height),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
private fun movingSegment(): Float {
    val position by rememberInfiniteTransition(label = "bezig").animateFloat(
        initialValue = -SEGMENT,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "segment",
    )
    return position
}

private const val SEGMENT = 0.35f

/** Laat nieuwe inhoud kort opkomen; bij uitgeschakelde animaties staat alles er direct. */
@Composable
fun Modifier.appear(durationMs: Int): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(durationMs)) }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1 - progress.value) * 8.dp.toPx()
    }
}
