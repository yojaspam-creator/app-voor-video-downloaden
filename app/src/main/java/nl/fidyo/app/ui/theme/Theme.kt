package nl.fidyo.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import nl.fidyo.app.data.ThemeMode

// Voorlopige kleuren. Het definitieve ontwerp vervangt alleen dit bestand en de onderdelen in ui/components.
private val LightColors = lightColorScheme(
    primary = Color(0xFF0B5C5E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC4EBEA),
    onPrimaryContainer = Color(0xFF002021),
    secondaryContainer = Color(0xFFDAE5E4),
    onSecondaryContainer = Color(0xFF141D1D),
    background = Color(0xFFFBFCFB),
    surface = Color(0xFFFBFCFB),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AD3D3),
    onPrimary = Color(0xFF003738),
    primaryContainer = Color(0xFF004F51),
    onPrimaryContainer = Color(0xFFC4EBEA),
    secondaryContainer = Color(0xFF334140),
    onSecondaryContainer = Color(0xFFDAE5E4),
    background = Color(0xFF101414),
    surface = Color(0xFF101414),
)

@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun FidyoTheme(dark: Boolean, dynamicColor: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, content = content)
}
