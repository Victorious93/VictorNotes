<p align="center">
  <img src="docs/assets/logo.png" alt="VictorNotes logo: a glowing glass notebook with a V cover" width="260" />
</p>

<h1 align="center">VictorNotes</h1>

<p align="center"><b>Your notes, tasks and reminders. Offline, private, yours.</b></p>

<p align="center">
  <img src="https://img.shields.io/badge/license-not%20chosen%20yet-FF2BD6?style=flat-square&labelColor=0B0F1A" alt="License: not chosen yet" />
  <a href="https://github.com/Victorious93/VictorNotes/actions/workflows/android.yml"><img src="https://img.shields.io/github/actions/workflow/status/Victorious93/VictorNotes/android.yml?branch=main&style=flat-square&labelColor=0B0F1A&color=00E5FF&label=CI" alt="Android CI" /></a>
  <img src="https://img.shields.io/badge/platform-Android%208%2B-00E5FF?style=flat-square&labelColor=0B0F1A" alt="Platform: Android 8 and up" />
  <img src="https://img.shields.io/badge/Victorious-Framework-FF2BD6?style=flat-square&labelColor=0B0F1A" alt="Victorious Framework" />
</p>

---

## What VictorNotes is

VictorNotes is a notes, tasks and reminders app for Android, part of the Victorious Framework.
Your notes are plain Markdown files in a folder you choose. Tasks and reminders live in small
files on your phone. There is no account, no cloud and no internet permission.

It works on its own. Links to other Victorious apps (AI, sync, fleet tools) are planned as
optional add-ons, never as requirements.

> **Status:** early (version 0.1.0). Phase 1 is built and unit-tested in CI.
> Nothing has been tested on a real phone yet. See [docs/REMAINING_WORK.md](docs/REMAINING_WORK.md).

## Features

✅ Available (in the code on `main`, unit-tested where marked) · 🛠️ In progress · 🗓️ Planned

| Area | Feature | Status |
|---|---|---|
| Notes | Vaults: a folder inside the app, or any folder you pick (system folder picker) | ✅ |
| Notes | Several vaults, switch between them | ✅ |
| Notes | Markdown editor with Edit, Preview and Split views, autosave | ✅ |
| Notes | `[[Wikilinks]]` with suggestions while typing, tap to open or create | ✅ tested |
| Notes | Backlinks and outgoing links for each note | ✅ tested |
| Notes | Rename a note and update every link to it | ✅ tested |
| Notes | `#tags` and nested `#tags/like/this`, tap to filter | ✅ tested |
| Notes | Full-text search and title search | ✅ tested |
| Notes | Daily notes and templates (`{{date}}`, `{{title}}`) | ✅ tested |
| Notes | Tick checkboxes in Preview, written back to the file | ✅ tested |
| Notes | Graph of linked notes (pinch, drag, tap to open) | ✅ |
| Notes | Tables, quotes, code blocks, highlights, safe links | ✅ tested |
| Tasks | Tasks with details, priority, due date, project | ✅ tested |
| Tasks | Inbox, Today, Upcoming, Overdue, Done views, filter | ✅ tested |
| Tasks | Repeating tasks (daily, weekly, monthly, yearly) | ✅ tested |
| Tasks | Checkboxes in notes show up in Tasks (`due:2026-12-31` or `📅 2026-12-31`) | ✅ tested |
| Tasks | Safe saves: a stale edit is refused instead of overwriting | ✅ tested |
| Tasks | Subtasks (data model and delete), project progress on Home | ✅ / UI 🛠️ |
| Reminders | One-time and repeating reminders (hourly to yearly, every N) | ✅ tested |
| Reminders | Snooze and Done from the notification | ✅ |
| Reminders | Quiet hours | ✅ tested |
| Reminders | Daylight-saving and time-zone handling | ✅ tested |
| Reminders | Recovery after reboot, update, clock or time-zone change; one summary for missed ones | ✅ tested |
| Reminders | No duplicate notifications for the same reminder time | ✅ tested |
| Reminders | Reminder history | ✅ |
| Home | Today's tasks, next reminders, project progress, recent notes | ✅ |
| Calendar | Day, week, month views, ICS import and export | 🗓️ |
| Projects | Kanban boards, milestones, timelines | 🗓️ |
| AI | Optional local or PC AI (search, summaries, task drafts), always with your approval | 🗓️ |
| Sync | LAN or self-hosted sync, encrypted backups | 🗓️ |
| Import | Obsidian, Joplin, Notion, Todoist imports | 🗓️ (an Obsidian vault folder already opens as a vault) |
| Plugins | Declarative plugins with permissions | 🗓️ |
| Security | App lock, biometrics, encrypted vaults | 🗓️ |

"Tested" means JVM unit tests run in CI. It does not mean tested on a phone.

## Screenshots

No real screenshots yet. They will be added after the first on-device test.

## How it reuses VictorFiles' notes engine

VictorFiles (also by Victorious) already has an Obsidian-style notes engine. VictorNotes does not
rebuild it.

- `notes-core/` started as an exact copy of VictorFiles' engine at commit `36f873c` and is now the single copy, which VictorFiles builds through a pinned submodule (VictorFiles#101): wikilinks,
  backlinks, tags, frontmatter, Markdown preview, vault, daily notes, templates, rename with link
  updates, graph layout. The package name is kept so VictorFiles can use this module unchanged.
- The folder readers `FileNoteIo` and `SafNoteIo` are copied from VictorFiles with small,
  documented changes.
- VictorNotes adds its own `core/` module for tasks, reminders and safe file storage, and a new
  Compose app.

Details: [docs/REUSE_MAP.md](docs/REUSE_MAP.md) and [notes-core/PROVENANCE.md](notes-core/PROVENANCE.md).

## Build from source

You need JDK 17 and the Android SDK (platform 35).

```sh
git clone https://github.com/Victorious93/VictorNotes.git
cd VictorNotes
./gradlew :notes-core:test :core:test :app:testDebugUnitTest   # unit tests, no phone needed
./gradlew :app:assembleDebug                                   # debug APK
# APK: app/build/outputs/apk/debug/app-debug.apk
```

CI builds the same debug APK on every pull request (see the Actions tab). Debug APKs use the
standard Android debug key. No release has been published.

## Privacy and offline-first

- No internet permission in the app. Nothing is sent anywhere.
- No account, no ads, no analytics, no tracking.
- Notes are plain `.md` files. You can open them with any editor, and copy or back them up yourself.
- Tasks and reminders are saved with safe writes (temp file, then swap) and a backup copy.
- Reminders work with no network and no AI.

## Roadmap

The full plan is in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and the open list is in
[docs/REMAINING_WORK.md](docs/REMAINING_WORK.md).

1. **Foundation** (this release): notes engine reuse, tasks, reminders, CI.
2. **Knowledge:** note history, attachments, embeds, import and export.
3. **Productivity:** calendar views, subtask UI, time tracking, widgets.
4. **Projects:** boards, milestones, timelines, GitHub project pages.
5. **AI (optional):** local or PC models through the fleet, always with approval.
6. **Fleet add-ons:** VictorFiles, DroidCommand-AI, VictorBots, VictorLinux and more.
7. **Sync:** LAN and self-hosted, encrypted, conflict-safe.
8. **Plugins.** 9. **Release.**

## Contributing (people and coding agents)

Claude Code, Codex, ChatGPT and other agents are welcome. Before you start:

1. Read [AGENTS.md](AGENTS.md) (the rules) and [docs/REMAINING_WORK.md](docs/REMAINING_WORK.md) (what's next).
2. Check open pull requests and recent commits so you don't redo or overwrite someone's work.
3. Work on a branch, open a PR, and keep CI green. Never claim a test you did not run.

## Credits

- **VictorNotes** by **Victorious**, Victorious Framework.
- **Notes engine** from [VictorFiles](https://github.com/Victorious93/VictorFiles), also by Victorious.
- **Obsidian reference notes** (theme, plugin and registry ideas) are kept as an archived reference in
  [docs/reference/obsidianv/](docs/reference/obsidianv/). No Obsidian app code is used.
- Open-source libraries: AndroidX, Jetpack Compose and Material 3 (Apache-2.0), Kotlin,
  kotlinx.coroutines and kotlinx.serialization (Apache-2.0), JUnit 4 (EPL-1.0, tests only), Gradle
  wrapper (Apache-2.0).

## License

No license has been chosen yet, so no rights are granted beyond what GitHub's terms allow.
The owner will pick one before the first release (see [docs/REMAINING_WORK.md](docs/REMAINING_WORK.md)).

## Security checks

`.github/workflows/security-scan.yml` scans for committed secrets (gitleaks, full git history) and known-vulnerable dependencies (osv-scanner, plus direct Gradle dependencies) on every pull request, on pushes to `main` and weekly. It is report-only: findings show as warnings and in the run summary, with secret values redacted, and never block a merge.
