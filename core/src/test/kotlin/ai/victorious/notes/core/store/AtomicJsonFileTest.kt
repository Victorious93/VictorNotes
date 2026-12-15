package ai.victorious.notes.core.store

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class AtomicJsonFileTest {
    private fun tmpDir(): File = Files.createTempDirectory("vn-store").toFile()

    @Test fun writeThenRead() {
        val f = AtomicJsonFile(File(tmpDir(), "a.json"))
        f.write("one")
        assertEquals("one", f.read { it }.value)
        f.write("two")
        assertEquals("two", f.read { it }.value)
        assertEquals("one", File(f.file.parentFile, "a.json.bak").readText())
        assertTrue(f.file.parentFile.listFiles()!!.none { it.name.endsWith(".tmp") })
    }

    @Test fun missingFileReadsNull() {
        assertNull(AtomicJsonFile(File(tmpDir(), "none.json")).read { it }.value)
    }

    @Test fun corruptFileIsKeptAsideAndBackupUsed() {
        val dir = tmpDir()
        val f = AtomicJsonFile(File(dir, "t.json"))
        f.write("good")
        f.write("good2")
        f.file.writeText("broken")
        val res = f.read { s -> require(s.startsWith("good")); s }
        assertEquals("good", res.value)
        assertTrue(res.recoveredFromBackup)
        assertNotNull(res.corruptCopy)
        assertEquals("broken", res.corruptCopy!!.readText())
    }
}
