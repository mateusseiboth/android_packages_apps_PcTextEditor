package org.lineageos.pctexteditor.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.WrapText
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FindReplace
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SaveAs
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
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
            EditorColumn(vm, Modifier.weight(1f), isSidebarVisible = vm.sidebarVisible)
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
private fun EditorColumn(vm: EditorViewModel, modifier: Modifier, isSidebarVisible: Boolean) {
    val tab = vm.tabs.selected
    val doc = tab?.let { vm.document(it.id) }
    val language = tab?.let { SyntaxLanguages.forFileName(it.name) }
    val panelStart by animateDpAsState(if (isSidebarVisible) 0.dp else 8.dp, label = "panelStart")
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
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(start = panelStart, end = 8.dp, bottom = 8.dp)
                .clip(PanelShape).background(MaterialTheme.colorScheme.surface),
        ) {
            Box(Modifier.weight(1f)) {
                if (tab == null || doc == null) return@Box NoTabsState(vm)
                key(tab.id) {
                    LaunchedEffect(doc, vm.find.visible) { snapshotFlow { doc.state.text }.collect { vm.refreshFind() } }
                    EditorPane(
                        doc,
                        vm.settings,
                        vm.find,
                        language,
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
                    language,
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

/** With no file open: a large icon in a tinted circle, what to do, and the two ways to start. */
@Composable
private fun BoxScope.NoTabsState(vm: EditorViewModel) {
    EmptyState(
        Icons.Outlined.EditNote,
        stringResource(R.string.empty_title),
        Modifier.align(Alignment.Center),
        body = stringResource(R.string.empty_body),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.newTab() }) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_new_tab))
            }
            OutlinedButton(onClick = { vm.openRequests.trySend(Unit) }) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_open))
            }
        }
    }
}

@Composable
private fun EditorMenu(vm: EditorViewModel) {
    val selected = vm.tabs.selectedId
    OverflowMenu(
        listOf(
            MenuEntry(R.string.action_new_tab, Icons.Filled.Add) { vm.newTab() },
            MenuEntry(R.string.action_open, Icons.Outlined.FolderOpen) { vm.openRequests.trySend(Unit) },
            MenuEntry(R.string.action_save, Icons.Outlined.Save) { selected?.let(vm::save) },
            MenuEntry(R.string.action_save_as, Icons.Outlined.SaveAs) { selected?.let(vm::requestSaveAs) },
            null,
            MenuEntry(R.string.action_find, Icons.Outlined.Search) { vm.openFind(replace = false) },
            MenuEntry(R.string.action_replace, Icons.Outlined.FindReplace) { vm.openFind(replace = true) },
            null,
            MenuEntry(R.string.action_line_numbers, Icons.Outlined.FormatListNumbered, checked = vm.settings.lineNumbers) {
                vm.updateSettings { it.copy(lineNumbers = !it.lineNumbers) }
            },
            MenuEntry(R.string.action_word_wrap, Icons.AutoMirrored.Outlined.WrapText, checked = vm.settings.wordWrap) {
                vm.updateSettings { it.copy(wordWrap = !it.wordWrap) }
            },
            MenuEntry(R.string.action_syntax, Icons.Outlined.Code, checked = vm.settings.syntaxHighlighting) {
                vm.updateSettings { it.copy(syntaxHighlighting = !it.syntaxHighlighting) }
            },
            MenuEntry(R.string.action_auto_save, Icons.Outlined.Autorenew, checked = vm.settings.autoSave) {
                vm.updateSettings { it.copy(autoSave = !it.autoSave) }
            },
            null,
            MenuEntry(R.string.action_settings, Icons.Outlined.Settings) { vm.showSettings() },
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
