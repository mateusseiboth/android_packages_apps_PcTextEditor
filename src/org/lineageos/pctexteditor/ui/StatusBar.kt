package org.lineageos.pctexteditor.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardReturn
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.lineageos.pctexteditor.R
import org.lineageos.pctexteditor.TabDocument
import org.lineageos.pctexteditor.core.LineEnding
import org.lineageos.pctexteditor.core.SyntaxLanguage
import org.lineageos.pctexteditor.core.TabInfo
import org.lineageos.pctexteditor.core.TextEncoding
import org.lineageos.pctexteditor.core.TextLines

data class StatusActions(
    val onReopen: (TextEncoding) -> Unit,
    val onSaveEncoding: (TextEncoding) -> Unit,
    val onLineEnding: (LineEnding) -> Unit,
)

/** Language on the left; cursor position, encoding and line breaks of the selected tab on the right, as pills. */
@Composable
fun StatusBar(tab: TabInfo, doc: TabDocument, language: SyntaxLanguage?, actions: StatusActions) {
    val position = TextLines.positionOf(doc.state.text, doc.state.selection.start)
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(
            Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StatusChip(Icons.Outlined.Code, language?.name ?: stringResource(R.string.plain_text))
            Spacer(Modifier.weight(1f))
            StatusChip(Icons.Outlined.TextFields, stringResource(R.string.status_position, position.line, position.column))
            EncodingMenu(tab, actions)
            LineEndingMenu(tab, actions)
        }
    }
}

@Composable
private fun EncodingMenu(tab: TabInfo, actions: StatusActions) {
    var open by remember { mutableStateOf(false) }
    Box {
        StatusChip(Icons.Outlined.Language, tab.encoding.label, onClick = { open = true })
        StatusDropdown(open, onDismiss = { open = false }) {
            MenuHeader(R.string.encoding_reopen)
            TextEncoding.entries.forEach { encoding ->
                DropdownMenuItem(text = { Text(encoding.label) }, onClick = {
                    open = false
                    actions.onReopen(encoding)
                })
            }
            HorizontalDivider(Modifier.padding(vertical = 4.dp, horizontal = 12.dp))
            MenuHeader(R.string.encoding_save)
            TextEncoding.entries.forEach { encoding ->
                DropdownMenuItem(text = { Text(encoding.label) }, onClick = {
                    open = false
                    actions.onSaveEncoding(encoding)
                })
            }
        }
    }
}

@Composable
private fun LineEndingMenu(tab: TabInfo, actions: StatusActions) {
    var open by remember { mutableStateOf(false) }
    Box {
        StatusChip(Icons.AutoMirrored.Outlined.KeyboardReturn, tab.lineEnding.label, onClick = { open = true })
        StatusDropdown(open, onDismiss = { open = false }) {
            MenuHeader(R.string.line_breaks)
            LineEnding.entries.forEach { ending ->
                DropdownMenuItem(text = { Text(ending.label) }, onClick = {
                    open = false
                    actions.onLineEnding(ending)
                })
            }
        }
    }
}

@Composable
private fun StatusDropdown(open: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    DropdownMenu(
        expanded = open,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        content()
    }
}

/** A rounded pill of the status bar; with [onClick] it opens a menu and shows a small arrow. */
@Composable
private fun StatusChip(icon: ImageVector, text: String, onClick: (() -> Unit)? = null) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val clickModifier = onClick?.let { Modifier.clickable(interactionSource = interaction, indication = ripple(), onClick = it) } ?: Modifier
    Surface(
        shape = PillShape,
        color = hoverColor(isHovered && onClick != null, rest = MaterialTheme.colorScheme.surfaceContainerHigh),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            Modifier.clip(PillShape).hoverable(interaction).then(clickModifier)
                .padding(start = 10.dp, end = if (onClick != null) 6.dp else 12.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            onClick?.let { Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp)) }
        }
    }
}

@Composable
private fun MenuHeader(label: Int) {
    Text(
        stringResource(label),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}
