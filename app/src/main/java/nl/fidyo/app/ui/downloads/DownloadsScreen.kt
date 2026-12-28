package nl.fidyo.app.ui.downloads

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.fidyo.app.R
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.data.DownloadEntity
import nl.fidyo.app.data.DownloadStatus
import nl.fidyo.app.download.ActiveDownload
import nl.fidyo.app.ui.components.Thumbnail
import nl.fidyo.app.ui.formatBytes
import nl.fidyo.app.ui.messageRes
import nl.fidyo.app.ui.optionsText
import nl.fidyo.app.ui.progressText

data class DownloadActions(
    val open: (DownloadEntity) -> Unit = {},
    val share: (DownloadEntity) -> Unit = {},
    val cancel: (DownloadEntity) -> Unit = {},
    val retry: (DownloadEntity) -> Unit = {},
    val update: (DownloadEntity) -> Unit = {},
    val delete: (DownloadEntity) -> Unit = {},
)

@Composable
fun DownloadsRoute(viewModel: DownloadsViewModel, onMessage: (Int) -> Unit) {
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val active by viewModel.active.collectAsStateWithLifecycle()
    val updating by viewModel.updating.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var toDelete by remember { mutableStateOf<DownloadEntity?>(null) }

    downloads?.let { list ->
        DownloadsScreen(
            downloads = list,
            active = active,
            updating = updating,
            actions = DownloadActions(
                open = { item -> viewModel.withFile(item, onMessage) { context.openFile(it, item, onMessage) } },
                share = { item -> viewModel.withFile(item, onMessage) { context.shareFile(it, item) } },
                cancel = { viewModel.cancel(it) },
                retry = { viewModel.retry(it) },
                update = { viewModel.updateAndRetry(it, onMessage) },
                // Zonder bestand valt er niets te kiezen.
                delete = { if (it.fileUri == null) viewModel.remove(it, false, onMessage) else toDelete = it },
            ),
        )
    }

    toDelete?.let { download ->
        fun remove(deleteFile: Boolean) {
            viewModel.remove(download, deleteFile, onMessage)
            toDelete = null
        }
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_message)) },
            confirmButton = {
                TextButton(onClick = { remove(true) }) { Text(stringResource(R.string.delete_file)) }
            },
            dismissButton = {
                TextButton(onClick = { remove(false) }) { Text(stringResource(R.string.delete_entry)) }
            },
        )
    }
}

@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    active: ActiveDownload?,
    updating: Boolean,
    actions: DownloadActions,
) {
    if (downloads.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.downloads_empty),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    // De wachtrij staat in volgorde van uitvoering, de geschiedenis met de nieuwste bovenaan.
    val (current, history) = downloads.partition { it.isActive }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        section(R.string.section_active, current.sortedBy { it.createdAt }, active, updating, actions)
        section(R.string.section_history, history, active, updating, actions)
    }
}

private fun LazyListScope.section(
    title: Int,
    downloads: List<DownloadEntity>,
    active: ActiveDownload?,
    updating: Boolean,
    actions: DownloadActions,
) {
    if (downloads.isEmpty()) return
    item(key = title) { Text(stringResource(title), style = MaterialTheme.typography.titleSmall) }
    items(downloads, key = { it.id }) { download ->
        DownloadCard(download, active?.takeIf { it.id == download.id }?.progress, updating, actions)
    }
}

@Composable
private fun DownloadCard(
    download: DownloadEntity,
    progress: DownloadProgress?,
    updating: Boolean,
    actions: DownloadActions,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Thumbnail(download.thumbnailUrl, download.format, Modifier.size(width = 96.dp, height = 64.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        download.title,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val details = listOfNotNull(
                        LocalResources.current.optionsText(download.options),
                        download.fileSize?.let(::formatBytes),
                    )
                    Text(
                        details.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            StatusLine(download, progress)
            Actions(download, updating, actions)
        }
    }
}

@Composable
private fun StatusLine(download: DownloadEntity, progress: DownloadProgress?) {
    when (download.status) {
        DownloadStatus.RUNNING -> {
            val fraction = progress?.fraction
            if (fraction != null) {
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            Text(
                progress?.let { LocalResources.current.progressText(it) } ?: stringResource(R.string.stage_preparing),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        DownloadStatus.QUEUED -> Text(
            stringResource(R.string.status_queued),
            style = MaterialTheme.typography.bodySmall,
        )
        DownloadStatus.CANCELLED -> Text(
            stringResource(R.string.status_cancelled),
            style = MaterialTheme.typography.bodySmall,
        )
        DownloadStatus.FAILED -> Text(
            stringResource(download.error.messageRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
        DownloadStatus.DONE -> Unit
    }
}

@Composable
private fun Actions(download: DownloadEntity, updating: Boolean, actions: DownloadActions) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, Alignment.CenterVertically) {
        if (download.status == DownloadStatus.FAILED && (download.error ?: FidyoError.UNKNOWN).suggestsUpdate) {
            TextButton(onClick = { actions.update(download) }, enabled = !updating) {
                Text(stringResource(if (updating) R.string.ytdlp_updating else R.string.ytdlp_update))
            }
        }
        when (download.status) {
            DownloadStatus.QUEUED, DownloadStatus.RUNNING ->
                Action(Icons.Default.Close, R.string.cancel) { actions.cancel(download) }
            DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                Action(Icons.Default.Refresh, R.string.retry) { actions.retry(download) }
                Action(Icons.Default.Delete, R.string.delete) { actions.delete(download) }
            }
            DownloadStatus.DONE -> {
                Action(Icons.Default.PlayArrow, R.string.open) { actions.open(download) }
                Action(Icons.Default.Share, R.string.share) { actions.share(download) }
                Action(Icons.Default.Delete, R.string.delete) { actions.delete(download) }
            }
        }
    }
}

@Composable
private fun Action(icon: ImageVector, description: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(icon, stringResource(description)) }
}

private fun Context.openFile(uri: Uri, download: DownloadEntity, onMessage: (Int) -> Unit) {
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, download.format.mimeType)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onMessage(R.string.no_app)
    }
}

private fun Context.shareFile(uri: Uri, download: DownloadEntity) {
    val intent = Intent(Intent.ACTION_SEND)
        .setType(download.format.mimeType)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    startActivity(Intent.createChooser(intent, download.title))
}
