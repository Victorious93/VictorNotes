# ObsidianV harvest (reference only)

This folder keeps Victorious's own work from **Victorious93/ObsidianV**, a fork of `obsidianmd/obsidian-releases`. It was copied on Dec 14, 2026, before ObsidianV is deleted. Everything here is **reference material** for VictorNotes. It is not app code and it does not run.

Developer attribution: Victorious. Author of the copied work: Victorious (https://github.com/Victorious93).

## Source

Copied from ObsidianV `master` at commit `00c12bdf9cab7df0f0cc2974e5cc675384e06afa`. All four PRs were merged into `master`, and the files on `master` are byte-identical to the PR head commits (checked with `git diff`).

| PR | Title | PR head commit | Merge commit on master |
|----|-------|----------------|------------------------|
| [#1](https://github.com/Victorious93/ObsidianV/pull/1) | Victorious Neon theme | `e41f42908784f2a2d2256cd5bd40f58f3ec4f836` | `5759cb488a725b7a92400388b6d22a68a4a3d69c` |
| [#2](https://github.com/Victorious93/ObsidianV/pull/2) | Victorious Neon Toolkit plugin | `3130761633416059d49e3f7f4f5ed7817cb3779e` | `e288dac3e44de4d2a61f1b10fc0ebb13dca919a9` |
| [#3](https://github.com/Victorious93/ObsidianV/pull/3) | Victorious registry with JSON validation CI | `9ae4aca7b9f0532f8dcf7dc87a0838e7c3912e41` | `7de5567d27e625ebe629192e66a3cffe794b5e32` |
| [#4](https://github.com/Victorious93/ObsidianV/pull/4) | Daily upstream merge CI | `17e51a80f3fb356506c74f0ed08a850a3f7bf440` | `80db06aabfff46199a7862b4b05cf67c2c7f5023` |

## What each file is

### themes/victorious-neon/ (PR #1)
Original path: `victorious/themes/victorious-neon/`

- `theme.css` - the dark neon Obsidian theme (#0B0F1A background, #00E5FF cyan, #FF2BD6 magenta) with a light mode.
- `manifest.json` - Obsidian theme manifest (name, version, minAppVersion, author).
- `README.md` - theme notes and manual install steps.
- `screenshot-dark.png`, `screenshot-light.png` - preview renders made from the HTML mocks below (not captures of the Obsidian app).
- `preview/mock-dark.html`, `preview/mock-light.html` - static HTML mocks that load `theme.css`.

### plugins/victorious-neon-toolkit/ (PR #2)
Original path: `victorious/plugins/victorious-neon-toolkit/`

- `src/main.ts` - plugin entry: template commands, vault note and word count status bar, neon accents toggle.
- `src/settings.ts` - settings tab (template folder, neon accents, status bar).
- `src/templates.ts` - built-in Project note, Daily log and Fleet bot note templates, `{{date}}`/`{{time}}`/`{{title}}` fill-in, word counter.
- `styles.css` - neon accent styles for the plugin.
- `manifest.json`, `versions.json` - Obsidian plugin manifest and version map.
- `package.json`, `package-lock.json`, `tsconfig.json`, `esbuild.config.mjs`, `.gitignore` - build setup (TypeScript + esbuild).
- `README.md` - plugin features, build steps and status.

### registry/ (PR #3)
Original path: `victorious/`

- `community-plugins.json` - the Victorious-only plugin registry (one entry: Victorious Neon Toolkit). This is Victorious's own list, **not** Obsidian's community list.
- `community-css-themes.json` - the Victorious-only theme registry (one entry: Victorious Neon). Also Victorious's own list.
- `README.md` - registry layout, schema and CI notes (was `victorious/README.md`).

### workflows/ (PR #2, #3, #4)
Stored with a `.reference` suffix under `docs/`, **not** in `.github/workflows/`, so GitHub never runs them. The paths inside them point to the old ObsidianV layout.

- `victorious-plugin-ci.yml.reference` - install, typecheck and build the plugin (PR #2).
- `victorious-registry-ci.yml.reference` - validate the registry JSON and manifests with `jq` (PR #3).
- `victorious-sync-upstream.yml.reference` - daily merge of upstream `obsidianmd/obsidian-releases` master into the fork (PR #4).

### New files written for this harvest
- `README.md` - this file.
- `NOTICE.md` - license and attribution notes.
- `ADAPTATION.md` - how the theme, plugin and registry ideas map to VictorNotes.
- `.github/workflows/obsidianv-reference-json.yml` (repo root of `.github`) - small CI check that every JSON file in this folder is valid JSON.

## Deliberately left out

These are upstream Obsidian files (or fork mirrors of them), not Victorious's work:

- `community-plugins.json`, `community-css-themes.json` (repo root)
- `community-plugin-stats.json`
- `community-plugins-removed.json`, `community-css-themes-removed.json`
- `community-plugin-deprecation.json`, `community-snippets.json`
- `desktop-releases.json`
- `.github/workflows/mirror-community-json.yml`, `.github/workflows/plugin-stat.yml`
- `.github/pull_request_template.md`, `plugin-review.md`, `cla.md`, root `README.md`, `dark.png`, `light.png`, `package.json`, `package-lock.json`, `.gitignore`

## Obsidian compatibility

VictorNotes does not run Obsidian plugins or themes. These files are kept for their ideas, colors, templates and formats. Do not claim Obsidian plugin compatibility unless it is built and tested.
