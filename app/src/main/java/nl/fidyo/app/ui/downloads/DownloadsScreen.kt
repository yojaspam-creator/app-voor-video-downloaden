package nl.fidyo.app.ui.downloads

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import nl.fidyo.app.R
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.Stage
import nl.fidyo.app.data.DownloadEntity
import nl.fidyo.app.data.DownloadStatus
import nl.fidyo.app.download.ActiveDownload
import nl.fidyo.app.ui.components.ButtonKind
import nl.fidyo.app.ui.components.EmptyIllustration
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.FidyoCard
import nl.fidyo.app.ui.components.IconAction
import nl.fidyo.app.ui.components.MaxContentWidth
import nl.fidyo.app.ui.components.PagePadding
import nl.fidyo.app.ui.components.ProgressTrack
import nl.fidyo.app.ui.components.ScreenHeader
import nl.fidyo.app.ui.components.Thumbnail
import nl.fidyo.app.ui.formatBytes
import nl.fidyo.app.ui.formatDuration
import nl.fidyo.app.ui.labelRes
import nl.fidyo.app.ui.messageRes
import nl.fidyo.app.ui.optionsText
import nl.fidyo.app.ui.theme.FidyoType

data class DownloadActions(
    val open: (DownloadEntity) -> Unit = {},
    val share: (DownloadEntity) -> Unit = {},
    val cancel: (DownloadEntity) -> Unit = {},
    val retry: (DownloadEntity) -> Unit = {},
    val update: (DownloadEntity) -> Unit = {},
    val delete: (DownloadEntity) -> Unit = {},
    val new: () -> Unit = {},
)

@Composable
fun DownloadsRoute(viewModel: DownloadsViewModel, padding: PaddingValues, onMessage: (Int) -> Unit, onNew: () -> Unit) {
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
            padding = padding,
            actions = DownloadActions(
                open = { item -> viewModel.withFile(item, onMessage) { context.openFile(it, item, onMessage) } },
                share = { item -> viewModel.withFile(item, onMessage) { context.shareFile(it, item) } },
                cancel = { viewModel.cancel(it) },
                retry = { viewModel.retry(it) },
                update = { viewModel.updateAndRetry(it, onMessage) },
                // Zonder bestand valt er niets te kiezen.
                delete = { if (it.fileUri == null) viewModel.remove(it, false, onMessage) else toDelete = it },
                new = onNew,
            ),
        )
    }

    toDelete?.let { download ->
        fun remove(deleteFile: Boolean) {
            viewModel.remove(download, deleteFile, onMessage)
            toDelete = null
        }
        DeleteDialog(
            title = download.title,
            onDeleteFile = { remove(true) },
            onDeleteEntry = { remove(false) },
            onDismiss = { toDelete = null },
        )
    }
}

@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    active: ActiveDownload?,
    updating: Boolean,
    padding: PaddingValues,
    actions: DownloadActions,
) {
    Column(Modifier.fillMaxSize().padding(padding), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenHeader(stringResource(R.string.tab_downloads), Modifier.widthIn(max = MaxContentWidth))
        if (downloads.isEmpty()) {
            EmptyList(actions.new)
            return@Column
        }
        // De wachtrij staat in volgorde van uitvoering, de geschiedenis met de nieuwste bovenaan.
        val (unfinished, history) = downloads.partition { it.isActive }
        val (running, queued) = unfinished.sortedBy { it.createdAt }.partition { it.status == DownloadStatus.RUNNING }
        LazyColumn(
            Modifier.widthIn(max = MaxContentWidth).fillMaxSize(),
            contentPadding = PaddingValues(start = PagePadding, end = PagePadding, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            section(R.string.section_active, running, first = true) {
                RunningCard(it, active?.takeIf { active -> active.id == it.id }?.progress, actions)
            }
            section(R.string.section_queue, queued, first = running.isEmpty()) { QueuedCard(it, actions) }
            section(R.string.section_history, history, first = unfinished.isEmpty()) {
                HistoryCard(it, updating, actions)
            }
        }
    }
}

private fun LazyListScope.section(
    title: Int,
    downloads: List<DownloadEntity>,
    first: Boolean,
    card: @Composable (DownloadEntity) -> Unit,
) {
    if (downloads.isEmpty()) return
    item(key = title) {
        Text(
            stringResource(title),
            style = FidyoType.section,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = if (first) 0.dp else 12.dp).semantics { heading() },
        )
    }
    items(downloads, key = { it.id }) { card(it) }
}

@Composable
private fun EmptyList(onNew: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(PagePadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyIllustration(Modifier.padding(top = 48.dp, bottom = 40.dp))
        Text(
            stringResource(R.string.downloads_empty_title),
            style = FidyoType.emptyTitle,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.downloads_empty),
            style = FidyoType.body,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp, bottom = 38.dp).widthIn(max = 230.dp),
        )
        FidyoButton(
            stringResource(R.string.home_title),
            onNew,
            Modifier.widthIn(min = 252.dp),
            icon = R.drawable.ic_add,
        )
    }
}

@Composable
private fun RunningCard(download: DownloadEntity, progress: DownloadProgress?, actions: DownloadActions) {
    val resources = LocalResources.current
    val stage = progress?.stage ?: Stage.PREPARING
    val fraction = progress?.fraction
    FidyoCard {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 15.dp, bottom = 16.dp)) {
            // Het geluid van een video is een tweede bestand; zonder uitleg lijkt de balk opnieuw te beginnen.
            val secondFile = download.format == MediaFormat.MP4 && stage == Stage.AUDIO && fraction != null
            CardHeader(download, extra = if (secondFile) stringResource(R.string.stage_audio) else null) {
                CancelAction(download, actions)
            }
            ProgressTrack(fraction, Modifier.padding(top = 18.dp, bottom = 12.dp))
            if (fraction == null) {
                Text(
                    stringResource(stage.labelRes),
                    style = FidyoType.choice,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.progress_percent, (fraction * 100).roundToInt()),
                        style = FidyoType.percentage,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    listOf(
                        progress.bytesPerSecond?.let {
                            resources.getString(R.string.progress_speed, formatBytes(it))
                        },
                        progress.etaSeconds?.let {
                            resources.getString(R.string.progress_eta_label, formatDuration(it))
                        },
                    ).forEach {
                        Text(it.orEmpty(), style = FidyoType.choice, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuedCard(download: DownloadEntity, actions: DownloadActions) = FidyoCard {
    Box(Modifier.padding(horizontal = 14.dp, vertical = 16.dp)) {
        CardHeader(download) { CancelAction(download, actions) }
    }
}

@Composable
private fun CancelAction(download: DownloadEntity, actions: DownloadActions) = IconAction(
    R.drawable.ic_close,
    stringResource(R.string.cancel_download, download.title),
    onClick = { actions.cancel(download) },
)

@Composable
private fun DeleteAction(download: DownloadEntity, actions: DownloadActions) = IconAction(
    R.drawable.ic_delete,
    stringResource(R.string.delete_download, download.title),
    onClick = { actions.delete(download) },
)

@Composable
private fun HistoryCard(download: DownloadEntity, updating: Boolean, actions: DownloadActions) = FidyoCard {
    val done = download.status == DownloadStatus.DONE
    Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 4.dp)) {
        CardHeader(download) { if (!done) DeleteAction(download, actions) }
        when (download.status) {
            DownloadStatus.FAILED -> Status(
                R.drawable.ic_error,
                R.string.status_failed,
                MaterialTheme.colorScheme.error,
                explanation = stringResource(download.error.messageRes),
            )
            DownloadStatus.CANCELLED -> Status(
                R.drawable.ic_cancelled,
                R.string.status_cancelled,
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> Unit
        }
        HorizontalDivider(Modifier.padding(top = 12.dp, bottom = 4.dp))
        if (done) {
            Row(Modifier.offset(x = ActionOffset), verticalAlignment = Alignment.CenterVertically) {
                CardAction(R.drawable.ic_open, R.string.open, Modifier.offset(x = -ActionOffset)) { actions.open(download) }
                Spacer(Modifier.weight(1f))
                IconAction(
                    R.drawable.ic_share,
                    stringResource(R.string.share_download, download.title),
                    onClick = { actions.share(download) },
                    modifier = Modifier.padding(end = 8.dp),
                )
                DeleteAction(download, actions)
            }
        } else {
            FlowRow {
                CardAction(R.drawable.ic_retry, R.string.retry, enabled = !updating) { actions.retry(download) }
                val outdated = (download.error ?: FidyoError.UNKNOWN).suggestsUpdate
                if (download.status == DownloadStatus.FAILED && outdated) {
                    val label = if (updating) R.string.ytdlp_updating else R.string.ytdlp_update
                    CardAction(R.drawable.ic_update, label, enabled = !updating) { actions.update(download) }
                }
            }
        }
    }
}

@Composable
private fun CardHeader(download: DownloadEntity, extra: String? = null, action: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Thumbnail(download.thumbnailUrl, download.format, 12.dp, Modifier.size(width = 72.dp, height = 56.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                download.title,
                style = FidyoType.cardTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(
                    LocalResources.current.optionsText(download.options),
                    download.fileSize?.let(::formatBytes),
                    extra,
                ).joinToString(" · "),
                style = FidyoType.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Het tikvlak is groter dan het icoon; zo staat het icoon zelf op de kantlijn.
        Box(Modifier.offset(x = ActionOffset)) { action() }
    }
}

private val ActionOffset = 9.dp

@Composable
private fun Status(icon: Int, label: Int, color: Color, explanation: String? = null) {
    Column(
        Modifier.padding(start = 2.dp, end = 2.dp, top = 14.dp).semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Text(stringResource(label), style = FidyoType.smallButton, color = color)
        }
        if (explanation != null) {
            Text(explanation, style = FidyoType.detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CardAction(
    icon: Int,
    label: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) = FidyoButton(
    stringResource(label),
    onClick,
    modifier,
    kind = ButtonKind.TEXT,
    icon = icon,
    enabled = enabled,
    minHeight = 48.dp,
    radius = 14.dp,
    contentPadding = PaddingValues(horizontal = 10.dp),
    style = FidyoType.cardTitle,
)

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
