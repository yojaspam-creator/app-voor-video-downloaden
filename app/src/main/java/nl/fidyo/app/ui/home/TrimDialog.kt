package nl.fidyo.app.ui.home

import androidx.compose.foundation.layout.Arrangement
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
import nl.fidyo.app.ui.formatDuration
import nl.fidyo.app.ui.theme.FidyoType

/** Kies het stuk met de schuif, of typ de tijden als het precies moet. */
@Composable
internal fun TrimDialog(
    duration: Int,
    trim: Trim?,
    onChange: (Trim?) -> Unit,
    onDismiss: () -> Unit,
    streams: PreviewStreams? = null,
) {
    var start by rememberSaveable { mutableStateOf(formatDuration((trim?.start ?: 0).toLong())) }
    var end by rememberSaveable { mutableStateOf(formatDuration((trim?.end ?: duration).toLong())) }
    val chosen = Trim.of(Trim.parseTime(start), Trim.parseTime(end), duration)
    val colors = MaterialTheme.colorScheme
    val sliderLabel = stringResource(R.string.trim_slider)

    FidyoDialog(onDismiss, Alignment.Start) {
        Text(
            stringResource(R.string.trim),
            style = FidyoType.title,
            color = colors.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        if (streams != null) Preview(streams, chosen)
        RangeSlider(
            value = (chosen?.start ?: 0).toFloat()..(chosen?.end ?: duration).toFloat(),
            onValueChange = {
                start = formatDuration(it.start.roundToInt().toLong())
                end = formatDuration(it.endInclusive.roundToInt().toLong())
            },
            valueRange = 0f..duration.toFloat(),
            modifier = Modifier.padding(vertical = 8.dp).semantics { contentDescription = sliderLabel },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TimeField(R.string.trim_from, start, chosen == null, Modifier.weight(1f)) { start = it }
            TimeField(R.string.trim_to, end, chosen == null, Modifier.weight(1f)) { end = it }
        }
        Text(
            if (chosen != null) {
                stringResource(R.string.trim_length, formatDuration(chosen.seconds.toLong()))
            } else {
                stringResource(R.string.trim_invalid, formatDuration(duration.toLong()))
            },
            style = FidyoType.hint,
            color = if (chosen != null) colors.onSurfaceVariant else colors.error,
            modifier = Modifier.padding(top = 10.dp, bottom = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        FidyoButton(
            stringResource(R.string.trim_apply),
            { onChange(chosen?.takeUnless { it.start == 0 && it.end == duration }) },
            Modifier.fillMaxWidth(),
            enabled = chosen != null,
            minHeight = 52.dp,
        )
        FidyoButton(
            stringResource(R.string.trim_all),
            { onChange(null) },
            Modifier.fillMaxWidth().padding(top = 6.dp),
            kind = ButtonKind.TEXT,
            minHeight = 48.dp,
            style = FidyoType.cardTitle,
        )
    }
}

/** De speler stopt zodra het venster sluit of de app naar de achtergrond gaat. */
@Composable
private fun Preview(streams: PreviewStreams, chosen: Trim?) {
    val context = LocalContext.current
    val player = remember(streams) { ClipPlayer(context, streams) }
    DisposableEffect(player) { onDispose(player::release) }
    LifecycleStartEffect(player) { onStopOrDispose { if (player.playing) player.toggle() } }
    LaunchedEffect(player, chosen) {
        // Tijdens het schuiven niet bij elke stap opnieuw laden.
        delay(150)
        chosen?.let(player::select)
    }
    ClipPreview(player, Modifier.padding(top = 12.dp))
}

@Composable
private fun TimeField(label: Int, value: String, isError: Boolean, modifier: Modifier, onChange: (String) -> Unit) =
    OutlinedTextField(
        value,
        onChange,
        modifier,
        textStyle = FidyoType.input,
        label = { Text(stringResource(label), style = FidyoType.label) },
        isError = isError,
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
