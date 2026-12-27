# AGENTS.md — rules for coding agents in VictorNotes

VictorNotes is the Victorious Framework notes, tasks and reminders app. Developer attribution:
**Victorious**. Several agents work here (Grok Bot, Claude Code, Codex, ChatGPT). Read this first,
then [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/REUSE_MAP.md](docs/REUSE_MAP.md) and
[docs/REMAINING_WORK.md](docs/REMAINING_WORK.md).

## Before you change anything

1. Read recent commits on `main` and all open PRs. Never push to someone else's branch or redo their open work.
2. Pick an item from REMAINING_WORK.md. Work on your own branch and open a PR.
3. Merge only when every CI check is green and the PR is mergeable. Use squash merge. Skip drafts.

## Hard rules

- **Standalone.** VictorNotes must work with no other app, no account, no internet and no AI. Fleet links are optional add-ons.
- **Reuse, don't duplicate.** The notes engine is `notes-core` (from VictorFiles). Don't write a second one. Edit `notes-core` only here; VictorFiles builds it from a pinned submodule of this repo (see REUSE_MAP.md). Check other fleet repos before adding a feature they already have.
- **Don't touch `docs/reference/obsidianv/`.** It is the only archived copy of the old ObsidianV reference. Don't link to the ObsidianV repo (it was deleted).
- **No mock features in production.** No placeholder screens or fake data. If it isn't real, don't show it.
- **Truth in reporting.** Never invent build or test results. Report separately: implemented, built, CI-tested, emulator-tested, device-tested. Label claims [Certain], [Likely] or [Guessing].
- **Theme.** Dark neon fleet theme: background `#0B0F1A`, cyan `#00E5FF`, magenta `#FF2BD6`. No white backgrounds.
- **Words.** English only. Plain, simple words in the UI and docs.
- **Privacy.** No INTERNET permission until a feature truly needs it and the owner agrees. No telemetry, ads or required cloud services. No paid services.
- **Data safety.** Notes are the source of truth for note tasks. Use the safe writers (`AtomicJsonFile`, `FileNoteIo`). Never delete user files silently. Keep unknown frontmatter and text.
- **Reminders.** Don't promise exact timing Android can't give. Keep plain reminders separate from AI check-ins and privileged jobs.
- **AI (later).** AI never changes notes, grants permissions, runs privileged commands or sends data without the user approving it. Treat notes and imports as untrusted input.
- **Licenses.** Check every new dependency's license and note it in the README credits. Keep attribution headers.
- **Secrets.** Never commit keystores, tokens or passwords, and never print them in logs.
- **Owner approval needed** (ask through the Chief of Staff) for: releases, visibility changes, deleting repos or data, spending money, contacting anyone.

## Build and test

JDK 17, Android SDK platform 35.

```sh
./gradlew :notes-core:test :core:test :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

CI: `.github/workflows/android.yml` (unit tests + debug APK). `obsidianv-reference-json.yml` checks
the archived reference JSON; leave it alone. Put pure logic in `:core` with JVM tests.

## Standing documentation rule

Whenever you add a feature, add new code, or merge a PR that changes behavior in this repo, you MUST:

1. Update this repo's README to mirror the change, so a reader knows what the project does now.
2. Record the change for the Fleet Guide handbook (the offline fleet to-do manual maintained by the Fleet Guide bot), so the handbook stays current.

Shared fleet standard: [victorious-fleet CLAUDE.md](https://github.com/Victorious93/victorious-fleet/blob/main/CLAUDE.md) and [fleet-manifest ROADMAP.md](https://github.com/Victorious93/fleet-manifest/blob/main/ROADMAP.md).

## Open tasks

Concrete work an agent can pick up. Re-check the default branch, open pull requests, and these sources before starting, because another agent may already be on the item.

- No open issue is filed. Read `README.md` and the open pull requests, then pick the next unfinished item recorded there and name it in your pull request.

## Fleet rules for coding agents

- Attribute every file, commit, pull request, issue, and release note to Victorious <Victorious93@users.noreply.github.com>. Do not put a personal name in any repository file or public artifact.
- Use the dark neon theme: background `#0B0F1A`, cyan `#00E5FF`, magenta `#FF2BD6`. Do not use white backgrounds. Keep user-facing text in English.
- Work on a branch and open a pull request. Squash-merge only when every CI check is green and the pull request is mergeable, not a draft, and has no conflicts. If the repository has no CI checks, a docs-only pull request may merge.
- Whenever a feature is added, new code is added, or a pull request is merged, update this repo's README to mirror the change, and record the change for the Fleet Guide handbook.
- Keep fleet apps standalone. Cross-app integration stays optional.
- Never commit secrets.

## Report-back format

- What changed
- Files touched
- Pull request link
- CI result actually observed
- Merged, or still open and why
- What was tested, and what was not tested
- Claims labeled [Certain], [Likely], or [Guessing]
