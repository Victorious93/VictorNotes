# notes-core provenance

This module is the notes engine from **Victorious93/VictorFiles**, reused as is.

| Item | Value |
|---|---|
| Source repo | https://github.com/Victorious93/VictorFiles |
| Source commit | `36f873cb62d9338d979c4de5de79a7293c91b192` (main, 2026-12-13) |
| Source folders | `core/src/main/kotlin/ai/victorious/filemanager/core/notes/` and `core/src/test/kotlin/ai/victorious/filemanager/core/notes/` |
| Author | Victorious (written from scratch, no Obsidian source; see VictorFiles `docs/NOTES.md`) |
| License | VictorFiles has no license file yet. Both repos belong to the same owner (Victorious93). See the License section of the README. |

## Rules

- The Kotlin files are **byte-for-byte copies**. The package name `ai.victorious.filemanager.core.notes` is kept on purpose, so VictorFiles can later depend on this module (or a published version of it) with no code changes.
- Do not edit these files only here. Fix bugs in both repos, or better, finish the shared-library plan in `docs/REUSE_MAP.md` so there is one copy.
- `scripts/check-notes-core-sync.sh` compares this folder with a VictorFiles checkout and shows any drift.
