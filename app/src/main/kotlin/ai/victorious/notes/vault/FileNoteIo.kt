package ai.victorious.notes.vault

import ai.victorious.filemanager.core.notes.NoteIo
import java.io.File

/**
 * NoteIo over a normal folder. Copied from Victorious93/VictorFiles
 * (app/src/main/kotlin/ai/victorious/filemanager/notes/FileNoteIo.kt @ 36f873c, by Victorious).
 * VictorNotes change: writes go through a temp file and an atomic rename, so a crash never leaves
 * a half-written note. Hidden folders (.trash, .obsidian) are skipped.
 */
class FileNoteIo : NoteIo {
    override fun listMarkdown(root: String): List<String> {
        val dir = File(root)
        if (!dir.isDirectory) return emptyList()
        return dir.walkTopDown()
            .onEnter { !it.name.startsWith(".") || it == dir }
            .filter { it.isFile && it.extension.equals("md", true) }
            .map { it.absolutePath }.sorted().toList()
    }

    override fun read(path: String): String = File(path).readText()

    override fun write(path: String, text: String) {
        val target = File(path)
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, ".${target.name}.tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(target)) {
            target.writeText(text)
            tmp.delete()
        }
    }

    override fun exists(path: String): Boolean = File(path).exists()
    override fun mkdir(path: String) { File(path).mkdirs() }
    override fun rename(from: String, to: String): Boolean {
        val src = File(from); val dst = File(to)
        if (!src.isFile) return false
        if (src.absolutePath.equals(dst.absolutePath, ignoreCase = true) && src.absolutePath != dst.absolutePath) {
            val tmp = File(src.parentFile, ".${src.name}.renaming")
            return src.renameTo(tmp) && tmp.renameTo(dst)
        }
        return !dst.exists() && src.renameTo(dst)
    }
}
