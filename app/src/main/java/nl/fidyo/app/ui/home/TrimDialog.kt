package nl.fidyo.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import nl.fidyo.app.R
import nl.fidyo.app.core.PreviewStreams
import nl.fidyo.app.core.Trim
import nl.fidyo.app.ui.components.ButtonKind
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.FidyoDialog
import nl.fidyo.app.ui.components.IconAction
import nl.fidyo.app.ui.formatTime
import nl.fidyo.app.ui.theme.FidyoType

private const val STEP_MS = 100

/** Zoek het stuk op tijdens het afspelen, met de schuif, of tot op een tiende met de knoppen en tijden. */
@Composable
internal fun TrimDialog(
    durationMs: Int,
    trim: Trim?,
    onChange: (Trim?) -> Unit,
    onDismiss: () -> Unit,
    streams: PreviewStreams? = null,
) {
    var start by rememberSaveable { mutableStateOf(formatTime(trim?.startMs ?: 0)) }
    var end by rememberSaveable { mutableStateOf(formatTime(trim?.endMs ?: durationMs)) }
    val chosen = Trim.of(Trim.parseTime(start), Trim.parseTime(end), durationMs)
    val from = chosen?.startMs ?: 0
    val to = chosen?.endMs ?: durationMs
    // Het moment dat het voorbeeld laat zien nadat een grens is verschoven.
    var shown by remember { mutableStateOf(from) }
    val colors = MaterialTheme.colorScheme
    val sliderLabel = stringResource(R.string.trim_slider)

    fun moveStart(time: Int, show: Boolean = true) {
        start = formatTime(time.coerceIn(0, durationMs - Trim.MINIMUM_MS))
        if (show) shown = Trim.parseTime(start) ?: shown
    }

    fun moveEnd(time: Int, show: Boolean = true) {
        end = formatTime(time.coerceIn(Trim.MINIMUM_MS, durationMs))
        if (show) shown = Trim.parseTime(end) ?: shown
    }

    FidyoDialog(onDismiss, Alignment.Start) {
        Text(
            stringResource(R.string.trim),
            style = FidyoType.title,
            color = colors.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        val player = streams?.let { rememberClipPlayer(it, shown) }
        if (player != null && !player.failed) {
            ClipPreview(player, Modifier.padding(top = 12.dp))
            FrameStrip(streams.video, durationMs, from..to, player.positionMs, player::seek, Modifier.padding(top = 10.dp))
        } else if (player != null) {
            Text(
                stringResource(R.string.preview_failed),
                style = FidyoType.hint,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
        RangeSlider(
            value = from.toFloat()..to.toFloat(),
            onValueChange = {
                val newStart = it.start.toStep()
                val newEnd = it.endInclusive.toStep()
                if (newStart != from) moveStart(newStart) else if (newEnd != to) moveEnd(newEnd)
            },
            valueRange = 0f..durationMs.toFloat(),
            modifier = Modifier.padding(vertical = 2.dp).semantics { contentDescription = sliderLabel },
        )
        if (player != null && !player.failed) {
            Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Ligt het nieuwe begin na het einde, of andersom, dan schuift de andere grens naar de rand.
                HereButton(R.string.trim_start_here, Modifier.weight(1f)) {
                    val now = player.positionMs.toFloat().toStep()
                    moveStart(now, show = false)
                    if (now > to - Trim.MINIMUM_MS) moveEnd(durationMs, show = false)
                }
                HereButton(R.string.trim_end_here, Modifier.weight(1f)) {
                    val now = player.positionMs.toFloat().toStep()
                    moveEnd(now, show = false)
                    if (now < from + Trim.MINIMUM_MS) moveStart(0, show = false)
                    player.pause()
                }
            }
        }
        TimeRow(R.string.trim_from, start, chosen == null, { start = it }) { moveStart((Trim.parseTime(start) ?: from) + it) }
        TimeRow(R.string.trim_to, end, chosen == null, { end = it }) { moveEnd((Trim.parseTime(end) ?: to) + it) }
        Row(Modifier.padding(top = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (chosen != null) {
                    stringResource(R.string.trim_length, formatTime(chosen.lengthMs))
                } else {
                    stringResource(R.string.trim_invalid, formatTime(durationMs))
                },
                style = FidyoType.hint,
                color = if (chosen != null) colors.onSurfaceVariant else colors.error,
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (player != null && !player.failed && chosen != null) {
                FidyoButton(
                    stringResource(R.string.trim_play),
                    { player.play(chosen) },
                    kind = ButtonKind.TEXT,
                    icon = R.drawable.ic_play,
                    minHeight = 44.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    style = FidyoType.smallButton,
                )
            }
        }
        FidyoButton(
            stringResource(R.string.trim_apply),
            { onChange(chosen?.takeUnless { it.startMs == 0 && it.endMs == durationMs }) },
            Modifier.fillMaxWidth(),
            enabled = chosen != null,
            minHeight = 52.dp,
        )
        FidyoButton(
            stringResource(R.string.trim_all),
            { onChange(null) },
            Modifier.fillMaxWidth().padding(top = 4.dp),
            kind = ButtonKind.TEXT,
            minHeight = 48.dp,
            style = FidyoType.cardTitle,
        )
    }
}

private fun Float.toStep() = (this / STEP_MS).roundToInt() * STEP_MS

/** De speler stopt zodra het venster sluit of de app naar de achtergrond gaat. */
@Composable
private fun rememberClipPlayer(streams: PreviewStreams, shownMs: Int): ClipPlayer {
    val context = LocalContext.current
    val player = remember(streams) { ClipPlayer(context, streams) }
    DisposableEffect(player) { onDispose(player::release) }
    LifecycleStartEffect(player) { onStopOrDispose { player.pause() } }
    LaunchedEffect(player, shownMs) {
        // Tijdens het schuiven niet bij elke stap opnieuw laden.
        delay(150)
        player.seek(shownMs)
    }
    return player
}

@Composable
private fun HereButton(label: Int, modifier: Modifier, onClick: () -> Unit) = FidyoButton(
    stringResource(label),
    onClick,
    modifier,
    kind = ButtonKind.TONAL,
    minHeight = 44.dp,
    radius = 14.dp,
    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    style = FidyoType.smallButton,
)

@Composable
private fun TimeRow(label: Int, value: String, isError: Boolean, onChange: (String) -> Unit, onStep: (Int) -> Unit) {
    val name = stringResource(label)
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        IconAction(R.drawable.ic_minus, stringResource(R.string.trim_earlier, name), { onStep(-STEP_MS) })
        OutlinedTextField(
            value,
            onChange,
            Modifier.weight(1f),
            textStyle = FidyoType.input,
            label = { Text(name, style = FidyoType.label) },
            isError = isError,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        IconAction(R.drawable.ic_add, stringResource(R.string.trim_later, name), { onStep(STEP_MS) })
    }
}
