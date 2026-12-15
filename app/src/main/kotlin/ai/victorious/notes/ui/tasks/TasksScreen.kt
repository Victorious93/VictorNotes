package ai.victorious.notes.ui.tasks

import ai.victorious.notes.core.tasks.NoteTask
import ai.victorious.notes.core.tasks.NoteTaskScanner
import ai.victorious.notes.core.tasks.Priority
import ai.victorious.notes.core.tasks.StaleTaskException
import ai.victorious.notes.core.tasks.Task
import ai.victorious.notes.core.tasks.TaskLike
import ai.victorious.notes.core.tasks.TaskView
import ai.victorious.notes.core.tasks.TaskViews
import ai.victorious.notes.core.time.Recurrence
import ai.victorious.notes.core.time.RepeatUnit
import ai.victorious.notes.graph
import ai.victorious.notes.ui.DatePick
import ai.victorious.notes.ui.Dim
import ai.victorious.notes.ui.Fmt
import ai.victorious.notes.ui.theme.Neon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private const val FROM_NOTES = "From notes"

@Composable
fun TasksScreen(refresh: Int, openNote: (String) -> Unit, onChanged: () -> Unit) {
    val context = LocalContext.current
    val g = context.graph
    val scope = rememberCoroutineScope()
    var view by remember { mutableStateOf<TaskView?>(TaskView.TODAY) }
    var tasks by remember { mutableStateOf<List<Task>>(emptyList()) }
    var noteTasks by remember { mutableStateOf<List<NoteTask>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    var quick by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Task?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(refresh, reload) {
        val (t, n) = withContext(Dispatchers.IO) {
            val t = g.tasks.all()
            val n = runCatching { NoteTaskScanner.scanAll(g.vaults.open(g.vaults.active()).readAll()) }.getOrDefault(emptyList())
            t to n
        }
        tasks = t; noteTasks = n
    }

    fun change(block: () -> Unit) {
        scope.launch {
            val err = withContext(Dispatchers.IO) { runCatching(block).exceptionOrNull() }
            message = when (err) {
                null -> null
                is StaleTaskException -> "That task changed somewhere else. The list was reloaded; try again."
                else -> "Could not save: " + err.message
            }
            reload++; onChanged()
        }
    }

    val today = LocalDate.now()
    val all: List<TaskLike> = tasks + noteTasks
    val shown: List<TaskLike> = TaskViews.search(
        if (view == null) TaskViews.sort(noteTasks.filter { !it.checked }) else TaskViews.filter(all, view!!, today), query)

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            items(TaskView.entries) { v ->
                val count = if (v == TaskView.COMPLETED || v == TaskView.ALL) null else TaskViews.filter(all, v, today).size
                FilterChip(selected = view == v, onClick = { view = v }, label = { Text(v.label + (count?.let { " $it" } ?: "")) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Neon.Cyan, selectedLabelColor = Neon.Background))
            }
            item {
                FilterChip(selected = view == null, onClick = { view = null }, label = { Text(FROM_NOTES) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Neon.Magenta, selectedLabelColor = Neon.Background))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = quick, onValueChange = { quick = it }, singleLine = true, modifier = Modifier.weight(1f),
                placeholder = { Text(if (view == TaskView.TODAY) "Add a task for today" else "Add a task") })
            IconButton(enabled = quick.isNotBlank(), onClick = {
                val title = quick; quick = ""
                val dueToday = view == TaskView.TODAY
                change { g.tasks.create(title) { if (dueToday) it.copy(due = LocalDate.now().toString()) else it } }
            }) { Icon(Icons.Filled.Add, "Add task", tint = Neon.Cyan) }
        }
        OutlinedTextField(value = query, onValueChange = { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            placeholder = { Text("Filter tasks") })
        message?.let { Text(it, color = Neon.Danger, modifier = Modifier.padding(vertical = 4.dp)) }
        if (view == null) Dim("Checkboxes found in the notes of your current vault. Ticking one edits the note.", Modifier.padding(vertical = 4.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            if (shown.isEmpty()) item { Dim("Nothing here.", Modifier.padding(vertical = 16.dp)) }
            items(shown, key = { it.key }) { t ->
                TaskRow(t, today,
                    onToggle = {
                        when (t) {
                            is Task -> change { if (t.done) g.tasks.reopen(t.id, t.revision) else g.tasks.complete(t.id, t.revision) }
                            is NoteTask -> change {
                                val v = g.vaults.open(g.vaults.active())
                                v.rebuildIndex()
                                val body = v.open(t.notePath)
                                val next = NoteTaskScanner.toggle(body, t) ?: throw IllegalStateException("The note changed. The list was reloaded; try again.")
                                v.save(t.notePath, next)
                            }
                        }
                    },
                    onOpen = { when (t) { is Task -> editing = t; is NoteTask -> openNote(t.notePath) } },
                )
            }
        }
    }

    editing?.let { t ->
        TaskDialog(t, onDismiss = { editing = null },
            onSave = { edited -> editing = null; change { g.tasks.update(t.id, t.revision) { edited } } },
            onDelete = { editing = null; change { g.tasks.delete(t.id) } })
    }
}

@Composable
private fun TaskRow(t: TaskLike, today: LocalDate, onToggle: () -> Unit, onOpen: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 4.dp)) {
        Checkbox(checked = t.isDone, onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = Neon.Cyan, uncheckedColor = if (t.priorityLevel >= Priority.HIGH) Neon.Magenta else Neon.TextDim, checkmarkColor = Neon.Background))
        Column(Modifier.weight(1f)) {
            Text(t.titleText, fontWeight = FontWeight.SemiBold, textDecoration = if (t.isDone) TextDecoration.LineThrough else null,
                color = if (t.isDone) Neon.TextDim else Neon.Text)
            val bits = buildList {
                t.dueDate?.let { add(Fmt.date(it)) }
                t.projectName?.let { add(it) }
                if (t.priorityLevel != Priority.NONE) add(t.priorityLevel.label)
                if (t is Task) t.recurrence?.let { add(it.label()) }
                if (t is NoteTask) add("in " + t.noteTitle)
            }
            if (bits.isNotEmpty()) {
                val late = !t.isDone && t.dueDate?.isBefore(today) == true
                Text(bits.joinToString("  ·  "), color = if (late) Neon.Danger else Neon.TextDim, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
            }
        }
    }
    HorizontalDivider(color = Neon.SurfaceHigh)
}

@Composable
private fun TaskDialog(t: Task, onDismiss: () -> Unit, onSave: (Task) -> Unit, onDelete: () -> Unit) {
    var title by remember { mutableStateOf(t.title) }
    var desc by remember { mutableStateOf(t.description) }
    var project by remember { mutableStateOf(t.project.orEmpty()) }
    var priority by remember { mutableStateOf(t.priority) }
    var due by remember { mutableStateOf(t.dueDate) }
    var repeat by remember { mutableStateOf(t.recurrence?.unit) }
    var pickDate by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Neon.Surface,
        title = { Text("Edit task") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Details") }, minLines = 2, modifier = Modifier.padding(top = 6.dp))
                OutlinedTextField(value = project, onValueChange = { project = it }, label = { Text("Project") }, singleLine = true, modifier = Modifier.padding(top = 6.dp))
                Dim("Priority", Modifier.padding(top = 8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(Priority.entries) { p -> FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) }) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    TextButton(onClick = { pickDate = true }) { Text(due?.let { "Due: " + Fmt.date(it) } ?: "Set due date") }
                    if (due != null) TextButton(onClick = { due = null; repeat = null }) { Text("Clear") }
                }
                if (due != null) {
                    Dim("Repeat")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        item { FilterChip(selected = repeat == null, onClick = { repeat = null }, label = { Text("Never") }) }
                        items(listOf(RepeatUnit.DAILY, RepeatUnit.WEEKLY, RepeatUnit.MONTHLY, RepeatUnit.YEARLY)) { u ->
                            FilterChip(selected = repeat == u, onClick = { repeat = u }, label = { Text(Recurrence(u).label()) })
                        }
                    }
                }
                if (t.completions.isNotEmpty()) Dim("Done " + t.completions.size + " time(s) so far.", Modifier.padding(top = 8.dp))
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.padding(top = 8.dp)) { Text("Delete task", color = Neon.Danger) }
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank(), onClick = {
                onSave(t.copy(title = title.trim(), description = desc.trim(), project = project.trim().ifBlank { null }, priority = priority,
                    due = due?.toString(), recurrence = if (due != null) repeat?.let { Recurrence(it) } else null))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
    if (pickDate) DatePick(due, onDismiss = { pickDate = false }) { due = it }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false }, containerColor = Neon.Surface,
        title = { Text("Delete this task?") }, text = { Text("Its subtasks are deleted too. This can't be undone.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Delete", color = Neon.Danger) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } },
    )
}
