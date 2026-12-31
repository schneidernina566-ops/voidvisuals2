package de.voidvisuals.client.gui;

import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.Modules;
import de.voidvisuals.client.Notify;
import de.voidvisuals.client.Updates;
import de.voidvisuals.client.badges.Badge;
import de.voidvisuals.client.badges.Badges;
import de.voidvisuals.client.profiles.Backups;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;

/** Version, creator, copyright, credits, updates and the history of all versions. */
final class AboutPage {
	private final VoidScreen ui;
	private String open = VoidVisuals.VERSION;

	AboutPage(VoidScreen ui) {
		this.ui = ui;
	}

	private static String tr(String s) {
		return Ui.tr(s);
	}

	/** One line that gets smaller when the window is narrow. */
	private static void fit(GuiGraphics g, String s, float x, float y, float room, int rgb) {
		float k = Math.max(0.6f, Math.min(1f, room / Math.max(1, Draw.width(s))));
		Draw.text(g, Draw.fit(s, (int) Math.ceil(room / k)), x, y + (1 - k) * 4, k, Draw.c(rgb, 1f));
	}

	int draw(GuiGraphics g, int x, int y, int fullW) {
		Theme.Palette p = Ui.p();
		int w = Math.min(fullW, 560);
		ui.card(g, x, y, w, 84, 0f, 0.6f);
		Draw.orb(g, x + 44, y + 42, 52, Draw.c(p.accent(), 0.55f * Fx.pulse(0)));
		g.pose().pushMatrix();
		g.pose().translate(x + 44, y + 42 + 1.5f * Fx.floating(0));
		g.pose().rotate(0.12f * Fx.floating(1));
		Draw.icon(g, "logo", -24, -24, 48, Draw.c(Theme.mix(p.light(), 0xFFFFFF, 0.6f), 1f));
		g.pose().popMatrix();
		ui.flowing(g, "VOID VISUALS", x + 88, y + 13, 1.7f);
		fit(g, tr("Version") + " " + VoidVisuals.VERSION + "  -  Minecraft 1.21.11 (Fabric)", x + 88, y + 32, w - 96, p.text());
		Badges.draw(g, Badge.CREATOR, x + 95, y + 51, 15, 1f);
		Draw.text(g, tr("Created by") + " " + VoidVisuals.AUTHOR, x + 107, y + 47, Draw.c(Badge.CREATOR.color(Fx.time()), 1f));
		fit(g, VoidVisuals.COPYRIGHT + ". " + tr("All rights reserved."), x + 88, y + 64, w - 96, p.muted());
		y += 91;

		y = updates(g, x, y, w);

		y = ui.section(g, "Version history", x, y + 4, w);
		for (Updates.Entry e : Updates.history()) {
			y = entry(g, e, x, y, w);
		}

		y = ui.section(g, "Credits", x, y + 5, w);
		String[][] rows = {{"Idea, design and publisher", VoidVisuals.AUTHOR}, {"Game", "Minecraft (Mojang)"}, {"Mod loader", "Fabric Loader, Fabric API"},
			{"Fonts (SIL Open Font License)", "Orbitron, Rajdhani, Exo 2, JetBrains Mono, Quicksand, Audiowide"}, {"Modules", String.valueOf(Modules.count(null))}};
		for (String[] r : rows) {
			Draw.text(g, tr(r[0]), x + 6, y, Draw.c(p.muted(), 1f));
			y += ui.para(g, r[1], x + 6 + Math.min(180, w * 0.42f), y, Math.round(w - 12 - Math.min(180, w * 0.42f)), p.text()) + 2;
		}

		y = ui.section(g, "Copyright", x, y + 5, w);
		y += ui.para(g, "Void Visuals and its name, logo, icons, badges and cosmetics belong to KINGPIGGY17. Playing and making videos is allowed. Changing, sharing or selling it, or using parts of it, needs written permission. The full text is in the LICENSE file.", x + 6, y, w - 12, p.muted()) + 4;
		y += ui.para(g, "The creator badge is tied to one Minecraft account. Nobody can unlock, buy or give it away.", x + 6, y, w - 12, p.muted()) + 4;
		return y + 6;
	}

	private int updates(GuiGraphics g, int x, int y, int w) {
		Theme.Palette p = Ui.p();
		Minecraft mc = Minecraft.getInstance();
		y = ui.section(g, "Updates", x, y, w);
		Updates.State s = Updates.state();
		Updates.Info i = Updates.info();
		int c = switch (s) {
			case CURRENT -> 0x86EFAC;
			case NEW -> 0xFDE68A;
			case FAILED -> 0xFF8FA6;
			default -> p.muted();
		};
		String t = switch (s) {
			case CURRENT -> tr("You have the newest version.");
			case NEW -> tr("New version available") + ": " + i.latest();
			case FAILED -> tr("The update information could not be loaded.");
			case CHECKING -> tr("Checking ...");
			case NEVER -> tr("Not checked yet.");
		};
		Draw.icon(g, s == Updates.State.NEW ? "bell" : s == Updates.State.FAILED ? "warn" : "check", x + 6, y - 1, 11, Draw.c(c, 1f));
		Draw.text(g, t, x + 21, y + 1, Draw.c(c, 1f));
		y += 15;
		if (s == Updates.State.NEW) {
			boolean all = true;
			for (Updates.Check k : Updates.compatible(i)) {
				all &= k.ok();
				Draw.icon(g, k.ok() ? "check" : "close", x + 8, y, 9, Draw.c(k.ok() ? 0x86EFAC : 0xFF8FA6, 1f));
				fit(g, k.name() + "  " + tr("needs") + " " + k.need() + "  -  " + tr("you have") + " " + k.have(), x + 21, y + 1, w - 28, p.text());
				y += 12;
			}
			y += ui.para(g, all ? "This version fits to your game. Save a backup, download it and replace the old file in the mods folder. Your settings and cosmetics stay." : "This version does not fit to your game yet. Update the marked parts first.", x + 6, y + 2, w - 12, all ? p.muted() : 0xFF8FA6) + 6;
		}
		float bw = (w - 10) / 3f;
		ui.button(g, "up_check", x, y, bw, 17, "Check now", "reset", () -> Updates.check(mc));
		ui.button(g, "up_backup", x + bw + 5, y, bw, 17, "Back up now", "disk", () -> {
			var f = Backups.create("manual");
			if (f == null) {
				Notify.error("Could not do that");
			} else {
				Notify.push(Notify.Kind.SAVED, "Backup saved", f.getFileName().toString());
			}
		});
		ui.button(g, "up_open", x + 2 * (bw + 5), y, bw, 17, "Download page", "globe", () -> {
			String url = i != null && Updates.trusted(i.url()) ? i.url() : "https://github.com/schneidernina566-ops/voidvisuals2";
			ui.saveNow();
			ConfirmLinkScreen.confirmLinkNow(ui, url);
		});
		y += 21;
		y += ui.setting(g, Modules.SETTINGS.get("updates.check"), x, y, w);
		y += ui.para(g, "The check only reads a public file on GitHub. Nothing about you is sent and nothing is installed by itself.", x + 6, y + 1, w - 12, p.muted()) + 4;
		return y;
	}

	private int entry(GuiGraphics g, Updates.Entry e, int x, int y, int w) {
		Theme.Palette p = Ui.p();
		boolean on = e.version().equals(open);
		boolean now = e.version().equals(VoidVisuals.VERSION);
		String id = "ver_" + e.version();
		float hv = Fx.hover(id, ui.hover(x, y, w, 18));
		ui.card(g, x, y, w, 18, hv, now ? 0.9f : 0.1f);
		Draw.text(g, e.version() + (now ? "  (" + tr("installed") + ")" : ""), x + 8, y + 5, Draw.c(p.text(), 1f));
		Draw.text(g, e.date(), x + w - 24 - Draw.width(e.date()), y + 5, Draw.c(p.muted(), 1f));
		Draw.icon(g, on ? "up" : "down", x + w - 17, y + 4, 10, Draw.c(p.light(), 1f));
		ui.zone(id, x, y, w, 18, false, (mx, my) -> open = on ? "" : e.version(), null);
		y += 21;
		if (on) {
			for (String line : e.lines()) {
				Draw.tex(g, Draw.DISC, x + 7, y + 3, 3, 3, Draw.c(p.accent2(), 1f));
				y += ui.para(g, line, x + 15, y, w - 22, p.text()) + 2;
			}
			y += 4;
		}
		return y;
	}
}
