package nl.fidyo.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import nl.fidyo.app.data.ThemeMode

/** Wat het ontwerp naast de Material-kleuren nodig heeft: [glow] is het verloop bovenaan Nieuw. */
@Immutable
data class FidyoLook(val dark: Boolean, val glow: Color)

val LocalFidyoLook = staticCompositionLocalOf { FidyoLook(dark = false, glow = GlowLight) }

@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun FidyoTheme(dark: Boolean, dynamicColor: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val wallpaper = remember(dark, dynamicColor, configuration) {
        if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            scheme.takeIf { it.isReadable() }
        } else {
            null
        }
    }
    val colors = wallpaper ?: if (dark) FidyoDark else FidyoLight
    val glow = wallpaper?.surfaceContainer ?: if (dark) GlowDark else GlowLight
    CompositionLocalProvider(LocalFidyoLook provides FidyoLook(dark, glow)) {
        MaterialTheme(colorScheme = colors, typography = FidyoTypography, content = content)
    }
}

/** Systeemkleuren verschillen per fabrikant; bij te weinig contrast gebruikt FIDYO de eigen kleuren. */
internal fun ColorScheme.isReadable(): Boolean = listOf(
    onPrimary to primary,
    onPrimaryContainer to primaryContainer,
    onBackground to background,
    onSurface to surface,
    onSurfaceVariant to background,
    onSurfaceVariant to surface,
    onSurfaceVariant to surfaceVariant,
    primary to background,
    primary to surface,
    error to background,
    error to surface,
    onError to error,
    onErrorContainer to errorContainer,
).all { (text, behind) -> ColorUtils.calculateContrast(text.toArgb(), behind.toArgb()) >= MIN_CONTRAST }

private const val MIN_CONTRAST = 4.5
