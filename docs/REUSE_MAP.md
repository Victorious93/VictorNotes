# Reuse map

What VictorNotes takes from other Victorious repos, what it changes, and what it must not duplicate.
Audit date: 2026-12-14 (read-only; no other repo was changed).

## Taken from VictorFiles (commit `36f873c`)

| VictorFiles source | VictorNotes copy | Changes |
|---|---|---|
| `core/src/main/kotlin/ai/victorious/filemanager/core/notes/*.kt` (Wikilinks, Backlinks, Vault, NoteOps, MarkdownPreview, ForceDirected) | `notes-core/src/main/...` | None. Byte-for-byte, same package. |
| `core/src/test/kotlin/ai/victorious/filemanager/core/notes/*Test.kt` | `notes-core/src/test/...` | None. |
| `app/.../notes/FileNoteIo.kt` | `app/.../vault/FileNoteIo.kt` | Atomic temp-file writes; skips hidden folders. |
| `app/.../notes/SafNoteIo.kt` | `app/.../vault/SafNoteIo.kt` | Paths start with `/` so they match `Vault` paths when the root is `""`; skips hidden files. |
| `app/.../notes/NotesVaultScreen.kt` (842 lines) | Not copied | VictorNotes has its own screens (`ui/notes/`) built on the same engine. |
| Syntax highlighter (`core/syntax`) | Not copied yet | Code blocks show as plain monospace for now. |

VictorFiles has no license file yet. Both repos are owned by Victorious93, so the copy is the
owner reusing their own code. Attribution is kept in file headers and `notes-core/PROVENANCE.md`.

## Plan: one shared notes library

The directive asks for one shared, versioned library used by both apps. Steps:

1. (done) Keep `notes-core` identical to VictorFiles and in the same package.
2. Publish `notes-core` as a versioned artifact (GitHub Packages or JitPack tag) from one repo.
3. VictorFiles switches its `core/notes` to depend on that artifact (a PR in VictorFiles, by its owner bot).
4. Delete the duplicate copy. Until then, `scripts/check-notes-core-sync.sh <VictorFiles checkout>` shows drift.

Known engine limits to fix in the shared library (not here alone): note titles must be unique
across folders; `Vault.renameNote` drops the leading `/` on root-level notes in picked folders
(the app rebuilds the index after a rename to cover this).

## Fleet overlap checked (README / CLAUDE.md level)

| Repo | Overlap found | Decision |
|---|---|---|
| droidcommand-AI | `core-notes`: a separate Markdown vault engine (BM25 search, daily notes, LAN vault server, prompt vault). `core-checkins`: notify-only scheduled AI check-ins (daily or every N hours, WorkManager). | Don't copy either. Future: converge notes engines into one library; keep AI check-ins as a separate capability from VictorNotes reminders. |
| VictorBots | Opt-in routines (inexact JobScheduler), bot packs, job receipts. | Future add-on: routines that write notes. Reuse its "no done without a receipt" rule for agent tasks. |
| VictorLinux | Self-hosted AI workstation, fleet coordinator. | Future sync and local AI host. |
| pyra-claw | Pi hub with a timer scheduler. | Future always-on reminder relay. |
| victorsms | Scheduled texts with missed-send rules, comms automation gate. | Same "never fire late silently" idea; future follow-up reminders. |
| VictorSuite | Termux-based Linux suite. | Future CLI access. |
| victorious-mesh | Mesh VPN. | Future private sync transport. |
| ObsidianV | Deleted by the owner; an archived reference is kept in `docs/reference/obsidianv/`. | Reference only. Never edit that folder. |
