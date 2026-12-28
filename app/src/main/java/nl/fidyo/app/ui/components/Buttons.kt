package nl.fidyo.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.fidyo.app.ui.theme.FidyoType
import nl.fidyo.app.ui.theme.LocalFidyoLook

/** [ON_ACTIVE] is een tekstknop op de gekleurde kaart van de lopende download. */
enum class ButtonKind { PRIMARY, TONAL, OUTLINED, DANGER, TEXT, ON_ACTIVE }

@Composable
fun FidyoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.PRIMARY,
    @DrawableRes icon: Int? = null,
    @DrawableRes trailingIcon: Int? = null,
    enabled: Boolean = true,
    minHeight: Dp = 56.dp,
    radius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    style: TextStyle = FidyoType.button,
    /** Extra gegeven rechts in de knop, achter een streepje. */
    detail: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val look = LocalFidyoLook.current
    val shape = RoundedCornerShape(radius)
    // Kleine knoppen hebben een groter tikvlak dan ze tonen; daar zou het verloop buiten de knop vallen.
    val gradient = kind == ButtonKind.PRIMARY && enabled && minHeight >= 48.dp
    val interactions = remember { MutableInteractionSource() }
    val (container, content) = when (kind) {
        ButtonKind.PRIMARY -> (if (gradient) Color.Transparent else colors.primary) to colors.onPrimary
        ButtonKind.TONAL -> colors.primaryContainer to colors.onPrimaryContainer
        ButtonKind.OUTLINED -> colors.surface to colors.primary
        ButtonKind.DANGER -> colors.error to colors.onError
        ButtonKind.TEXT -> Color.Transparent to colors.primary
        ButtonKind.ON_ACTIVE -> Color.Transparent to look.onActive
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = if (kind == ButtonKind.TEXT || kind == ButtonKind.ON_ACTIVE) Color.Transparent else colors.surfaceVariant,
            disabledContentColor = if (kind == ButtonKind.ON_ACTIVE) look.onActive.copy(alpha = 0.7f) else colors.onSurfaceVariant,
        ),
        elevation = null,
        border = if (kind == ButtonKind.OUTLINED) BorderStroke(1.dp, colors.outline) else null,
        contentPadding = contentPadding,
        interactionSource = interactions,
        modifier = modifier.heightIn(min = minHeight).focusRing(interactions, radius)
            .then(if (gradient) Modifier.background(Brush.linearGradient(look.button), shape) else Modifier),
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            style = style,
            textAlign = if (detail == null) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.weight(1f, fill = detail != null),
        )
        if (detail != null) {
            Box(Modifier.size(width = 1.dp, height = 24.dp).background(LocalContentColor.current.copy(alpha = 0.35f)))
            Text(detail, style = FidyoType.smallButton, modifier = Modifier.padding(start = 20.dp, end = 10.dp))
        }
        if (trailingIcon != null) {
            Spacer(Modifier.width(8.dp))
            Icon(painterResource(trailingIcon), contentDescription = null, Modifier.size(22.dp))
        }
    }
}

/** Knop met alleen een icoon; [description] vertelt een schermlezer wat hij doet. */
@Composable
fun IconAction(
    @DrawableRes icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val interactions = remember { MutableInteractionSource() }
    IconButton(onClick, modifier.size(48.dp).focusRing(interactions, 24.dp), interactionSource = interactions) {
        Icon(
            painterResource(icon),
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** Zichtbare rand rond het onderdeel dat met een toetsenbord is gekozen. */
@Composable
fun Modifier.focusRing(interactions: InteractionSource, radius: Dp): Modifier {
    val focused by interactions.collectIsFocusedAsState()
    if (!focused) return this
    val color = MaterialTheme.colorScheme.primary
    return drawWithContent {
        drawContent()
        // 2 dp ruimte plus de halve lijndikte.
        val outset = 3.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(-outset, -outset),
            size = Size(size.width + 2 * outset, size.height + 2 * outset),
            cornerRadius = CornerRadius(radius.toPx() + outset),
            style = Stroke(2.dp.toPx()),
        )
    }
}
