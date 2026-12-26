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
- This folder is now the single copy. Since Victorious93/VictorFiles#101 (merge `354e1d2`), VictorFiles compiles `notes-core` from a pinned git submodule at `third_party/VictorNotes` and no longer keeps its own copy. The module is compiled into both APKs, so each app stays standalone.
- Edit the engine only here. VictorFiles picks up a change when its submodule pin is moved to the new VictorNotes commit.
- `scripts/check-notes-core-sync.sh <VictorFiles checkout>` checks that VictorFiles has no copy of its own and that its submodule holds the same `notes-core` files.
