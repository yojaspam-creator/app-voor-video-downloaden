package nl.fidyo.app.ui.home

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Duration
import nl.fidyo.app.AppContainer
import nl.fidyo.app.core.FidyoError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class HomeViewModelTest {
    private val viewModel = HomeViewModel(AppContainer(ApplicationProvider.getApplicationContext()))
    private val state get() = viewModel.state.value

    private fun pause(milliseconds: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(milliseconds))

    @Test
    fun `plakken haalt de link uit een hele zin en wacht op ophalen`() {
        assertTrue(viewModel.paste("Kijk deze eens https://youtu.be/jNQXAC9IVRw?si=abc leuk toch"))
        pause(5_000)
        assertEquals("https://www.youtube.com/watch?v=jNQXAC9IVRw", state.text)
        assertEquals(Preview.Empty, state.preview)
    }

    @Test
    fun `plakken zonder link laat het veld leeg`() {
        assertFalse(viewModel.paste("boodschappenlijst"))
        assertFalse(viewModel.paste(""))
        assertEquals(HomeState(), state)
    }

    @Test
    fun `een link van een andere site geeft direct uitleg`() {
        assertTrue(viewModel.paste("https://vimeo.com/1"))
        assertEquals(Preview.Failed(FidyoError.UNSUPPORTED_SITE), state.preview)
    }

    @Test
    fun `typen geeft pas uitleg als het even stilvalt`() {
        viewModel.setText("https://you")
        pause(500)
        assertEquals(Preview.Empty, state.preview)
        viewModel.setText("https://youtube.com/")
        pause(1_500)
        assertEquals(Preview.Failed(FidyoError.NOT_A_SINGLE_VIDEO), state.preview)
        viewModel.setText("")
        pause(5_000)
        assertEquals(Preview.Empty, state.preview)
    }
}
