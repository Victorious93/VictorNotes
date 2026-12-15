package ai.victorious.notes.core.tasks

import ai.victorious.notes.core.time.Recurrence
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
enum class Priority(val label: String) { NONE("None"), LOW("Low"), MEDIUM("Medium"), HIGH("High"), URGENT("Urgent") }

/** Anything that shows up in task lists: app tasks and checkboxes found in notes. */
interface TaskLike {
    val key: String
    val titleText: String
    val isDone: Boolean
    val dueDate: LocalDate?
    val projectName: String?
    val priorityLevel: Priority
}

/**
 * A task owned by the app database (tasks.json). The app is the only source of truth for these.
 * [revision] grows by one on every change and is used to refuse stale writes.
 */
@Serializable
data class Task(
    val id: String,
    val title: String,
    val description: String = "",
    val priority: Priority = Priority.NONE,
    /** ISO yyyy-MM-dd. */
    val due: String? = null,
    /** ISO yyyy-MM-dd. Task is hidden from Today until this date. */
    val start: String? = null,
    val project: String? = null,
    val labels: List<String> = emptyList(),
    val parentId: String? = null,
    val recurrence: Recurrence? = null,
    val done: Boolean = false,
    val completedAtMillis: Long? = null,
    /** Every completion time, including each finished round of a repeating task. */
    val completions: List<Long> = emptyList(),
    val archived: Boolean = false,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val revision: Long = 1,
) : TaskLike {
    override val key: String get() = "task:$id"
    override val titleText: String get() = title
    override val isDone: Boolean get() = done
    override val dueDate: LocalDate? get() = due?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    override val projectName: String? get() = project
    override val priorityLevel: Priority get() = priority
    val startDate: LocalDate? get() = start?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
}

@Serializable
data class TasksFile(val version: Int = 1, val tasks: List<Task> = emptyList())
