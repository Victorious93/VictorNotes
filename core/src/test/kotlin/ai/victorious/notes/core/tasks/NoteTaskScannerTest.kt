package ai.victorious.notes.core.tasks

import ai.victorious.filemanager.core.notes.MarkdownPreview
import ai.victorious.filemanager.core.notes.MdBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NoteTaskScannerTest {
    private val note = listOf(
        "---",
        "project: Garden",
        "---",
        "# Plan",
        "- [ ] Buy seeds 📅 2027-04-01 #shop",
        "- [x] Clean pots",
        "```",
        "- [ ] not a task, inside code",
        "```",
        "  * [ ] Water due:2027-04-02",
        "- [ ] Buy seeds",
    ).joinToString("\n")

    @Test fun scansTasksOutsideCodeAndFrontmatter() {
        val tasks = NoteTaskScanner.scan("/v/Garden.md", note)
        assertEquals(4, tasks.size)
        val first = tasks[0]
        assertEquals(4, first.line)
        assertEquals(LocalDate.of(2027, 4, 1), first.due)
        assertEquals(listOf("shop"), first.tags)
        assertEquals("Garden", first.project)
        assertTrue(tasks[1].checked)
        assertEquals(LocalDate.of(2027, 4, 2), tasks[2].due)
        assertNull(tasks[3].due)
        assertEquals("Garden", first.noteTitle)
        assertEquals(tasks.size, tasks.map { it.key }.toSet().size)
    }

    @Test fun lineNumbersMatchThePreview() {
        val previewLines = MarkdownPreview.parse(note).filterIsInstance<MdBlock.Task>().map { it.line }
        val scanned = NoteTaskScanner.scan("n.md", note).map { it.line }
        assertEquals(previewLines, scanned)
    }

    @Test fun toggleWritesBackToTheRightLine() {
        val t = NoteTaskScanner.scan("n.md", note)[0]
        val out = NoteTaskScanner.toggle(note, t)!!
        assertTrue(out.split('\n')[4].startsWith("- [x] Buy seeds"))
        assertEquals(note.split('\n').size, out.split('\n').size)
    }

    @Test fun toggleFindsMovedLineAndRefusesMissingOne() {
        val t = NoteTaskScanner.scan("n.md", note)[0]
        val shifted = "Intro line\n" + note
        val out = NoteTaskScanner.toggle(shifted, t)!!
        assertTrue(out.split('\n')[5].startsWith("- [x] Buy seeds 📅"))
        val gone = note.replace("- [ ] Buy seeds 📅 2027-04-01 #shop", "- [ ] Something else")
        assertNull(NoteTaskScanner.toggle(gone, t))
    }

    @Test fun keysStayStableWhenOtherLinesChange() {
        val a = NoteTaskScanner.scan("n.md", note)[0].key
        val b = NoteTaskScanner.scan("n.md", note.replace("# Plan", "# Plan\n\nMore words"))[0].key
        assertEquals(a, b)
        assertNotEquals(a, NoteTaskScanner.scan("other.md", note)[0].key)
    }

    @Test fun crlfNotesKeepLineEndings() {
        val crlf = note.replace("\n", "\r\n")
        val t = NoteTaskScanner.scan("n.md", crlf)[0]
        val out = NoteTaskScanner.toggle(crlf, t)!!
        assertFalse(out.replace("\r\n", "").contains("\n"))
    }
}
