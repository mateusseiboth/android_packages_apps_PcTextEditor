package org.lineageos.pctexteditor.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import org.lineageos.pctexteditor.EditorViewModel
import org.lineageos.pctexteditor.R
import org.lineageos.pctexteditor.SaveAsRequest
import org.lineageos.pctexteditor.core.Shortcuts
import org.lineageos.pctexteditor.core.SyntaxLanguages

private const val CHANGE_CHECK_MILLIS = 5_000L
private val PANEL_SHAPE = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)

/** "Save as" through the system file picker, with a name and MIME type per request. */
private class CreateTextDocument : ActivityResultContract<SaveAsRequest, Uri?>() {
    override fun createIntent(context: Context, input: SaveAsRequest): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(input.mime)
            .putExtra(Intent.EXTRA_TITLE, input.name)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        intent?.data?.takeIf { resultCode == Activity.RESULT_OK }
}

@Composable
fun EditorScreen(vm: EditorViewModel) {
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val openFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { vm.openUri(it) }
    }
    // The picker's answer carries no tab: remember which tab asked.
    val pendingSaveAs = remember { mutableStateOf<SaveAsRequest?>(null) }
    val saveAs = rememberLauncherForActivityResult(CreateTextDocument()) { uri ->
        pendingSaveAs.value?.let { vm.onSaveAsPicked(it.tabId, uri) }
        pendingSaveAs.value = null
    }

    LaunchedEffect(Unit) {
        for (message in vm.messages) snackbar.showSnackbar(context.getString(message.text, *message.args.toTypedArray()))
    }
    LaunchedEffect(Unit) {
        for (request in vm.saveAsRequests) {
            pendingSaveAs.value = request
            saveAs.launch(request)
        }
    }
    LaunchedEffect(Unit) {
        for (request in vm.openRequests) openFiles.launch(arrayOf("*/*"))
    }
    WatchExternalChanges(vm)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.onPreviewKeyEvent { event ->
            val command = event.toChord()?.let(Shortcuts::commandFor) ?: return@onPreviewKeyEvent false
            vm.run(command)
            true
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)) {
            if (vm.sidebarVisible) {
                Sidebar(
                    vm.recent,
                    SidebarActions(
                        onOpenFile = { openFiles.launch(arrayOf("*/*")) },
                        onOpenRecent = vm::openRecent,
                        onRemoveRecent = vm::removeRecent,
                    ),
                )
            }
            EditorColumn(vm, Modifier.weight(1f))
        }
    }
    EditorDialogs(vm)
}

/** While the window is in front, open files are compared with what other apps may have written. */
@Composable
private fun WatchExternalChanges(vm: EditorViewModel) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                vm.checkExternalChanges()
                delay(CHANGE_CHECK_MILLIS)
            }
        }
    }
}

@Composable
private fun EditorColumn(vm: EditorViewModel, modifier: Modifier) {
    val tab = vm.tabs.selected
    val doc = tab?.let { vm.document(it.id) }
    Column(modifier.fillMaxSize()) {
        TabStrip(
            tabs = vm.tabs.tabs,
            selectedId = vm.tabs.selectedId,
            isDirty = vm::isDirty,
            actions = TabStripActions(
                onSelect = vm::select,
                onClose = vm::requestClose,
                onNewTab = { vm.newTab() },
                onToggleSidebar = { vm.sidebarVisible = !vm.sidebarVisible },
            ),
            menu = { EditorMenu(vm) },
        )
        Column(Modifier.weight(1f).fillMaxWidth().padding(end = 4.dp, bottom = 4.dp).clip(PANEL_SHAPE).background(MaterialTheme.colorScheme.surface)) {
            Box(Modifier.weight(1f)) {
                if (tab == null || doc == null) return@Box NoTabsState(vm)
                key(tab.id) {
                    LaunchedEffect(doc, vm.find.visible) { snapshotFlow { doc.state.text }.collect { vm.refreshFind() } }
                    EditorPane(
                        doc,
                        vm.settings,
                        vm.find,
                        SyntaxLanguages.forFileName(tab.name),
                        takesFocus = vm.dialog == null && !vm.find.visible,
                    )
                }
                if (vm.find.visible) {
                    FindBar(vm.find, findActions(vm), Modifier.align(Alignment.TopEnd).padding(12.dp))
                }
            }
            if (tab != null && doc != null) {
                StatusBar(
                    tab,
                    doc,
                    StatusActions(
                        onReopen = { vm.reopenWithEncoding(tab.id, it) },
                        onSaveEncoding = { vm.setSaveEncoding(tab.id, it) },
                        onLineEnding = { vm.setLineEnding(tab.id, it) },
                    ),
                )
            }
        }
    }
}

/** With no file open: an icon and the two ways to start. */
@Composable
private fun BoxScope.NoTabsState(vm: EditorViewModel) {
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(72.dp))
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { vm.newTab() }) { Text(stringResource(R.string.action_new_tab)) }
            OutlinedButton(onClick = { vm.openRequests.trySend(Unit) }) { Text(stringResource(R.string.action_open)) }
        }
    }
}

@Composable
private fun EditorMenu(vm: EditorViewModel) {
    val selected = vm.tabs.selectedId
    OverflowMenu(
        listOf(
            MenuEntry(R.string.action_new_tab) { vm.newTab() },
            MenuEntry(R.string.action_open) { vm.openRequests.trySend(Unit) },
            MenuEntry(R.string.action_save) { selected?.let(vm::save) },
            MenuEntry(R.string.action_save_as) { selected?.let(vm::requestSaveAs) },
            null,
            MenuEntry(R.string.action_find) { vm.openFind(replace = false) },
            MenuEntry(R.string.action_replace) { vm.openFind(replace = true) },
            null,
            MenuEntry(R.string.action_line_numbers, checked = vm.settings.lineNumbers) {
                vm.updateSettings { it.copy(lineNumbers = !it.lineNumbers) }
            },
            MenuEntry(R.string.action_word_wrap, checked = vm.settings.wordWrap) {
                vm.updateSettings { it.copy(wordWrap = !it.wordWrap) }
            },
            MenuEntry(R.string.action_syntax, checked = vm.settings.syntaxHighlighting) {
                vm.updateSettings { it.copy(syntaxHighlighting = !it.syntaxHighlighting) }
            },
            MenuEntry(R.string.action_auto_save, checked = vm.settings.autoSave) {
                vm.updateSettings { it.copy(autoSave = !it.autoSave) }
            },
            null,
            MenuEntry(R.string.action_settings) { vm.showSettings() },
        ),
    )
}

private fun findActions(vm: EditorViewModel): FindActions {
    val options = { vm.find.options }
    return FindActions(
        onQuery = vm::setQuery,
        onReplacement = vm::setReplacement,
        onNext = vm::findNext,
        onPrevious = vm::findPrevious,
        onMatchCase = { vm.setFindOptions(options().copy(matchCase = !options().matchCase)) },
        onWholeWord = { vm.setFindOptions(options().copy(wholeWord = !options().wholeWord)) },
        onToggleReplace = vm::toggleReplace,
        onReplace = vm::replaceCurrent,
        onReplaceAll = vm::replaceAll,
        onClose = vm::closeFind,
    )
}
