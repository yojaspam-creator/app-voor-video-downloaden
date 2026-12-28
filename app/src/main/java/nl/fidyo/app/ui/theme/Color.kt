package nl.fidyo.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val Night = Color(0xFF07091C)

internal val FidyoLight = lightColorScheme(
    primary = Color(0xFF503CE6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE9E6FF),
    onPrimaryContainer = Color(0xFF282098),
    secondary = Color(0xFF535773),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1E4F6),
    onSecondaryContainer = Color(0xFF242844),
    tertiary = Color(0xFF14654D),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF5F6FE),
    onBackground = Color(0xFF18193B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF18193B),
    surfaceContainer = Color(0xFFE9EBF8),
    surfaceVariant = Color(0xFFE1E4F6),
    onSurfaceVariant = Color(0xFF575C77),
    outline = Color(0xFF8489A6),
    outlineVariant = Color(0xFFE3E5F2),
    error = Color(0xFFAC2637),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE2E5),
    onErrorContainer = Color(0xFF721626),
    inverseSurface = Color(0xFF18193B),
    inverseOnSurface = Color(0xFFF8F8FF),
    inversePrimary = Color(0xFFB3A7FF),
    scrim = Night,
)

internal val FidyoDark = darkColorScheme(
    primary = Color(0xFFB3A7FF),
    onPrimary = Color(0xFF221452),
    primaryContainer = Color(0xFF322D56),
    onPrimaryContainer = Color(0xFFE8E6FF),
    secondary = Color(0xFFC3C6E2),
    onSecondary = Color(0xFF242844),
    secondaryContainer = Color(0xFF343852),
    onSecondaryContainer = Color(0xFFE6E8FF),
    tertiary = Color(0xFF8CE4BF),
    onTertiary = Color(0xFF003827),
    background = Color(0xFF0C0D16),
    onBackground = Color(0xFFF8F8FF),
    surface = Color(0xFF171925),
    onSurface = Color(0xFFF8F8FF),
    surfaceContainer = Color(0xFF252738),
    surfaceVariant = Color(0xFF30334E),
    onSurfaceVariant = Color(0xFFB9BBCF),
    outline = Color(0xFF787D99),
    outlineVariant = Color(0xFF2B2C40),
    error = Color(0xFFFFB3B9),
    onError = Color(0xFF5E001A),
    errorContainer = Color(0xFF51222F),
    onErrorContainer = Color(0xFFFFE0E2),
    inverseSurface = Color(0xFFF8F8FF),
    inverseOnSurface = Color(0xFF18193B),
    inversePrimary = Color(0xFF503CE6),
    scrim = Night,
)

/** Logo en gezichtje houden altijd de merkkleur, ook met systeemkleuren. */
internal val LogoLight = Color(0xFF503CE6)
internal val LogoDark = Color(0xFFB3A7FF)

internal val LookLight = FidyoLook(
    dark = false,
    glow = Color(0xFFEAEBFF),
    button = listOf(Color(0xFF6649EF), Color(0xFF4432D9)),
    active = listOf(Color(0xFF6143EB), Color(0xFF3B31CE)),
    onActive = Color(0xFFFFFFFF),
)
internal val LookDark = FidyoLook(
    dark = true,
    glow = Color(0xFF1B1831),
    button = listOf(Color(0xFFC6B9FF), Color(0xFFAA9BFF)),
    active = listOf(Color(0xFF4633AA), Color(0xFF312483)),
    onActive = Color(0xFFFFFFFF),
)

/** Het vlak achter de tijdsduur ligt op een videobeeld en is daarom in beide thema's gelijk. */
val DurationBackground = Color(0xFF18193B)
val DurationText = Color(0xFFFFFFFF)
