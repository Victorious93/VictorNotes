# Victorious Neon Toolkit (plugin)

An Obsidian plugin from the Victorious ecosystem.

## Features

- **Template commands** (Command palette):
  - `Insert Project note template` / `Insert Daily log template` / `Insert Fleet bot note template` - insert at the cursor in the open note.
  - `New note from ... template` - create and open a new note from the same templates.
  - `{{date}}`, `{{time}}` and `{{title}}` are filled in.
- **Status bar**: number of notes and total words in the vault. Updates (debounced) as you edit; `Refresh vault stats` forces a recount.
- **Settings tab**:
  - Template folder (default `Templates/Victorious`): if it contains `Victorious Project.md`, `Victorious Daily Log.md` or `Victorious Fleet Bot.md`, that file replaces the built-in template.
  - Neon accents toggle (cyan #00E5FF / magenta #FF2BD6 on the status bar, H1 and tags).
  - Show/hide the status bar stats.

## Develop

```bash
npm ci
npm run typecheck
npm run build      # typecheck + production bundle -> main.js
npm run dev        # watch mode
```

To try it, copy `main.js`, `manifest.json` and `styles.css` to `<vault>/.obsidian/plugins/victorious-neon-toolkit/` and enable it under Community plugins.

CI: `.github/workflows/victorious-plugin-ci.yml` runs install, typecheck and build when files in this folder change.

## Status

Not published as a GitHub release and not submitted to the official Obsidian directory. Official listing would need its own repository, a tagged release (with main.js, manifest.json, styles.css) and a PR to obsidianmd/obsidian-releases, which needs Victorious's approval.

Author: Victorious (https://github.com/Victorious93). License: MIT.
