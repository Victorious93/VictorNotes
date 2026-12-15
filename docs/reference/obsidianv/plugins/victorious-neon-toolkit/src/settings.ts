import { App, PluginSettingTab, Setting } from "obsidian";
import type VictoriousNeonToolkit from "./main";

export interface VntSettings {
  /** Vault folder that may hold your own template files (overrides built-ins when file names match). */
  templateFolder: string;
  neonAccents: boolean;
  showStatusBar: boolean;
}

export const DEFAULT_SETTINGS: VntSettings = {
  templateFolder: "Templates/Victorious",
  neonAccents: true,
  showStatusBar: true,
};

export class VntSettingTab extends PluginSettingTab {
  plugin: VictoriousNeonToolkit;

  constructor(app: App, plugin: VictoriousNeonToolkit) {
    super(app, plugin);
    this.plugin = plugin;
  }

  display(): void {
    const { containerEl } = this;
    containerEl.empty();

    new Setting(containerEl)
      .setName("Template folder")
      .setDesc(
        "Optional vault folder with your own templates. If a file named 'Victorious Project.md', 'Victorious Daily Log.md' or 'Victorious Fleet Bot.md' exists there, it replaces the built-in template. {{date}}, {{time}} and {{title}} are filled in."
      )
      .addText((t) =>
        t
          .setPlaceholder("Templates/Victorious")
          .setValue(this.plugin.settings.templateFolder)
          .onChange(async (v) => {
            this.plugin.settings.templateFolder = v.trim().replace(/^\/+|\/+$/g, "");
            await this.plugin.saveSettings();
          })
      );

    new Setting(containerEl)
      .setName("Neon accents")
      .setDesc("Cyan and magenta accents on the status bar, level-1 headings and tags.")
      .addToggle((t) =>
        t.setValue(this.plugin.settings.neonAccents).onChange(async (v) => {
          this.plugin.settings.neonAccents = v;
          await this.plugin.saveSettings();
        })
      );

    new Setting(containerEl)
      .setName("Show vault stats in status bar")
      .setDesc("Displays the number of notes and total words in your vault.")
      .addToggle((t) =>
        t.setValue(this.plugin.settings.showStatusBar).onChange(async (v) => {
          this.plugin.settings.showStatusBar = v;
          await this.plugin.saveSettings();
        })
      );
  }
}
