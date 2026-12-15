# Adapting the ObsidianV work for VictorNotes

This is a guide for later phases. Nothing here is built yet. VictorNotes should reuse the notes engine from VictorFiles, not rebuild it.

<div style="background:#0B0F1A;color:#00E5FF;border:1px solid #FF2BD6;padding:8px 12px;border-radius:8px">
<b style="color:#FF2BD6">Fleet colors:</b> background #0B0F1A, cyan #00E5FF, magenta #FF2BD6
</div>

## Theme (Victorious Neon)

| Obsidian theme idea | VictorNotes mapping |
|---|---|
| CSS variables `--vn-bg`, `--vn-cyan`, `--vn-magenta` | Use the same names as color tokens in the Compose/desktop theme. |
| Dark palette steps `--color-base-00` (#0B0F1A) to `--color-base-100` (#E8F1FF) | Reuse as the surface and text scale for dark mode. |
| Links cyan, hover magenta; tags magenta; selection magenta tint | Same link, tag and selection colors in the note editor and preview. |
| Soft neon glow on headings | Optional glow on H1, used with care for readability. |
| Light mode companion | The directive asks for an optional light theme; the light values in `theme.css` are a starting point. |

## Plugin (Victorious Neon Toolkit)

| Plugin feature | VictorNotes mapping |
|---|---|
| Project note, Daily log, Fleet bot note templates (`src/templates.ts`) | Built-in note templates. VictorFiles already has templates; add these as starter templates there or in the shared notes library. |
| `{{date}}`, `{{time}}`, `{{title}}` fill-in | Template variables in the shared template engine. |
| Template folder override (`Templates/Victorious`) | Let a user's own template file with the same name replace a built-in one. |
| Vault note and word counts in the status bar | Note and word counts on the dashboard or editor status line. Per-file cached counts avoid rescanning the whole vault. |
| Neon accents toggle | A setting to turn glows/accents on or off. |

## Registry and CI

| ObsidianV idea | VictorNotes mapping |
|---|---|
| Small JSON registry of plugins and themes with required fields | A future VictorNotes extension manifest list (Phase 8). Keep it declarative first, with declared permissions. |
| Registry CI: valid JSON, required fields, no duplicates, manifest cross-check | Same checks for a future extension list. |
| Plugin CI: typecheck and build | Pattern for any future build job. |
| Daily upstream merge | Only mattered for a fork. VictorNotes is not a fork, so it is not needed. Kept for history. |

## Not compatible

These are Obsidian files. VictorNotes cannot load `theme.css` or the plugin as they are. Port the ideas, do not ship them unchanged as VictorNotes features.
