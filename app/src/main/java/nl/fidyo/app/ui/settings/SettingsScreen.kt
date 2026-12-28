package nl.fidyo.app.ui.settings

import android.os.Build
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
import nl.fidyo.app.ui.components.ChoiceGroup
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.FidyoCard
import nl.fidyo.app.ui.components.MaxContentWidth
import nl.fidyo.app.ui.components.PagePadding
import nl.fidyo.app.ui.components.ProgressTrack
import nl.fidyo.app.ui.components.ScreenHeader
import nl.fidyo.app.ui.components.focusRing
import nl.fidyo.app.ui.iconRes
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
    Column(Modifier.fillMaxSize().padding(padding), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenHeader(stringResource(R.string.tab_settings), Modifier.widthIn(max = MaxContentWidth))
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = PagePadding, end = PagePadding, top = 4.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = MaxContentWidth), verticalArrangement = Arrangement.spacedBy(30.dp)) {
                Defaults(settings.defaults, actions.defaults)
                Section(R.string.settings_network, R.drawable.ic_network) {
                    ToggleCard(
                        title = R.string.settings_mobile_data,
                        hint = if (settings.allowMobileData) R.string.mobile_data_on else R.string.mobile_data_off,
                        checked = settings.allowMobileData,
                        onChange = actions.mobileData,
                    )
                }
                Section(R.string.settings_appearance, R.drawable.ic_appearance) {
                    ChoiceGroup(
                        label = stringResource(R.string.settings_theme),
                        options = ThemeMode.entries,
                        selected = settings.theme,
                        optionText = { stringResource(it.labelRes) },
                        onSelect = actions.theme,
                    )
                    val available = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    val on = available && settings.dynamicColor
                    ToggleCard(
                        title = R.string.settings_dynamic_color,
                        hint = if (on) R.string.dynamic_color_on else R.string.dynamic_color_off,
                        checked = on,
                        enabled = available,
                        onChange = actions.dynamicColor,
                    )
                }
                Section(R.string.settings_downloader, R.drawable.ic_update) {
                    UpdateCard(settings.ytDlpVersion, updating, updateFailed, actions.update)
                }
                Section(R.string.settings_about, R.drawable.ic_info) {
                    About(stringResource(R.string.about_intro))
                    About(stringResource(R.string.about_text, BuildConfig.VERSION_NAME))
                }
            }
        }
    }
}

private val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }

@Composable
private fun Defaults(defaults: DownloadOptions, onChange: (DownloadOptions) -> Unit) {
    val resources = LocalResources.current
    Section(R.string.settings_defaults, R.drawable.ic_settings) {
        ChoiceGroup(
            label = stringResource(R.string.format),
            options = MediaFormat.entries,
            selected = defaults.format,
            optionText = { stringResource(it.labelRes) },
            optionIcon = { it.iconRes },
            onSelect = { onChange(defaults.copy(format = it)) },
        )
        ChoiceGroup(
            label = stringResource(R.string.settings_video_quality),
            options = VideoQuality.entries,
            selected = defaults.videoQuality,
            optionText = { resources.qualityText(it) },
            onSelect = { onChange(defaults.copy(videoQuality = it)) },
        )
        ChoiceGroup(
            label = stringResource(R.string.settings_audio_quality),
            options = AudioBitrate.entries,
            selected = defaults.audioBitrate,
            optionText = { stringResource(R.string.bitrate_kbps, it.kbps) },
            onSelect = { onChange(defaults.copy(audioBitrate = it)) },
        )
    }
}

@Composable
private fun Section(title: Int, icon: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp),
            )
            Text(
                stringResource(title),
                style = FidyoType.settingsSection,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
        }
        content()
    }
}

/** De hele rij is één schakelaar, ook voor een schermlezer. */
@Composable
private fun ToggleCard(title: Int, hint: Int, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    FidyoCard(Modifier.focusRing(interactions, 21.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(checked, interactions, ripple(), enabled, Role.Switch, onChange)
                .heightIn(min = 89.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(title), style = FidyoType.cardTitle, color = colors.onSurface)
                Text(stringResource(hint), style = FidyoType.detail, color = colors.onSurfaceVariant)
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                thumbContent = if (!checked) null else {
                    { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(16.dp)) }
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

@Composable
private fun UpdateCard(version: String?, updating: Boolean, failed: Boolean, onUpdate: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    FidyoCard {
        Column(Modifier.padding(16.dp)) {
            FlowRow(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.ytdlp_version), style = FidyoType.cardTitle, color = colors.onSurface)
                Text(
                    version ?: stringResource(R.string.ytdlp_version_unknown),
                    style = FidyoType.detail,
                    color = colors.onSurfaceVariant,
                )
            }
            Text(
                stringResource(if (failed && !updating) R.string.update_failed else R.string.ytdlp_hint),
                style = FidyoType.detail,
                color = if (failed && !updating) colors.error else colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 22.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (updating) ProgressTrack(null, Modifier.padding(bottom = 14.dp), height = 6.dp)
            FidyoButton(
                stringResource(
                    when {
                        updating -> R.string.ytdlp_updating
                        failed -> R.string.retry
                        else -> R.string.ytdlp_update
                    },
                ),
                onUpdate,
                Modifier.fillMaxWidth(),
                kind = ButtonKind.TONAL,
                icon = R.drawable.ic_update,
                enabled = !updating,
                minHeight = 50.dp,
                style = FidyoType.cardTitle,
            )
        }
    }
}

@Composable
private fun About(text: String) =
    Text(text, style = FidyoType.detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
