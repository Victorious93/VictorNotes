package ai.victorious.notes.ui.notes

import ai.victorious.filemanager.core.notes.NoteOps
import ai.victorious.filemanager.core.notes.NotePaths
import ai.victorious.filemanager.core.notes.Vault
import ai.victorious.notes.graph
import ai.victorious.notes.ui.Dim
import ai.victorious.notes.ui.NoteRequest
import ai.victorious.notes.ui.SectionTitle
import ai.victorious.notes.ui.theme.Neon
import ai.victorious.notes.vault.VaultEntry
import ai.victorious.notes.vault.VaultKind
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val WELCOME = """---
title: "Welcome"
---

# Welcome to VictorNotes

Your notes are plain Markdown files. They stay on this phone.

- Link notes with double brackets, like [[Ideas]]. Tap a link to open or create that note.
- Add tags like #home or #work/plans.
- Make a checkbox with a dash and brackets:
- [ ] Try ticking this box in Preview
- Checkboxes in notes also show up in the Tasks tab. Add a date with due:2026-12-31.

Use the calendar button for today's daily note, and the graph button to see how notes link.
"""

private enum class NotesMode { LIST, GRAPH }

@Composable
fun NotesScreen(request: NoteRequest, onChanged: () -> Unit) {
    val context = LocalContext.current
    val g = context.graph
    val scope = rememberCoroutineScope()
    var entry by remember { mutableStateOf(g.vaults.active()) }
    var vault by remember { mutableStateOf<Vault?>(null) }
    var version by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var openPath by remember { mutableStateOf<String?>(null) }
    var mode by remember { mutableStateOf(NotesMode.LIST) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            runCatching { g.vaults.addPickedFolder(uri) }
                .onSuccess { e -> g.vaults.setActive(e.id); entry = e }
                .onFailure { error = "Could not open that folder: " + it.message }
        }
    }

    LaunchedEffect(entry.id) {
        vault = null
        error = null
        val v = withContext(Dispatchers.IO) {
            runCatching {
                val v = g.vaults.open(entry)
                if (entry.kind == VaultKind.APP_FOLDER && v.readAll().isEmpty()) v.save(v.config.root.trimEnd('/') + "/Welcome.md", WELCOME)
                v.rebuildIndex()
                v
            }
        }
        v.onSuccess { vault = it; version++ }.onFailure { error = "Could not open this vault: " + it.message }
    }

    // Requests from other tabs (dashboard, tasks) to open a note.
    LaunchedEffect(request.path.value, vault) {
        val p = request.path.value
        if (p != null && vault != null) { openPath = p; request.path.value = null }
    }

    val v = vault
    val open = openPath
    when {
        v != null && open != null -> {
            NoteEditor(
                vault = v, path = open, vaultId = entry.id,
                onBack = { openPath = null; version++; onChanged() },
                onOpen = { openPath = it },
                onChanged = { version++; onChanged() },
            )
            return
        }
        v != null && mode == NotesMode.GRAPH -> {
            BackHandler { mode = NotesMode.LIST }
            GraphView(v, version, onBack = { mode = NotesMode.LIST }, onOpen = { mode = NotesMode.LIST; openPath = it })
            return
        }
    }

    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var allNotes by remember { mutableStateOf<List<String>>(emptyList()) }
    var tags by remember { mutableStateOf<List<String>>(emptyList()) }
    var showNew by remember { mutableStateOf(false) }

    LaunchedEffect(v, version) {
        if (v == null) return@LaunchedEffect
        val (notes, tagList) = withContext(Dispatchers.IO) {
            val paths = v.index.allTitles().mapNotNull { v.index.pathForTitle(it) }
            val t = runCatching { NoteOps.flatten(NoteOps.tagTree(v.readAll())).map { it.second.fullName } }.getOrDefault(emptyList())
            paths to t
        }
        allNotes = notes; tags = tagList
    }
    LaunchedEffect(query, v, version) {
        if (v == null || query.isBlank()) { hits = emptyList(); return@LaunchedEffect }
        delay(250)
        val q = query.trim()
        hits = withContext(Dispatchers.IO) {
            if (q.startsWith("#")) {
                val tag = q.removePrefix("#")
                v.readAll().filter { (_, body) -> ai.victorious.filemanager.core.notes.WikiLinkParser.tags(body).any { it.name.equals(tag, true) || it.name.startsWith("$tag/", true) } }
                    .map { it.key to ("#" + tag) }
            } else {
                val byTitle = v.index.suggest(q, 30).mapNotNull { t -> v.index.pathForTitle(t)?.let { it to "Title match" } }
                val byText = runCatching { v.search(q, 50) }.getOrDefault(emptyList())
                (byTitle + byText).distinctBy { it.first }
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            VaultSwitcher(entry, onPick = { e -> g.vaults.setActive(e.id); entry = e }, onAddFolder = { picker.launch(null) },
                onAddApp = { val e = g.vaults.addAppFolder("Vault " + (g.vaults.list().size + 1)); g.vaults.setActive(e.id); entry = e })
            Spacer(Modifier.weight(1f))
            IconButton(enabled = v != null, onClick = {
                val vv = v ?: return@IconButton
                scope.launch {
                    val p = withContext(Dispatchers.IO) { runCatching { vv.ensureDaily() }.getOrNull() }
                    if (p != null) openPath = p else error = "Could not make today's note"
                }
            }) { Icon(Icons.Filled.DateRange, "Today's daily note", tint = Neon.Cyan) }
            IconButton(enabled = v != null, onClick = { mode = NotesMode.GRAPH }) { Icon(Icons.Filled.Share, "Graph of links", tint = Neon.Magenta) }
            IconButton(enabled = v != null, onClick = { showNew = true }) { Icon(Icons.Filled.Add, "New note", tint = Neon.Cyan) }
        }
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Search notes, or #tag") },
        )
        error?.let { Text(it, color = Neon.Danger, modifier = Modifier.padding(vertical = 6.dp)) }
        if (v == null && error == null) Dim("Opening vault…", Modifier.padding(12.dp))
        if (tags.isNotEmpty() && query.isBlank()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                items(tags.take(40)) { t ->
                    AssistChip(onClick = { query = "#$t" }, label = { Text("#$t") },
                        colors = AssistChipDefaults.assistChipColors(labelColor = Neon.Magenta))
                }
            }
        }
        LazyColumn(Modifier.fillMaxSize()) {
            if (query.isBlank()) {
                val recent = g.recentNotes.list(entry.id).filter { it in allNotes }.take(5)
                if (recent.isNotEmpty()) {
                    item { SectionTitle("Recent") }
                    items(recent, key = { "r$it" }) { p -> NoteRow(p, null) { openPath = p } }
                }
                item { SectionTitle("All notes (" + allNotes.size + ")") }
                items(allNotes, key = { "a$it" }) { p -> NoteRow(p, folderOf(p, v)) { openPath = p } }
            } else {
                item { Dim(if (hits.isEmpty()) "No matches" else "" + hits.size + " matches", Modifier.padding(vertical = 6.dp)) }
                items(hits, key = { "h" + it.first }) { (p, line) -> NoteRow(p, line) { openPath = p } }
            }
        }
    }

    if (showNew && v != null) NewNoteDialog(v, onDismiss = { showNew = false }) { title, template ->
        showNew = false
        scope.launch {
            val p = withContext(Dispatchers.IO) { runCatching { v.newNote(title, template) } }
            p.onSuccess { openPath = it; version++ }.onFailure { error = "Could not make the note: " + it.message }
        }
    }
}

private fun folderOf(path: String, v: Vault?): String? {
    val root = v?.config?.root?.trimEnd('/') ?: return null
    val rel = path.removePrefix(root).trimStart('/')
    return rel.substringBeforeLast('/', "").ifEmpty { null }
}

@Composable
private fun NoteRow(path: String, sub: String?, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp)) {
        Text(NotePaths.titleOf(path), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!sub.isNullOrBlank()) Dim(sub, Modifier.padding(top = 2.dp))
    }
    HorizontalDivider(color = Neon.SurfaceHigh)
}

@Composable
private fun VaultSwitcher(entry: VaultEntry, onPick: (VaultEntry) -> Unit, onAddFolder: () -> Unit, onAddApp: () -> Unit) {
    val g = LocalContext.current.graph
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) {
            Text(entry.name, color = Neon.Cyan, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(140.dp))
            Icon(Icons.Filled.ArrowDropDown, "Switch vault", tint = Neon.Cyan)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            g.vaults.list().forEach { e ->
                DropdownMenuItem(text = { Text((if (e.id == entry.id) "● " else "") + e.name) }, onClick = { open = false; onPick(e) })
            }
            HorizontalDivider()
            DropdownMenuItem(text = { Text("Open a folder as a vault…") }, onClick = { open = false; onAddFolder() })
            DropdownMenuItem(text = { Text("New vault inside the app") }, onClick = { open = false; onAddApp() })
        }
    }
}

@Composable
private fun NewNoteDialog(v: Vault, onDismiss: () -> Unit, onCreate: (String, String?) -> Unit) {
    var title by remember { mutableStateOf("") }
    var templates by remember { mutableStateOf<List<String>>(emptyList()) }
    var template by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(v) { templates = withContext(Dispatchers.IO) { runCatching { v.templates() }.getOrDefault(emptyList()) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neon.Surface,
        title = { Text("New note") },
        text = {
            Column {
                OutlinedTextField(value = title, onValueChange = { title = it }, singleLine = true, label = { Text("Title") })
                if (templates.isNotEmpty()) {
                    Dim("Template (from the Templates folder)", Modifier.padding(top = 8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { AssistChip(onClick = { template = null }, label = { Text(if (template == null) "● None" else "None") }) }
                        items(templates) { t ->
                            val name = NotePaths.titleOf(t)
                            AssistChip(onClick = { template = t }, label = { Text(if (template == t) "● $name" else name) })
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = title.isNotBlank(), onClick = { onCreate(title.trim(), template) }) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
