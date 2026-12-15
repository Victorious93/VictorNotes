import { Editor, MarkdownFileInfo, Notice, Plugin, TAbstractFile, TFile, debounce, normalizePath } from "obsidian";
import { DEFAULT_SETTINGS, VntSettingTab, VntSettings } from "./settings";
import { TEMPLATES, VictoriousTemplate, countWords, fillTemplate } from "./templates";

export default class VictoriousNeonToolkit extends Plugin {
  settings: VntSettings = { ...DEFAULT_SETTINGS };
  private statusEl: HTMLElement | null = null;
  /** Per-file word counts so a single edit does not rescan the whole vault. */
  private wordCounts = new Map<string, number>();
  private pending = new Set<string>();

  async onload() {
    await this.loadSettings();
    this.addSettingTab(new VntSettingTab(this.app, this));

    for (const tpl of TEMPLATES) {
      this.addCommand({
        id: `insert-${tpl.id}`,
        name: `Insert ${tpl.name} template`,
        editorCallback: async (editor: Editor, ctx: MarkdownFileInfo) => {
          const title = ctx.file?.basename ?? "Untitled";
          const text = await this.renderTemplate(tpl, title);
          editor.replaceSelection(text);
        },
      });
      this.addCommand({
        id: `new-${tpl.id}`,
        name: `New note from ${tpl.name} template`,
        callback: () => this.createNoteFromTemplate(tpl),
      });
    }

    this.addCommand({
      id: "refresh-vault-stats",
      name: "Refresh vault stats",
      callback: async () => {
        await this.recountAll();
        new Notice("Vault stats refreshed");
      },
    });

    this.applyNeon();
    this.setupStatusBar();

    this.app.workspace.onLayoutReady(async () => {
      await this.recountAll();
      this.registerEvent(this.app.vault.on("modify", (f) => this.onFileChanged(f)));
      this.registerEvent(this.app.vault.on("create", (f) => this.onFileChanged(f)));
      this.registerEvent(this.app.vault.on("delete", (f) => this.onFileRemoved(f)));
      this.registerEvent(
        this.app.vault.on("rename", (f, oldPath) => {
          this.wordCounts.delete(oldPath);
          this.onFileChanged(f);
        })
      );
    });
  }

  onunload() {
    document.body.classList.remove("vnt-neon-accents");
  }

  async loadSettings() {
    this.settings = Object.assign({}, DEFAULT_SETTINGS, await this.loadData());
  }

  async saveSettings() {
    await this.saveData(this.settings);
    this.applyNeon();
    this.setupStatusBar();
  }

  private applyNeon() {
    document.body.classList.toggle("vnt-neon-accents", this.settings.neonAccents);
  }

  /** Built-in template, unless the user's template folder holds a file with the matching name. */
  private async renderTemplate(tpl: VictoriousTemplate, title: string): Promise<string> {
    let body = tpl.body;
    const folder = this.settings.templateFolder;
    if (folder) {
      const custom = this.app.vault.getAbstractFileByPath(normalizePath(`${folder}/${tpl.fileName}`));
      if (custom instanceof TFile) {
        body = await this.app.vault.cachedRead(custom);
      }
    }
    return fillTemplate(body, title);
  }

  private async createNoteFromTemplate(tpl: VictoriousTemplate) {
    const stamp = fillTemplate("{{date}}", "");
    const base = tpl.id === "daily-log" ? `Daily Log ${stamp}` : `${tpl.name} ${stamp}`;
    let path = normalizePath(`${base}.md`);
    let n = 1;
    while (this.app.vault.getAbstractFileByPath(path)) {
      n += 1;
      path = normalizePath(`${base} ${n}.md`);
    }
    const title = path.replace(/\.md$/, "");
    const file = await this.app.vault.create(path, await this.renderTemplate(tpl, title));
    await this.app.workspace.getLeaf(false).openFile(file);
  }

  private setupStatusBar() {
    if (this.settings.showStatusBar) {
      if (!this.statusEl) {
        this.statusEl = this.addStatusBarItem();
        this.statusEl.addClass("vnt-status-bar");
      }
      this.renderStatus();
    } else if (this.statusEl) {
      this.statusEl.remove();
      this.statusEl = null;
    }
  }

  private renderStatus() {
    if (!this.statusEl) return;
    let words = 0;
    for (const n of this.wordCounts.values()) words += n;
    this.statusEl.empty();
    this.statusEl.createSpan({ text: `${this.wordCounts.size.toLocaleString()} notes` });
    this.statusEl.createSpan({ text: " | ", cls: "vnt-sep" });
    this.statusEl.createSpan({ text: `${words.toLocaleString()} words` });
    this.statusEl.setAttr("aria-label", "Victorious vault stats");
  }

  private async recountAll() {
    this.wordCounts.clear();
    for (const f of this.app.vault.getMarkdownFiles()) {
      this.wordCounts.set(f.path, countWords(await this.app.vault.cachedRead(f)));
    }
    this.renderStatus();
  }

  private flushPending = debounce(
    async () => {
      const paths = [...this.pending];
      this.pending.clear();
      for (const p of paths) {
        const f = this.app.vault.getAbstractFileByPath(p);
        if (f instanceof TFile && f.extension === "md") {
          this.wordCounts.set(p, countWords(await this.app.vault.cachedRead(f)));
        }
      }
      this.renderStatus();
    },
    1000,
    true
  );

  private onFileChanged(f: TAbstractFile) {
    if (f instanceof TFile && f.extension === "md") {
      this.pending.add(f.path);
      this.flushPending();
    }
  }

  private onFileRemoved(f: TAbstractFile) {
    this.wordCounts.delete(f.path);
    this.renderStatus();
  }
}
