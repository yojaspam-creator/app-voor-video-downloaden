package nl.fidyo.app.ui.home

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.fidyo.app.R
import nl.fidyo.app.core.AudioBitrate
import nl.fidyo.app.core.AudioTags
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.LinkParser
import nl.fidyo.app.core.LinkResult
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.MediaInfo
import nl.fidyo.app.core.Platform
import nl.fidyo.app.core.PreviewStreams
import nl.fidyo.app.core.Trim
import nl.fidyo.app.core.VideoQuality
import nl.fidyo.app.core.estimatedSize
import nl.fidyo.app.download.ActiveDownload
import nl.fidyo.app.ui.bitrateText
import nl.fidyo.app.ui.components.ButtonKind
import nl.fidyo.app.ui.components.ChoiceGroup
import nl.fidyo.app.ui.components.DownloadIllustration
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.FormatChoice
import nl.fidyo.app.ui.components.Logo
import nl.fidyo.app.ui.components.Mark
import nl.fidyo.app.ui.components.MaxContentWidth
import nl.fidyo.app.ui.components.PagePadding
import nl.fidyo.app.ui.components.ProgressTrack
import nl.fidyo.app.ui.components.Thumbnail
import nl.fidyo.app.ui.components.appear
import nl.fidyo.app.ui.downloads.DownloadActions
import nl.fidyo.app.ui.downloads.DownloadsViewModel
import nl.fidyo.app.ui.downloads.actions
import nl.fidyo.app.ui.formatBytes
import nl.fidyo.app.ui.formatDuration
import nl.fidyo.app.ui.messageRes
import nl.fidyo.app.ui.missingPermissions
import nl.fidyo.app.ui.qualityText
import nl.fidyo.app.ui.theme.DurationBackground
import nl.fidyo.app.ui.theme.DurationText
import nl.fidyo.app.ui.theme.FidyoType
import nl.fidyo.app.ui.trimText

data class HomeActions(
    val changeText: (String) -> Unit = {},
    val paste: () -> Unit = {},
    val load: () -> Unit = {},
    val update: () -> Unit = {},
    val changeOptions: (DownloadOptions) -> Unit = {},
    val download: () -> Unit = {},
    val openPlaylist: () -> Unit = {},
    val toggleItem: (Int) -> Unit = {},
    val selectAll: (Boolean) -> Unit = {},
    val copyCover: suspend (Uri) -> String? = { null },
)

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    downloads: DownloadsViewModel,
    padding: PaddingValues,
    onMessage: (Int) -> Unit,
    onShowDownloads: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val updating by viewModel.updating.collectAsStateWithLifecycle()
    val active by downloads.active.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        // Zonder meldingen werkt downloaden ook; ontbrekende opslagtoestemming meldt de app zelf.
        if (viewModel.download()) onShowDownloads()
    }
    BackHandler(enabled = state.preview is Preview.Started, onBack = viewModel::startNew)

    HomeScreen(
        state = state,
        updating = updating,
        padding = padding,
        actions = HomeActions(
            changeText = viewModel::setText,
            paste = { if (!viewModel.paste(context.clipboardText())) onMessage(R.string.clipboard_no_link) },
            load = viewModel::load,
            update = { viewModel.updateAndRetry(onMessage) },
            changeOptions = viewModel::setOptions,
            download = {
                val missing = context.missingPermissions()
                if (missing.isNotEmpty()) permissions.launch(missing) else if (viewModel.download()) onShowDownloads()
            },
            openPlaylist = viewModel::openPlaylist,
            toggleItem = { viewModel.toggleItem(it) },
            selectAll = { viewModel.selectAll(it) },
            copyCover = viewModel::copyCover,
        ),
        active = active,
        downloadActions = downloads.actions(context, onMessage, onNew = viewModel::startNew),
    )
}

@Composable
fun HomeScreen(
    state: HomeState,
    updating: Boolean,
    padding: PaddingValues,
    actions: HomeActions,
    active: List<ActiveDownload> = emptyList(),
    downloadActions: DownloadActions = DownloadActions(),
) {
    val preview = state.preview
    val linkError = (preview as? Preview.Failed)?.error?.takeIf { it.isLinkError }
    val atStart = preview is Preview.Empty || linkError != null
    val focus = LocalFocusManager.current
    val scroll = rememberScrollState()
    fun load() {
        focus.clearFocus()
        actions.load()
    }
    LaunchedEffect(preview::class) { scroll.scrollTo(0) }

    BoxWithConstraints(
        Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Bij grote letters, een laag scherm of een open toetsenbord krijgt de bediening de ruimte.
        val largeText = LocalDensity.current.fontScale >= LARGE_TEXT || maxWidth < 320.dp
        val showIllustration = !largeText && maxHeight >= 540.dp

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (preview is Preview.Several) {
                CollectionView(preview.collection, state.selected, state.options, actions) {
                    Row(horizontalArrangement = Arrangement.spacedBy(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Mark()
                        LinkField(
                            text = state.text,
                            onTextChange = actions.changeText,
                            onSubmit = ::load,
                            readOnly = false,
                            isError = false,
                            errorText = null,
                            style = LinkFieldStyle.COMPACT,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                CollectionBar(state.selected.size, actions.download)
                return@BoxWithConstraints
            }
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(scroll)
                    .widthIn(max = MaxContentWidth)
                    .padding(start = PagePadding, end = PagePadding, top = 14.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val compact = preview is Preview.Ready
                if (!compact) Logo()
                when {
                    atStart -> StartHeader(showIllustration)
                    preview is Preview.Loading -> LoadingHeader(preview.updating, showIllustration)
                    preview is Preview.Failed -> Title(R.string.home_title, top = 45.dp, bottom = 27.dp, style = FidyoType.statusTitle)
                    preview is Preview.Started -> Spacer(Modifier.height(18.dp))
                }
                if (preview is Preview.Started) {
                    DownloadStatusView(preview, active, updating, largeText, downloadActions)
                    return@Column
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (compact) Mark()
                    val canPaste = atStart && state.text.isEmpty()
                    LinkField(
                        text = state.text,
                        onTextChange = actions.changeText,
                        onSubmit = ::load,
                        readOnly = preview is Preview.Loading,
                        isError = preview is Preview.Failed,
                        errorText = linkError?.let { stringResource(it.messageRes) },
                        style = when {
                            compact -> LinkFieldStyle.COMPACT
                            canPaste && !largeText -> LinkFieldStyle.START
                            else -> LinkFieldStyle.FIELD
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        if (canPaste) {
                            FidyoButton(
                                stringResource(R.string.paste),
                                actions.paste,
                                Modifier.fillMaxWidth().padding(top = 12.dp),
                                icon = R.drawable.ic_paste,
                                minHeight = 58.dp,
                                radius = 16.dp,
                            )
                        }
                    }
                }
                when {
                    atStart -> StartActions(state.text, largeText, ::load)
                    preview is Preview.Failed -> ErrorCard(
                        preview.error,
                        updating,
                        onRetry = ::load,
                        onUpdate = actions.update,
                        modifier = Modifier.padding(top = 22.dp).appear(180),
                    )
                    preview is Preview.Ready -> ReadyPreview(
                        preview,
                        state.options,
                        largeText,
                        actions,
                        Modifier.padding(top = 16.dp).appear(220),
                    )
                }
            }
            if (preview is Preview.Ready) DownloadBar(preview.info, state.options, largeText, actions.download)
        }
    }
}

@Composable
private fun Title(text: Int, top: Dp, bottom: Dp, style: TextStyle = FidyoType.screenTitle) = Text(
    stringResource(text),
    style = style,
    color = MaterialTheme.colorScheme.onBackground,
    textAlign = TextAlign.Center,
    modifier = Modifier.padding(top = top, bottom = bottom).semantics { heading() },
)

@Composable
private fun Explanation(text: Int, modifier: Modifier = Modifier) = Text(
    stringResource(text),
    style = FidyoType.body,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
    modifier = modifier,
)

@Composable
private fun StartHeader(showIllustration: Boolean) {
    AnimatedVisibility(showIllustration) {
        DownloadIllustration(Modifier.padding(top = 20.dp).size(width = 220.dp, height = 163.dp))
    }
    Title(R.string.home_title, top = if (showIllustration) 2.dp else 28.dp, bottom = 9.dp)
    Explanation(R.string.home_hint, Modifier.padding(bottom = 22.dp).widthIn(max = 260.dp))
}

@Composable
private fun LoadingHeader(updating: Boolean, showIllustration: Boolean) {
    if (showIllustration) {
        DownloadIllustration(Modifier.padding(top = 66.dp).size(width = 208.dp, height = 154.dp))
    }
    Column(
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Title(
            R.string.loading_info,
            top = if (showIllustration) 5.dp else 44.dp,
            bottom = 16.dp,
            style = FidyoType.statusTitle,
        )
        Explanation(if (updating) R.string.loading_update else R.string.loading_formats)
    }
    ProgressTrack(
        fraction = null,
        height = 6.dp,
        modifier = Modifier.padding(top = 24.dp, bottom = 46.dp).widthIn(max = 252.dp),
    )
}

@Composable
private fun StartActions(text: String, largeText: Boolean, onLoad: () -> Unit) {
    val usable = remember(text) { LinkParser.parse(text) is LinkResult.Valid }
    FidyoButton(
        stringResource(R.string.search),
        onLoad,
        Modifier.fillMaxWidth().padding(top = 14.dp),
        icon = if (text.isEmpty()) null else R.drawable.ic_forward,
        trailingIcon = if (largeText || text.isNotEmpty()) null else R.drawable.ic_forward,
        enabled = usable,
    )
    Row(
        Modifier.fillMaxWidth().padding(start = 22.dp, end = 11.dp, top = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.ic_share),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Text(
            stringResource(R.string.share_tip),
            style = FidyoType.detail,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(max = if (largeText) Dp.Unspecified else 225.dp),
        )
    }
}

@Composable
internal fun ErrorCard(
    error: FidyoError,
    updating: Boolean,
    onRetry: () -> Unit,
    onUpdate: () -> Unit,
    modifier: Modifier = Modifier,
    title: Int = R.string.loading_failed,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Column(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_error), contentDescription = null, Modifier.size(24.dp))
                    val permission = error == FidyoError.STORAGE_PERMISSION
                    Text(
                        stringResource(if (permission) R.string.permission_needed else title),
                        style = FidyoType.title,
                    )
                }
                Text(stringResource(error.messageRes), style = FidyoType.body)
            }
            Spacer(Modifier.height(20.dp))
            if (error.suggestsUpdate) {
                FidyoButton(
                    stringResource(if (updating) R.string.ytdlp_updating else R.string.ytdlp_update),
                    onUpdate,
                    Modifier.fillMaxWidth(),
                    icon = R.drawable.ic_update,
                    enabled = !updating,
                    minHeight = 52.dp,
                )
                Spacer(Modifier.height(12.dp))
            }
            FidyoButton(
                stringResource(R.string.retry),
                onRetry,
                Modifier.fillMaxWidth(),
                kind = if (error.suggestsUpdate) ButtonKind.OUTLINED else ButtonKind.PRIMARY,
                icon = R.drawable.ic_retry,
                enabled = !updating,
                minHeight = 52.dp,
            )
        }
    }
}

@Composable
private fun ReadyPreview(
    preview: Preview.Ready,
    options: DownloadOptions,
    largeText: Boolean,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val onOptionsChange = actions.changeOptions
    Column(modifier.fillMaxWidth()) {
        VideoSummary(preview.info, options.format, sideBySide = preview.info.isPortrait && !largeText) {
            // Zonder bekende duur, of bij een video van een seconde, valt er niets te knippen.
            val duration = preview.info.durationSeconds
            if (duration != null && duration > 1) {
                TrimButton(duration, options.trim, preview.info) { onOptionsChange(options.copy(trim = it)) }
            }
        }
        FormatChoice(options.format, onSelect = { onOptionsChange(options.copy(format = it)) })
        Crossfade(options.format, Modifier.padding(top = 14.dp), tween(180), label = "kwaliteit") { format ->
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                QualityChoice(format, preview.info, options, onOptionsChange)
                if (format == MediaFormat.MP3) {
                    TagButton(preview.info, options.tags, actions.copyCover) { onOptionsChange(options.copy(tags = it)) }
                } else {
                    Text(
                        stringResource(
                            when {
                                // Boven 1080p levert YouTube geen H.264; niet elk toestel speelt dat af.
                                options.videoQuality == VideoQuality.BEST && (preview.info.heights.firstOrNull() ?: 0) > 1080 ->
                                    R.string.quality_hint_above_1080
                                options.videoQuality == VideoQuality.BEST -> R.string.quality_hint_best
                                preview.platform == Platform.TIKTOK -> R.string.quality_hint_h264_tiktok
                                else -> R.string.quality_hint_h264
                            },
                        ),
                        style = FidyoType.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (remember(preview.url) { LinkParser.playlistOf(preview.url) } != null) {
            FidyoButton(
                stringResource(R.string.collection_open),
                actions.openPlaylist,
                Modifier.fillMaxWidth().padding(top = 10.dp),
                kind = ButtonKind.TEXT,
                icon = R.drawable.ic_list,
                minHeight = 48.dp,
                style = FidyoType.cardTitle,
            )
        }
    }
}

@Composable
private fun TagButton(info: MediaInfo, tags: AudioTags?, copyCover: suspend (Uri) -> String?, onChange: (AudioTags?) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    FidyoButton(
        tags?.run { listOf(artist, title).filter { it.isNotEmpty() }.joinToString(" – ") } ?: stringResource(R.string.tags),
        { open = true },
        Modifier.fillMaxWidth(),
        kind = ButtonKind.TONAL,
        icon = if (tags == null) R.drawable.ic_edit else R.drawable.ic_check,
        minHeight = 48.dp,
        radius = 16.dp,
        style = FidyoType.smallButton,
    )
    if (open) {
        TagDialog(
            info,
            tags,
            copyCover,
            onChange = {
                open = false
                onChange(it)
            },
            onDismiss = { open = false },
        )
    }
}

@Composable
private fun TrimButton(duration: Int, trim: Trim?, info: MediaInfo, onChange: (Trim?) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    FidyoButton(
        trim?.let(::trimText) ?: stringResource(R.string.trim),
        { open = true },
        kind = if (trim == null) ButtonKind.TONAL else ButtonKind.PRIMARY,
        icon = R.drawable.ic_cut,
        minHeight = 40.dp,
        radius = 13.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        style = FidyoType.smallButton,
    )
    if (open) {
        TrimDialog(
            duration * 1000,
            trim,
            onChange = {
                open = false
                onChange(it)
            },
            onDismiss = { open = false },
            streams = remember(info) { PreviewStreams.of(info.formats) },
        )
    }
}

/** Blijft in beeld, ook als de keuzes erboven niet op het scherm passen. */
@Composable
private fun DownloadBar(info: MediaInfo, options: DownloadOptions, largeText: Boolean, onDownload: () -> Unit) {
    val size = remember(info, options) { info.estimatedSize(options) }
    val sizeText = size?.let { stringResource(R.string.approximate_size, formatBytes(it)) }
    // Bij grote letters past de grootte niet naast de tekst.
    FidyoButton(
        listOfNotNull(stringResource(R.string.download), sizeText.takeIf { largeText }).joinToString(" "),
        onDownload,
        Modifier.widthIn(max = MaxContentWidth).fillMaxWidth()
            .padding(start = PagePadding, end = PagePadding, top = 8.dp, bottom = 10.dp),
        icon = R.drawable.ic_download,
        detail = sizeText.takeUnless { largeText },
    )
}

@Composable
private fun QualityChoice(
    format: MediaFormat,
    info: MediaInfo,
    options: DownloadOptions,
    onOptionsChange: (DownloadOptions) -> Unit,
) {
    val resources = LocalResources.current
    when (format) {
        MediaFormat.MP4 -> ChoiceGroup(
            label = stringResource(R.string.quality),
            options = info.usefulQualities(),
            selected = options.videoQuality,
            optionText = { resources.qualityText(it) },
            onSelect = { onOptionsChange(options.copy(videoQuality = it)) },
        )
        MediaFormat.MP3 -> ChoiceGroup(
            label = stringResource(R.string.quality),
            options = AudioBitrate.entries,
            selected = options.audioBitrate,
            optionText = { resources.bitrateText(it) },
            onSelect = { onOptionsChange(options.copy(audioBitrate = it)) },
        )
        MediaFormat.JPG -> Unit
    }
}

/** Liggende video's boven de titel, staande ernaast. */
@Composable
internal fun VideoSummary(
    info: MediaInfo,
    format: MediaFormat,
    sideBySide: Boolean,
    titleLines: Int = MAX_TITLE_LINES,
    action: @Composable () -> Unit = {},
) {
    if (sideBySide) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Cover(info, format, 18.dp, Modifier.size(width = 130.dp, height = 231.dp))
            Column(Modifier.weight(1f).padding(top = 5.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VideoTexts(info, FidyoType.smallSection, MAX_TITLE_LINES)
                action()
            }
        }
    } else {
        val size = if (info.isPortrait) {
            Modifier.size(width = 126.dp, height = 224.dp)
        } else {
            Modifier.widen(8.dp).fillMaxWidth().aspectRatio(16f / 9f)
        }
        Cover(info, format, 22.dp, size)
        val texts = @Composable { modifier: Modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                VideoTexts(info, FidyoType.title, titleLines)
            }
        }
        if (LocalDensity.current.fontScale >= LARGE_TEXT) {
            Column(Modifier.padding(top = 10.dp, bottom = 12.dp)) {
                texts(Modifier)
                action()
            }
        } else {
            Row(
                Modifier.padding(top = 10.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                texts(Modifier.weight(1f))
                action()
            }
        }
    }
}

@Composable
private fun VideoTexts(info: MediaInfo, titleStyle: TextStyle, titleLines: Int) {
    Text(
        info.title,
        style = titleStyle,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = titleLines,
        overflow = TextOverflow.Ellipsis,
    )
    if (info.uploader != null) {
        Text(info.uploader, style = FidyoType.detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Cover(info: MediaInfo, format: MediaFormat, radius: Dp, modifier: Modifier) {
    Box(modifier) {
        // Liggende en vierkante beelden blijven heel; staande vullen het smalle vlak.
        val scale = if (info.isPortrait) ContentScale.Crop else ContentScale.Fit
        Thumbnail(info.thumbnailUrl, format, radius, Modifier.fillMaxSize(), scale)
        if (info.durationSeconds != null) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .background(DurationBackground, RoundedCornerShape(7.dp))
                    .defaultMinSize(minWidth = 48.dp, minHeight = 22.dp)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    formatDuration(info.durationSeconds.toLong()).padStart(5, '0'),
                    style = FidyoType.label,
                    color = DurationText,
                )
            }
        }
    }
}

/** Het beeld steekt aan beide kanten iets uit buiten de tekst eronder. */
private fun Modifier.widen(extra: Dp) = layout { measurable, constraints ->
    val outset = extra.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = 2 * outset))
    layout(placeable.width - 2 * outset, placeable.height) { placeable.place(-outset, 0) }
}

private const val LARGE_TEXT = 1.3f

/** Bij TikTok en Instagram is de titel soms een heel bijschrift; Downloaden moet bereikbaar blijven. */
private const val MAX_TITLE_LINES = 7

private fun Context.clipboardText(): String =
    getSystemService(ClipboardManager::class.java).primaryClip
        ?.takeIf { it.itemCount > 0 }
        ?.getItemAt(0)
        ?.coerceToText(this)
        ?.toString()
        .orEmpty()
