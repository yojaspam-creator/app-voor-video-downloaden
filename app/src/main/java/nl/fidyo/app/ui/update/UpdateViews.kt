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
import nl.fidyo.app.ui.components.FidyoCard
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

/** Versie van FIDYO met een knop om te zoeken of bij te werken. */
@Composable
fun UpdateCard(update: AppUpdate?, checking: Boolean, onCheck: () -> Unit, onStart: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    FidyoCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                update?.statusText()
                    ?: update?.release?.notes?.takeIf { it.isNotEmpty() }
                    ?: stringResource(R.string.app_update_hint),
                style = FidyoType.detail,
                color = if (update?.problem == null) colors.onSurfaceVariant else colors.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (update?.busy == true || checking) {
                ProgressTrack(update?.fraction, Modifier.padding(vertical = 6.dp), height = 6.dp)
            }
            val size = update?.release?.size?.takeIf { it > 0 }?.let { stringResource(R.string.approximate_size, formatBytes(it)) }
            FidyoButton(
                stringResource(
                    when {
                        update == null -> R.string.app_update_check
                        update.problem != null -> R.string.retry
                        else -> R.string.app_update_start
                    },
                ),
                if (update == null) onCheck else onStart,
                Modifier.fillMaxWidth().padding(top = 6.dp),
                kind = if (update == null) ButtonKind.TONAL else ButtonKind.PRIMARY,
                enabled = update?.busy != true && !checking,
                minHeight = 50.dp,
                radius = 16.dp,
                detail = size,
            )
        }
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
