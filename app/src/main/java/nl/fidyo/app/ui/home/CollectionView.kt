package nl.fidyo.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.fidyo.app.R
import nl.fidyo.app.core.CollectionItem
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.MediaCollection
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.ui.components.FidyoButton
import nl.fidyo.app.ui.components.FormatChoice
import nl.fidyo.app.ui.components.MaxContentWidth
import nl.fidyo.app.ui.components.PagePadding
import nl.fidyo.app.ui.components.Thumbnail
import nl.fidyo.app.ui.formatDuration
import nl.fidyo.app.ui.qualityText
import nl.fidyo.app.ui.theme.FidyoType
import androidx.compose.ui.platform.LocalResources

/** Aanvinken wat je wilt uit een afspeellijst of bericht. [header] scrollt mee. */
@Composable
internal fun ColumnScope.CollectionView(
    collection: MediaCollection,
    selected: Set<Int>,
    options: DownloadOptions,
    actions: HomeActions,
    header: @Composable () -> Unit,
) {
    val items = collection.items
    val hasVideo = items.any { !it.isPhoto }
    LazyColumn(
        Modifier.weight(1f, fill = false).widthIn(max = MaxContentWidth),
        contentPadding = PaddingValues(start = PagePadding, end = PagePadding, top = 14.dp, bottom = 16.dp),
    ) {
        item(key = "kop") {
            Column {
                header()
                Summary(collection)
                if (hasVideo) {
                    FormatChoice(options.format, { actions.changeOptions(options.copy(format = it)) })
                    Text(
                        stringResource(R.string.collection_quality, LocalResources.current.qualityText(options).orEmpty()),
                        style = FidyoType.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 9.dp),
                    )
                }
                if (items.any { it.isPhoto }) {
                    Text(
                        stringResource(R.string.collection_photos),
                        style = FidyoType.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                SelectAll(items.size, selected.size, actions.selectAll)
            }
        }
        itemsIndexed(items, key = { index, _ -> index }) { index, item ->
            ItemRow(item, index in selected) { actions.toggleItem(index) }
        }
    }
}

@Composable
private fun Summary(collection: MediaCollection) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(top = 20.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            collection.title,
            style = FidyoType.title,
            color = colors.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        val count = collection.items.size
        Text(
            listOfNotNull(
                collection.uploader,
                if (collection.total > count) {
                    stringResource(R.string.collection_first, count, collection.total)
                } else {
                    stringResource(R.string.collection_count, count)
                },
            ).joinToString(" · "),
            style = FidyoType.detail,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun SelectAll(count: Int, selected: Int, onSelectAll: (Boolean) -> Unit) {
    val state = when (selected) {
        0 -> ToggleableState.Off
        count -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(16.dp))
            .toggleable(value = selected == count, role = Role.Checkbox) { onSelectAll(it) }
            .heightIn(min = 52.dp).padding(start = 4.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TriStateCheckbox(state, onClick = null, Modifier.padding(10.dp))
        Text(
            stringResource(R.string.collection_all),
            style = FidyoType.cardTitle,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
        )
        Text(
            stringResource(R.string.collection_selected, selected),
            style = FidyoType.detail,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ItemRow(item: CollectionItem, selected: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(18.dp))
            .background(if (selected) colors.primaryContainer else colors.surface)
            .toggleable(value = selected, role = Role.Checkbox) { onToggle() }
            .padding(start = 4.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(selected, onCheckedChange = null, Modifier.padding(10.dp))
        Thumbnail(
            item.thumbnailUrl,
            if (item.isPhoto) MediaFormat.JPG else MediaFormat.MP4,
            11.dp,
            Modifier.padding(start = 2.dp).size(76.dp, 50.dp),
        )
        Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val content = if (selected) colors.onPrimaryContainer else colors.onSurface
            Text(item.title, style = FidyoType.cardTitle, color = content, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                if (item.isPhoto) {
                    stringResource(R.string.photo)
                } else {
                    item.durationSeconds?.let { formatDuration(it.toLong()) } ?: stringResource(R.string.video)
                },
                style = FidyoType.hint,
                color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun CollectionBar(selected: Int, onDownload: () -> Unit) = FidyoButton(
    if (selected == 0) {
        stringResource(R.string.collection_none)
    } else {
        pluralStringResource(R.plurals.collection_download, selected, selected)
    },
    onDownload,
    Modifier.widthIn(max = MaxContentWidth).fillMaxWidth().padding(start = PagePadding, end = PagePadding, bottom = 12.dp),
    icon = if (selected == 0) null else R.drawable.ic_download,
    enabled = selected > 0,
)
