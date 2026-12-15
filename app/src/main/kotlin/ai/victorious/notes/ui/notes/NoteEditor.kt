package ai.victorious.notes.ui.notes

import ai.victorious.filemanager.core.notes.MarkdownPreview
import ai.victorious.filemanager.core.notes.MdBlock
import ai.victorious.filemanager.core.notes.MdSpan
import ai.victorious.filemanager.core.notes.NoteOps
import ai.victorious.filemanager.core.notes.NotePaths
import ai.victorious.filemanager.core.notes.TableAlign
import ai.victorious.filemanager.core.notes.Vault
import ai.victorious.filemanager.core.notes.WikiLinkParser
import ai.victorious.notes.graph
import ai.victorious.notes.ui.Dim
import ai.victorious.notes.ui.SectionTitle
import ai.victorious.notes.ui.theme.Neon
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class EditMode(val label: String) { EDIT("Edit"), PREVIEW("Preview"), SPLIT("Split") }

private val OPEN_LINK = Regex("""\[\[([^\]\[|#]*)$""")

@Composable
fun NoteEditor(vault: Vault, path: String, vaultId: String, onBack: () -> Unit, onOpen: (String) -> Unit, onChanged: () -> Unit) {
    val context = LocalContext.current
    val g = context.graph
    val scope = rememberCoroutineScope()
    var field by remember(path) { mutableStateOf(TextFieldValue("")) }
    var saved by remember(path) { mutableStateOf<String?>(null) }
    var loadError by remember(path) { mutableStateOf<String?>(null) }
    var mode by remember(path) { mutableStateOf(EditMode.PREVIEW) }
    var createAsk by remember { mutableStateOf<String?>(null) }
    var renameAsk by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(path) {
        val text = withContext(Dispatchers.IO) { runCatching { vault.open(path) } }
        text.onSuccess { field = TextFieldValue(it); saved = it; g.recentNotes.touch(vaultId, path) }
            .onFailure { loadError = "Could not read this note: " + it.message }
    }

    fun saveNow() {
        val t = field.text
        if (saved == null || t == saved) return
        saved = t
        // Not tied to the screen: a save started while leaving must still finish.
        CoroutineScope(Dispatchers.IO).launch { runCatching { vault.save(path, t) } }
        onChanged()
    }

    // Autosave shortly after typing stops.
    LaunchedEffect(field.text) {
        if (saved == null || field.text == saved) return@LaunchedEffect
        delay(800)
        saveNow()
    }

    fun leave() { saveNow(); onBack() }
    BackHandler { leave() }

    fun openTitle(title: String) {
        saveNow()
        val p = vault.index.pathForTitle(title)
        if (p != null) onOpen(p) else createAsk = title
    }

    val title = NotePaths.titleOf(path)
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            IconButton(onClick = { leave() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Neon.Cyan) }
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
            IconButton(onClick = { saveNow(); renameAsk = true }) { Icon(Icons.Filled.Edit, "Rename note", tint = Neon.Magenta) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(horizontal = 12.dp)) {
            EditMode.entries.forEach { m ->
                FilterChip(selected = mode == m, onClick = { if (m != EditMode.EDIT) saveNow(); mode = m }, label = { Text(m.label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Neon.Cyan, selectedLabelColor = Neon.Background))
            }
            Text(if (saved != null && field.text != saved) "Saving…" else "Saved", color = Neon.TextDim, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterVertically).padding(start = 8.dp))
        }
        loadError?.let { Text(it, color = Neon.Danger, modifier = Modifier.padding(12.dp)); return@Column }
        message?.let { Text(it, color = Neon.Ok, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) }

        val editor: @Composable (Modifier) -> Unit = { mod ->
            Column(mod) {
                val m = OPEN_LINK.find(field.text.substring(0, field.selection.start.coerceIn(0, field.text.length)))
                if (m != null) {
                    val q = m.groupValues[1]
                    val sugg = vault.index.suggest(q, 12)
                    if (sugg.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(sugg) { s ->
                            AssistChip(onClick = {
                                val cur = field.selection.start
                                val start = cur - q.length
                                val newText = field.text.substring(0, start) + s + "]]" + field.text.substring(cur)
                                field = TextFieldValue(newText, TextRange(start + s.length + 2))
                            }, label = { Text(s) })
                        }
                    }
                }
                OutlinedTextField(
                    value = field, onValueChange = { field = it },
                    modifier = Modifier.fillMaxSize(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = Neon.Text),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Neon.Cyan, unfocusedBorderColor = Neon.SurfaceHigh, cursorColor = Neon.Magenta),
                )
            }
        }
        val preview: @Composable (Modifier) -> Unit = { mod ->
            Column(mod.verticalScroll(rememberScrollState())) {
                MarkdownView(field.text, onWiki = { openTitle(it) }, onTask = { line ->
                    val next = NoteOps.toggleTask(field.text, line)
                    if (next != field.text) { field = field.copy(text = next); saveNow() }
                })
                Links(vault, path, field.text, onOpen = { saveNow(); onOpen(it) }, onCreate = { createAsk = it })
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize().padding(12.dp)) {
            val wide = maxWidth > 700.dp
            when {
                mode == EditMode.EDIT -> editor(Modifier.fillMaxSize())
                mode == EditMode.SPLIT && wide -> Row(Modifier.fillMaxSize()) {
                    editor(Modifier.weight(1f).fillMaxHeight().padding(end = 6.dp))
                    preview(Modifier.weight(1f).fillMaxHeight().padding(start = 6.dp))
                }
                mode == EditMode.SPLIT -> Column(Modifier.fillMaxSize()) {
                    editor(Modifier.weight(1f).fillMaxWidth())
                    preview(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp))
                }
                else -> preview(Modifier.fillMaxSize())
            }
        }
    }

    createAsk?.let { t ->
        AlertDialog(
            onDismissRequest = { createAsk = null }, containerColor = Neon.Surface,
            title = { Text("Create note?") }, text = { Text("There is no note called \"$t\" yet.") },
            confirmButton = { TextButton(onClick = {
                createAsk = null
                scope.launch {
                    val p = withContext(Dispatchers.IO) { runCatching { vault.newNote(t) }.getOrNull() }
                    if (p != null) { onChanged(); onOpen(p) }
                }
            }) { Text("Create") } },
            dismissButton = { TextButton(onClick = { createAsk = null }) { Text("Cancel") } },
        )
    }
    if (renameAsk) {
        var newTitle by remember { mutableStateOf(title) }
        AlertDialog(
            onDismissRequest = { renameAsk = false }, containerColor = Neon.Surface,
            title = { Text("Rename note") },
            text = { Column {
                OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, singleLine = true)
                Dim("Links to this note in other notes are updated too.", Modifier.padding(top = 6.dp))
            } },
            confirmButton = { TextButton(onClick = {
                renameAsk = false
                scope.launch {
                    val res = withContext(Dispatchers.IO) { runCatching { vault.renameNote(path, newTitle).also { vault.rebuildIndex() } } }
                    res.onSuccess { r ->
                        g.recentNotes.forget(vaultId, path)
                        message = "Renamed. Updated " + r.linksRewritten + " link(s) in " + r.updatedNotes.size + " note(s)."
                        onChanged(); onOpen(vault.index.pathForTitle(newTitle.trim()) ?: r.newPath)
                    }.onFailure { message = "Could not rename: " + it.message }
                }
            }) { Text("Rename") } },
            dismissButton = { TextButton(onClick = { renameAsk = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Links(vault: Vault, path: String, text: String, onOpen: (String) -> Unit, onCreate: (String) -> Unit) {
    val back = vault.index.backlinks(path).map { it.fromPath }.distinct()
    val out = WikiLinkParser.links(text).map { it.target }.distinct()
    HorizontalDivider(color = Neon.SurfaceHigh, modifier = Modifier.padding(vertical = 12.dp))
    SectionTitle("Backlinks (" + back.size + ")", Neon.Magenta)
    if (back.isEmpty()) Dim("No other note links here yet.")
    back.forEach { p -> Text("← " + NotePaths.titleOf(p), color = Neon.Cyan, modifier = Modifier.clickable { onOpen(p) }.padding(vertical = 4.dp)) }
    SectionTitle("Links in this note (" + out.size + ")", Neon.Magenta)
    out.forEach { t ->
        val p = vault.index.pathForTitle(t)
        Text(if (p != null) "→ $t" else "+ $t (not created yet)", color = if (p != null) Neon.Cyan else Neon.TextDim,
            modifier = Modifier.clickable { if (p != null) onOpen(p) else onCreate(t) }.padding(vertical = 4.dp))
    }
}

@Composable
fun MarkdownView(text: String, onWiki: (String) -> Unit, onTask: (Int) -> Unit) {
    val blocks = remember(text) { runCatching { MarkdownPreview.parse(text) }.getOrDefault(emptyList()) }
    if (blocks.isEmpty()) Dim("This note is empty. Tap Edit to write.")
    blocks.forEach { b ->
        when (b) {
            is MdBlock.Heading -> Text(b.text, fontWeight = FontWeight.Bold, color = if (b.level <= 2) Neon.Cyan else Neon.Text,
                fontSize = when (b.level) { 1 -> 24.sp; 2 -> 20.sp; 3 -> 17.sp; else -> 15.sp }, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
            is MdBlock.Paragraph -> Text(spans(b.spans, onWiki), modifier = Modifier.padding(vertical = 4.dp))
            is MdBlock.Bullet -> Row(Modifier.padding(start = (b.depth * 16).dp, top = 2.dp)) { Text("•  ", color = Neon.Magenta); Text(spans(b.spans, onWiki)) }
            is MdBlock.Numbered -> Row(Modifier.padding(start = (b.depth * 16).dp, top = 2.dp)) { Text("" + b.n + ".  ", color = Neon.Magenta); Text(spans(b.spans, onWiki)) }
            is MdBlock.Task -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = (b.depth * 16).dp)) {
                Checkbox(checked = b.checked, onCheckedChange = { onTask(b.line) },
                    colors = CheckboxDefaults.colors(checkedColor = Neon.Cyan, uncheckedColor = Neon.TextDim, checkmarkColor = Neon.Background))
                Text(spans(b.spans, onWiki), textDecoration = if (b.checked) TextDecoration.LineThrough else null, color = if (b.checked) Neon.TextDim else Neon.Text)
            }
            is MdBlock.Code -> Box(Modifier.fillMaxWidth().padding(vertical = 6.dp).background(Neon.Background, RoundedCornerShape(8.dp))
                .border(1.dp, Neon.SurfaceHigh, RoundedCornerShape(8.dp)).horizontalScroll(rememberScrollState()).padding(10.dp)) {
                Text(b.code, fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = Neon.Ok)
            }
            is MdBlock.Quote -> Row(Modifier.padding(vertical = 4.dp)) {
                Box(Modifier.width(3.dp).padding(vertical = 2.dp).background(Neon.Magenta).fillMaxHeight())
                Text(spans(b.spans, onWiki), fontStyle = FontStyle.Italic, modifier = Modifier.padding(start = 10.dp))
            }
            is MdBlock.Table -> Column(Modifier.padding(vertical = 6.dp).horizontalScroll(rememberScrollState())) {
                Row { b.header.forEachIndexed { i, c -> Text(spans(c, onWiki), fontWeight = FontWeight.Bold, color = Neon.Cyan, textAlign = align(b.align[i]), modifier = Modifier.width(140.dp).padding(4.dp)) } }
                b.rows.forEach { r -> Row { r.forEachIndexed { i, c -> Text(spans(c, onWiki), textAlign = align(b.align.getOrElse(i) { TableAlign.LEFT }), modifier = Modifier.width(140.dp).padding(4.dp)) } } }
            }
            MdBlock.Rule -> HorizontalDivider(color = Neon.Magenta.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
        }
    }
}

private fun align(a: TableAlign) = when (a) { TableAlign.LEFT -> TextAlign.Start; TableAlign.CENTER -> TextAlign.Center; TableAlign.RIGHT -> TextAlign.End }

private fun spans(list: List<MdSpan>, onWiki: (String) -> Unit): AnnotatedString = buildAnnotatedString {
    val link = TextLinkStyles(SpanStyle(color = Neon.Cyan, textDecoration = TextDecoration.Underline))
    list.forEach { s ->
        when (s) {
            is MdSpan.Text -> append(s.text)
            is MdSpan.Bold -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(s.text) }
            is MdSpan.Italic -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(s.text) }
            is MdSpan.Strike -> withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { append(s.text) }
            is MdSpan.Highlight -> withStyle(SpanStyle(background = Neon.Magenta.copy(alpha = 0.3f))) { append(s.text) }
            is MdSpan.Code -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = Neon.Ok)) { append(s.text) }
            is MdSpan.Link -> withLink(LinkAnnotation.Url(s.url, link)) { append(s.text) }
            is MdSpan.Wiki -> withLink(LinkAnnotation.Clickable("wiki:" + s.link.target, link) { onWiki(s.link.target) }) { append(WikiLinkParser.displayText(s.link)) }
            is MdSpan.Tag -> withStyle(SpanStyle(color = Neon.Magenta)) { append("#" + s.name) }
        }
    }
}
