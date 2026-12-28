package nl.fidyo.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import nl.fidyo.app.R
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.ui.messageRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceRow(
    label: String,
    options: List<T>,
    selected: T,
    optionText: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(optionText(option)) },
                )
            }
        }
    }
}

/** Toont de thumbnail, of een icoon als die ontbreekt of niet meer te laden is. */
@Composable
fun Thumbnail(url: String?, format: MediaFormat, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (format == MediaFormat.MP3) R.drawable.ic_audio else R.drawable.ic_video),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(28.dp),
        )
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun ErrorCard(error: FidyoError, updating: Boolean, onRetry: () -> Unit, onUpdate: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Warning, contentDescription = null)
                Text(stringResource(error.messageRes))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (error.suggestsUpdate) {
                    Button(onClick = onUpdate, enabled = !updating) {
                        Text(stringResource(if (updating) R.string.ytdlp_updating else R.string.ytdlp_update))
                    }
                }
                if (error !in linkErrors) {
                    OutlinedButton(onClick = onRetry, enabled = !updating) { Text(stringResource(R.string.retry)) }
                }
            }
        }
    }
}

/** Opnieuw proberen heeft geen zin zolang de link zelf niet klopt. */
private val linkErrors = setOf(FidyoError.INVALID_LINK, FidyoError.UNSUPPORTED_SITE, FidyoError.NOT_A_SINGLE_VIDEO)
