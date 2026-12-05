package org.lineageos.pctexteditor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.time.ZoneId
import java.util.Date
import org.lineageos.pctexteditor.R
import org.lineageos.pctexteditor.core.RecentDay
import org.lineageos.pctexteditor.core.RecentFile
import org.lineageos.pctexteditor.core.RecentFiles

data class SidebarActions(
    val onOpenFile: () -> Unit,
    val onOpenRecent: (RecentFile) -> Unit,
    val onRemoveRecent: (String) -> Unit,
)

/** The app's name, "Open file" and the recent files, newest first. */
@Composable
fun Sidebar(recent: List<RecentFile>, actions: SidebarActions) {
    Column(
        Modifier.width(272.dp).fillMaxHeight().padding(start = 12.dp, end = 8.dp, top = 14.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.padding(start = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                Icons.Filled.EditNote,
                size = 40.dp,
                shape = RoundedCornerShape(12.dp),
                container = MaterialTheme.colorScheme.primary,
                content = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        FilledTonalButton(onClick = actions.onOpenFile, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_open))
        }
        Text(
            stringResource(R.string.recent_files),
            modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 2.dp),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        RecentList(recent, actions)
    }
}

@Composable
private fun RecentList(recent: List<RecentFile>, actions: SidebarActions) {
    if (recent.isEmpty()) return RecentEmpty()
    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items(recent, key = { it.uri }) { file -> RecentRow(file, actions) }
    }
}

/** No recent file yet: a small icon in a tinted circle and the hint. */
@Composable
private fun RecentEmpty() {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp, start = 12.dp, end = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        IconBadge(Icons.Outlined.History, size = 56.dp)
        Spacer(Modifier.size(12.dp))
        Text(
            stringResource(R.string.recent_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** A recent file: a tonal file icon, name and when it was last viewed; the remove button shows under the pointer. */
@Composable
private fun RecentRow(file: RecentFile, actions: SidebarActions) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier.fillMaxWidth().clip(RowShape).background(hoverColor(isHovered)).hoverable(interaction)
            .clickable(interactionSource = interaction, indication = ripple()) { actions.onOpenRecent(file) }
            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(Icons.AutoMirrored.Outlined.InsertDriveFile, size = 36.dp, shape = RoundedCornerShape(10.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(file.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                lastViewedLabel(file.openedAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(Modifier.alpha(if (isHovered) 1f else 0f)) {
            IconButton(onClick = { actions.onRemoveRecent(file.uri) }, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.recent_remove),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun lastViewedLabel(openedAt: Long): String {
    val day = RecentFiles.dayOf(openedAt, System.currentTimeMillis(), ZoneId.systemDefault())
    val labels = mapOf(
        RecentDay.TODAY to stringResource(R.string.recent_today),
        RecentDay.YESTERDAY to stringResource(R.string.recent_yesterday),
        RecentDay.EARLIER to stringResource(R.string.recent_earlier, DateFormat.getDateInstance().format(Date(openedAt))),
    )
    return labels.getValue(day)
}
