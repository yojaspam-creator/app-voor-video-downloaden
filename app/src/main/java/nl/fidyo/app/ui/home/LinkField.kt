package nl.fidyo.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import nl.fidyo.app.R
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.IconAction
import nl.fidyo.app.ui.theme.FidyoType

/** Linkveld met Plakken erin zolang het leeg is, en daarna een kruis om de link te wissen. */
@Composable
fun LinkField(
    text: String,
    onTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onPaste: () -> Unit,
    readOnly: Boolean,
    isError: Boolean,
    /** Uitleg onder het veld, alleen als de link zelf niet klopt. */
    errorText: String?,
    pasteInside: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val shape = RoundedCornerShape(21.dp)
    val border = when {
        isError -> colors.error
        focused -> colors.primary
        else -> colors.outline
    }
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 66.dp)
                .clip(shape)
                .background(colors.surface)
                .border(if (focused) 2.dp else 1.2.dp, border, shape),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                readOnly = readOnly,
                singleLine = true,
                textStyle = FidyoType.detail.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                interactionSource = interactions,
                modifier = Modifier.weight(1f).semantics { if (errorText != null) error(errorText) },
                decorationBox = { input ->
                    LinkFieldContent(showSmallLabel = text.isNotEmpty() || focused, isError, input)
                },
            )
            AnimatedContent(
                targetState = text.isEmpty(),
                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(160)) },
                label = "veldknop",
            ) { empty ->
                when {
                    !empty -> IconAction(
                        R.drawable.ic_close,
                        stringResource(R.string.clear),
                        onClick = { onTextChange("") },
                        modifier = Modifier.padding(end = 4.dp),
                    )
                    pasteInside -> FidyoButton(
                        text = stringResource(R.string.paste),
                        onClick = onPaste,
                        icon = R.drawable.ic_paste,
                        minHeight = 48.dp,
                        radius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        style = FidyoType.smallButton,
                        modifier = Modifier.padding(horizontal = 9.dp),
                    )
                }
            }
        }
        if (errorText != null) {
            Row(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painterResource(R.drawable.ic_error),
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.size(18.dp),
                )
                Text(errorText, style = FidyoType.hint, color = colors.error)
            }
        }
    }
}

@Composable
private fun LinkFieldContent(showSmallLabel: Boolean, isError: Boolean, input: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val quiet = if (isError) colors.error else colors.onSurfaceVariant
    Row(
        Modifier.heightIn(min = 66.dp).padding(start = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Icon(painterResource(R.drawable.ic_link), contentDescription = null, tint = quiet, modifier = Modifier.size(21.dp))
        Column(Modifier.weight(1f)) {
            val label = stringResource(R.string.link_label)
            if (showSmallLabel) Text(label, style = FidyoType.label, color = quiet)
            Box(contentAlignment = Alignment.CenterStart) {
                if (!showSmallLabel) Text(label, style = FidyoType.input, color = quiet)
                input()
            }
        }
    }
}
