package nl.fidyo.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import nl.fidyo.app.R

private val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_500, FontWeight.W500),
    Font(R.font.plus_jakarta_sans_600, FontWeight.W600),
    Font(R.font.plus_jakarta_sans_700, FontWeight.W700),
    Font(R.font.plus_jakarta_sans_800, FontWeight.W800),
)

private fun style(size: Double, weight: Int, lineHeight: Int) = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = when {
        size >= 26 -> (-0.85).sp
        size >= 16 -> (-0.3).sp
        else -> (-0.1).sp
    },
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** Tekststijlen uit hoofdstuk 3 van de ontwerpgids. */
object FidyoType {
    val screenTitle = style(29.0, 800, 36)
    val statusTitle = style(27.0, 800, 34)
    val emptyTitle = style(26.0, 800, 34)
    val dialogTitle = style(22.0, 800, 29)
    val title = style(20.0, 800, 27)
    val section = style(19.0, 800, 26)
    val settingsSection = style(18.0, 800, 25)
    val button = style(16.0, 700, 24)
    val input = style(16.0, 500, 24)
    val percentage = style(16.0, 800, 24)
    val cardTitle = style(15.0, 700, 22)
    val body = style(15.0, 500, 23)
    val smallButton = style(14.0, 700, 20)
    val choice = style(14.0, 600, 20)
    val detail = style(14.0, 500, 21)
    val narrowChoice = style(13.0, 600, 18)
    val hint = style(13.0, 500, 18)
    /** Bij grote letters past "Instellingen" niet op één regel; dan met een koppelteken afbreken. */
    val navigation = style(12.5, 500, 18)
        .copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph, localeList = LocaleList("nl"))
    val label = style(12.0, 600, 16)
}

/** Voor de onderdelen die Material zelf tekent, zoals de snackbar. */
internal val FidyoTypography = Typography(
    bodyLarge = FidyoType.input,
    bodyMedium = FidyoType.detail,
    bodySmall = FidyoType.hint,
    labelLarge = FidyoType.smallButton,
    labelMedium = FidyoType.label,
)
