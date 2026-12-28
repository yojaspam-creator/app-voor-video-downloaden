package nl.fidyo.app.ui.home

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.fidyo.app.R
import nl.fidyo.app.core.AudioBitrate
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.Platform
import nl.fidyo.app.core.VideoQuality
import nl.fidyo.app.ui.components.ChoiceRow
import nl.fidyo.app.ui.components.ErrorCard
import nl.fidyo.app.ui.components.Thumbnail
import nl.fidyo.app.ui.formatDuration
import nl.fidyo.app.ui.qualityText

@Composable
fun HomeRoute(viewModel: HomeViewModel, onMessage: (Int) -> Unit, onQueued: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val updating by viewModel.updating.collectAsStateWithLifecycle()
    val context = LocalContext.current

    fun download() {
        val queued = state.preview is Preview.Ready
        viewModel.download()
        if (queued && viewModel.state.value.preview is Preview.Empty) onQueued()
    }

    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        // Zonder meldingen werkt downloaden ook; ontbrekende opslagtoestemming meldt de app zelf.
        download()
    }

    HomeScreen(
        state = state,
        updating = updating,
        onTextChange = viewModel::setText,
        onPaste = {
            val text = context.clipboardText()
            if (text.isNullOrBlank()) onMessage(R.string.clipboard_empty) else viewModel.open(text)
        },
        onLoad = viewModel::load,
        onUpdate = viewModel::updateAndRetry,
        onOptionsChange = viewModel::setOptions,
        onDownload = {
            val missing = context.missingPermissions()
            if (missing.isEmpty()) download() else permissions.launch(missing)
        },
    )
}

@Composable
fun HomeScreen(
    state: HomeState,
    updating: Boolean,
    onTextChange: (String) -> Unit,
    onPaste: () -> Unit,
    onLoad: () -> Unit,
    onUpdate: () -> Unit,
    onOptionsChange: (DownloadOptions) -> Unit,
    onDownload: () -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    fun load() {
        keyboard?.hide()
        onLoad()
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedTextField(
            value = state.text,
            onValueChange = onTextChange,
            label = { Text(stringResource(R.string.link_label)) },
            placeholder = { Text(stringResource(R.string.link_placeholder)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { load() }),
            trailingIcon = {
                if (state.text.isNotEmpty()) {
                    IconButton(onClick = { onTextChange("") }) {
                        Icon(Icons.Default.Clear, stringResource(R.string.clear))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onPaste, modifier = Modifier.weight(1f)) {
                Icon(painterResource(R.drawable.ic_paste), null, Modifier.size(18.dp))
                Text(stringResource(R.string.paste), Modifier.padding(start = 8.dp))
            }
            Button(onClick = ::load, enabled = state.text.isNotBlank(), modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.search))
            }
        }
        when (val preview = state.preview) {
            Preview.Empty -> Text(
                stringResource(R.string.home_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            is Preview.Loading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CircularProgressIndicator(Modifier.size(28.dp))
                Text(stringResource(if (preview.updating) R.string.loading_update else R.string.loading_info))
            }
            is Preview.Failed -> ErrorCard(preview.error, updating, onRetry = onLoad, onUpdate = onUpdate)
            is Preview.Ready -> ReadyPreview(preview, state.options, onOptionsChange, onDownload)
        }
    }
}

@Composable
private fun ReadyPreview(
    preview: Preview.Ready,
    options: DownloadOptions,
    onOptionsChange: (DownloadOptions) -> Unit,
    onDownload: () -> Unit,
) {
    val resources = LocalResources.current
    val info = preview.info
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Thumbnail(info.thumbnailUrl, options.format, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                info.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            val details = listOfNotNull(info.uploader, info.durationSeconds?.let { formatDuration(it.toLong()) })
            if (details.isNotEmpty()) {
                Text(details.joinToString(" · "), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        ChoiceRow(
            label = stringResource(R.string.format),
            options = MediaFormat.entries,
            selected = options.format,
            optionText = { stringResource(if (it == MediaFormat.MP4) R.string.format_mp4 else R.string.format_mp3) },
            onSelect = { onOptionsChange(options.copy(format = it)) },
        )
        when (options.format) {
            MediaFormat.MP4 -> Column {
                ChoiceRow(
                    label = stringResource(R.string.quality),
                    options = info.usefulQualities(),
                    selected = options.videoQuality,
                    optionText = { resources.qualityText(it) },
                    onSelect = { onOptionsChange(options.copy(videoQuality = it)) },
                )
                Text(
                    stringResource(
                        when {
                            options.videoQuality == VideoQuality.BEST -> R.string.quality_hint_best
                            preview.platform == Platform.TIKTOK -> R.string.quality_hint_h264_tiktok
                            else -> R.string.quality_hint_h264
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MediaFormat.MP3 -> ChoiceRow(
                label = stringResource(R.string.quality),
                options = AudioBitrate.entries,
                selected = options.audioBitrate,
                optionText = { stringResource(R.string.bitrate_kbps, it.kbps) },
                onSelect = { onOptionsChange(options.copy(audioBitrate = it)) },
            )
        }
        Button(onClick = onDownload, modifier = Modifier.fillMaxWidth()) {
            Icon(painterResource(R.drawable.ic_download), null, Modifier.size(18.dp))
            Text(stringResource(R.string.download), Modifier.padding(start = 8.dp))
        }
    }
}

private fun Context.clipboardText(): String? =
    getSystemService(ClipboardManager::class.java).primaryClip
        ?.takeIf { it.itemCount > 0 }
        ?.getItemAt(0)
        ?.coerceToText(this)
        ?.toString()

private fun Context.missingPermissions(): Array<String> = buildList {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
}.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }.toTypedArray()
