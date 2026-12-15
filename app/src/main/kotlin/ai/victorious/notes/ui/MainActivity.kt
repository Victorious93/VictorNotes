package ai.victorious.notes.ui

import ai.victorious.notes.ui.theme.VictorNotesTheme
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf

class MainActivity : ComponentActivity() {
    companion object { const val EXTRA_TAB = "tab" }

    private val startTab = mutableStateOf(Tab.DASHBOARD)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        intent?.getStringExtra(EXTRA_TAB)?.let { t -> Tab.entries.firstOrNull { it.key == t }?.let { startTab.value = it } }
        setContent { VictorNotesTheme { AppRoot(startTab) } }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_TAB)?.let { t -> Tab.entries.firstOrNull { it.key == t }?.let { startTab.value = it } }
    }
}
