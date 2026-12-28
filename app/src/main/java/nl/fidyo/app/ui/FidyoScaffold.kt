package nl.fidyo.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import nl.fidyo.app.R
import nl.fidyo.app.ui.components.focusRing
import nl.fidyo.app.ui.theme.FidyoType
import nl.fidyo.app.ui.theme.LocalFidyoLook

enum class Tab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    HOME(R.string.tab_home, R.drawable.ic_add),
    DOWNLOADS(R.string.tab_downloads, R.drawable.ic_download),
    SETTINGS(R.string.tab_settings, R.drawable.ic_settings),
}

/** Systeembalken en camera-uitsparing. Zonder het toetsenbord, anders schuift de navigatie daarmee omhoog. */
private val systemSpace: WindowInsets
    @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)

@Composable
fun FidyoScaffold(
    tab: Tab,
    onTab: (Tab) -> Unit,
    snackbar: SnackbarHostState,
    banner: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val glowEnd = with(LocalDensity.current) { 365.dp.toPx() }
    val background = Brush.verticalGradient(
        listOf(LocalFidyoLook.current.glow, MaterialTheme.colorScheme.background),
        endY = glowEnd,
    )
    Scaffold(
        modifier = Modifier.background(background),
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        bottomBar = {
            Column {
                banner()
                NavigationBar(tab, onTab)
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = systemSpace.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        content = content,
    )
}

@Composable
private fun NavigationBar(tab: Tab, onTab: (Tab) -> Unit) {
    Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier
                .windowInsetsPadding(
                    systemSpace.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                )
                .fillMaxWidth()
                .selectableGroup()
                .padding(horizontal = 4.dp),
        ) {
            Tab.entries.forEach { NavigationItem(it, it == tab, { onTab(it) }, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun NavigationItem(tab: Tab, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    val indicator by animateColorAsState(
        if (selected) colors.primaryContainer else colors.primaryContainer.copy(alpha = 0f), tween(180), label = "vlak",
    )
    val icon by animateColorAsState(
        if (selected) colors.primary else colors.onSurfaceVariant, tween(180), label = "icoon",
    )
    Column(
        modifier
            .heightIn(min = 80.dp)
            .selectable(selected, interactions, indication = null, role = Role.Tab, onClick = onClick)
            .padding(top = 12.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            Modifier
                .focusRing(interactions, 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(indicator)
                .size(width = 58.dp, height = 32.dp)
                .indication(interactions, ripple()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(tab.icon), contentDescription = null, tint = icon, modifier = Modifier.size(22.dp))
        }
        Text(
            stringResource(tab.label),
            style = FidyoType.navigation,
            fontWeight = if (selected) FontWeight.W800 else FontWeight.W500,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}
