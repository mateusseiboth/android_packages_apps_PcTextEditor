package org.lineageos.pctexteditor

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import org.lineageos.pctexteditor.ui.EditorScreen
import org.lineageos.pctexteditor.ui.TextEditorTheme

class MainActivity : ComponentActivity() {
    private val vm: EditorViewModel by viewModels()

    /** What each incoming action does: files open in a tab, shared text becomes a new tab. */
    private val intentHandlers: Map<String, (Intent) -> Unit> = mapOf(
        Intent.ACTION_VIEW to ::openData,
        Intent.ACTION_EDIT to ::openData,
        Intent.ACTION_SEND to ::openSharedText,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        savedInstanceState ?: handle(intent)
        setContent {
            TextEditorTheme(vm.settings.theme) { EditorScreen(vm) }
        }
    }

    /** Unsaved work is kept as drafts whenever the window leaves the screen. */
    override fun onStop() {
        super.onStop()
        vm.saveDraftsNow()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        val action = intent?.action ?: return
        intentHandlers[action]?.invoke(intent)
    }

    private fun openData(intent: Intent) {
        intent.data?.let { uri: Uri -> vm.openUri(uri) }
    }

    private fun openSharedText(intent: Intent) {
        intent.getStringExtra(Intent.EXTRA_TEXT)?.let { vm.newTab(it) }
    }

    // These activities declare uiMode in configChanges, so a theme switch does not recreate them and the
    // caption the shell draws (it reads the window's light/dark system bars appearance, set once from
    // the theme at creation) would keep the old color. Update it by hand on a live switch.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val isNight = newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val light = WindowInsetsController.APPEARANCE_LIGHT_CAPTION_BARS or
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
            WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        window.insetsController?.setSystemBarsAppearance(if (isNight) 0 else light, light)
    }
}
