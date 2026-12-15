package ai.victorious.notes.core.tasks

import java.time.LocalDate

enum class TaskView(val label: String) {
    INBOX("Inbox"), TODAY("Today"), UPCOMING("Upcoming"), OVERDUE("Overdue"), COMPLETED("Done"), ALL("All")
}

/** Pure filters behind the task tabs. [today] is passed in so tests can fix the date. */
object TaskViews {
    fun filter(items: List<TaskLike>, view: TaskView, today: LocalDate, upcomingDays: Long = 14): List<TaskLike> {
        val open = items.filter { !it.isDone && !(it is Task && it.archived) }
        val list = when (view) {
            TaskView.INBOX -> open.filter { it.dueDate == null && it.projectName.isNullOrBlank() }
            TaskView.TODAY -> open.filter { d -> d.dueDate?.let { !it.isAfter(today) } == true }
                .filter { t -> (t as? Task)?.startDate?.let { !it.isAfter(today) } ?: true }
            TaskView.UPCOMING -> open.filter { d -> d.dueDate?.let { it.isAfter(today) && !it.isAfter(today.plusDays(upcomingDays)) } == true }
            TaskView.OVERDUE -> open.filter { d -> d.dueDate?.isBefore(today) == true }
            TaskView.COMPLETED -> items.filter { it.isDone }
            TaskView.ALL -> open
        }
        return sort(list)
    }

    fun sort(items: List<TaskLike>): List<TaskLike> = items.sortedWith(
        compareBy<TaskLike>({ it.dueDate ?: LocalDate.MAX }, { -it.priorityLevel.ordinal }, { it.titleText.lowercase() })
    )

    data class Progress(val done: Int, val total: Int) {
        val percent: Int get() = if (total == 0) 0 else done * 100 / total
    }

    fun progress(items: List<TaskLike>): Progress = Progress(items.count { it.isDone }, items.size)

    fun projects(items: List<TaskLike>): Map<String, Progress> =
        items.filter { !it.projectName.isNullOrBlank() }.groupBy { it.projectName!! }.mapValues { progress(it.value) }.toSortedMap()

    fun search(items: List<TaskLike>, query: String): List<TaskLike> {
        val q = query.trim()
        if (q.isEmpty()) return items
        return items.filter { t ->
            t.titleText.contains(q, true) || t.projectName?.contains(q, true) == true ||
                (t is Task && (t.description.contains(q, true) || t.labels.any { it.contains(q, true) }))
        }
    }
}
