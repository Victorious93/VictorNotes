package ai.victorious.notes.core.tasks

import ai.victorious.notes.core.time.Recurrence
import ai.victorious.notes.core.time.RepeatUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.LocalDate

class TaskRepositoryTest {
    private var now = 1_000L
    private fun repo(file: File = File(Files.createTempDirectory("vn-tasks").toFile(), "tasks.json")) = TaskRepository(file) { now }

    @Test fun createCompleteReopenAndReload() {
        val file = File(Files.createTempDirectory("vn-tasks").toFile(), "tasks.json")
        val r = repo(file)
        val t = r.create("  Buy food ") { it.copy(priority = Priority.HIGH, due = "2027-01-02") }
        assertEquals("Buy food", t.title)
        assertEquals(1L, t.revision)
        now = 2_000L
        val done = r.complete(t.id, t.revision)
        assertTrue(done.done)
        assertEquals(listOf(2_000L), done.completions)
        val again = TaskRepository(file).get(t.id)!!
        assertTrue(again.done)
        assertEquals(Priority.HIGH, again.priority)
        assertFalse(r.reopen(t.id, done.revision).done)
    }

    @Test fun staleWriteIsRefused() {
        val r = repo()
        val t = r.create("A")
        r.update(t.id, t.revision) { it.copy(title = "B") }
        try {
            r.update(t.id, t.revision) { it.copy(title = "C") }
            fail("expected StaleTaskException")
        } catch (e: StaleTaskException) {
            assertEquals(1L, e.expected)
            assertEquals(2L, e.actual)
        }
        assertEquals("B", r.get(t.id)!!.title)
    }

    @Test fun repeatingTaskMovesToNextDate() {
        val r = repo()
        val t = r.create("Water plants") { it.copy(due = "2027-01-31", recurrence = Recurrence(RepeatUnit.MONTHLY)) }
        val next = r.complete(t.id, t.revision)
        assertFalse(next.done)
        assertEquals("2027-02-28", next.due)
        assertEquals(1, next.completions.size)
    }

    @Test fun deleteRemovesSubtasks() {
        val r = repo()
        val p = r.create("Parent")
        val c = r.create("Child") { it.copy(parentId = p.id) }
        r.create("Grandchild") { it.copy(parentId = c.id) }
        r.create("Other")
        assertEquals(3, r.delete(p.id))
        assertEquals(listOf("Other"), r.all().map { it.title })
    }

    @Test(expected = IllegalArgumentException::class)
    fun blankTitleRejected() { repo().create("   ") }

    @Test fun viewsFilterByDate() {
        val today = LocalDate.of(2027, 3, 10)
        val r = repo()
        r.create("inbox")
        r.create("today") { it.copy(due = "2027-03-10") }
        r.create("late") { it.copy(due = "2027-03-01") }
        r.create("soon") { it.copy(due = "2027-03-12") }
        r.create("far") { it.copy(due = "2027-06-01") }
        r.create("project") { it.copy(project = "Home") }
        r.create("notyet") { it.copy(due = "2027-03-10", start = "2027-03-11") }
        val all = r.all()
        fun names(v: TaskView) = TaskViews.filter(all, v, today).map { it.titleText }
        assertEquals(listOf("inbox"), names(TaskView.INBOX))
        assertEquals(listOf("late", "today"), names(TaskView.TODAY))
        assertEquals(listOf("late"), names(TaskView.OVERDUE))
        assertEquals(listOf("soon"), names(TaskView.UPCOMING))
        assertEquals(mapOf("Home" to TaskViews.Progress(0, 1)), TaskViews.projects(all))
        assertEquals(listOf("project"), TaskViews.search(all, "home").map { it.titleText })
    }
}
