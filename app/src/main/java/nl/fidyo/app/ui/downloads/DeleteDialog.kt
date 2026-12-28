package nl.fidyo.app.ui.downloads

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import nl.fidyo.app.R
import nl.fidyo.app.ui.components.ButtonKind
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.theme.FidyoType

@Composable
fun DeleteDialog(title: String, onDeleteFile: () -> Unit, onDeleteEntry: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        val shown = remember { Animatable(0f) }
        LaunchedEffect(Unit) { shown.animateTo(1f, tween(200)) }
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.padding(20.dp).widthIn(max = 320.dp).graphicsLayer {
                alpha = shown.value
                scaleX = 0.96f + 0.04f * shown.value
                scaleY = scaleX
            },
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(50.dp)
                        .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_delete),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
                Text(
                    stringResource(R.string.delete_title),
                    style = FidyoType.dialogTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 15.dp, bottom = 10.dp).semantics { heading() },
                )
                Text(
                    stringResource(R.string.delete_message, title.shortened()),
                    style = FidyoType.detail,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 18.dp).widthIn(max = 230.dp),
                )
                FidyoButton(
                    stringResource(R.string.delete_file),
                    onDeleteFile,
                    Modifier.fillMaxWidth(),
                    kind = ButtonKind.DANGER,
                    icon = R.drawable.ic_delete,
                    minHeight = 52.dp,
                    style = FidyoType.cardTitle,
                )
                FidyoButton(
                    stringResource(R.string.delete_entry),
                    onDeleteEntry,
                    Modifier.fillMaxWidth().padding(top = 10.dp),
                    kind = ButtonKind.TONAL,
                    minHeight = 50.dp,
                    style = FidyoType.cardTitle,
                )
                FidyoButton(
                    stringResource(R.string.cancel),
                    onDismiss,
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    kind = ButtonKind.TEXT,
                    minHeight = 48.dp,
                    style = FidyoType.cardTitle,
                )
            }
        }
    }
}

private fun String.shortened() = if (length <= 60) this else take(59).trimEnd() + "…"
