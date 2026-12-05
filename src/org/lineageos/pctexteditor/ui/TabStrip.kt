package org.lineageos.pctexteditor.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.lineageos.pctexteditor.R
import org.lineageos.pctexteditor.core.TabInfo

private val TAB_SHAPE = RoundedCornerShape(12.dp)

data class TabStripActions(
    val onSelect: (Long) -> Unit,
    val onClose: (Long) -> Unit,
    val onNewTab: () -> Unit,
    val onToggleSidebar: () -> Unit,
)

/** What sits at the end of a tab: its close button, the unsaved dot, or nothing. */
private enum class TabMark { CLOSE, DIRTY, NONE }

/** Under the pointer a tab offers its close button; otherwise an unsaved tab shows a dot. */
private fun markOf(isHovered: Boolean, isSelected: Boolean, isDirty: Boolean): TabMark =
    listOf(isHovered to TabMark.CLOSE, isDirty to TabMark.DIRTY, isSelected to TabMark.CLOSE)
        .firstOrNull { it.first }?.second ?: TabMark.NONE

private val TAB_MARKS: Map<TabMark, @Composable (TabInfo, TabStripActions) -> Unit> = mapOf(
    TabMark.CLOSE to { tab, actions ->
        IconButton(onClick = { actions.onClose(tab.id) }, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close_tab, tab.name), modifier = Modifier.size(16.dp))
        }
    },
    TabMark.DIRTY to { _, _ -> Box(Modifier.size(9.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)) },
    TabMark.NONE to { _, _ -> },
)

/** Browser-like tab strip: sidebar button, one rounded tab per file (a dot when unsaved), new tab, and the menu. */
@Composable
fun TabStrip(
    tabs: List<TabInfo>,
    selectedId: Long?,
    isDirty: (TabInfo) -> Boolean,
    actions: TabStripActions,
    menu: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = actions.onToggleSidebar) {
            Icon(Icons.AutoMirrored.Outlined.ViewSidebar, contentDescription = stringResource(R.string.action_sidebar))
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState()).padding(vertical = 6.dp, horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab -> key(tab.id) { EditorTabChip(tab, tab.id == selectedId, isDirty(tab), actions) } }
            }
            IconButton(onClick = actions.onNewTab) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_new_tab))
            }
        }
        menu()
    }
}

@Composable
private fun EditorTabChip(tab: TabInfo, isSelected: Boolean, isDirty: Boolean, actions: TabStripActions) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val colors = MaterialTheme.colorScheme
    val background = hoverColor(isHovered && !isSelected, rest = if (isSelected) colors.surface else colors.surfaceContainer)
    val elevation by animateDpAsState(if (isSelected) 2.dp else 0.dp, label = "tabElevation")
    val description = stringResource(R.string.unsaved_title, tab.name).takeIf { isDirty } ?: tab.name
    Row(
        Modifier.height(38.dp).widthIn(min = 132.dp, max = 240.dp)
            .shadow(elevation, TAB_SHAPE)
            .clip(TAB_SHAPE).background(background)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = ripple()) { actions.onSelect(tab.id) }
            .semantics { contentDescription = description }
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Description,
            contentDescription = null,
            tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            tab.name,
            modifier = Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(4.dp))
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            Crossfade(markOf(isHovered, isSelected, isDirty), label = "tabMark") { mark ->
                Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { TAB_MARKS.getValue(mark)(tab, actions) }
            }
        }
    }
}

data class MenuEntry(val label: Int, val icon: ImageVector? = null, val checked: Boolean? = null, val onClick: () -> Unit)

/** The overflow menu; entries with [MenuEntry.checked] show a check mark. A null entry is a divider. */
@Composable
fun OverflowMenu(entries: List<MenuEntry?>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            entries.forEach { entry -> MenuRow(entry) { open = false } }
        }
    }
}

@Composable
private fun MenuRow(entry: MenuEntry?, onDone: () -> Unit) {
    entry ?: return HorizontalDivider(Modifier.padding(vertical = 4.dp, horizontal = 12.dp))
    DropdownMenuItem(
        text = { Text(stringResource(entry.label)) },
        onClick = {
            onDone()
            entry.onClick()
        },
        leadingIcon = entry.icon?.let { icon -> { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) } },
        trailingIcon = entry.checked?.let { checked -> { CheckMark(checked) } },
    )
}

@Composable
private fun CheckMark(checked: Boolean) {
    Box(Modifier.size(20.dp)) {
        if (checked) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}
