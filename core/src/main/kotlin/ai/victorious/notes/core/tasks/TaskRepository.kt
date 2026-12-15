package ai.victorious.notes.core.tasks

import ai.victorious.notes.core.store.AtomicJsonFile
import ai.victorious.notes.core.time.RecurrenceMath
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.util.UUID

class StaleTaskException(val taskId: String, val expected: Long, val actual: Long) :
    IllegalStateException("Task $taskId changed somewhere else (expected revision $expected, found $actual)")

/**
 * Tasks stored in one JSON file with atomic writes. Thread-safe within one process.
 * Every write checks the revision the caller saw, so two screens can't silently overwrite each other.
 */
class TaskRepository(file: File, private val clock: () -> Long = System::currentTimeMillis) {
    private val store = AtomicJsonFile(file)
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = false }
    private var cache: MutableList<Task>? = null
    var lastLoadRecovered: Boolean = false
        private set

    @Synchronized
    fun all(): List<Task> = load().toList()

    @Synchronized
    fun get(id: String): Task? = load().firstOrNull { it.id == id }

    @Synchronized
    fun create(title: String, edit: (Task) -> Task = { it }): Task {
        val clean = title.trim()
        require(clean.isNotEmpty()) { "A task needs a title" }
        val now = clock()
        val task = edit(Task(id = UUID.randomUUID().toString(), title = clean, createdAtMillis = now, updatedAtMillis = now))
            .copy(revision = 1, createdAtMillis = now, updatedAtMillis = now)
        val list = load()
        list += task
        persist(list)
        return task
    }

    /** Change a task. Throws [StaleTaskException] if [expectedRevision] is not the stored one. */
    @Synchronized
    fun update(id: String, expectedRevision: Long, edit: (Task) -> Task): Task {
        val list = load()
        val i = list.indexOfFirst { it.id == id }
        require(i >= 0) { "No task $id" }
        val cur = list[i]
        if (cur.revision != expectedRevision) throw StaleTaskException(id, expectedRevision, cur.revision)
        val next = edit(cur).copy(id = cur.id, createdAtMillis = cur.createdAtMillis, updatedAtMillis = clock(), revision = cur.revision + 1)
        list[i] = next
        persist(list)
        return next
    }

    /**
     * Tick a task. A repeating task with a due date moves to its next date and stays open;
     * the completion is still recorded in [Task.completions].
     */
    fun complete(id: String, expectedRevision: Long): Task {
        val now = clock()
        return update(id, expectedRevision) { t ->
            val rule = t.recurrence
            val due = t.dueDate
            if (rule != null && due != null) {
                val next = RecurrenceMath.nextDate(due, rule)
                if (next != null) t.copy(due = next.toString(), completions = t.completions + now, done = false, completedAtMillis = null)
                else t.copy(done = true, completedAtMillis = now, completions = t.completions + now)
            } else {
                t.copy(done = true, completedAtMillis = now, completions = t.completions + now)
            }
        }
    }

    fun reopen(id: String, expectedRevision: Long): Task =
        update(id, expectedRevision) { it.copy(done = false, completedAtMillis = null) }

    /** Deletes the task and its subtasks. Returns how many were removed. */
    @Synchronized
    fun delete(id: String): Int {
        val list = load()
        val doomed = mutableSetOf(id)
        var grew = true
        while (grew) {
            val more = list.filter { it.parentId in doomed && it.id !in doomed }.map { it.id }
            grew = more.isNotEmpty()
            doomed += more
        }
        val before = list.size
        list.removeAll { it.id in doomed }
        persist(list)
        return before - list.size
    }

    fun subtasks(parentId: String): List<Task> = all().filter { it.parentId == parentId }

    /** Re-read from disk on next access (e.g. after another process changed the file). */
    @Synchronized
    fun invalidate() { cache = null }

    private fun load(): MutableList<Task> {
        cache?.let { return it }
        val res = store.read { json.decodeFromString(TasksFile.serializer(), it) }
        lastLoadRecovered = res.recoveredFromBackup || res.corruptCopy != null
        val list = (res.value?.tasks ?: emptyList()).toMutableList()
        cache = list
        return list
    }

    private fun persist(list: List<Task>) {
        store.write(json.encodeToString(TasksFile.serializer(), TasksFile(tasks = list)))
        cache = list.toMutableList()
    }

    companion object {
        fun parseDate(text: String): LocalDate? = runCatching { LocalDate.parse(text.trim()) }.getOrNull()
    }
}
