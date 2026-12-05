package org.lineageos.pctexteditor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.automirrored.outlined.WrapText
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FilePresent
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.lineageos.pctexteditor.ChangeAnswer
import org.lineageos.pctexteditor.CloseAnswer
import org.lineageos.pctexteditor.EditorDialog
import org.lineageos.pctexteditor.EditorSettings
import org.lineageos.pctexteditor.EditorViewModel
import org.lineageos.pctexteditor.R
import org.lineageos.pctexteditor.ThemeMode

/** Shows the dialog the view model asks for; each kind has its own composable. */
@Composable
fun EditorDialogs(vm: EditorViewModel) {
    when (val dialog = vm.dialog) {
        is EditorDialog.ConfirmLarge -> LargeFileDialog(dialog.name, vm::confirmLarge)
        is EditorDialog.SaveChanges -> SaveChangesDialog(dialog.name, vm::answerClose)
        is EditorDialog.EncodingLoss -> EncodingLossDialog(dialog.encoding.label, vm::answerEncodingLoss)
        EditorDialog.Settings -> SettingsDialog(vm.settings, vm::updateSettings, vm::dismissDialog)
        is EditorDialog.FileChanged -> FileChangedDialog(dialog.name, vm::answerFileChanged, vm::dismissDialog)
        null -> Unit
    }
}

@Composable
private fun LargeFileDialog(name: String, onAnswer: (Boolean) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAnswer(false) },
        icon = { DialogIcon(Icons.Outlined.FilePresent, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer) },
        title = { Text(stringResource(R.string.large_file_title), fontWeight = FontWeight.SemiBold) },
        text = { Text(stringResource(R.string.large_file_message, name)) },
        confirmButton = { Button(onClick = { onAnswer(true) }) { Text(stringResource(R.string.open_anyway)) } },
        dismissButton = { TextButton(onClick = { onAnswer(false) }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun SaveChangesDialog(name: String, onAnswer: (CloseAnswer) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAnswer(CloseAnswer.CANCEL) },
        icon = { DialogIcon(Icons.Outlined.Save) },
        title = { Text(stringResource(R.string.save_changes_title), fontWeight = FontWeight.SemiBold) },
        text = { Text(stringResource(R.string.save_changes_message, name)) },
        confirmButton = {
            Button(onClick = { onAnswer(CloseAnswer.SAVE) }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onAnswer(CloseAnswer.CANCEL) }) { Text(stringResource(R.string.cancel)) }
                TextButton(onClick = { onAnswer(CloseAnswer.DISCARD) }) { Text(stringResource(R.string.dont_save)) }
            }
        },
    )
}

/** Another app changed a file this tab has unsaved changes for. Dismissing leaves both as they are. */
@Composable
private fun FileChangedDialog(name: String, onAnswer: (ChangeAnswer) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { DialogIcon(Icons.Outlined.Sync, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer) },
        title = { Text(stringResource(R.string.file_changed_title), fontWeight = FontWeight.SemiBold) },
        text = { Text(stringResource(R.string.file_changed_message, name)) },
        confirmButton = {
            Button(onClick = { onAnswer(ChangeAnswer.LOAD_THEIRS) }) { Text(stringResource(R.string.file_changed_load)) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onAnswer(ChangeAnswer.COPY_MINE) }) { Text(stringResource(R.string.file_changed_copy)) }
                TextButton(onClick = { onAnswer(ChangeAnswer.KEEP_MINE) }) { Text(stringResource(R.string.file_changed_keep)) }
            }
        },
    )
}

@Composable
private fun EncodingLossDialog(encoding: String, onAnswer: (Boolean) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAnswer(false) },
        icon = { DialogIcon(Icons.Outlined.Language, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer) },
        title = { Text(stringResource(R.string.encoding_loss_title), fontWeight = FontWeight.SemiBold) },
        text = { Text(stringResource(R.string.encoding_loss_message, encoding)) },
        confirmButton = { Button(onClick = { onAnswer(true) }) { Text(stringResource(R.string.save_utf8)) } },
        dismissButton = { TextButton(onClick = { onAnswer(false) }) { Text(stringResource(R.string.cancel)) } },
    )
}

private val THEME_LABELS = mapOf(
    ThemeMode.SYSTEM to R.string.theme_system,
    ThemeMode.LIGHT to R.string.theme_light,
    ThemeMode.DARK to R.string.theme_dark,
)

@Composable
private fun SettingsDialog(
    settings: EditorSettings,
    onChange: ((EditorSettings) -> EditorSettings) -> Unit,
    onDone: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDone,
        icon = { DialogIcon(Icons.Outlined.Settings) },
        title = { Text(stringResource(R.string.settings_title), fontWeight = FontWeight.SemiBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle(R.string.appearance_section)
                SettingsGroup {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.theme_label), style = MaterialTheme.typography.bodyMedium)
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = settings.theme == mode,
                                    onClick = { onChange { it.copy(theme = mode) } },
                                    shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                                    label = { Text(stringResource(THEME_LABELS.getValue(mode))) },
                                )
                            }
                        }
                        Text(stringResource(R.string.font_size, settings.fontSize), style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = settings.fontSize.toFloat(),
                            onValueChange = { size -> onChange { it.copy(fontSize = size.roundToInt()) } },
                            valueRange = EditorSettings.FONT_SIZES.first.toFloat()..EditorSettings.FONT_SIZES.last.toFloat(),
                            steps = EditorSettings.FONT_SIZES.last - EditorSettings.FONT_SIZES.first - 1,
                        )
                    }
                }
                SectionTitle(R.string.editor_section)
                SettingsGroup {
                    SwitchRow(Icons.Outlined.FormatListNumbered, R.string.action_line_numbers, settings.lineNumbers) { on ->
                        onChange { it.copy(lineNumbers = on) }
                    }
                    SwitchRow(Icons.AutoMirrored.Outlined.WrapText, R.string.action_word_wrap, settings.wordWrap) { on ->
                        onChange { it.copy(wordWrap = on) }
                    }
                    SwitchRow(Icons.Outlined.Code, R.string.action_syntax, settings.syntaxHighlighting) { on ->
                        onChange { it.copy(syntaxHighlighting = on) }
                    }
                    SwitchRow(Icons.Outlined.Autorenew, R.string.action_auto_save, settings.autoSave) { on ->
                        onChange { it.copy(autoSave = on) }
                    }
                    SwitchRow(Icons.AutoMirrored.Outlined.ViewSidebar, R.string.show_sidebar, settings.sidebarOnStart) { on ->
                        onChange { it.copy(sidebarOnStart = on) }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDone) { Text(stringResource(R.string.done)) } },
    )
}

/** Settings that belong together, on a rounded tonal card. */
@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RowShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(vertical = 4.dp),
        content = content,
    )
}

@Composable
private fun SectionTitle(label: Int) {
    Text(
        stringResource(label),
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
}

/** A switch row: icon in a tonal circle, the label, the switch; the whole row toggles it. */
@Composable
private fun SwitchRow(icon: ImageVector, label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp).clip(RowShape).background(hoverColor(isHovered))
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = ripple()) { onChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, size = 36.dp)
        Spacer(Modifier.width(14.dp))
        Text(stringResource(label), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
