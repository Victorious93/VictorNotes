# Remaining work

The live to-do list for VictorNotes. Any coding agent (Claude Code, Codex, ChatGPT, Grok Bot) can
pick an item. Before starting: check open PRs and recent commits, then put your branch name next to
the item in your PR so others can see it. Update this file in the same PR that finishes an item.

Legend: **P0** blocks real use · **P1** next phase · **P2** later. Status words: open, in PR, done.

## Verification status (2026-12-14)

| Level | Status |
|---|---|
| Implemented | Phase 1 slice (see README features) |
| Built | Debug APK built by GitHub Actions (Android CI) |
| CI-tested | JVM unit tests in `notes-core` and `core` |
| Emulator-tested | **No.** No emulator job yet |
| Device-tested | **No.** Never installed on a phone |

## Owner decisions needed

- **License** for VictorNotes (and VictorFiles, whose engine is reused). Fleet repos use MIT (VictorBots, VictorLinux, pyra-claw) or Apache-2.0 (VictorSMS). Until chosen, the repo grants no license.
- **Signing:** own debug and release keystores for VictorNotes (like VictorFiles), stored as repo secrets.
- **Launcher icon:** the glass notebook logo is in use; confirm or replace (`docs/assets/logo.png`, `app/src/main/res/mipmap-*`).

## P0

- open: Install the debug APK on a real phone and check: vault open, edit, preview ticks, wikilink create, rename, graph, folder picker vault, tasks, reminders (exact and inexact), snooze/done, reboot recovery. Record results in `docs/VERIFICATION.md`.
- open: Emulator smoke test job in CI (launch, create note, create task, create reminder).
- open: App-level unit or Robolectric tests for `VaultRegistry` and `SafNoteIo` path handling.
- open: Move note and task file reads in Compose screens fully off the main thread (a few small reads remain, such as reminder history).

## P1 — knowledge (phase 2)

- done: Shared notes library (see `docs/REUSE_MAP.md`): VictorFiles#101 builds `notes-core` from a pinned VictorNotes submodule and removed its own copy.
- open: Converge with droidcommand-AI `core-notes` (BM25 search could move into the shared library).
- open: Note delete / move to a `.trash` folder, note history and restore.
- open: Attachments and embedded notes (`![[...]]`), images in preview.
- open: Syntax highlighting in code blocks (reuse VictorFiles `core/syntax`).
- open: Unlinked mentions UI (engine `NoteOps.unlinkedMentions` exists), orphan and duplicate finder.
- open: Favorites and pinned notes, saved searches, quick switcher dialog.
- open: Import with preview and rollback: Obsidian, Joplin, Notion, Todoist CSV, ICS. Export.
- open: Duplicate note titles in different folders (engine limit).

## P1 — productivity (phase 3)

- open: Subtask UI, labels UI, start dates UI, task comments, time estimates and tracking, habits.
- open: Link reminders to tasks in the UI (model has `taskId`).
- open: Calendar: day, week, month, agenda; ICS import and export.
- open: Home screen widgets and quick capture tile.
- open: Deadline warnings and conditional or event reminders.
- open: Shared scheduling contract with droidcommand-AI `core-checkins`, VictorBots routines, Pyra-Claw timers, VictorSMS follow-ups (reminder delivery, AI check-ins and privileged jobs as separate capability types).

## P2

- Projects: boards, milestones, timelines, GitHub project pages (read-only by default).
- AI (optional): local, PC-hosted, Ollama or OpenAI-compatible endpoints; approval before any change; notes treated as untrusted input.
- Agent task delegation with receipts and audit log.
- Sync: LAN, self-hosted, WebDAV, conflict handling, encrypted backups.
- Security: app lock, biometrics, encrypted vaults, Keystore secrets.
- Plugins: declarative, versioned, with permissions.
- Desktop or web build via Kotlin Multiplatform; Linux CLI.
- Light theme option; tablet and keyboard polish; accessibility pass.
- Required docs not written yet: CHANGELOG, SECURITY, CONTRIBUTING, MANUAL, DEVELOPMENT, FLEET_INTEGRATION, REMINDER_ENGINE, SYNC_PROTOCOL, PLUGIN_API, MIGRATION, TESTING, VERIFICATION, CLAUDE.md, LICENSE.

## Done in phase 1 (PR #2)

- Repo layout, Gradle setup matching VictorFiles versions, Android CI (unit tests + debug APK).
- `notes-core` copied from VictorFiles with provenance and a sync check script.
- Notes app: vaults (app folder or picked folder), editor, preview, split, autosave, wikilink suggestions, backlinks, rename with link updates, tags, search, daily notes, templates, graph.
- Tasks: model, safe JSON store with revisions, views, repeating tasks, note checkbox tasks.
- Reminders: engine with repeats, DST and zones, quiet hours, snooze, duplicate guard, recovery; AlarmManager scheduling and notifications.
- Dark neon theme, glass notebook launcher icon, README.
