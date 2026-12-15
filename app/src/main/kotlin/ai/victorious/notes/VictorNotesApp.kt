package ai.victorious.notes

import ai.victorious.notes.core.reminders.ReminderEngine
import ai.victorious.notes.core.tasks.TaskRepository
import ai.victorious.notes.reminders.AlarmScheduler
import ai.victorious.notes.reminders.Notifications
import ai.victorious.notes.vault.VaultRegistry
import android.app.Application
import android.content.Context
import java.io.File

/** Holds the app's long-lived objects. Everything is local; nothing here touches the network. */
class VictorNotesApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        Notifications.ensureChannels(this)
        // Catch up on anything missed while the app was not running, and book all alarms again.
        Thread {
            runCatching {
                val res = graph.reminders.recover()
                res.toShow.forEach { Notifications.show(this, it.reminder, it.late) }
                Notifications.showMissed(this, res.missed)
                graph.alarms.scheduleAll(graph.reminders.all())
            }
        }.start()
    }
}

class AppGraph(context: Context) {
    private val dataDir = File(context.filesDir, "data").apply { mkdirs() }
    val tasks = TaskRepository(File(dataDir, "tasks.json"))
    val reminders = ReminderEngine(File(dataDir, "reminders.json"))
    val vaults = VaultRegistry(context)
    val alarms = AlarmScheduler(context)
    val recentNotes = RecentNotes(context)
}

/** Recently opened notes per vault (paths only). */
class RecentNotes(context: Context) {
    private val prefs = context.getSharedPreferences("recent", Context.MODE_PRIVATE)
    fun list(vaultId: String): List<String> = prefs.getString(vaultId, "").orEmpty().split('\n').filter { it.isNotBlank() }
    fun touch(vaultId: String, path: String) {
        val l = (listOf(path) + list(vaultId).filter { it != path }).take(15)
        prefs.edit().putString(vaultId, l.joinToString("\n")).apply()
    }
    fun forget(vaultId: String, path: String) {
        prefs.edit().putString(vaultId, list(vaultId).filter { it != path }.joinToString("\n")).apply()
    }
}

val Context.graph: AppGraph get() = (applicationContext as VictorNotesApp).graph
