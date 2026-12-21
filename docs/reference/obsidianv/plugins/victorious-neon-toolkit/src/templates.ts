/** Built-in Victorious note templates. {{date}}, {{time}}, {{title}} are substituted on insert. */

export interface VictoriousTemplate {
  id: string;
  name: string;
  /** File name looked up inside the user's template folder (optional override). */
  fileName: string;
  body: string;
}

export const TEMPLATES: VictoriousTemplate[] = [
  {
    id: "project-note",
    name: "Project note",
    fileName: "Victorious Project.md",
    body: `---
type: project
status: planning
created: {{date}}
tags: [victorious, project]
---

# {{title}}

## Goal
-

## Scope
- [ ]

## Milestones
| Milestone | Owner | Due | Status |
|-----------|-------|-----|--------|
|           |       |     |        |

## Links
-

## Notes
`,
  },
  {
    id: "daily-log",
    name: "Daily log",
    fileName: "Victorious Daily Log.md",
    body: `---
type: daily-log
date: {{date}}
tags: [victorious, daily]
---

# Daily Log - {{date}}

## Focus today
- [ ]

## Done
-

## Blockers
-

## Notes ({{time}})
`,
  },
  {
    id: "fleet-bot-note",
    name: "Fleet bot note",
    fileName: "Victorious Fleet Bot.md",
    body: `---
type: fleet-bot
bot: {{title}}
created: {{date}}
tags: [victorious, fleet]
---

# {{title}}

## Job
One bot, one job.

## Repo / package
- Repo:
- Package:

## Status
- Last check: {{date}}
- Health:

## Open work
- [ ]

## Decisions needed from Victorious
-
`,
  },
];

export function fillTemplate(body: string, title: string, now: Date = new Date()): string {
  const pad = (n: number) => String(n).padStart(2, "0");
  const date = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
  const time = `${pad(now.getHours())}:${pad(now.getMinutes())}`;
  return body
    .replace(/{{\s*date\s*}}/g, date)
    .replace(/{{\s*time\s*}}/g, time)
    .replace(/{{\s*title\s*}}/g, title);
}

/** Count words the simple way: runs of non-whitespace characters. */
export function countWords(text: string): number {
  const m = text.match(/\S+/g);
  return m ? m.length : 0;
}
