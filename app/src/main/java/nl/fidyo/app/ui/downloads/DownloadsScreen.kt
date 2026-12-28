package nl.fidyo.app.ui.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import nl.fidyo.app.ui.components.ActiveCard
import nl.fidyo.app.ui.components.ActiveTrack
import nl.fidyo.app.ui.components.ButtonKind
import nl.fidyo.app.ui.components.EmptyIllustration
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.FidyoCard
import nl.fidyo.app.ui.components.IconAction
import nl.fidyo.app.ui.components.MaxContentWidth
import nl.fidyo.app.ui.components.PagePadding
import nl.fidyo.app.ui.components.ScreenHeader
import nl.fidyo.app.ui.components.SectionTitle
import nl.fidyo.app.ui.components.Thumbnail
import nl.fidyo.app.ui.formatBytes
import nl.fidyo.app.ui.formatDuration
import nl.fidyo.app.ui.labelRes
import nl.fidyo.app.ui.messageRes
import nl.fidyo.app.ui.optionsText
import nl.fidyo.app.ui.theme.DurationBackground
import nl.fidyo.app.ui.theme.DurationText
import nl.fidyo.app.ui.theme.FidyoType
import nl.fidyo.app.ui.theme.LocalFidyoLook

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
            actions = viewModel.actions(context, onMessage, onNew).copy(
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
    active: List<ActiveDownload>,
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
            contentPadding = PaddingValues(start = CardMargin, end = CardMargin, bottom = 24.dp),
        ) {
            itemsIndexed(running, key = { _, download -> download.id }) { index, download ->
                RunningCard(
                    download,
                    active.firstOrNull { it.id == download.id }?.progress,
                    actions,
                    Modifier.padding(top = if (index == 0) 0.dp else 12.dp),
                )
            }
            title(R.string.section_queue, queued, first = running.isEmpty(), icon = R.drawable.ic_queue)
            items(queued, key = { it.id }) { QueuedCard(it, actions, Modifier.padding(top = 12.dp)) }
            title(R.string.section_history, history, first = unfinished.isEmpty())
            itemsIndexed(history, key = { _, download -> download.id }) { index, download ->
                if (download.status != DownloadStatus.DONE) {
                    UnsuccessfulCard(download, updating, actions, Modifier.padding(top = 12.dp))
                } else {
                    // Gelukte downloads die op elkaar volgen, vormen samen één kaart.
                    DoneRow(
                        download,
                        first = history.getOrNull(index - 1)?.status != DownloadStatus.DONE,
                        last = history.getOrNull(index + 1)?.status != DownloadStatus.DONE,
                        actions = actions,
                    )
                }
            }
        }
    }
}

private val CardMargin = 16.dp

private fun LazyListScope.title(text: Int, downloads: List<DownloadEntity>, first: Boolean, icon: Int? = null) {
    if (downloads.isEmpty()) return
    item(key = text) {
        SectionTitle(stringResource(text), Modifier.padding(start = 4.dp, top = if (first) 0.dp else 24.dp), icon)
    }
}

@Composable
private fun EmptyList(onNew: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(PagePadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyIllustration(Modifier.padding(top = 44.dp, bottom = 38.dp))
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
private fun RunningCard(
    download: DownloadEntity,
    progress: DownloadProgress?,
    actions: DownloadActions,
    modifier: Modifier,
) {
    val resources = LocalResources.current
    val stage = progress?.stage ?: Stage.PREPARING
    val fraction = progress?.fraction
    val content = LocalFidyoLook.current.onActive
    ActiveCard(modifier) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 5.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.background(Color.Black.copy(alpha = 0.22f), RoundedCornerShape(13.dp))
                        .padding(start = 9.dp, end = 13.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_download), contentDescription = null, Modifier.size(14.dp))
                    Text(stringResource(R.string.section_active), style = FidyoType.hint)
                }
                Spacer(Modifier.weight(1f))
                CancelAction(download, actions, Modifier.offset(x = 13.dp), content)
            }
            // Het geluid van een video is een tweede bestand; zonder uitleg lijkt de balk opnieuw te beginnen.
            val secondFile = download.format == MediaFormat.MP4 && stage == Stage.AUDIO && fraction != null
            CardHeader(download, extra = if (secondFile) stringResource(R.string.stage_audio) else null, detailColor = content)
            ActiveTrack(fraction, Modifier.padding(top = 15.dp, bottom = 9.dp))
            if (fraction == null) {
                Text(stringResource(stage.labelRes), style = FidyoType.choice)
            } else {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.progress_percent, (fraction * 100).roundToInt()),
                        style = FidyoType.percentage,
                    )
                    listOf(
                        progress.bytesPerSecond?.let {
                            resources.getString(R.string.progress_speed, formatBytes(it))
                        },
                        progress.etaSeconds?.let {
                            resources.getString(R.string.progress_eta_label, formatDuration(it))
                        },
                    ).forEach { Text(it.orEmpty(), style = FidyoType.choice) }
                }
            }
        }
    }
}

@Composable
private fun QueuedCard(download: DownloadEntity, actions: DownloadActions, modifier: Modifier) =
    FidyoCard(modifier, RoundedCornerShape(20.dp)) {
        CardHeader(download, Modifier.padding(12.dp)) { CancelAction(download, actions) }
    }

@Composable
private fun DoneRow(download: DownloadEntity, first: Boolean, last: Boolean, actions: DownloadActions) {
    val top = if (first) 20.dp else 0.dp
    val bottom = if (last) 20.dp else 0.dp
    FidyoCard(
        Modifier.padding(top = if (first) 12.dp else 0.dp).withoutShadowBetween(first, last),
        RoundedCornerShape(top, top, bottom, bottom),
    ) {
        CardHeader(
            download,
            Modifier.clickable(onClickLabel = stringResource(R.string.open)) { actions.open(download) }
                .padding(horizontal = 12.dp, vertical = 14.dp),
            playable = download.format != MediaFormat.JPG,
        ) { FileMenu(download, actions) }
        if (!last) {
            HorizontalDivider(Modifier.padding(start = 117.dp, end = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** De schaduw hoort alleen om de hele kaart, niet tussen de regels. */
private fun Modifier.withoutShadowBetween(first: Boolean, last: Boolean) = drawWithContent {
    val room = 32.dp.toPx()
    clipRect(
        left = -room,
        top = if (first) -room else 0f,
        right = size.width + room,
        bottom = if (last) size.height + room else size.height,
    ) { this@drawWithContent.drawContent() }
}

@Composable
private fun FileMenu(download: DownloadEntity, actions: DownloadActions) {
    var open by remember { mutableStateOf(false) }
    IconAction(R.drawable.ic_menu, stringResource(R.string.file_actions, download.title), onClick = { open = true })
    DropdownMenu(
        expanded = open,
        onDismissRequest = { open = false },
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        for ((icon, label, action) in listOf(
            Triple(R.drawable.ic_share, R.string.share, actions.share),
            Triple(R.drawable.ic_delete, R.string.delete, actions.delete),
        )) {
            DropdownMenuItem(
                text = { Text(stringResource(label), style = FidyoType.cardTitle) },
                leadingIcon = { Icon(painterResource(icon), contentDescription = null, Modifier.size(20.dp)) },
                onClick = {
                    open = false
                    action(download)
                },
            )
        }
    }
}

@Composable
private fun CancelAction(
    download: DownloadEntity,
    actions: DownloadActions,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) = IconAction(
    R.drawable.ic_close,
    stringResource(R.string.cancel_download, download.title),
    onClick = { actions.cancel(download) },
    modifier = modifier,
    tint = tint,
)

@Composable
private fun DeleteAction(download: DownloadEntity, actions: DownloadActions) = IconAction(
    R.drawable.ic_delete,
    stringResource(R.string.delete_download, download.title),
    onClick = { actions.delete(download) },
)

/** Mislukt of geannuleerd: er is geen bestand, dus alleen opnieuw proberen en verwijderen. */
@Composable
private fun UnsuccessfulCard(download: DownloadEntity, updating: Boolean, actions: DownloadActions, modifier: Modifier) {
    val failed = download.status == DownloadStatus.FAILED
    val colors = MaterialTheme.colorScheme
    FidyoCard(modifier, RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp)) {
            CardHeader(download) { DeleteAction(download, actions) }
            if (failed) {
                Status(R.drawable.ic_error, R.string.status_failed, colors.error, stringResource(download.error.messageRes))
            } else {
                Status(R.drawable.ic_cancelled, R.string.status_cancelled, colors.onSurfaceVariant)
            }
            FlowRow {
                CardAction(R.drawable.ic_retry, R.string.retry, enabled = !updating) { actions.retry(download) }
                if (failed && (download.error ?: FidyoError.UNKNOWN).suggestsUpdate) {
                    val label = if (updating) R.string.ytdlp_updating else R.string.ytdlp_update
                    CardAction(R.drawable.ic_update, label, enabled = !updating) { actions.update(download) }
                }
            }
        }
    }
}

@Composable
private fun CardHeader(
    download: DownloadEntity,
    modifier: Modifier = Modifier,
    extra: String? = null,
    detailColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    playable: Boolean = false,
    action: @Composable () -> Unit = {},
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(contentAlignment = Alignment.Center) {
            // Bij grote letters krijgt de titel meer ruimte.
            val width = if (LocalDensity.current.fontScale > 1.3f) 64.dp else 92.dp
            Thumbnail(download.thumbnailUrl, download.format, 13.dp, Modifier.size(width, 58.dp))
            if (playable) {
                Icon(
                    painterResource(R.drawable.ic_play),
                    contentDescription = null,
                    tint = DurationText,
                    modifier = Modifier.size(30.dp).background(DurationBackground.copy(alpha = 0.85f), CircleShape)
                        .padding(8.dp),
                )
            }
        }
        Column(Modifier.weight(1f).padding(start = 13.dp, end = 2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(download.title, style = FidyoType.cardTitle, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(
                    LocalResources.current.optionsText(download.options),
                    download.fileSize?.let(::formatBytes),
                    extra,
                ).joinToString(" · "),
                style = FidyoType.hint,
                color = detailColor,
            )
        }
        // Het tikvlak is groter dan het icoon; zo staat het icoon zelf op de kantlijn.
        Box(Modifier.width(48.dp - ActionOffset).wrapContentWidth(Alignment.Start, unbounded = true)) { action() }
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
