package ai.victorious.notes.ui

import ai.victorious.notes.BuildConfig
import ai.victorious.notes.core.time.QuietHours
import ai.victorious.notes.graph
import ai.victorious.notes.ui.theme.Neon
import ai.victorious.notes.vault.VaultKind
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.LocalTime

@Composable
fun SettingsScreen(onChanged: () -> Unit) {
    val g = LocalContext.current.graph
    var q by remember { mutableStateOf(g.reminders.quietHours()) }
    var pick by remember { mutableStateOf<String?>(null) }
    var vaultsVersion by remember { mutableIntStateOf(0) }

    fun saveQuiet(n: QuietHours) { q = n; g.reminders.setQuietHours(n); onChanged() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Settings")
        NeonCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Quiet hours")
                    Dim("Reminders that come due in this window wait until it ends.")
                }
                Switch(checked = q.enabled, onCheckedChange = { saveQuiet(q.copy(enabled = it)) },
                    colors = SwitchDefaults.colors(checkedTrackColor = Neon.Cyan, checkedThumbColor = Neon.Background))
            }
            Row {
                TextButton(onClick = { pick = "start" }) { Text("From " + QuietHours.format(q.startMinute)) }
                TextButton(onClick = { pick = "end" }) { Text("To " + QuietHours.format(q.endMinute)) }
            }
        }
        NeonCard(accent = Neon.Magenta) {
            SectionTitle("Vaults", Neon.Magenta)
            Dim("Removing a vault from this list does not delete its files.")
            key(vaultsVersion) {
                val list = g.vaults.list()
                list.forEach { e ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                            Text(e.name + if (e.id == g.vaults.activeId()) "  (open)" else "")
                            Dim(if (e.kind == VaultKind.APP_FOLDER) "Inside the app" else "Folder you picked")
                        }
                        if (list.size > 1) TextButton(onClick = { g.vaults.remove(e.id); vaultsVersion++; onChanged() }) { Text("Remove", color = Neon.Danger) }
                    }
                }
            }
        }
        NeonCard {
            SectionTitle("Privacy")
            Text("VictorNotes has no internet permission. Notes, tasks and reminders stay on this phone. No account, no ads, no tracking.")
        }
        NeonCard {
            SectionTitle("About")
            Text("VictorNotes " + BuildConfig.VERSION_NAME)
            Dim("By Victorious · Victorious Framework")
            Dim("Notes engine from VictorFiles (by Victorious). Open-source parts: AndroidX and Jetpack Compose (Apache-2.0), Kotlin and kotlinx (Apache-2.0).")
        }
    }

    pick?.let { which ->
        val m = if (which == "start") q.startMinute else q.endMinute
        TimePick(LocalTime.of(m / 60, m % 60), onDismiss = { pick = null }) { t ->
            val minute = t.hour * 60 + t.minute
            saveQuiet(if (which == "start") q.copy(startMinute = minute) else q.copy(endMinute = minute))
        }
    }
}

@Composable
private fun key(k: Int, content: @Composable () -> Unit) = androidx.compose.runtime.key(k) { content() }
