package de.voidvisuals.client.gui;

import de.voidvisuals.client.Modules;
import de.voidvisuals.client.Notify;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.profiles.Backups;
import de.voidvisuals.client.profiles.Presets;
import de.voidvisuals.client.profiles.ProfileManager;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;

/** Preset Studio: save, load, sort, share and bring back settings. */
final class PresetsPage {
	private final VoidScreen ui;
	private List<String> names = List.of();
	private List<Backups.Entry> backups = List.of();
	/** Shown category, -1 = all. */
	private int filter = -1;
	/** Category for the next new preset. */
	private int category = ProfileManager.CATEGORIES.length - 1;
	/** Preset whose actions are unfolded. */
	private String open = "";

	PresetsPage(VoidScreen ui) {
		this.ui = ui;
	}

	void refresh() {
		names = ProfileManager.list();
		backups = Backups.list();
	}

	private static String tr(String s) {
		return Ui.tr(s);
	}

	/** Everything on the screen follows the new settings. */
	private void loaded(String name) {
		Theme.refresh();
		ui.drafts.clear();
		ui.forget();
		Notify.push(Notify.Kind.PRESET, "Preset loaded", name);
		Fx.burst(ui.winX + ui.winW / 2f, ui.winY + ui.winH / 2f, 34, "sparkle");
	}

	int draw(GuiGraphics g, int x, int y, int fullW) {
		Theme.Palette p = Ui.p();
		VoidConfig cfg = VoidConfig.get();
		int w = Math.min(fullW, 560);
		String now = cfg.activeProfile.isEmpty() ? tr("No preset is active") : tr("Active preset") + ": " + cfg.activeProfile;
		y = ui.head(g, "user", "Preset Studio", now, x, y, w);

		y = ui.section(g, "Save current settings", x, y, w);
		ui.box(g, "profile", x + 2, y, w - 104, 32, "Preset name", "", t -> { });
		ui.button(g, "prof_save", x + w - 96, y, 94, 16, "Save", "disk", () -> {
			String n = ProfileManager.clean(ui.boxText("profile"));
			if (n.isEmpty()) {
				Notify.error("Enter a name first");
			} else if (ProfileManager.save(n, category)) {
				Notify.push(Notify.Kind.PRESET, "Preset saved", n);
				ui.setBox("profile", "");
				refresh();
			} else {
				Notify.error("Could not do that");
			}
		});
		y += 20;
		y += 2 + ui.choice(g, "prof_cat", x, y, w, "Category", ProfileManager.CATEGORIES, category, i -> category = i);
		y += ui.setting(g, Modules.SETTINGS.get("presets.auto"), x, y, w);

		float bw = (w - 10) / 3f;
		ui.button(g, "prof_paste", x, y + 2, bw, 17, "From clipboard", "download", () -> receive(ui.minecraftClipboard(), tr("Imported")));
		ui.button(g, "prof_folder", x + bw + 5, y + 2, bw, 17, "Preset folder", "folder", () -> ui.folder(ProfileManager.dir()));
		ui.button(g, "prof_exports", x + 2 * (bw + 5), y + 2, bw, 17, "Export folder", "folder", () -> ui.folder(ProfileManager.exports()));
		y += 23;
		y += ui.para(g, "You can also drop a preset file onto this window.", x + 4, y, w - 8, p.muted()) + 5;

		// categories
		float cx = x;
		for (int i = -1; i < ProfileManager.CATEGORIES.length; i++) {
			String label = i < 0 ? "All" : ProfileManager.CATEGORIES[i];
			float cw = Draw.width(tr(label)) + 14;
			if (cx + cw > x + w) {
				cx = x;
				y += 19;
			}
			int k = i;
			ui.chip(g, "pcat_" + i, cx, y, cw, 15, label, filter == i, () -> filter = k);
			cx += cw + 4;
		}
		y += 22;

		y = ui.section(g, "Ready-made", x, y, w);
		int cols = w >= 420 ? 3 : 2;
		float tw = (w - 6f * (cols - 1)) / cols;
		int shown = 0;
		for (Presets.BuiltIn b : Presets.ALL) {
			if (filter >= 0 && filter != b.category()) {
				continue;
			}
			float tx = x + (shown % cols) * (tw + 6);
			float ty = y + (shown / cols) * 52;
			ready(g, b, tx, ty, tw);
			shown++;
		}
		if (shown == 0) {
			ui.text(g, "Nothing in this category.", x + 4, y + 2, p.muted());
			y += 16;
		}
		y += ((shown + cols - 1) / cols) * 52 + 2;

		y = ui.section(g, "My presets", x, y, w);
		int mine = 0;
		for (String n : names) {
			if (filter >= 0 && ProfileManager.category(n) != filter) {
				continue;
			}
			mine++;
			y = row(g, n, x, y, w);
		}
		if (mine == 0) {
			ui.text(g, names.isEmpty() ? "No presets yet." : "Nothing in this category.", x + 4, y + 2, p.muted());
			y += 18;
		}
		return backups(g, x, y + 4, w);
	}

	private void ready(GuiGraphics g, Presets.BuiltIn b, float x, float y, float w) {
		Theme.Palette p = Ui.p();
		String id = "pre_" + b.name();
		float hv = Fx.hover(id, ui.hover(x, y, w, 47));
		ui.card(g, x, y - hv, w, 47, hv, 0.35f);
		Fx.sweep(g, id, x, y, w, 47);
		Draw.round(g, x + 6, y + 6 - hv, 18, 18, 6, Draw.c(p.accent(), 0.32f + 0.3f * hv));
		Draw.icon(g, b.icon(), x + 9, y + 9 - hv, 12, Draw.c(0xFFFFFF, 1f));
		Draw.text(g, Draw.fit(tr(b.name()), (int) w - 34), x + 29, y + 11 - hv, Draw.c(p.text(), 1f));
		var lines = ui.getFont().split(net.minecraft.network.chat.Component.literal(tr(b.text())), Math.round((w - 14) / 0.72f));
		for (int i = 0; i < Math.min(2, lines.size()); i++) {
			g.pose().pushMatrix();
			g.pose().translate(x + 7, y + 28 + i * 8 - hv);
			g.pose().scale(0.72f, 0.72f);
			int c = Draw.c(p.muted(), 1f);
			if ((c >>> 24) >= 8) {
				g.drawString(ui.getFont(), lines.get(i), 0, 0, c, true);
			}
			g.pose().popMatrix();
		}
		ui.zone(id, x, y, w, 47, false, (mx, my) -> {
			Presets.apply(b);
			loaded(tr(b.name()));
			refresh();
		}, null);
	}

	private int row(GuiGraphics g, String n, int x, int y, int w) {
		Theme.Palette p = Ui.p();
		boolean act = n.equals(VoidConfig.get().activeProfile);
		boolean more = n.equals(open);
		float hv = Fx.hover("pr:" + n, ui.hover(x, y, w, 22));
		float o = Fx.to("pro:" + n, more ? 1f : 0f, "anim.page", 15f);
		int extra = Math.round(64 * o);
		ui.card(g, x + 2, y, w - 4, 22 + extra, hv, act ? 1f : 0f);
		Draw.icon(g, act ? "check" : "user", x + 8, y + 5.5f, 11, Draw.c(act ? p.light() : p.muted(), 1f));
		String kind = tr(ProfileManager.CATEGORIES[ProfileManager.category(n)]);
		float kw = Draw.width(kind) * 0.75f + 10;
		String shown = Draw.fit(n, Math.round(w - 160 - kw));
		Draw.text(g, shown, x + 24, y + 7, Draw.c(p.text(), 1f));
		float kx = x + 30 + Draw.width(shown);
		Draw.round(g, kx, y + 6, kw, 11, 5, Draw.c(p.accent(), 0.30f));
		Draw.text(g, kind, kx + 5, y + 8.5f, 0.75f, Draw.c(p.light(), 1f));
		boolean sure = ("p:" + n).equals(ui.confirm);
		ui.iconButton(g, "pmore_" + n, x + w - 24, y + 3, 16, more ? "up" : "down", more, () -> open = more ? "" : n);
		ui.button(g, "pdel_" + n, x + w - 78, y + 3, 50, 16, sure ? "Sure?" : "Delete", null, () -> {
			if (sure) {
				if (ProfileManager.delete(n)) {
					Notify.push(Notify.Kind.PRESET, "Preset deleted", n);
				} else {
					Notify.error("Could not do that");
				}
				ui.confirm = "";
				refresh();
			} else {
				ui.confirm = "p:" + n;
			}
		});
		ui.button(g, "pload_" + n, x + w - 132, y + 3, 50, 16, "Load", null, () -> {
			if (ProfileManager.load(n)) {
				loaded(n);
			} else {
				Notify.error("Could not do that");
			}
		});
		if (extra > 40) {
			String box = "pname_" + n;
			ui.box(g, box, x + 8, y + 25, w / 2f - 14, 32, "Name", n, t -> { });
			ui.button(g, "prename_" + n, x + w / 2f, y + 25, 70, 16, "Rename", "pencil", () -> {
				String r = ProfileManager.rename(n, ui.boxText(box).isEmpty() ? n : ui.boxText(box));
				if (r == null) {
					Notify.error("This name is not possible");
				} else {
					open = r;
					ui.setBox(box, r);
					Notify.push(Notify.Kind.PRESET, "Preset renamed", r);
					refresh();
				}
			});
			ui.button(g, "pcat2_" + n, x + w / 2f + 74, y + 25, w / 2f - 82, 16, kind, "layers", () -> {
				ProfileManager.setCategory(n, (ProfileManager.category(n) + 1) % ProfileManager.CATEGORIES.length);
			});
			float bw = (w - 28) / 3f;
			ui.button(g, "pdup_" + n, x + 8, y + 45, bw, 16, "Duplicate", "copy", () -> {
				String c = ProfileManager.duplicate(n);
				if (c != null) {
					Notify.push(Notify.Kind.PRESET, "Preset duplicated", c);
					refresh();
				}
			});
			ui.button(g, "pexp_" + n, x + 14 + bw, y + 45, bw, 16, "Export", "upload", () -> {
				Path f = ProfileManager.export(n);
				if (f == null) {
					Notify.error("Could not do that");
				} else {
					Notify.push(Notify.Kind.PRESET, "Preset exported", f.getFileName().toString());
				}
			});
			ui.button(g, "pshare_" + n, x + 20 + 2 * bw, y + 45, bw, 16, "Share as text", "share", () -> {
				String c = ProfileManager.code(n);
				if (c == null) {
					Notify.error("Could not do that");
				} else {
					ui.copy(c);
					Notify.push(Notify.Kind.PRESET, "Copied to the clipboard", n);
				}
			});
			ui.text(g, "Shared presets contain no waypoints and nothing personal.", x + 10, y + 69, p.muted());
		}
		return y + 26 + extra;
	}

	private void receive(String text, String fallback) {
		String n = ProfileManager.receive(text, fallback);
		if (n == null) {
			Notify.error("This is not a preset");
			return;
		}
		filter = -1;
		refresh();
		Notify.push(Notify.Kind.PRESET, "Preset imported", n);
	}

	void drop(List<Path> files) {
		for (Path f : files) {
			try {
				if (f.toString().toLowerCase(Locale.ROOT).endsWith(".json") && Files.size(f) < 1_000_000) {
					String name = f.getFileName().toString().replaceAll("(?i)(\\.vvpreset)?\\.json$", "");
					receive(Files.readString(f, StandardCharsets.UTF_8), name);
					continue;
				}
			} catch (IOException | RuntimeException e) {
				// reported below
			}
			Notify.error("This is not a preset");
		}
	}

	// ----- backups -----------------------------------------------------------------------------------

	private static String reason(String r) {
		if (r.equals("daily")) {
			return tr("Daily");
		}
		if (r.equals("manual")) {
			return tr("Made by hand");
		}
		if (r.startsWith("before_")) {
			String q = r.substring(7);
			return switch (q) {
				case "reset" -> tr("Before the reset");
				case "restore" -> tr("Before a backup was restored");
				case "preset" -> tr("Before a preset was loaded");
				default -> tr("Before the update to") + " " + q;
			};
		}
		return r;
	}

	private int backups(GuiGraphics g, int x, int y, int w) {
		Theme.Palette p = Ui.p();
		y = ui.section(g, "Backups", x, y, w);
		y += ui.para(g, "Settings, cosmetics, presets and own designs. One copy is made every day, before every update and before anything is replaced.", x + 4, y, w - 8, p.muted()) + 5;
		ui.button(g, "bk_make", x + 2, y, (w - 9) / 2f, 17, "Back up now", "disk", () -> {
			Path f = Backups.create("manual");
			if (f == null) {
				Notify.error("Could not do that");
			} else {
				Notify.push(Notify.Kind.SAVED, "Backup saved", f.getFileName().toString());
			}
			refresh();
		});
		ui.button(g, "bk_folder", x + 7 + (w - 9) / 2f, y, (w - 9) / 2f, 17, "Open backup folder", "folder", () -> ui.folder(Backups.dir()));
		y += 22;
		int n = 0;
		for (Backups.Entry e : backups) {
			if (n++ >= 10) {
				break;
			}
			String key = e.file().getFileName().toString();
			boolean sure = ("r:" + key).equals(ui.confirm);
			boolean del = ("d:" + key).equals(ui.confirm);
			ui.card(g, x + 2, y, w - 4, 20, Fx.hover("bk:" + key, ui.hover(x, y, w, 20)) * 0.6f, 0.2f);
			Draw.icon(g, "clock", x + 8, y + 4.5f, 11, Draw.c(p.muted(), 1f));
			Draw.text(g, Draw.fit(e.date() + "  " + reason(e.reason()), w - 150), x + 24, y + 6, Draw.c(p.text(), 1f));
			ui.button(g, "bkr_" + n, x + w - 104, y + 2, 76, 16, sure ? "Sure?" : "Restore", "reset", () -> {
				if (!sure) {
					ui.confirm = "r:" + key;
					return;
				}
				ui.confirm = "";
				if (Backups.restore(e)) {
					loaded(e.date());
				} else {
					Notify.error("The backup could not be read");
				}
				refresh();
			});
			ui.iconButton(g, "bkd_" + n, x + w - 24, y + 2, 16, del ? "check" : "trash", del, () -> {
				if (!del) {
					ui.confirm = "d:" + key;
					return;
				}
				ui.confirm = "";
				Backups.delete(e);
				refresh();
			});
			y += 23;
		}
		return y + 4;
	}
}
