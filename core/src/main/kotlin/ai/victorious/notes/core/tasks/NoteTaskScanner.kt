package ai.victorious.notes.core.tasks

import ai.victorious.filemanager.core.notes.NoteOps
import ai.victorious.filemanager.core.notes.NotePaths
import ai.victorious.filemanager.core.notes.WikiLinkParser
import java.time.LocalDate

/**
 * A checkbox line inside a Markdown note (`- [ ] text`). The note file is the only source of truth;
 * VictorNotes never copies these into tasks.json, it reads them from the vault each time.
 */
data class NoteTask(
    val notePath: String,
    /** 0-based line in the whole file, frontmatter included (same numbering as MarkdownPreview). */
    val line: Int,
    val rawLine: String,
    val text: String,
    val checked: Boolean,
    val due: LocalDate?,
    val tags: List<String>,
    val project: String?,
    /** Counts earlier lines in the same note with exactly the same text, so keys stay unique. */
    val occurrence: Int,
) : TaskLike {
    override val key: String get() = "note:$notePath#" + Integer.toHexString(text.trim().hashCode()) + "-" + occurrence
    override val titleText: String get() = text
    override val isDone: Boolean get() = checked
    override val dueDate: LocalDate? get() = due
    override val projectName: String? get() = project
    override val priorityLevel: Priority get() = Priority.NONE
    val noteTitle: String get() = NotePaths.titleOf(notePath)
}

object NoteTaskScanner {
    private val TASK = Regex("""^(\s*)[-*+]\s+\[([ xX])]\s?(.*)$""")
    /** Due date written as `📅 2026-12-20` (common in Obsidian vaults) or `due:2026-12-20`. */
    private val DUE = Regex("""(?:📅|\bdue:)\s*(\d{4}-\d{2}-\d{2})""")
    private val TAG = Regex("""(?:^|\s)#([A-Za-z][A-Za-z0-9_/-]*)""")

    fun scan(path: String, body: String): List<NoteTask> {
        val fm = WikiLinkParser.frontmatter(body)
        val skip = fm?.let { body.substring(0, it.bodyStart).count { c -> c == '\n' } } ?: 0
        val project = fm?.fields?.get("project")?.takeIf { it.isNotBlank() }
        val seen = mutableMapOf<String, Int>()
        val out = mutableListOf<NoteTask>()
        var inFence = false
        body.split('\n').forEachIndexed { i, rawWithCr ->
            if (i < skip) return@forEachIndexed
            val raw = rawWithCr.removeSuffix("\r")
            if (raw.trimStart().startsWith("```")) { inFence = !inFence; return@forEachIndexed }
            if (inFence) return@forEachIndexed
            val m = TASK.matchEntire(raw) ?: return@forEachIndexed
            val text = m.groupValues[3]
            val n = seen.getOrDefault(text.trim(), 0)
            seen[text.trim()] = n + 1
            out += NoteTask(
                notePath = path,
                line = i,
                rawLine = raw,
                text = text,
                checked = m.groupValues[2] != " ",
                due = DUE.find(text)?.groupValues?.get(1)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                tags = TAG.findAll(text).map { it.groupValues[1] }.toList(),
                project = project,
                occurrence = n,
            )
        }
        return out
    }

    fun scanAll(notes: Map<String, String>): List<NoteTask> = notes.flatMap { (p, b) -> scan(p, b) }

    /**
     * Tick or untick [task] in [body]. If the note changed since it was scanned, the line is found
     * again by its exact text. Returns null when the line can't be found safely (the caller should
     * re-scan and ask the user to try again) so a stale tap never ticks the wrong line.
     */
    fun toggle(body: String, task: NoteTask): String? {
        val lines = body.split('\n')
        fun same(i: Int) = i in lines.indices && lines[i].removeSuffix("\r") == task.rawLine
        val line = when {
            same(task.line) -> task.line
            else -> {
                val hits = lines.indices.filter { same(it) }
                hits.getOrNull(task.occurrence) ?: return null
            }
        }
        val out = NoteOps.toggleTask(body, line)
        return if (out == body) null else out
    }
}
