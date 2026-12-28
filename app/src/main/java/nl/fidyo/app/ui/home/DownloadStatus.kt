package nl.fidyo.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.FidyoCard
import nl.fidyo.app.ui.components.ProgressTrack
import nl.fidyo.app.ui.components.appear
import nl.fidyo.app.ui.downloads.DownloadActions
import nl.fidyo.app.ui.formatBytes
import nl.fidyo.app.ui.formatDuration
import nl.fidyo.app.ui.labelRes
import nl.fidyo.app.ui.optionsText
import nl.fidyo.app.ui.theme.FidyoType

/** Volgt de download op de plek waar je hem startte, tot en met het opgeslagen bestand. */
@Composable
internal fun DownloadStatusView(
    started: Preview.Started,
    active: ActiveDownload?,
    updating: Boolean,
    largeText: Boolean,
    actions: DownloadActions,
    modifier: Modifier = Modifier,
) {
    val download = started.download
    Column(modifier.fillMaxWidth()) {
        VideoSummary(
            started.info,
            download?.format ?: MediaFormat.MP4,
            sideBySide = started.info.isPortrait && !largeText,
            // De status hoort zonder scrollen in beeld te blijven.
            titleLines = 2,
        )
        val status = download?.status?.takeUnless { it == DownloadStatus.QUEUED || it == DownloadStatus.RUNNING }
        key(status) {
            when (status) {
                DownloadStatus.DONE -> DoneCard(download, largeText, actions, Modifier.appear(220))
                DownloadStatus.FAILED -> ErrorCard(
                    download.error ?: FidyoError.UNKNOWN,
                    updating,
                    onRetry = { actions.retry(download) },
                    onUpdate = { actions.update(download) },
                    title = R.string.download_failed,
                    modifier = Modifier.appear(180),
                )
                DownloadStatus.CANCELLED -> CancelledCard(download, actions, Modifier.appear(180))
                else -> BusyCard(download, active, actions)
            }
        }
        FidyoButton(
            stringResource(R.string.home_title),
            actions.new,
            Modifier.fillMaxWidth().padding(top = 14.dp),
            kind = ButtonKind.OUTLINED,
            icon = R.drawable.ic_add,
            minHeight = 52.dp,
        )
        if (status == null) {
            Text(
                stringResource(R.string.download_continues),
                style = FidyoType.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun BusyCard(download: DownloadEntity?, active: ActiveDownload?, actions: DownloadActions) {
    val colors = MaterialTheme.colorScheme
    val resources = LocalResources.current
    val waiting = download?.status == DownloadStatus.QUEUED && active != null && active.id != download.id
    // De nieuwe status komt net iets later binnen dan het einde van de voortgang; houd zolang de laatste stand vast.
    var last by remember(download?.status) { mutableStateOf<DownloadProgress?>(null) }
    val progress = active?.takeIf { it.id == download?.id }?.progress ?: last
    SideEffect { last = progress }
    val fraction = progress?.fraction
    FidyoCard {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp)) {
            Row(Modifier.heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(if (waiting) R.string.section_queue else (progress?.stage ?: Stage.PREPARING).labelRes),
                    style = FidyoType.settingsSection,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                )
                if (fraction != null) {
                    Text(
                        stringResource(R.string.progress_percent, (fraction * 100).roundToInt()),
                        style = FidyoType.statusTitle,
                        color = colors.primary,
                    )
                }
            }
            if (waiting) {
                Text(
                    stringResource(R.string.queue_explanation),
                    style = FidyoType.detail,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            } else {
                ProgressTrack(fraction, Modifier.padding(top = 10.dp, bottom = 10.dp), height = 10.dp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val speed = progress?.bytesPerSecond
                    Text(
                        if (speed != null) {
                            resources.getString(R.string.progress_speed, formatBytes(speed))
                        } else {
                            download?.let { resources.optionsText(it.options) }.orEmpty()
                        },
                        style = FidyoType.choice,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        progress?.etaSeconds
                            ?.let { resources.getString(R.string.progress_eta_label, formatDuration(it)) }.orEmpty(),
                        style = FidyoType.choice,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            FidyoButton(
                stringResource(R.string.cancel),
                { download?.let(actions.cancel) },
                Modifier.align(Alignment.CenterHorizontally).padding(top = 2.dp),
                kind = ButtonKind.TEXT,
                enabled = download != null,
                minHeight = 48.dp,
                style = FidyoType.cardTitle,
            )
        }
    }
}

@Composable
private fun DoneCard(download: DownloadEntity, largeText: Boolean, actions: DownloadActions, modifier: Modifier) {
    FidyoCard(modifier) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Outcome(
                R.drawable.ic_check,
                MaterialTheme.colorScheme.tertiary,
                MaterialTheme.colorScheme.onTertiary,
                stringResource(R.string.download_done),
                listOfNotNull(
                    stringResource(if (download.format == MediaFormat.MP4) R.string.saved_video else R.string.saved_audio),
                    download.fileSize?.let(::formatBytes),
                ).joinToString(" · "),
            )
            val open = @Composable { button: Modifier ->
                FidyoButton(
                    stringResource(R.string.open), { actions.open(download) }, button,
                    icon = R.drawable.ic_open, minHeight = 52.dp,
                )
            }
            val share = @Composable { button: Modifier ->
                FidyoButton(
                    stringResource(R.string.share), { actions.share(download) }, button,
                    kind = ButtonKind.TONAL, icon = R.drawable.ic_share, minHeight = 52.dp,
                )
            }
            if (largeText) {
                open(Modifier.fillMaxWidth())
                share(Modifier.fillMaxWidth())
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    open(Modifier.weight(1f))
                    share(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CancelledCard(download: DownloadEntity, actions: DownloadActions, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    FidyoCard(modifier) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Outcome(
                R.drawable.ic_close,
                colors.surfaceVariant,
                colors.onSurfaceVariant,
                stringResource(R.string.status_cancelled),
                stringResource(R.string.cancelled_explanation),
            )
            FidyoButton(
                stringResource(R.string.retry),
                { actions.retry(download) },
                Modifier.fillMaxWidth(),
                kind = ButtonKind.TONAL,
                icon = R.drawable.ic_retry,
                minHeight = 52.dp,
            )
        }
    }
}

@Composable
private fun Outcome(icon: Int, container: Color, content: Color, title: String, detail: String) {
    Row(
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).background(container, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(24.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = FidyoType.title, color = MaterialTheme.colorScheme.onSurface)
            Text(detail, style = FidyoType.hint, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
