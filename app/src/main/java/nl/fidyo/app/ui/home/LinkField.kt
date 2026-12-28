package nl.fidyo.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.fidyo.app.R
import nl.fidyo.app.ui.components.IconAction
import nl.fidyo.app.ui.components.softShadow
import nl.fidyo.app.ui.theme.FidyoType

/** START: leeg veld en Plakken op één kaart. FIELD: los veld met kopje. COMPACT: smalle regel boven een gevonden video. */
enum class LinkFieldStyle { START, FIELD, COMPACT }

@Composable
fun LinkField(
    text: String,
    onTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
    readOnly: Boolean,
    isError: Boolean,
    /** Uitleg onder het veld, alleen als de link zelf niet klopt. */
    errorText: String?,
    style: LinkFieldStyle,
    modifier: Modifier = Modifier,
    /** Staat onder het veld; op de kaart hoort hij erbij. */
    below: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val onCard = style == LinkFieldStyle.START
    val compact = style == LinkFieldStyle.COMPACT
    val shape = RoundedCornerShape(if (onCard) 15.dp else if (compact) 17.dp else 21.dp)
    val height = if (onCard) 58.dp else if (compact) 52.dp else 66.dp
    val border = when {
        isError -> colors.error
        focused -> colors.primary
        compact -> colors.outlineVariant
        else -> colors.outline
    }
    val card = if (onCard) {
        val cardShape = RoundedCornerShape(25.dp)
        Modifier.softShadow(cardShape).background(colors.surface, cardShape).padding(14.dp)
    } else {
        Modifier
    }
    Column(modifier.then(card)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = height)
                .clip(shape)
                .background(if (onCard) colors.background else colors.surface)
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
                    LinkFieldContent(text.isEmpty(), focused, compact, isError, height, input)
                },
            )
            if (text.isNotEmpty()) {
                IconAction(
                    R.drawable.ic_close,
                    stringResource(R.string.clear),
                    onClick = { onTextChange("") },
                    modifier = Modifier.padding(end = 4.dp),
                )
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
        below()
    }
}

@Composable
private fun LinkFieldContent(
    empty: Boolean,
    focused: Boolean,
    compact: Boolean,
    isError: Boolean,
    height: Dp,
    input: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val quiet = if (isError) colors.error else colors.onSurfaceVariant
    val label = stringResource(R.string.link_label)
    Row(
        Modifier.heightIn(min = height).padding(start = if (compact) 12.dp else 18.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 11.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_link),
            contentDescription = null,
            tint = if (compact) colors.primary else quiet,
            modifier = Modifier.size(20.dp),
        )
        Column(Modifier.weight(1f)) {
            if (!compact && (!empty || focused)) Text(label, style = FidyoType.label, color = quiet)
            Box(contentAlignment = Alignment.CenterStart) {
                if (empty && !focused) Text(label, style = FidyoType.input, color = quiet)
                input()
            }
        }
    }
}
