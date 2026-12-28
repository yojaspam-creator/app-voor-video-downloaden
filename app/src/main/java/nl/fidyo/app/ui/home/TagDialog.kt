package nl.fidyo.app.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import nl.fidyo.app.R
import nl.fidyo.app.core.AudioTags
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.MediaInfo
import nl.fidyo.app.ui.components.ButtonKind
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.FidyoDialog
import nl.fidyo.app.ui.components.Thumbnail
import nl.fidyo.app.ui.theme.FidyoType

/** "Artiest - Titel" is bij muziek gebruikelijk; de gebruiker ziet het voorstel en kan het aanpassen. */
internal fun suggestedTags(info: MediaInfo): AudioTags {
    val artist = info.title.substringBefore(" - ", "").trim()
    val title = info.title.substringAfter(" - ").trim()
    return if (artist.isEmpty() || title.isEmpty()) {
        AudioTags(info.title, info.uploader.orEmpty())
    } else {
        AudioTags(title, artist)
    }
}

@Composable
internal fun TagDialog(
    info: MediaInfo,
    tags: AudioTags?,
    copyCover: suspend (Uri) -> String?,
    onChange: (AudioTags?) -> Unit,
    onDismiss: () -> Unit,
) {
    val initial = tags ?: suggestedTags(info)
    var title by rememberSaveable { mutableStateOf(initial.title) }
    var artist by rememberSaveable { mutableStateOf(initial.artist) }
    var cover by rememberSaveable { mutableStateOf(initial.cover) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { image ->
        if (image != null) {
            scope.launch {
                val copy = copyCover(image)
                failed = copy == null
                if (copy != null) cover = copy
            }
        }
    }
    val colors = MaterialTheme.colorScheme

    FidyoDialog(onDismiss, Alignment.Start) {
        Text(
            stringResource(R.string.tags_title),
            style = FidyoType.title,
            color = colors.onSurface,
            modifier = Modifier.semantics { heading() }.padding(bottom = 10.dp),
        )
        TagField(R.string.tags_name, title) { title = it }
        TagField(R.string.tags_artist, artist) { artist = it }
        Text(
            stringResource(R.string.tags_cover),
            style = FidyoType.cardTitle,
            color = colors.onSurface,
            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            val own = cover?.takeIf { it.isNotEmpty() }
            Thumbnail(
                if (cover == "") null else own?.let { "file://$it" } ?: info.thumbnailUrl,
                MediaFormat.MP3,
                14.dp,
                Modifier.size(104.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CoverButton(R.string.tags_cover_video, cover == null) { cover = null }
                CoverButton(R.string.tags_cover_own, own != null) {
                    picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                }
                CoverButton(R.string.tags_cover_none, cover == "") { cover = "" }
            }
        }
        if (failed) {
            Text(
                stringResource(R.string.tags_cover_failed),
                style = FidyoType.hint,
                color = colors.error,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        FidyoButton(
            stringResource(R.string.tags_apply),
            { onChange(AudioTags(title.trim(), artist.trim(), cover)) },
            Modifier.fillMaxWidth().padding(top = 18.dp),
            enabled = title.isNotBlank(),
            minHeight = 52.dp,
        )
        FidyoButton(
            stringResource(R.string.tags_reset),
            { onChange(null) },
            Modifier.fillMaxWidth().padding(top = 4.dp),
            kind = ButtonKind.TEXT,
            minHeight = 48.dp,
            style = FidyoType.smallButton,
        )
    }
}

@Composable
private fun TagField(label: Int, value: String, onChange: (String) -> Unit) = OutlinedTextField(
    value,
    onChange,
    Modifier.fillMaxWidth().padding(vertical = 3.dp),
    textStyle = FidyoType.input,
    label = { Text(stringResource(label), style = FidyoType.label) },
    singleLine = true,
    shape = RoundedCornerShape(14.dp),
    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
)

@Composable
private fun CoverButton(label: Int, selected: Boolean, onClick: () -> Unit) = FidyoButton(
    stringResource(label),
    onClick,
    Modifier.fillMaxWidth().semantics { this.selected = selected },
    kind = if (selected) ButtonKind.TONAL else ButtonKind.TEXT,
    icon = if (selected) R.drawable.ic_check else null,
    minHeight = 44.dp,
    radius = 13.dp,
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
    style = FidyoType.smallButton,
)
