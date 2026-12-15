package ai.victorious.notes.core.store

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Safe text file for app state (tasks, reminders).
 *
 * - Writes go to a temp file first, then replace the real file with an atomic move, so a crash
 *   never leaves a half-written file.
 * - The previous good copy is kept as `<name>.bak`.
 * - If the main file cannot be parsed, it is moved aside as `<name>.corrupt-<time>` (never deleted)
 *   and the `.bak` copy is tried.
 */
class AtomicJsonFile(val file: File) {
    private val bak = File(file.parentFile, file.name + ".bak")

    data class ReadResult<T>(val value: T?, val recoveredFromBackup: Boolean, val corruptCopy: File?)

    @Synchronized
    fun <T> read(parse: (String) -> T): ReadResult<T> {
        if (!file.exists()) {
            if (bak.exists()) {
                val fromBak = runCatching { parse(bak.readText()) }.getOrNull()
                if (fromBak != null) return ReadResult(fromBak, recoveredFromBackup = true, corruptCopy = null)
            }
            return ReadResult(null, false, null)
        }
        val main = runCatching { parse(file.readText()) }
        if (main.isSuccess) return ReadResult(main.getOrNull(), false, null)
        val aside = File(file.parentFile, file.name + ".corrupt-" + System.currentTimeMillis())
        file.renameTo(aside)
        val fromBak = if (bak.exists()) runCatching { parse(bak.readText()) }.getOrNull() else null
        return ReadResult(fromBak, recoveredFromBackup = fromBak != null, corruptCopy = aside)
    }

    @Synchronized
    fun write(text: String) {
        val dir = file.absoluteFile.parentFile
        dir.mkdirs()
        val tmp = File(dir, file.name + ".tmp")
        tmp.outputStream().use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
            out.fd.sync()
        }
        if (file.exists()) {
            runCatching { Files.copy(file.toPath(), bak.toPath(), StandardCopyOption.REPLACE_EXISTING) }
        }
        try {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
}
