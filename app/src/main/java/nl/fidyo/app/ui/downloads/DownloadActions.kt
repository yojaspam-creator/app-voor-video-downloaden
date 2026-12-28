package nl.fidyo.app.ui.downloads

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import nl.fidyo.app.R
import nl.fidyo.app.data.DownloadEntity

data class DownloadActions(
    val open: (DownloadEntity) -> Unit = {},
    val share: (DownloadEntity) -> Unit = {},
    val cancel: (DownloadEntity) -> Unit = {},
    val retry: (DownloadEntity) -> Unit = {},
    val update: (DownloadEntity) -> Unit = {},
    val delete: (DownloadEntity) -> Unit = {},
    val new: () -> Unit = {},
)

/** Wat je met een download kunt doen, in de lijst en op het scherm waar hij is gestart. */
fun DownloadsViewModel.actions(context: Context, onMessage: (Int) -> Unit, onNew: () -> Unit) = DownloadActions(
    open = { item -> withFile(item, onMessage) { context.openFile(it, item, onMessage) } },
    share = { item -> withFile(item, onMessage) { context.shareFile(it, item) } },
    cancel = { cancel(it) },
    retry = { retry(it) },
    update = { updateAndRetry(it, onMessage) },
    new = onNew,
)

private fun Context.openFile(uri: Uri, download: DownloadEntity, onMessage: (Int) -> Unit) {
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, download.format.mimeType)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onMessage(R.string.no_app)
    }
}

private fun Context.shareFile(uri: Uri, download: DownloadEntity) {
    val intent = Intent(Intent.ACTION_SEND)
        .setType(download.format.mimeType)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    startActivity(Intent.createChooser(intent, download.title))
}
