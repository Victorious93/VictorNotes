# Victorious registry

A Victorious-only copy of the Obsidian community registry format. It lists the plugins and themes that live in this repository (Victorious93/ObsidianV), separately from the upstream `community-plugins.json` and `community-css-themes.json` at the repo root, which mirror the official Obsidian directory and must not be edited here.

## Layout

```
victorious/
  community-plugins.json      # plugin registry, same schema as upstream
  community-css-themes.json   # theme registry, same schema as upstream
  plugins/victorious-neon-toolkit/   # TypeScript plugin (manifest.json, src/, esbuild)
  themes/victorious-neon/            # theme (manifest.json, theme.css, screenshots)
```

Entries use `"repo": "Victorious93/ObsidianV"`. Because the code lives in subfolders rather than at the repo root, tools that read these files need to look in:

- plugins: `victorious/plugins/<id>/`
- themes: `victorious/themes/<theme-name-in-kebab-case>/` (the `screenshot` value is a path from the repo root)

## Schema

- Plugin entry: `id`, `name`, `author`, `description`, `repo` (all strings).
- Theme entry: `name`, `author`, `repo`, `screenshot`, `modes` (`["dark"]`, `["light"]` or both).

## CI

`.github/workflows/victorious-registry-ci.yml` validates both files on every change under `victorious/*.json`: valid JSON arrays, required fields, no duplicate ids/names, `owner/name` repo format, and that the referenced plugin/theme folders and manifests exist and match.

## Official Obsidian directory

These entries are **not** in the official directory. Listing the plugin or theme officially would need:

1. A separate repository for each (the official directory expects `manifest.json` at the repo root and, for plugins, a GitHub release with `main.js`, `manifest.json`, `styles.css`).
2. A pull request to obsidianmd/obsidian-releases adding the entry.

Both are outward-facing actions and need Victorious's approval first.
