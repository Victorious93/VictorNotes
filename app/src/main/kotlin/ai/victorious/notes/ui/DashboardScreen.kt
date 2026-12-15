package ai.victorious.notes.ui

import ai.victorious.filemanager.core.notes.NotePaths
import ai.victorious.notes.core.reminders.Reminder
import ai.victorious.notes.core.tasks.NoteTaskScanner
import ai.victorious.notes.core.tasks.TaskLike
import ai.victorious.notes.core.tasks.TaskView
import ai.victorious.notes.core.tasks.TaskViews
import ai.victorious.notes.graph
import ai.victorious.notes.ui.theme.Neon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

private class DashData(
    val today: List<TaskLike>,
    val overdue: Int,
    val reminders: List<Reminder>,
    val recent: List<String>,
    val projects: Map<String, TaskViews.Progress>,
    val vaultName: String,
)

@Composable
fun DashboardScreen(refresh: Int, openNote: (String) -> Unit, goTo: (Tab) -> Unit) {
    val g = LocalContext.current.graph
    var data by remember { mutableStateOf<DashData?>(null) }
    LaunchedEffect(refresh) {
        data = withContext(Dispatchers.IO) {
            val entry = g.vaults.active()
            val notes = runCatching { g.vaults.open(entry).readAll() }.getOrDefault(emptyMap())
            val all: List<TaskLike> = g.tasks.all() + NoteTaskScanner.scanAll(notes)
            val today = LocalDate.now()
            g.reminders.invalidate()
            DashData(
                today = TaskViews.filter(all, TaskView.TODAY, today),
                overdue = TaskViews.filter(all, TaskView.OVERDUE, today).size,
                reminders = g.reminders.upcoming().take(5),
                recent = g.recentNotes.list(entry.id).filter { it in notes.keys }.take(5),
                projects = TaskViews.projects(all),
                vaultName = entry.name,
            )
        }
    }
    val d = data
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("VictorNotes", style = MaterialTheme.typography.headlineMedium, color = Neon.Cyan, fontWeight = FontWeight.Bold)
        Dim(Fmt.date(LocalDate.now()) + (d?.let { "  ·  vault: " + it.vaultName } ?: ""))
        if (d == null) { Dim("Loading…"); return@Column }

        NeonCard {
            SectionTitle("Today")
            if (d.overdue > 0) Text("" + d.overdue + " overdue", color = Neon.Danger)
            if (d.today.isEmpty()) Dim("Nothing due today.")
            d.today.take(6).forEach { t -> Text("•  " + t.titleText, modifier = Modifier.padding(vertical = 2.dp)) }
            TextButton(onClick = { goTo(Tab.TASKS) }) { Text("Open tasks") }
        }
        NeonCard(accent = Neon.Magenta) {
            SectionTitle("Next reminders", Neon.Magenta)
            if (d.reminders.isEmpty()) Dim("No reminders planned.")
            d.reminders.forEach { r -> Text(r.title + "  ·  " + Fmt.millis(r.dueAtMillis ?: 0), modifier = Modifier.padding(vertical = 2.dp)) }
            TextButton(onClick = { goTo(Tab.REMINDERS) }) { Text("Open reminders") }
        }
        if (d.projects.isNotEmpty()) NeonCard {
            SectionTitle("Projects")
            d.projects.forEach { (name, p) ->
                Text(name + "  ·  " + p.done + "/" + p.total + " done")
                LinearProgressIndicator(progress = { p.percent / 100f }, color = Neon.Cyan, trackColor = Neon.SurfaceHigh,
                    modifier = Modifier.padding(vertical = 4.dp))
            }
        }
        NeonCard {
            SectionTitle("Recent notes")
            if (d.recent.isEmpty()) Dim("Notes you open show up here.")
            d.recent.forEach { p -> Text(NotePaths.titleOf(p), color = Neon.Cyan, modifier = Modifier.clickable { openNote(p) }.padding(vertical = 4.dp)) }
            TextButton(onClick = { goTo(Tab.NOTES) }) { Text("Open notes") }
        }
    }
}
