package nl.fidyo.app.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.fidyo.app.BuildConfig
import nl.fidyo.app.R
import nl.fidyo.app.core.AudioBitrate
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.VideoQuality
import nl.fidyo.app.data.Settings
import nl.fidyo.app.data.ThemeMode
import nl.fidyo.app.ui.components.ButtonKind
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.MaxContentWidth
import nl.fidyo.app.ui.components.PagePadding
import nl.fidyo.app.ui.components.ProgressTrack
import nl.fidyo.app.ui.components.ScreenHeader
import nl.fidyo.app.ui.labelRes
import nl.fidyo.app.ui.qualityText
import nl.fidyo.app.ui.theme.FidyoType

data class SettingsActions(
    val defaults: (DownloadOptions) -> Unit = {},
    val mobileData: (Boolean) -> Unit = {},
    val theme: (ThemeMode) -> Unit = {},
    val dynamicColor: (Boolean) -> Unit = {},
    val update: () -> Unit = {},
)

@Composable
fun SettingsRoute(viewModel: SettingsViewModel, padding: PaddingValues, onMessage: (Int) -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updating by viewModel.updating.collectAsStateWithLifecycle()
    val updateFailed by viewModel.updateFailed.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = settings,
        updating = updating,
        updateFailed = updateFailed,
        padding = padding,
        actions = SettingsActions(
            defaults = { viewModel.setDefaults(it) },
            mobileData = { viewModel.setMobileData(it) },
            theme = { viewModel.setTheme(it) },
            dynamicColor = { viewModel.setDynamicColor(it) },
            update = { viewModel.update(onMessage) },
        ),
    )
}

@Composable
fun SettingsScreen(
    settings: Settings,
    updating: Boolean,
    updateFailed: Boolean,
    padding: PaddingValues,
    actions: SettingsActions,
) {
    Column(
        Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ScreenHeader(stringResource(R.string.tab_settings), Modifier.widthIn(max = MaxContentWidth))
        Column(
            Modifier.widthIn(max = MaxContentWidth).padding(horizontal = PagePadding),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Downloading(settings, actions)
            Appearance(settings, actions)
            About(settings.ytDlpVersion, updating, updateFailed, actions.update)
            Footer()
        }
    }
}

@Composable
private fun Downloading(settings: Settings, actions: SettingsActions) {
    val resources = LocalResources.current
    val defaults = settings.defaults
    SettingGroup(R.string.settings_defaults) {
        ChoiceRow(
            R.drawable.ic_format,
            R.string.format,
            MediaFormat.entries,
            defaults.format,
            text = { stringResource(it.labelRes) },
            explanation = { null },
            onSelect = { actions.defaults(defaults.copy(format = it)) },
        )
        RowDivider()
        ChoiceRow(
            R.drawable.ic_video,
            R.string.settings_video_quality,
            VideoQuality.entries,
            defaults.videoQuality,
            text = { resources.qualityText(it) },
            explanation = { it.explanationRes },
            onSelect = { actions.defaults(defaults.copy(videoQuality = it)) },
        )
        RowDivider()
        ChoiceRow(
            R.drawable.ic_audio,
            R.string.settings_audio_quality,
            AudioBitrate.entries.reversed(),
            defaults.audioBitrate,
            text = { stringResource(R.string.bitrate_kbps, it.kbps) },
            explanation = { it.explanationRes },
            onSelect = { actions.defaults(defaults.copy(audioBitrate = it)) },
        )
        RowDivider()
        SwitchRow(
            R.drawable.ic_network,
            R.string.settings_mobile_data,
            if (settings.allowMobileData) R.string.mobile_data_on else R.string.mobile_data_off,
            settings.allowMobileData,
            actions.mobileData,
        )
    }
}

@Composable
private fun Appearance(settings: Settings, actions: SettingsActions) {
    SettingGroup(R.string.settings_appearance) {
        ChoiceRow(
            R.drawable.ic_appearance,
            R.string.settings_theme,
            ThemeMode.entries,
            settings.theme,
            text = { stringResource(it.labelRes) },
            explanation = { if (it == ThemeMode.SYSTEM) R.string.theme_system_hint else null },
            onSelect = actions.theme,
        )
        // Oudere Android-versies kennen deze kleuren niet.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RowDivider()
            SwitchRow(
                R.drawable.ic_colors,
                R.string.settings_dynamic_color,
                if (settings.dynamicColor) R.string.dynamic_color_on else R.string.dynamic_color_off,
                settings.dynamicColor,
                actions.dynamicColor,
            )
        }
    }
}

@Composable
private fun About(version: String?, updating: Boolean, failed: Boolean, onUpdate: () -> Unit) {
    SettingGroup(R.string.settings_about) {
        val showError = failed && !updating
        SettingRow(
            R.drawable.ic_update,
            stringResource(R.string.settings_downloader),
            when {
                updating -> stringResource(R.string.ytdlp_updating)
                showError -> stringResource(R.string.update_failed)
                version == null -> stringResource(R.string.ytdlp_hint)
                else -> stringResource(R.string.ytdlp_version, version)
            },
            detailModifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            detailColor = with(MaterialTheme.colorScheme) { if (showError) error else onSurfaceVariant },
        ) {
            FidyoButton(
                stringResource(if (showError) R.string.update_retry else R.string.update_action),
                onUpdate,
                kind = ButtonKind.TONAL,
                enabled = !updating,
                minHeight = 40.dp,
                radius = 13.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                style = FidyoType.smallButton,
            )
        }
        if (updating) {
            ProgressTrack(null, Modifier.padding(start = 62.dp, end = 14.dp, bottom = 14.dp), height = 5.dp)
        }
        RowDivider()
        SettingRow(
            R.drawable.ic_info,
            stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
            stringResource(R.string.about_intro),
        )
    }
}

@Composable
private fun Footer() {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.designed_by), style = FidyoType.label, color = color)
        Text(
            stringResource(R.string.about_licences),
            style = FidyoType.label.copy(fontWeight = FontWeight.W500),
            color = color,
            textAlign = TextAlign.Center,
        )
    }
}

private val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }

private val VideoQuality.explanationRes: Int
    get() = when (this) {
        VideoQuality.BEST -> R.string.video_best_hint
        VideoQuality.P1080 -> R.string.video_1080_hint
        VideoQuality.P720 -> R.string.video_720_hint
        VideoQuality.P480 -> R.string.smallest_file
    }

private val AudioBitrate.explanationRes: Int
    get() = when (this) {
        AudioBitrate.KBPS_320 -> R.string.audio_320_hint
        AudioBitrate.KBPS_192 -> R.string.audio_192_hint
        AudioBitrate.KBPS_128 -> R.string.smallest_file
    }
