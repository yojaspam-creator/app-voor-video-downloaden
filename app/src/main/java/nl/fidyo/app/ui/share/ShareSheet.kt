package nl.fidyo.app.ui.share

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import nl.fidyo.app.R
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.LinkResult
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.ui.components.ButtonKind
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.Mark
import nl.fidyo.app.ui.components.MaxContentWidth
import nl.fidyo.app.ui.iconRes
import nl.fidyo.app.ui.messageRes
import nl.fidyo.app.ui.qualityText
import nl.fidyo.app.ui.theme.FidyoType

/** Schuift over de app waaruit je deelt: één tik en de download loopt. */
@Composable
fun ShareSheet(
    link: LinkResult,
    defaults: DownloadOptions,
    busy: Boolean,
    onDownload: (MediaFormat) -> Unit,
    onMore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val resources = LocalResources.current
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier.fillMaxSize().background(colors.scrim.copy(alpha = 0.45f))
                .clickable(onClickLabel = stringResource(R.string.close), onClick = onDismiss),
        )
        AnimatedVisibility(shown, enter = slideInVertically(tween(220)) { it }) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = colors.surface,
                // Tikken naast een knop hoort het venster niet te sluiten.
                modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxWidth().pointerInput(Unit) {},
            ) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val invalid = link as? LinkResult.Invalid
                    Row(Modifier.padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(if (invalid == null) R.string.share_title else R.string.loading_failed),
                            style = FidyoType.title,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                        Mark()
                    }
                    if (invalid != null) {
                        Text(
                            stringResource(invalid.error.messageRes),
                            style = FidyoType.body,
                            color = colors.onSurfaceVariant,
                        )
                        FidyoButton(
                            stringResource(R.string.close), onDismiss, Modifier.fillMaxWidth(), kind = ButtonKind.TONAL,
                        )
                        return@Column
                    }
                    MediaFormat.choices.forEach { format ->
                        val name = stringResource(if (format == MediaFormat.MP4) R.string.video else R.string.audio)
                        FidyoButton(
                            "$name · ${resources.qualityText(defaults.copy(format = format))}",
                            { onDownload(format) },
                            Modifier.fillMaxWidth(),
                            kind = if (format == defaults.format) ButtonKind.PRIMARY else ButtonKind.TONAL,
                            icon = format.iconRes,
                            enabled = !busy,
                        )
                    }
                    FidyoButton(
                        stringResource(R.string.share_more),
                        onMore,
                        Modifier.fillMaxWidth(),
                        kind = ButtonKind.TEXT,
                        icon = R.drawable.ic_cut,
                        enabled = !busy,
                        minHeight = 48.dp,
                        style = FidyoType.cardTitle,
                    )
                }
            }
        }
    }
}
