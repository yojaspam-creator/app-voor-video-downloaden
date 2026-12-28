package nl.fidyo.app.ui.update

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import nl.fidyo.app.BuildConfig
import nl.fidyo.app.R
import nl.fidyo.app.ui.components.ButtonKind
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.IconAction
import nl.fidyo.app.ui.components.ProgressTrack
import nl.fidyo.app.ui.formatBytes
import nl.fidyo.app.ui.theme.FidyoType
import nl.fidyo.app.update.AppUpdate
import nl.fidyo.app.update.UpdateProblem

/** Strook boven de navigatie zodra er een nieuwe versie is. */
@Composable
fun UpdateBanner(update: AppUpdate, onStart: () -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(colors.primaryContainer)) {
        Row(
            Modifier.padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
                Text(
                    stringResource(R.string.app_update_ready, update.release.version),
                    style = FidyoType.smallButton,
                    color = colors.onPrimaryContainer,
                )
                val detail = update.statusText()
                if (detail != null) Text(detail, style = FidyoType.hint, color = colors.onPrimaryContainer)
            }
            if (!update.busy) {
                FidyoButton(
                    stringResource(if (update.problem == null) R.string.app_update_start else R.string.retry),
                    onStart,
                    minHeight = 40.dp,
                    radius = 13.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    style = FidyoType.smallButton,
                )
                IconAction(R.drawable.ic_close, stringResource(R.string.app_update_later), onDismiss)
            }
        }
        if (update.busy) ProgressTrack(update.fraction, height = 4.dp)
    }
}

/** FIDYO en de downloader worden met één knop bijgewerkt. */
data class UpdatesState(
    val app: AppUpdate? = null,
    val checking: Boolean = false,
    /** Of bij de laatste controle bleek dat dit de nieuwste versie is. */
    val current: Boolean = false,
    /** Uitkomst van de laatste zoekactie. */
    @param:StringRes val message: Int? = null,
    val failed: Boolean = false,
)

/** Korte stand voor in de lijst met instellingen. */
@Composable
fun UpdatesState.summary(): String = when {
    checking || app?.busy == true -> stringResource(R.string.updates_busy)
    app != null -> stringResource(R.string.updates_ready, app.release.version)
    failed -> stringResource(R.string.updates_failed)
    current -> stringResource(R.string.updates_current)
    else -> BuildConfig.VERSION_NAME
}

@Composable
fun UpdateDetails(state: UpdatesState, downloaderVersion: String?, onCheck: () -> Unit, onStart: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val update = state.app
    val problem = update?.problem != null || (update == null && state.failed)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (update == null) {
                stringResource(R.string.about_version, BuildConfig.VERSION_NAME)
            } else {
                stringResource(R.string.app_update_ready, update.release.version)
            },
            style = FidyoType.cardTitle,
            color = colors.onSurface,
        )
        Text(
            when {
                update != null -> update.statusText() ?: update.release.notes
                state.checking -> stringResource(R.string.updates_searching)
                else -> stringResource(state.message ?: R.string.updates_hint)
            },
            style = FidyoType.detail,
            color = if (problem) colors.error else colors.onSurfaceVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (downloaderVersion != null) {
            Text(
                stringResource(R.string.downloader_version, downloaderVersion),
                style = FidyoType.hint,
                color = colors.onSurfaceVariant,
            )
        }
        if (update?.busy == true || state.checking) {
            ProgressTrack(update?.fraction, Modifier.padding(vertical = 6.dp), height = 6.dp)
        }
        FidyoButton(
            stringResource(
                when {
                    problem -> R.string.retry
                    update == null -> R.string.app_update_check
                    else -> R.string.app_update_start
                },
            ),
            if (update == null) onCheck else onStart,
            Modifier.fillMaxWidth().padding(top = 8.dp),
            kind = if (update == null) ButtonKind.TONAL else ButtonKind.PRIMARY,
            enabled = update?.busy != true && !state.checking,
            minHeight = 50.dp,
            radius = 16.dp,
            detail = update?.release?.size?.takeIf { it > 0 }?.let { stringResource(R.string.approximate_size, formatBytes(it)) },
        )
    }
}

@Composable
private fun AppUpdate.statusText(): String? = when {
    fraction != null -> stringResource(R.string.app_update_downloading, (fraction * 100).roundToInt())
    installing -> stringResource(R.string.app_update_installing)
    else -> problem?.let { stringResource(it.messageRes) }
}

@get:StringRes
private val UpdateProblem.messageRes: Int
    get() = when (this) {
        UpdateProblem.DOWNLOADS_RUNNING -> R.string.app_update_busy
        UpdateProblem.NO_INTERNET -> R.string.error_no_internet
        UpdateProblem.MOBILE_DATA_OFF -> R.string.app_update_mobile
        UpdateProblem.FAILED -> R.string.app_update_failed
    }
