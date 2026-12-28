package nl.fidyo.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val Night = Color(0xFF07091C)

internal val FidyoLight = lightColorScheme(
    primary = Color(0xFF4938E8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEBECFF),
    onPrimaryContainer = Color(0xFF282098),
    secondary = Color(0xFF535773),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1E4F6),
    onSecondaryContainer = Color(0xFF242844),
    tertiary = Color(0xFF14654D),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF7F8FF),
    onBackground = Color(0xFF16183C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF16183C),
    surfaceContainer = Color(0xFFF0F1FC),
    surfaceVariant = Color(0xFFE1E4F6),
    onSurfaceVariant = Color(0xFF525673),
    outline = Color(0xFF8185A3),
    outlineVariant = Color(0xFFDFE1F2),
    error = Color(0xFFAC2637),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE2E5),
    onErrorContainer = Color(0xFF721626),
    inverseSurface = Color(0xFF16183C),
    inverseOnSurface = Color(0xFFF3F2FF),
    inversePrimary = Color(0xFFBDB8FF),
    scrim = Night,
)

internal val FidyoDark = darkColorScheme(
    primary = Color(0xFFBDB8FF),
    onPrimary = Color(0xFF241B78),
    primaryContainer = Color(0xFF343065),
    onPrimaryContainer = Color(0xFFE8E6FF),
    secondary = Color(0xFFC3C6E2),
    onSecondary = Color(0xFF242844),
    secondaryContainer = Color(0xFF343852),
    onSecondaryContainer = Color(0xFFE6E8FF),
    tertiary = Color(0xFF8CE4BF),
    onTertiary = Color(0xFF003827),
    background = Color(0xFF101122),
    onBackground = Color(0xFFF3F2FF),
    surface = Color(0xFF191B31),
    onSurface = Color(0xFFF3F2FF),
    surfaceContainer = Color(0xFF22243E),
    surfaceVariant = Color(0xFF30334E),
    onSurfaceVariant = Color(0xFFC3C6E1),
    outline = Color(0xFF888DB2),
    outlineVariant = Color(0xFF383A56),
    error = Color(0xFFFFB3B9),
    onError = Color(0xFF5E001A),
    errorContainer = Color(0xFF51222F),
    onErrorContainer = Color(0xFFFFE0E2),
    inverseSurface = Color(0xFFF3F2FF),
    inverseOnSurface = Color(0xFF16183C),
    inversePrimary = Color(0xFF4938E8),
    scrim = Night,
)

internal val GlowLight = Color(0xFFECEEFF)
internal val GlowDark = Color(0xFF232544)

/** Het vlak achter de tijdsduur ligt op een videobeeld en is daarom in beide thema's gelijk. */
val DurationBackground = Color(0xFF16183C)
val DurationText = Color(0xFFFFFFFF)
