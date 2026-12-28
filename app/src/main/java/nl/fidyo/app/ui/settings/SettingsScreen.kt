package nl.fidyo.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import nl.fidyo.app.ui.components.ChoiceRow
import nl.fidyo.app.ui.qualityText

@Composable
fun SettingsRoute(viewModel: SettingsViewModel, onMessage: (Int) -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updating by viewModel.updating.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = settings,
        updating = updating,
        onDefaults = { viewModel.setDefaults(it) },
        onMobileData = { viewModel.setMobileData(it) },
        onTheme = { viewModel.setTheme(it) },
        onDynamicColor = { viewModel.setDynamicColor(it) },
        onUpdate = { viewModel.update(onMessage) },
    )
}

@Composable
fun SettingsScreen(
    settings: Settings,
    updating: Boolean,
    onDefaults: (DownloadOptions) -> Unit,
    onMobileData: (Boolean) -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onUpdate: () -> Unit,
) {
    val resources = LocalResources.current
    val defaults = settings.defaults
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Section(R.string.settings_defaults) {
            ChoiceRow(
                label = stringResource(R.string.format),
                options = MediaFormat.entries,
                selected = defaults.format,
                optionText = {
                    stringResource(if (it == MediaFormat.MP4) R.string.format_mp4 else R.string.format_mp3)
                },
                onSelect = { onDefaults(defaults.copy(format = it)) },
            )
            ChoiceRow(
                label = stringResource(R.string.settings_video_quality),
                options = VideoQuality.entries,
                selected = defaults.videoQuality,
                optionText = { resources.qualityText(it) },
                onSelect = { onDefaults(defaults.copy(videoQuality = it)) },
            )
            ChoiceRow(
                label = stringResource(R.string.settings_audio_quality),
                options = AudioBitrate.entries,
                selected = defaults.audioBitrate,
                optionText = { stringResource(R.string.bitrate_kbps, it.kbps) },
                onSelect = { onDefaults(defaults.copy(audioBitrate = it)) },
            )
        }
        Section(R.string.settings_network) {
            Toggle(
                R.string.settings_mobile_data,
                R.string.settings_mobile_data_hint,
                settings.allowMobileData,
                onMobileData,
            )
        }
        Section(R.string.settings_appearance) {
            ChoiceRow(
                label = stringResource(R.string.settings_theme),
                options = ThemeMode.entries,
                selected = settings.theme,
                optionText = {
                    stringResource(
                        when (it) {
                            ThemeMode.SYSTEM -> R.string.theme_system
                            ThemeMode.LIGHT -> R.string.theme_light
                            ThemeMode.DARK -> R.string.theme_dark
                        },
                    )
                },
                onSelect = onTheme,
            )
            Toggle(
                R.string.settings_dynamic_color,
                R.string.settings_dynamic_color_hint,
                settings.dynamicColor,
                onDynamicColor,
            )
        }
        Section(R.string.settings_downloader) {
            val version = settings.ytDlpVersion ?: stringResource(R.string.ytdlp_version_unknown)
            Text(stringResource(R.string.ytdlp_version, version))
            Hint(stringResource(R.string.ytdlp_hint))
            Button(onClick = onUpdate, enabled = !updating) {
                Text(stringResource(if (updating) R.string.ytdlp_updating else R.string.ytdlp_update))
            }
        }
        Section(R.string.settings_about) {
            Hint(stringResource(R.string.about_text, BuildConfig.VERSION_NAME))
        }
    }
}

@Composable
private fun Section(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        content()
    }
}

@Composable
private fun Toggle(title: Int, hint: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title))
            Hint(stringResource(hint))
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun Hint(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)
