package nl.fidyo.app.ui.settings

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import nl.fidyo.app.R
import nl.fidyo.app.core.AudioBitrate
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.VideoQuality
import nl.fidyo.app.data.Settings
import nl.fidyo.app.data.ThemeMode
import nl.fidyo.app.ui.bitrateText
import nl.fidyo.app.ui.components.FidyoCard
import nl.fidyo.app.ui.components.MaxContentWidth
import nl.fidyo.app.ui.components.PagePadding
import nl.fidyo.app.ui.components.ScreenHeader
import nl.fidyo.app.ui.iconRes
import nl.fidyo.app.ui.labelRes
import nl.fidyo.app.ui.qualityText
import nl.fidyo.app.ui.theme.FidyoType
import nl.fidyo.app.ui.update.UpdateDetails
import nl.fidyo.app.ui.update.UpdatesState
import nl.fidyo.app.ui.update.summary

data class SettingsActions(
    val defaults: (DownloadOptions) -> Unit = {},
    val mobileData: (Boolean) -> Unit = {},
    val theme: (ThemeMode) -> Unit = {},
    val dynamicColor: (Boolean) -> Unit = {},
    val checkUpdates: () -> Unit = {},
    val updateApp: () -> Unit = {},
)

private enum class Sheet { FORMAT, VIDEO_QUALITY, AUDIO_QUALITY, THEME, UPDATES, ABOUT }

@Composable
fun SettingsRoute(viewModel: SettingsViewModel, padding: PaddingValues) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updates by viewModel.updates.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = settings,
        updates = updates,
        padding = padding,
        actions = SettingsActions(
            defaults = { viewModel.setDefaults(it) },
            mobileData = { viewModel.setMobileData(it) },
            theme = { viewModel.setTheme(it) },
            dynamicColor = { viewModel.setDynamicColor(it) },
            checkUpdates = { viewModel.checkUpdates() },
            updateApp = { viewModel.startAppUpdate() },
        ),
    )
}

/** Eén lijst met de huidige keuzes; kiezen gebeurt in een klein venster onderin. */
@Composable
fun SettingsScreen(settings: Settings, updates: UpdatesState, padding: PaddingValues, actions: SettingsActions) {
    var open by rememberSaveable { mutableStateOf<Sheet?>(null) }
    Column(
        Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ScreenHeader(stringResource(R.string.tab_settings), Modifier.widthIn(max = MaxContentWidth))
        Column(
            Modifier.widthIn(max = MaxContentWidth).padding(horizontal = PagePadding).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val defaults = settings.defaults
            FidyoCard {
                SettingRow(defaults.format.iconRes, R.string.format, stringResource(defaults.format.shortRes)) { open = Sheet.FORMAT }
                RowDivider()
                SettingRow(R.drawable.ic_list, R.string.settings_video_quality, videoText(defaults.videoQuality)) { open = Sheet.VIDEO_QUALITY }
                RowDivider()
                SettingRow(R.drawable.ic_audio, R.string.settings_audio_quality, audioText(defaults.audioBitrate)) { open = Sheet.AUDIO_QUALITY }
            }
            FidyoCard {
                SwitchRow(R.drawable.ic_network, R.string.settings_mobile_data, settings.allowMobileData, actions.mobileData)
                RowDivider()
                SettingRow(R.drawable.ic_appearance, R.string.settings_theme, stringResource(settings.theme.labelRes)) { open = Sheet.THEME }
            }
            FidyoCard {
                SettingRow(R.drawable.ic_update, R.string.settings_updates, updates.summary()) { open = Sheet.UPDATES }
                RowDivider()
                SettingRow(R.drawable.ic_info, R.string.settings_about, null) { open = Sheet.ABOUT }
            }
            Text(
                stringResource(R.string.designed_by),
                style = FidyoType.label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    open?.let { SettingSheet(it, settings, updates, actions, onClose = { open = null }) }
}

@Composable
private fun SettingSheet(
    sheet: Sheet,
    settings: Settings,
    updates: UpdatesState,
    actions: SettingsActions,
    onClose: () -> Unit,
) {
    val defaults = settings.defaults
    when (sheet) {
        Sheet.FORMAT -> BottomSheet(R.string.format, onClose) { close ->
            Options(MediaFormat.choices, defaults.format, { stringResource(it.labelRes) }) {
                actions.defaults(defaults.copy(format = it))
                close()
            }
        }
        Sheet.VIDEO_QUALITY -> BottomSheet(R.string.settings_video_quality, onClose) { close ->
            Options(VideoQuality.entries, defaults.videoQuality, { videoText(it) }) {
                actions.defaults(defaults.copy(videoQuality = it))
                close()
            }
        }
        Sheet.AUDIO_QUALITY -> BottomSheet(R.string.settings_audio_quality, onClose) { close ->
            Options(AudioBitrate.entries, defaults.audioBitrate, { audioText(it) }) {
                actions.defaults(defaults.copy(audioBitrate = it))
                close()
            }
        }
        Sheet.THEME -> BottomSheet(R.string.settings_theme, onClose) { close ->
            Options(ThemeMode.entries, settings.theme, { stringResource(it.labelRes) }) {
                actions.theme(it)
                close()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                RowDivider(Modifier.padding(vertical = 8.dp))
                SwitchRow(null, R.string.settings_dynamic_color, settings.dynamicColor, actions.dynamicColor)
            }
        }
        Sheet.UPDATES -> BottomSheet(R.string.settings_updates, onClose) {
            UpdateDetails(updates, settings.ytDlpVersion, actions.checkUpdates, actions.updateApp)
        }
        Sheet.ABOUT -> BottomSheet(R.string.settings_about, onClose) {
            val quiet = MaterialTheme.colorScheme.onSurfaceVariant
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.about_intro), style = FidyoType.detail, color = quiet)
                Text(stringResource(R.string.about_licences), style = FidyoType.hint, color = quiet)
            }
        }
    }
}

@Composable
private fun videoText(quality: VideoQuality): String = LocalResources.current.qualityText(quality)

@Composable
private fun audioText(bitrate: AudioBitrate): String = LocalResources.current.bitrateText(bitrate)

@Composable
private fun RowDivider(modifier: Modifier = Modifier) =
    HorizontalDivider(modifier, color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun SettingRow(@DrawableRes icon: Int, @StringRes title: Int, value: String?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    BaseRow(icon, Modifier.clickable(role = Role.Button, onClick = onClick)) {
        // Bij grote letters komt de keuze onder de naam te staan.
        FlowRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(title), style = FidyoType.cardTitle, color = colors.onSurface, modifier = Modifier.padding(end = 12.dp))
            if (value != null) Text(value, style = FidyoType.detail, color = colors.onSurfaceVariant)
        }
        Icon(painterResource(R.drawable.ic_chevron), contentDescription = null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
    }
}

/** De hele regel is één schakelaar, ook voor een schermlezer. */
@Composable
private fun SwitchRow(@DrawableRes icon: Int?, @StringRes title: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    BaseRow(icon, Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange)) {
        Text(stringResource(title), style = FidyoType.cardTitle, color = colors.onSurface, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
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

@Composable
private fun BaseRow(@DrawableRes icon: Int?, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().then(modifier).heightIn(min = 58.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
        }
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BottomSheet(@StringRes title: Int, onClose: () -> Unit, content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = state,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            Text(
                stringResource(title),
                style = FidyoType.title,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 12.dp).semantics { heading() },
            )
            content { scope.launch { state.hide() }.invokeOnCompletion { onClose() } }
        }
    }
}

@Composable
private fun <T> Options(options: List<T>, selected: T, text: @Composable (T) -> String, onSelect: (T) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.selectableGroup()) {
        options.forEach { option ->
            val chosen = option == selected
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (chosen) colors.primaryContainer else Color.Transparent)
                    .selectable(chosen, role = Role.RadioButton) { onSelect(option) }
                    .heightIn(min = 54.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text(option),
                    style = if (chosen) FidyoType.cardTitle else FidyoType.body,
                    color = if (chosen) colors.onPrimaryContainer else colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (chosen) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(22.dp), tint = colors.onPrimaryContainer)
                }
            }
        }
    }
}

private val MediaFormat.shortRes: Int
    get() = when (this) {
        MediaFormat.MP3 -> R.string.audio
        else -> R.string.video
    }

private val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }
