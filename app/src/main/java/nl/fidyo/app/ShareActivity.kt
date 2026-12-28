package nl.fidyo.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.LinkParser
import nl.fidyo.app.core.LinkResult
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.Platform
import nl.fidyo.app.data.Settings
import nl.fidyo.app.ui.missingPermissions
import nl.fidyo.app.ui.share.ShareSheet
import nl.fidyo.app.ui.theme.FidyoTheme
import nl.fidyo.app.ui.theme.isDark

/** Het deelmenu van andere apps komt hier uit. */
class ShareActivity : ComponentActivity() {
    private val container by lazy { (application as FidyoApp).container }
    private val shared by lazy { intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty() }
    private var format: MediaFormat? = null
    private var busy by mutableStateOf(false)
    private var problem by mutableStateOf<FidyoError?>(null)

    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        // Zonder meldingen werkt downloaden ook.
        format?.let(::start)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        format = savedInstanceState?.getString(KEY_FORMAT)?.let(MediaFormat::valueOf)
        val link = LinkParser.parse(shared)
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle(Settings())
            FidyoTheme(settings.theme.isDark(), settings.dynamicColor) {
                ShareSheet(
                    link = problem?.let(LinkResult::Invalid) ?: link,
                    defaults = settings.defaults,
                    busy = busy,
                    onDownload = ::download,
                    onMore = ::openApp,
                    onDismiss = ::finish,
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_FORMAT, format?.name)
    }

    private fun download(chosen: MediaFormat) {
        format = chosen
        val missing = missingPermissions()
        if (missing.isEmpty()) start(chosen) else permissions.launch(missing)
    }

    private fun start(chosen: MediaFormat) {
        val link = LinkParser.parse(shared) as? LinkResult.Valid ?: return
        if (busy) return
        if (container.library.needsStoragePermission) {
            problem = FidyoError.STORAGE_PERMISSION
            return
        }
        busy = true
        // In de scope van de app: een gedraaid scherm mag de download niet laten vallen.
        container.scope.launch {
            val options = container.settings.settings.first().defaults.copy(format = chosen)
            container.queue.enqueueDirect(link.url, link.platform, getString(R.string.direct_title, link.platform.label), options)
        }.invokeOnCompletion { error ->
            if (error == null) Toast.makeText(applicationContext, R.string.download_started, Toast.LENGTH_SHORT).show()
            // Pas sluiten als de dienst loopt; vanaf de achtergrond mag die niet starten.
            finish()
        }
    }

    private fun openApp() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .setAction(Intent.ACTION_SEND)
                .putExtra(Intent.EXTRA_TEXT, shared)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        finish()
    }

    private val Platform.label: String
        get() = when (this) {
            Platform.YOUTUBE -> "YouTube"
            Platform.TIKTOK -> "TikTok"
            Platform.INSTAGRAM -> "Instagram"
        }

    private companion object {
        const val KEY_FORMAT = "formaat"
    }
}
