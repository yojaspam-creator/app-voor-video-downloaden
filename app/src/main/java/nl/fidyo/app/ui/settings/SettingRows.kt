package nl.fidyo.app.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import nl.fidyo.app.R
import nl.fidyo.app.ui.components.ButtonKind
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.FidyoCard
import nl.fidyo.app.ui.components.FidyoDialog
import nl.fidyo.app.ui.theme.FidyoType

/** Een kaart met rijen die bij elkaar horen. Elke rij heeft dezelfde opbouw: icoon, naam, stand, bediening. */
@Composable
internal fun SettingGroup(title: Int, rows: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(title),
            style = FidyoType.smallButton,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp).semantics { heading() },
        )
        FidyoCard(content = rows)
    }
}

/** Begint onder de tekst, niet onder het icoon. */
@Composable
internal fun RowDivider() = HorizontalDivider(Modifier.padding(start = 62.dp))

@Composable
internal fun SettingRow(
    @DrawableRes icon: Int,
    title: String,
    detail: String,
    modifier: Modifier = Modifier,
    detailModifier: Modifier = Modifier,
    detailColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trailing: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).background(colors.primaryContainer, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = FidyoType.cardTitle, color = colors.onSurface)
            Text(detail, style = FidyoType.hint, color = detailColor, modifier = detailModifier)
        }
        trailing()
    }
}

/** De hele rij is één schakelaar, ook voor een schermlezer. */
@Composable
internal fun SwitchRow(icon: Int, title: Int, detail: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    SettingRow(
        icon,
        stringResource(title),
        stringResource(detail),
        Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange),
    ) {
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                uncheckedThumbColor = colors.onSurfaceVariant,
                uncheckedTrackColor = colors.surfaceVariant,
                uncheckedBorderColor = colors.outline,
            ),
        )
    }
}

/** Toont de huidige keuze; de opties staan in een venster. */
@Composable
internal fun <T> ChoiceRow(
    icon: Int,
    title: Int,
    options: List<T>,
    selected: T,
    text: @Composable (T) -> String,
    explanation: (T) -> Int?,
    onSelect: (T) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    SettingRow(icon, stringResource(title), text(selected), Modifier.clickable(role = Role.Button) { open = true }) {
        Icon(
            painterResource(R.drawable.ic_more),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
    if (!open) return
    FidyoDialog(onDismiss = { open = false }, horizontalAlignment = Alignment.Start) {
        Text(
            stringResource(title),
            style = FidyoType.title,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 14.dp, bottom = 12.dp).semantics { heading() },
        )
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            options.forEach { option ->
                Option(text(option), explanation(option)?.let { stringResource(it) }, option == selected) {
                    open = false
                    onSelect(option)
                }
            }
        }
        FidyoButton(
            stringResource(R.string.cancel),
            { open = false },
            Modifier.align(Alignment.End).padding(top = 6.dp),
            kind = ButtonKind.TEXT,
            minHeight = 48.dp,
            style = FidyoType.cardTitle,
        )
    }
}

@Composable
private fun Option(text: String, explanation: String?, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val content = if (selected) colors.onPrimaryContainer else colors.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.primaryContainer else Color.Transparent)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 54.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text, style = FidyoType.cardTitle, color = content)
            if (explanation != null) {
                Text(explanation, style = FidyoType.hint, color = if (selected) content else colors.onSurfaceVariant)
            }
        }
        if (selected) {
            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(20.dp), tint = colors.primary)
        }
    }
}
