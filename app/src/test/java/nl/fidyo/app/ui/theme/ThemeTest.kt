package nl.fidyo.app.ui.theme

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
    fun `slecht leesbare systeemkleuren worden herkend`() {
        assertFalse(FidyoLight.copy(primary = FidyoLight.outlineVariant).isReadable())
        assertFalse(FidyoDark.copy(onSurfaceVariant = FidyoDark.outline).isReadable())
    }
}
