package nl.fidyo.app.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.fidyo.app.R
import nl.fidyo.app.core.AudioBitrate
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.VideoQuality
import nl.fidyo.app.data.Settings
import nl.fidyo.app.data.ThemeMode
import nl.fidyo.app.ui.components.ButtonKind
import nl.fidyo.app.ui.components.ChoiceGroup
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.FidyoCard
import nl.fidyo.app.ui.components.MaxContentWidth
import nl.fidyo.app.ui.components.PagePadding
import nl.fidyo.app.ui.components.ProgressTrack
import nl.fidyo.app.ui.components.ScreenHeader
import nl.fidyo.app.ui.components.SectionTitle
import nl.fidyo.app.ui.iconRes
import nl.fidyo.app.ui.labelRes
import nl.fidyo.app.ui.qualityText
import nl.fidyo.app.ui.theme.FidyoType
import nl.fidyo.app.ui.update.UpdateCard
import nl.fidyo.app.update.AppUpdate

data class SettingsActions(
    val defaults: (DownloadOptions) -> Unit = {},
    val mobileData: (Boolean) -> Unit = {},
    val theme: (ThemeMode) -> Unit = {},
    val dynamicColor: (Boolean) -> Unit = {},
    val update: () -> Unit = {},
    val checkApp: () -> Unit = {},
    val updateApp: () -> Unit = {},
)

@Composable
fun SettingsRoute(viewModel: SettingsViewModel, padding: PaddingValues, onMessage: (Int) -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updating by viewModel.updating.collectAsStateWithLifecycle()
    val updateFailed by viewModel.updateFailed.collectAsStateWithLifecycle()
    val appUpdate by viewModel.appUpdate.collectAsStateWithLifecycle()
    val checking by viewModel.checking.collectAsStateWithLifecycle()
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
            checkApp = { viewModel.checkAppUpdate(onMessage) },
            updateApp = { viewModel.startAppUpdate() },
        ),
        appUpdate = appUpdate,
        checking = checking,
    )
}

@Composable
fun SettingsScreen(
    settings: Settings,
    updating: Boolean,
    updateFailed: Boolean,
    padding: PaddingValues,
    actions: SettingsActions,
    appUpdate: AppUpdate? = null,
    checking: Boolean = false,
) {
    Column(
        Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ScreenHeader(stringResource(R.string.tab_settings), Modifier.widthIn(max = MaxContentWidth))
        Column(
            Modifier.widthIn(max = MaxContentWidth).padding(horizontal = PagePadding),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            // Een nieuwe versie hoort niet onderaan verstopt te zitten.
            if (appUpdate != null) UpdateCard(appUpdate, checking, actions.checkApp, actions.updateApp)
            Defaults(settings.defaults, actions.defaults)
            Section(R.drawable.ic_network, R.string.settings_network) {
                SwitchCard(
                    R.string.settings_mobile_data,
                    if (settings.allowMobileData) R.string.mobile_data_on else R.string.mobile_data_off,
                    settings.allowMobileData,
                    actions.mobileData,
                )
            }
            Appearance(settings, actions)
            Downloader(settings.ytDlpVersion, updating, updateFailed, actions.update)
            About { if (appUpdate == null) UpdateCard(null, checking, actions.checkApp, actions.updateApp) }
        }
    }
}

@Composable
private fun Section(icon: Int, title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle(stringResource(title), icon = icon)
        content()
    }
}

@Composable
private fun Defaults(defaults: DownloadOptions, onChange: (DownloadOptions) -> Unit) {
    val resources = LocalResources.current
    Section(R.drawable.ic_settings, R.string.settings_defaults) {
        ChoiceGroup(
            stringResource(R.string.format),
            MediaFormat.choices,
            defaults.format,
            optionText = { stringResource(it.labelRes) },
            optionIcon = { it.iconRes },
            onSelect = { onChange(defaults.copy(format = it)) },
        )
        ChoiceGroup(
            stringResource(R.string.settings_video_quality),
            VideoQuality.entries,
            defaults.videoQuality,
            optionText = { resources.qualityText(it) },
            onSelect = { onChange(defaults.copy(videoQuality = it)) },
        )
        ChoiceGroup(
            stringResource(R.string.settings_audio_quality),
            AudioBitrate.entries,
            defaults.audioBitrate,
            optionText = { stringResource(R.string.bitrate_kbps, it.kbps) },
            onSelect = { onChange(defaults.copy(audioBitrate = it)) },
        )
    }
}

@Composable
private fun Appearance(settings: Settings, actions: SettingsActions) {
    Section(R.drawable.ic_appearance, R.string.settings_appearance) {
        ChoiceGroup(
            stringResource(R.string.settings_theme),
            ThemeMode.entries,
            settings.theme,
            optionText = { stringResource(it.labelRes) },
            onSelect = actions.theme,
        )
        val available = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val on = settings.dynamicColor && available
        SwitchCard(
            R.string.settings_dynamic_color,
            if (on) R.string.dynamic_color_on else R.string.dynamic_color_off,
            on,
            actions.dynamicColor,
            enabled = available,
        )
    }
}

@Composable
private fun Downloader(version: String?, updating: Boolean, failed: Boolean, onUpdate: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val showError = failed && !updating
    Section(R.drawable.ic_update, R.string.settings_downloader) {
        FidyoCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.ytdlp_version), style = FidyoType.cardTitle, color = colors.onSurface)
                    if (version != null) Text(version, style = FidyoType.choice, color = colors.onSurfaceVariant)
                }
                Text(
                    stringResource(if (showError) R.string.update_failed else R.string.ytdlp_hint),
                    style = FidyoType.detail,
                    color = if (showError) colors.error else colors.onSurfaceVariant,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                if (updating) ProgressTrack(null, Modifier.padding(top = 6.dp), height = 6.dp)
                FidyoButton(
                    stringResource(
                        when {
                            updating -> R.string.ytdlp_updating
                            showError -> R.string.retry
                            else -> R.string.ytdlp_update
                        },
                    ),
                    onUpdate,
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    kind = ButtonKind.TONAL,
                    icon = R.drawable.ic_update,
                    enabled = !updating,
                    minHeight = 50.dp,
                    radius = 16.dp,
                )
            }
        }
    }
}

@Composable
private fun About(update: @Composable () -> Unit) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Section(R.drawable.ic_info, R.string.settings_about) {
        Text(stringResource(R.string.about_intro), style = FidyoType.detail, color = quiet)
        update()
        Column(
            Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.about_licences),
                style = FidyoType.label.copy(fontWeight = FontWeight.W500),
                color = quiet,
                textAlign = TextAlign.Center,
            )
            Text(stringResource(R.string.designed_by), style = FidyoType.label, color = quiet)
        }
    }
}

/** De hele kaart is één schakelaar, ook voor een schermlezer. */
@Composable
private fun SwitchCard(title: Int, detail: Int, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    FidyoCard {
        Row(
            Modifier.fillMaxWidth()
                .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
                .heightIn(min = 90.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(title), style = FidyoType.cardTitle, color = colors.onSurface)
                Text(stringResource(detail), style = FidyoType.detail, color = colors.onSurfaceVariant)
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                thumbContent = if (checked) {
                    { Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(14.dp)) }
                } else {
                    null
                },
                colors = SwitchDefaults.colors(
                    checkedIconColor = colors.primary,
                    uncheckedThumbColor = colors.onSurfaceVariant,
                    uncheckedTrackColor = colors.surfaceVariant,
                    uncheckedBorderColor = colors.outline,
                ),
            )
        }
    }
}

private val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }
