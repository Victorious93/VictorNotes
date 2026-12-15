package ai.victorious.notes.ui

import ai.victorious.notes.ui.notes.NotesScreen
import ai.victorious.notes.ui.reminders.RemindersScreen
import ai.victorious.notes.ui.tasks.TasksScreen
import ai.victorious.notes.ui.theme.Neon
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

enum class Tab(val key: String, val label: String, val icon: ImageVector) {
    DASHBOARD("dashboard", "Home", Icons.Filled.Home),
    NOTES("notes", "Notes", Icons.Filled.Edit),
    TASKS("tasks", "Tasks", Icons.Filled.CheckCircle),
    REMINDERS("reminders", "Reminders", Icons.Filled.Notifications),
    SETTINGS("settings", "Settings", Icons.Filled.Settings),
}

/** Opens a note from another tab: the Notes tab watches this. */
class NoteRequest { val path = androidx.compose.runtime.mutableStateOf<String?>(null) }

@Composable
fun AppRoot(tab: MutableState<Tab>) {
    val noteRequest = remember { NoteRequest() }
    // Bumped when data changes in one tab, so the others reload.
    val refresh = remember { mutableIntStateOf(0) }
    Scaffold(
        containerColor = Neon.Background,
        bottomBar = {
            NavigationBar(containerColor = Neon.Surface) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab.value == t,
                        onClick = { tab.value = t },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Neon.Background,
                            indicatorColor = Neon.Cyan,
                            selectedTextColor = Neon.Cyan,
                            unselectedIconColor = Neon.TextDim,
                            unselectedTextColor = Neon.TextDim,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            when (tab.value) {
                Tab.DASHBOARD -> DashboardScreen(refresh.intValue, openNote = { noteRequest.path.value = it; tab.value = Tab.NOTES }, goTo = { tab.value = it })
                Tab.NOTES -> NotesScreen(noteRequest, onChanged = { refresh.intValue++ })
                Tab.TASKS -> TasksScreen(refresh.intValue, openNote = { noteRequest.path.value = it; tab.value = Tab.NOTES }, onChanged = { refresh.intValue++ })
                Tab.REMINDERS -> RemindersScreen(refresh.intValue, onChanged = { refresh.intValue++ })
                Tab.SETTINGS -> SettingsScreen(onChanged = { refresh.intValue++ })
            }
        }
    }
}
