package nl.fidyo.app.ui.theme

import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class ThemeTest {
    @Test
    fun `eigen kleuren hebben genoeg contrast`() {
        assertTrue(FidyoLight.isReadable())
        assertTrue(FidyoDark.isReadable())
    }

    @Test
    fun `tekst op de verlopen heeft genoeg contrast`() {
        for ((look, colors) in listOf(LookLight to FidyoLight, LookDark to FidyoDark)) {
            val pairs = look.button.map { colors.onPrimary to it } + look.active.map { look.onActive to it } +
                (colors.onBackground to look.glow) + (colors.onSurfaceVariant to look.glow)
            for ((text, behind) in pairs) {
                assertTrue(ColorUtils.calculateContrast(text.toArgb(), behind.toArgb()) >= 4.5)
            }
        }
    }

    @Test
    fun `slecht leesbare systeemkleuren worden herkend`() {
        assertFalse(FidyoLight.copy(primary = FidyoLight.outlineVariant).isReadable())
        assertFalse(FidyoDark.copy(onSurfaceVariant = FidyoDark.outline).isReadable())
    }
}
