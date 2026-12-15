package ai.victorious.notes.vault

import ai.victorious.filemanager.core.notes.NoteIo
import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

/**
 * NoteIo over a folder the user picked with the system folder picker (Storage Access Framework).
 * Copied from Victorious93/VictorFiles (app/.../notes/SafNoteIo.kt @ 36f873c, by Victorious).
 * VictorNotes change: paths start with "/" ("/Welcome.md", "/Daily/2026-12-14.md") so they match
 * the paths the shared Vault builds when its root is "" (see docs/REUSE_MAP.md).
 */
class SafNoteIo(private val context: Context, treeUri: Uri) : NoteIo {
    private val root: DocumentFile = DocumentFile.fromTreeUri(context, treeUri)
        ?: error("Cannot open folder $treeUri")

    override fun listMarkdown(rootPath: String): List<String> {
        val out = mutableListOf<String>()
        fun walk(dir: DocumentFile, rel: String) {
            for (c in dir.listFiles()) {
                val name = c.name ?: continue
                if (name.startsWith(".")) continue
                val childRel = "$rel/$name"
                when {
                    c.isDirectory -> walk(c, childRel)
                    c.isFile && name.endsWith(".md", true) -> out += childRel
                }
            }
        }
        val start = rootPath.trim('/')
        val base = if (start.isEmpty()) root else find(start) ?: return emptyList()
        walk(base, if (start.isEmpty()) "" else "/$start")
        return out.sorted()
    }

    override fun read(path: String): String {
        val doc = find(path) ?: error("Missing $path")
        return context.contentResolver.openInputStream(doc.uri)?.bufferedReader()?.use { it.readText() }
            ?: error("Cannot read $path")
    }

    override fun write(path: String, text: String) {
        val clean = path.trim('/')
        val parentRel = clean.substringBeforeLast('/', missingDelimiterValue = "")
        val name = clean.substringAfterLast('/')
        val parent = if (parentRel.isEmpty()) root else ensureDir(parentRel)
        val doc = parent.findFile(name) ?: parent.createFile("text/markdown", name.removeSuffix(".md"))
            ?: error("Cannot create $path")
        context.contentResolver.openOutputStream(doc.uri, "wt")?.bufferedWriter()?.use { it.write(text) }
            ?: error("Cannot write $path")
    }

    override fun exists(path: String): Boolean = find(path)?.exists() == true
    override fun mkdir(path: String) { ensureDir(path.trim('/')) }

    override fun rename(from: String, to: String): Boolean {
        if (from.substringBeforeLast('/', "") != to.substringBeforeLast('/', "")) return false
        val doc = find(from) ?: return false
        return doc.renameTo(to.substringAfterLast('/'))
    }

    private fun ensureDir(rel: String): DocumentFile {
        var cur = root
        for (seg in rel.split('/').filter { it.isNotEmpty() }) {
            cur = cur.findFile(seg)?.takeIf { it.isDirectory } ?: cur.createDirectory(seg) ?: error("Cannot make folder $rel")
        }
        return cur
    }

    private fun find(rel: String): DocumentFile? {
        var cur: DocumentFile = root
        val parts = rel.split('/').filter { it.isNotEmpty() }
        for ((i, seg) in parts.withIndex()) {
            val next = cur.findFile(seg) ?: return null
            if (i == parts.lastIndex) return next
            if (!next.isDirectory) return null
            cur = next
        }
        return cur
    }
}
