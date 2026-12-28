package nl.fidyo.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.fidyo.app.R
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.ui.iconRes
import nl.fidyo.app.ui.theme.FidyoType

private const val CHANGE_MS = 140
private val iconGap = 4.dp
private val sidePadding = 4.dp
private val spacing = 8.dp

/** Eén keuze uit een paar opties naast elkaar; bij grote letters of een smal scherm onder elkaar. */
@Composable
fun <T> ChoiceGroup(
    label: String,
    options: List<T>,
    selected: T,
    optionText: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionIcon: (T) -> Int? = { null },
) {
    val texts = options.map { optionText(it) }
    val narrow = options.size > 3
    val style = if (narrow) FidyoType.narrowChoice else FidyoType.choice
    val iconSize = if (narrow) 14.dp else 18.dp
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val widest = remember(texts, style, density) {
        val bold = style.copy(fontWeight = FontWeight.W700)
        with(density) { texts.maxOf { measurer.measure(it, bold).size.width }.toDp() }
    }
    ChoiceGrid(label, options, widest + iconSize + iconGap + sidePadding * 2, modifier) { option, cell ->
        Choice(
            text = texts[options.indexOf(option)],
            icon = optionIcon(option),
            selected = option == selected,
            style = style,
            iconSize = iconSize,
            onClick = { onSelect(option) },
            modifier = cell,
        )
    }
}

/** Video of audio, als twee grote kaarten. */
@Composable
fun FormatChoice(selected: MediaFormat, onSelect: (MediaFormat) -> Unit, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val widest = remember(density) {
        with(density) { measurer.measure("Video", FidyoType.cardTitle).size.width.toDp() }
    }
    ChoiceGrid(stringResource(R.string.format), MediaFormat.choices, widest + 88.dp, modifier) { format, cell ->
        FormatCard(format, format == selected, { onSelect(format) }, cell)
    }
}

/** Kop met opties naast elkaar; is een optie smaller dan [needed], dan komen er minder op een rij. */
@Composable
private fun <T> ChoiceGrid(
    label: String,
    options: List<T>,
    needed: Dp,
    modifier: Modifier,
    choice: @Composable (T, Modifier) -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = FidyoType.cardTitle, color = MaterialTheme.colorScheme.onBackground)
        BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup()) {
            // Alleen volle rijen, zodat er geen losse optie overblijft.
            val columns = listOf(options.size, 2, 1).first { count ->
                count == 1 || (options.size % count == 0 && needed * count + spacing * (count - 1) <= maxWidth)
            }
            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                options.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                        row.forEach { choice(it, Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatCard(format: MediaFormat, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    val container by animateColorAsState(
        if (selected) colors.primaryContainer else colors.surface, tween(CHANGE_MS), label = "vlak",
    )
    val border by animateColorAsState(
        if (selected) colors.primary else colors.outlineVariant, tween(CHANGE_MS), label = "rand",
    )
    Row(
        modifier
            .heightIn(min = 64.dp)
            .focusRing(interactions, 16.dp)
            .clip(shape)
            .background(container)
            .border(if (selected) 1.7.dp else 1.dp, border, shape)
            .selectable(selected, interactions, ripple(), role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val content = if (selected) colors.onPrimaryContainer else colors.onSurface
        Icon(
            painterResource(format.iconRes),
            contentDescription = null,
            tint = if (selected) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(if (format == MediaFormat.MP4) R.string.video else R.string.audio),
                style = FidyoType.cardTitle,
                color = content,
            )
            Text(format.name, style = FidyoType.label, color = if (selected) content else colors.onSurfaceVariant)
        }
        if (selected) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(20.dp).background(colors.primary, CircleShape).padding(4.dp),
            )
        }
    }
}

@Composable
private fun Choice(
    text: String,
    @DrawableRes icon: Int?,
    selected: Boolean,
    style: TextStyle,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(15.dp)
    val container by animateColorAsState(
        if (selected) colors.primary else colors.surface, tween(CHANGE_MS), label = "vlak",
    )
    val border by animateColorAsState(
        if (selected) colors.primary else colors.outlineVariant, tween(CHANGE_MS), label = "rand",
    )
    val content = if (selected) colors.onPrimary else colors.onSurface
    Row(
        modifier
            .heightIn(min = 48.dp)
            .focusRing(interactions, 15.dp)
            .clip(shape)
            .background(container)
            .border(1.dp, border, shape)
            .selectable(selected, interactions, ripple(), role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = sidePadding, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = if (selected) R.drawable.ic_check else icon,
            transitionSpec = { fadeIn(tween(CHANGE_MS)) togetherWith fadeOut(tween(CHANGE_MS)) },
            label = "icoon",
        ) { shown ->
            if (shown != null) {
                Icon(
                    painterResource(shown),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.padding(end = iconGap).size(iconSize),
                )
            }
        }
        Text(
            text,
            style = if (selected) style.copy(fontWeight = FontWeight.W700) else style,
            color = content,
            textAlign = TextAlign.Center,
        )
    }
}
