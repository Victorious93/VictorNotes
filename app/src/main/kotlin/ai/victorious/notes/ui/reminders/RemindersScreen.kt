package ai.victorious.notes.ui.reminders

import ai.victorious.notes.core.reminders.Reminder
import ai.victorious.notes.core.reminders.ReminderEventKind
import ai.victorious.notes.core.time.Recurrence
import ai.victorious.notes.core.time.RepeatUnit
import ai.victorious.notes.graph
import ai.victorious.notes.reminders.Notifications
import ai.victorious.notes.ui.DatePick
import ai.victorious.notes.ui.Dim
import ai.victorious.notes.ui.Fmt
import ai.victorious.notes.ui.NeonCard
import ai.victorious.notes.ui.SectionTitle
import ai.victorious.notes.ui.TimePick
import ai.victorious.notes.ui.theme.Neon
import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Composable
fun RemindersScreen(refresh: Int, onChanged: () -> Unit) {
    val context = LocalContext.current
    val g = context.graph
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<Reminder>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Reminder?>(null) }
    var creating by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    var notifOk by remember { mutableStateOf(Notifications.allowed(context)) }
    val askNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifOk = Notifications.allowed(context) }

    LaunchedEffect(refresh, reload) {
        list = withContext(Dispatchers.IO) { g.reminders.invalidate(); g.reminders.all() }
        notifOk = Notifications.allowed(context)
    }

    fun act(block: () -> Reminder?) {
        scope.launch {
            val res = withContext(Dispatchers.IO) { runCatching { block()?.also { g.alarms.schedule(it) } } }
            message = res.exceptionOrNull()?.message
            reload++; onChanged()
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            SectionTitle("Reminders")
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            TextButton(onClick = { showHistory = !showHistory }) { Text(if (showHistory) "Hide history" else "History") }
            Button(onClick = { creating = true }, colors = ButtonDefaults.buttonColors(containerColor = Neon.Cyan, contentColor = Neon.Background)) { Text("New") }
        }
        if (!notifOk) NeonCard(accent = Neon.Magenta) {
            Text("Notifications are off, so reminders can't show.")
            TextButton(onClick = {
                if (Build.VERSION.SDK_INT >= 33) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
                else context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
            }) { Text("Turn on notifications") }
        }
        if (!g.alarms.canExact()) NeonCard(modifier = Modifier.padding(top = 6.dp), accent = Neon.Magenta) {
            Text("Exact timing is off. Android may show reminders a few minutes late.")
            if (Build.VERSION.SDK_INT >= 31) TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:" + context.packageName)))
            }) { Text("Allow exact alarms") }
        }
        message?.let { Text(it, color = Neon.Danger, modifier = Modifier.padding(vertical = 4.dp)) }
        LazyColumn(Modifier.fillMaxSize()) {
            if (showHistory) {
                val h = g.reminders.history().asReversed().take(100)
                if (h.isEmpty()) item { Dim("No history yet.") }
                items(h) { e ->
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Text(e.title, fontWeight = FontWeight.SemiBold)
                        Dim(label(e.kind) + " · " + Fmt.millis(e.atMillis) + (e.plannedForMillis?.let { " · planned " + Fmt.millis(it) } ?: ""))
                    }
                    HorizontalDivider(color = Neon.SurfaceHigh)
                }
            } else {
                val active = list.filter { it.dueAtMillis != null }.sortedBy { it.dueAtMillis }
                val done = list.filter { it.dueAtMillis == null }
                if (list.isEmpty()) item { Dim("No reminders yet. Tap New to add one. Reminders work offline, with no account.", Modifier.padding(vertical = 16.dp)) }
                items(active, key = { it.id }) { r -> ReminderRow(r, onClick = { editing = r }, onToggle = { on -> act { g.reminders.setEnabled(r.id, on).also { if (!on) g.alarms.cancel(r.id) } } }) }
                if (done.isNotEmpty()) item { SectionTitle("Finished or paused", Neon.TextDim) }
                items(done, key = { it.id }) { r -> ReminderRow(r, onClick = { editing = r }, onToggle = { on -> act { g.reminders.setEnabled(r.id, on) } }) }
            }
        }
    }

    if (creating) ReminderDialog(null, onDismiss = { creating = false }, onSave = { title, at, rule ->
        creating = false
        if (!notifOk && Build.VERSION.SDK_INT >= 33) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        act { g.reminders.create(title, at, rule) }
    })
    editing?.let { r ->
        ReminderDialog(r, onDismiss = { editing = null },
            onSave = { title, at, rule -> editing = null; act { g.reminders.edit(r.id, title, at, rule, r.body) } },
            onDelete = { editing = null; act { g.alarms.cancel(r.id); Notifications.cancel(context, r.id); g.reminders.delete(r.id); null } })
    }
}

private fun label(k: ReminderEventKind) = when (k) {
    ReminderEventKind.CREATED -> "Created"
    ReminderEventKind.FIRED -> "Shown"
    ReminderEventKind.MISSED -> "Missed (phone was off)"
    ReminderEventKind.SNOOZED -> "Snoozed"
    ReminderEventKind.HELD_QUIET -> "Held for quiet hours"
    ReminderEventKind.DISMISSED -> "Dismissed"
    ReminderEventKind.DONE -> "Marked done"
    ReminderEventKind.EDITED -> "Changed"
    ReminderEventKind.PAUSED -> "Paused"
    ReminderEventKind.RESUMED -> "Turned back on"
    ReminderEventKind.DELETED -> "Deleted"
}

@Composable
private fun ReminderRow(r: Reminder, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(r.title, fontWeight = FontWeight.SemiBold, color = if (r.dueAtMillis != null) Neon.Text else Neon.TextDim)
            val next = r.dueAtMillis?.let { (if (r.snoozedUntilMillis != null) "Snoozed until " else "Next: ") + Fmt.millis(it) }
                ?: if (r.enabled) "Finished" else "Paused"
            Dim(listOfNotNull(next, r.recurrence?.label()).joinToString("  ·  "))
        }
        Switch(checked = r.enabled && r.dueAtMillis != null, onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedTrackColor = Neon.Cyan, checkedThumbColor = Neon.Background))
    }
    HorizontalDivider(color = Neon.SurfaceHigh)
}

@Composable
private fun ReminderDialog(r: Reminder?, onDismiss: () -> Unit, onSave: (String, LocalDateTime, Recurrence?) -> Unit, onDelete: (() -> Unit)? = null) {
    val start = r?.let { LocalDateTime.parse(it.anchorLocal) } ?: LocalDateTime.now().plusHours(1).withMinute(0)
    var title by remember { mutableStateOf(r?.title.orEmpty()) }
    var date by remember { mutableStateOf(if (r != null && r.recurrence == null) start.toLocalDate() else maxOf(start.toLocalDate(), LocalDate.now())) }
    var time by remember { mutableStateOf(start.toLocalTime()) }
    var unit by remember { mutableStateOf(r?.recurrence?.unit) }
    var every by remember { mutableStateOf((r?.recurrence?.interval ?: 1).toString()) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Neon.Surface,
        title = { Text(if (r == null) "New reminder" else "Edit reminder") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("What to remind you about") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    TextButton(onClick = { pickDate = true }) { Text(Fmt.date(date)) }
                    TextButton(onClick = { pickTime = true }) { Text(time.toString()) }
                }
                Dim("Repeat")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    item { FilterChip(selected = unit == null, onClick = { unit = null }, label = { Text("Once") }) }
                    items(RepeatUnit.entries) { u -> FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(Recurrence(u).label().removePrefix("Every ")) }) }
                }
                if (unit != null) OutlinedTextField(value = every, onValueChange = { every = it.filter(Char::isDigit).take(3) }, singleLine = true,
                    label = { Text("Every how many") }, modifier = Modifier.padding(top = 6.dp))
                Dim("Times follow your phone's time zone.", Modifier.padding(top = 6.dp))
                if (onDelete != null) TextButton(onClick = onDelete, modifier = Modifier.padding(top = 6.dp)) { Text("Delete reminder", color = Neon.Danger) }
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank(), onClick = {
                val rule = unit?.let { Recurrence(it, (every.toIntOrNull() ?: 1).coerceAtLeast(1)) }
                onSave(title.trim(), LocalDateTime.of(date, time), rule)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
    if (pickDate) DatePick(date, onDismiss = { pickDate = false }) { date = it }
    if (pickTime) TimePick(time, onDismiss = { pickTime = false }) { time = LocalTime.of(it.hour, it.minute) }
}
