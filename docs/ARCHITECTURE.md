# VictorNotes architecture

Plain overview of how VictorNotes is built today (phase 1) and where it is going.

## Modules

| Module | What it is | Android? | Tests |
|---|---|---|---|
| `:notes-core` | The VictorFiles notes engine, copied exactly (package `ai.victorious.filemanager.core.notes`). Wikilinks, backlinks, tags, frontmatter, Markdown preview blocks, vault, daily notes, templates, rename with link updates, graph layout. | No (pure Kotlin) | 4 test classes from VictorFiles |
| `:core` | VictorNotes logic: tasks, note-task scanner, reminder engine, repeat rules, quiet hours, safe JSON file. Package `ai.victorious.notes.core`. | No (Kotlin + kotlinx.serialization) | 7 test classes |
| `:app` | Jetpack Compose app, theme, screens, alarms and notifications. Package `ai.victorious.notes`. | Yes | none yet |

Pure modules keep the rules testable on any computer and ready for a desktop or CLI later
(Kotlin Multiplatform is the planned path, see REMAINING_WORK).

## Where each kind of data lives (source of truth)

| Data | Source of truth | Format | Notes |
|---|---|---|---|
| Notes | The vault folder | `.md` files | App folder (`files/vaults/<id>`) or a folder picked with the system picker. Unknown frontmatter and text are kept as is. |
| Checkbox tasks in notes | The note file | `- [ ]` lines | Never copied into the task database. Read fresh each time. Ticking edits the note. |
| App tasks | `files/data/tasks.json` | JSON | Each task has a stable id and a revision number. A write with an old revision is refused. |
| Reminders, history, quiet hours | `files/data/reminders.json` | JSON | History is capped at 500 events. |
| Vault list, recent notes | SharedPreferences | JSON / text | Removing a vault from the list never deletes files. |
| Alarms | Android AlarmManager | system | Rebuilt from reminders.json on app start, reboot, update, clock or time-zone change. |

## Safe storage

`AtomicJsonFile` writes to a temp file, syncs it, keeps the old file as `.bak`, then swaps the new
file in with an atomic move. If a file can't be read, it is renamed to `.corrupt-<time>` (never
deleted) and the `.bak` copy is used. Notes in app folders are also written through a temp file.

## Reminder engine

`ReminderEngine` (pure Kotlin) decides everything; the Android side only books alarms and shows
notifications.

- **Times.** A reminder stores its wall-clock start (`2027-05-01T09:00`). By default it follows
  the phone's time zone (9:00 stays 9:00 after travel). It can be pinned to one zone.
- **Repeats.** Counted from the first time, never from the last one, so "monthly on the 31st"
  doesn't drift. Daily and longer repeats keep the wall-clock time across daylight saving. Hourly
  repeats count real hours.
- **Firing.** Each alarm is checked against the last handled time, so a double delivery never shows
  twice. Alarms up to one minute early still count.
- **Quiet hours.** A reminder due in quiet hours is held until the window ends.
- **Recovery.** On reboot, update, clock or zone change, and app start: due within 15 minutes →
  shown now; older → logged as missed and moved to the next time, with one summary notification.
- **Timing honesty.** With "Alarms and reminders" access we use exact alarms. Without it we use
  inexact alarms, and the app tells the user they may be late.
- **Separate capabilities.** Plain reminders never run AI, tools or privileged commands. AI
  check-ins and agent jobs will be separate capability types (see FLEET plan below).

## App screens

Bottom bar: Home, Notes, Tasks, Reminders, Settings. Calendar, Projects, Graph-as-tab, AI, Agents,
Fleet and Files from the directive are not shown until they are real (no placeholder screens).
The graph is inside Notes for now.

## Fleet integration plan (all optional)

| App | Plan | Status |
|---|---|---|
| VictorFiles | Share `notes-core` as one versioned library; vault and attachment picking | Copy made; sharing planned |
| DroidCommand-AI | Its `core-notes` is a second notes engine (BM25 search, LAN vault server). Converge with `notes-core` later; use its `core-checkins` ideas for AI check-ins as a separate capability | Read-only audit done |
| VictorBots | Routines and research jobs that write notes, with job receipts | Planned |
| VictorLinux, Pyra-Claw | Self-hosted sync and always-on reminder service | Planned |
| VictorSMS | Follow-up reminders from conversations, with approval | Planned |
| VictorSuite | CLI access to vaults | Planned |
| Victorious Mesh | Private transport for sync | Planned |

No integration may become required. VictorNotes must work alone.

## Security notes

- No INTERNET permission. Backups are off (`allowBackup=false`) until encrypted backup exists.
- Markdown links only open `http`, `https` and `mailto`.
- Picked folders use scoped Storage Access Framework grants, released when a vault is removed.
- Not done yet: app lock, encrypted vaults, Keystore-protected secrets (needed before AI or sync).
