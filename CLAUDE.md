# CLAUDE.md — VictorNotes

@AGENTS.md

The rules are in [AGENTS.md](AGENTS.md). The open work list is [docs/REMAINING_WORK.md](docs/REMAINING_WORK.md).

Quick map: `notes-core/` (VictorFiles engine, don't edit alone), `core/` (tasks, reminders,
safe storage, JVM tests), `app/` (Compose UI, alarms, notifications). Package `ai.victorious.notes`,
debug package `ai.victorious.notes.debug`, minSdk 26, targetSdk 35, version 0.1.0.

## Standing documentation rule

Whenever you add a feature, add new code, or merge a PR that changes behavior in this repo, you MUST:

1. Update this repo's README to mirror the change, so a reader knows what the project does now.
2. Record the change for the Fleet Guide handbook (the offline fleet to-do manual maintained by the Fleet Guide bot), so the handbook stays current.

Shared fleet standard: [victorious-fleet CLAUDE.md](https://github.com/Victorious93/victorious-fleet/blob/main/CLAUDE.md) and [fleet-manifest ROADMAP.md](https://github.com/Victorious93/fleet-manifest/blob/main/ROADMAP.md).
