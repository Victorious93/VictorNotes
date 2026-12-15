package ai.victorious.notes.vault

import ai.victorious.filemanager.core.notes.NoteIo
import ai.victorious.filemanager.core.notes.Vault
import ai.victorious.filemanager.core.notes.VaultConfig
import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

@Serializable
enum class VaultKind { APP_FOLDER, PICKED_FOLDER }

@Serializable
data class VaultEntry(val id: String, val name: String, val kind: VaultKind, val location: String)

/**
 * The list of vaults. A vault is just a folder of Markdown files; this list only remembers where
 * they are. Removing a vault from the list never deletes its files.
 */
class VaultRegistry(private val context: Context) {
    private val prefs = context.getSharedPreferences("vaults", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun list(): List<VaultEntry> {
        val raw = prefs.getString("list", null)
        val parsed = raw?.let { runCatching { json.decodeFromString(ListSerializer(VaultEntry.serializer()), it) }.getOrNull() }
        if (!parsed.isNullOrEmpty()) return parsed
        val main = VaultEntry("main", "My notes", VaultKind.APP_FOLDER, File(context.filesDir, "vaults/main").absolutePath)
        save(listOf(main))
        return listOf(main)
    }

    fun activeId(): String = prefs.getString("active", null)?.takeIf { id -> list().any { it.id == id } } ?: list().first().id
    fun setActive(id: String) { prefs.edit().putString("active", id).apply() }
    fun active(): VaultEntry = list().first { it.id == activeId() }

    fun addAppFolder(name: String): VaultEntry {
        val id = UUID.randomUUID().toString().take(8)
        val e = VaultEntry(id, name.trim().ifBlank { "Vault" }, VaultKind.APP_FOLDER, File(context.filesDir, "vaults/$id").absolutePath)
        save(list() + e)
        return e
    }

    fun addPickedFolder(uri: Uri): VaultEntry {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        list().firstOrNull { it.location == uri.toString() }?.let { return it }
        val name = Uri.decode(uri.lastPathSegment ?: "Folder").substringAfterLast(':').substringAfterLast('/').ifBlank { "Folder" }
        val e = VaultEntry(UUID.randomUUID().toString().take(8), name, VaultKind.PICKED_FOLDER, uri.toString())
        save(list() + e)
        return e
    }

    /** Forget a vault. Files stay where they are. The last vault can't be removed. */
    fun remove(id: String) {
        val l = list()
        if (l.size <= 1) return
        val e = l.firstOrNull { it.id == id } ?: return
        if (e.kind == VaultKind.PICKED_FOLDER) {
            runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(e.location), Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
        }
        save(l - e)
        if (prefs.getString("active", null) == id) setActive(list().first().id)
    }

    fun open(entry: VaultEntry): Vault {
        val io: NoteIo
        val root: String
        when (entry.kind) {
            VaultKind.APP_FOLDER -> { io = FileNoteIo(); root = entry.location; File(root).mkdirs() }
            VaultKind.PICKED_FOLDER -> { io = SafNoteIo(context, Uri.parse(entry.location)); root = "" }
        }
        return Vault(io, VaultConfig(root = root))
    }

    private fun save(l: List<VaultEntry>) {
        prefs.edit().putString("list", json.encodeToString(ListSerializer(VaultEntry.serializer()), l)).apply()
    }
}
