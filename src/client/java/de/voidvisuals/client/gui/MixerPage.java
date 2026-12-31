package de.voidvisuals.client.gui;

import de.voidvisuals.client.Notify;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.profiles.ProfileManager;
import de.voidvisuals.client.resourcepacks.PackCheck;
import de.voidvisuals.client.resourcepacks.PackSource;
import de.voidvisuals.client.resourcepacks.ResourcepackMixer;
import de.voidvisuals.client.resourcepacks.Thumbs;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;

/** Resource Pack Mixer 2.0: combine packs, choose single textures with a preview, import and export pictures. */
final class MixerPage {
	private static final String[] TABS = {"Packs", "Textures", "Check"};
	private static final int PER_PAGE = 24;
	private final VoidScreen ui;
	private static int tab;
	private static String entry = "";
	private static boolean onlyConflicts = true;
	private static int sheet;
	private String lastSearch = "";
	private List<String> found = List.of();
	private Object foundFor;

	MixerPage(VoidScreen ui) {
		this.ui = ui;
	}

	private static String tr(String s) {
		return Ui.tr(s);
	}

	private static String nice(String source) {
		return source.equals(ResourcepackMixer.OWN) ? tr("My textures") : source;
	}

	int draw(GuiGraphics g, int x, int y, int fullW) {
		int w = Math.min(fullW, 600);
		y = ui.head(g, "layers", "Resource Pack Mixer", "Builds one new pack. Your packs are never changed.", x, y, w);
		float tw = (w - 8) / 3f;
		for (int i = 0; i < TABS.length; i++) {
			int k = i;
			ui.chip(g, "mxtab_" + i, x + i * (tw + 4), y, tw, 17, TABS[i], tab == i, () -> tab = k);
		}
		y += 23;
		return switch (tab) {
			case 1 -> textures(g, x, y, w);
			case 2 -> check(g, x, y, w);
			default -> packs(g, x, y, w);
		};
	}

	/** Tab with this number, for shortcuts and the tests. */
	static void tab(int i) {
		tab = i;
	}

	// ----- packs -------------------------------------------------------------------------------------

	private int packs(GuiGraphics g, int x, int y, int w) {
		Theme.Palette p = Ui.p();
		VoidConfig cfg = VoidConfig.get();
		ResourcepackMixer.Analysis a = ResourcepackMixer.analysis();
		y = ui.section(g, "Selected packs (top one wins)", x, y, w);
		if (cfg.mixOrder.isEmpty()) {
			y += ui.para(g, "Add two or more packs from the list below.", x + 4, y, w, p.muted()) + 6;
		}
		List<String> order = new ArrayList<>(cfg.mixOrder);
		for (int i = 0; i < order.size(); i++) {
			int at = i;
			ui.card(g, x + 2, y, w - 4, 20, 0, 0.6f);
			Draw.text(g, (i + 1) + ". " + Draw.fit(order.get(i), w - 130), x + 9, y + 6, Draw.c(p.text(), 1f));
			if (a != null) {
				for (PackCheck.Format f : a.formats) {
					if (f.pack().equals(order.get(i))) {
						int c = f.fits() == 1 ? 0x86EFAC : f.fits() == 0 ? 0xFFB347 : 0xFF7A93;
						Draw.icon(g, f.fits() == 1 ? "check" : "warn", x + w - 78, y + 5, 10, Draw.c(c, 1f));
						if (ui.hover(x + w - 82, y, 18, 20)) {
							ui.hint(g, f.fits() == 1 ? "Made for this version" : f.fits() == 0 ? "Made for another version, some textures may be missing" : "pack.mcmeta is missing or damaged");
						}
					}
				}
			}
			ui.iconButton(g, "mxup" + i, x + w - 58, y + 2, 16, "up", false, () -> swap(cfg, at, at - 1));
			ui.iconButton(g, "mxdn" + i, x + w - 40, y + 2, 16, "down", false, () -> swap(cfg, at, at + 1));
			ui.iconButton(g, "mxrm" + i, x + w - 22, y + 2, 16, "close", false, () -> {
				cfg.mixOrder.remove(at);
				changed();
			});
			y += 23;
		}
		y = ui.section(g, "Available packs", x, y + 3, w);
		ui.button(g, "mx_rescan", x + 2, y, 120, 16, "Rescan folder", "reset", ResourcepackMixer::rescan);
		ui.button(g, "mx_folder", x + 128, y, 130, 16, "Open pack folder", "folder", () -> ui.folder(ResourcepackMixer.packDir()));
		y += 21;
		int listed = 0;
		for (PackSource pack : ResourcepackMixer.available()) {
			if (cfg.mixOrder.contains(pack.fileName)) {
				continue;
			}
			listed++;
			ui.card(g, x + 2, y, w - 4, 20, Fx.hover("mxa:" + pack.fileName, ui.hover(x, y, w, 20)) * 0.5f, 0f);
			Draw.text(g, Draw.fit(pack.fileName, w - 70), x + 9, y + 6, Draw.c(p.text(), 1f));
			ui.iconButton(g, "mxadd_" + pack.fileName, x + w - 22, y + 2, 16, "plus", false, () -> {
				cfg.mixOrder.add(pack.fileName);
				changed();
			});
			y += 23;
		}
		if (listed == 0) {
			y += ui.para(g, ResourcepackMixer.available().isEmpty() ? "No packs found in the resourcepacks folder." : "All packs are selected.", x + 4, y, w, p.muted()) + 6;
		}

		y = ui.section(g, "Conflicts", x, y + 3, w);
		String st = ResourcepackMixer.status();
		if (a == null) {
			y += ui.para(g, st.isEmpty() ? "Select two or more packs to compare them." : st, x + 4, y, w - 8, p.muted()) + 6;
		} else {
			y += ui.para(g, String.format(tr("%d packs, %d files, %d of them in more than one pack"), a.packs.size(), a.totalFiles, a.conflictFiles), x + 4, y, w - 8, p.text()) + 4;
			int shown = 0;
			for (Map.Entry<String, List<String>> e : a.categoryPacks.entrySet()) {
				if (shown++ >= 60) {
					ui.text(g, "... more categories not shown", x + 4, y, p.muted());
					y += 12;
					break;
				}
				String category = e.getKey();
				List<String> involved = new ArrayList<>(cfg.mixOrder);
				involved.retainAll(e.getValue());
				String pref = cfg.mixPrefs.get(category);
				String[] options = new String[involved.size() + 1];
				options[0] = "Auto (top pack)";
				for (int i = 0; i < involved.size(); i++) {
					options[i + 1] = involved.get(i);
				}
				y += 2 + ui.choice(g, "mx_" + category, x, y, w, category + " (" + a.categoryCounts.get(category) + ")", options, pref == null ? 0 : involved.indexOf(pref) + 1, i -> {
					if (i == 0) {
						cfg.mixPrefs.remove(category);
					} else {
						cfg.mixPrefs.put(category, involved.get(i - 1));
					}
				});
			}
		}

		y = ui.section(g, "Build", x, y + 4, w);
		ui.box(g, "mixname", x + 2, y, w - 114, 32, "Name of the mixed pack", cfg.mixName, t -> {
			cfg.mixName = t;
			ui.changed();
		});
		boolean busy = ResourcepackMixer.busy();
		ui.button(g, "mx_build", x + w - 106, y, 104, 16, busy ? "Working ..." : "Build pack", "layers", () -> {
			if (!busy) {
				ResourcepackMixer.buildAsync(ui.boxText("mixname").isEmpty() ? cfg.mixName : ui.boxText("mixname"));
			}
		});
		y += 21;
		if (a != null && !st.isEmpty()) {
			y += ui.para(g, st, x + 4, y, w - 8, st.startsWith(tr("Failed")) || st.startsWith("Select") ? 0xFF8FA6 : 0xB8FFB0) + 4;
		}
		if (ResourcepackMixer.lastBuilt() != null && !busy) {
			ui.button(g, "mx_activate", x + 2, y, w - 4, 17, tr("Switch on now") + ": " + ResourcepackMixer.lastBuilt(), "check", () -> {
				ui.saveNow();
				if (ResourcepackMixer.activate(net.minecraft.client.Minecraft.getInstance())) {
					Notify.push(Notify.Kind.SAVED, "Pack switched on", ResourcepackMixer.lastBuilt());
				} else {
					Notify.error("Could not do that");
				}
			});
			y += 22;
		}
		y += ui.para(g, "Language files and sounds.json are merged, everything else comes from one pack. Animations stay with their picture.", x + 4, y, w - 8, p.muted()) + 4;

		y = ui.section(g, "Saved selections", x, y + 3, w);
		ui.box(g, "mixprofile", x + 2, y, w - 104, 24, "Name", "", t -> { });
		ui.button(g, "mxp_save", x + w - 96, y, 94, 16, "Save", "disk", () -> {
			String n = ProfileManager.clean(ui.boxText("mixprofile"));
			if (n.isEmpty()) {
				Notify.error("Enter a name first");
				return;
			}
			ResourcepackMixer.saveProfile(n);
			ui.setBox("mixprofile", "");
			Notify.push(Notify.Kind.PRESET, "Selection saved", n);
		});
		y += 20;
		for (String n : new ArrayList<>(cfg.mixProfiles.keySet())) {
			int count = cfg.mixProfiles.get(n).order.size();
			ui.button(g, "mxpl_" + n, x + 2, y, w - 26, 16, n + "  (" + count + ")", null, () -> {
				int missing = ResourcepackMixer.loadProfile(n);
				if (missing > 0) {
					Notify.error("Some packs of this selection are missing");
				} else {
					Notify.push(Notify.Kind.PRESET, "Selection loaded", n);
				}
			});
			ui.iconButton(g, "mxpd_" + n, x + w - 20, y, 16, "trash", false, () -> {
				cfg.mixProfiles.remove(n);
				ui.changed();
				ui.saveNow();
			});
			y += 20;
		}
		return y + 4;
	}

	private void swap(VoidConfig cfg, int a, int b) {
		if (b >= 0 && b < cfg.mixOrder.size()) {
			Collections.swap(cfg.mixOrder, a, b);
			changed();
		}
	}

	private void changed() {
		ResourcepackMixer.analyzeAsync();
		ui.changed();
		ui.saveNow();
	}

	// ----- single textures ---------------------------------------------------------------------------

	/** Texture that fills a square, animated strips show their first picture. */
	private static void thumb(GuiGraphics g, String source, String file, float x, float y, float s) {
		Theme.Palette p = Ui.p();
		for (int i = 0; i < 4; i++) {
			g.fill(Math.round(x + (i % 2) * s / 2), Math.round(y + i / 2 * s / 2), Math.round(x + (i % 2 + 1) * s / 2), Math.round(y + (i / 2 + 1) * s / 2), Draw.c(i == 0 || i == 3 ? 0x3A3247 : 0x4B4260, 0.8f));
		}
		Thumbs.Thumb t = Thumbs.get(source, file);
		if (t == null) {
			Draw.orb(g, x + s / 2, y + s / 2, s * 0.3f, Draw.c(p.accent(), Fx.pulse(x) * 0.8f));
			return;
		}
		if (t.id() == null) {
			Draw.icon(g, "warn", x + s / 2 - 6, y + s / 2 - 6, 12, Draw.c(0xFF7A93, 1f));
			return;
		}
		int h = t.h() > t.w() && t.h() % t.w() == 0 ? t.w() : t.h();
		float k = s / Math.max(t.w(), h);
		g.pose().pushMatrix();
		g.pose().translate(x + (s - t.w() * k) / 2, y + (s - h * k) / 2);
		g.pose().scale(k, k);
		g.blit(RenderPipelines.GUI_TEXTURED, t.id(), 0, 0, 0f, 0f, t.w(), h, t.w(), t.h(), Draw.c(0xFFFFFF, 1f));
		g.pose().popMatrix();
	}

	private static String shortName(String e) {
		String s = e.replaceFirst("^assets/minecraft/textures/", "").replaceFirst("^assets/", "");
		return s.endsWith(".png") ? s.substring(0, s.length() - 4) : s;
	}

	private int textures(GuiGraphics g, int x, int y, int w) {
		Theme.Palette p = Ui.p();
		VoidConfig cfg = VoidConfig.get();
		ResourcepackMixer.Analysis a = ResourcepackMixer.analysis();
		if (a == null) {
			return y + ui.para(g, ResourcepackMixer.status().isEmpty() ? "Select a pack in the first tab." : ResourcepackMixer.status(), x + 4, y + 4, w - 8, p.muted()) + 10;
		}
		ui.box(g, "mxsearch", x, y, w - 130, 48, "Search textures, for example diamond", "", t -> sheet = 0);
		ui.chip(g, "mx_only", x + w - 124, y, 124, 16, "Only in several packs", onlyConflicts, () -> {
			onlyConflicts = !onlyConflicts;
			sheet = 0;
			foundFor = null;
		});
		y += 21;
		String q = ui.boxText("mxsearch").trim().toLowerCase(Locale.ROOT).replace(' ', '_');
		if (foundFor != a || !q.equals(lastSearch)) {
			foundFor = a;
			lastSearch = q;
			List<String> r = new ArrayList<>();
			a.textures.forEach((e, packs) -> {
				if ((!onlyConflicts || packs.size() > 1 || packs.contains(ResourcepackMixer.OWN)) && e.contains(q)) {
					r.add(e);
				}
			});
			found = r;
		}
		if (!entry.isEmpty()) {
			y = selected(g, a, x, y, w) + 5;
		}
		int pages = Math.max(1, (found.size() + PER_PAGE - 1) / PER_PAGE);
		sheet = Math.max(0, Math.min(pages - 1, sheet));
		int cols = Math.max(4, Math.min(8, w / 66));
		float cw = (w - 4f * (cols - 1)) / cols;
		int from = sheet * PER_PAGE;
		int shown = Math.min(PER_PAGE, found.size() - from);
		for (int i = 0; i < shown; i++) {
			String e = found.get(from + i);
			float cx = x + (i % cols) * (cw + 4);
			float cy = y + (i / cols) * 56;
			if (cy + 60 < ui.clipTop || cy - 4 > ui.clipBottom) {
				continue;
			}
			boolean sel = e.equals(entry);
			boolean own = cfg.mixFiles.containsKey(e);
			float hv = Fx.hover("mt:" + i, ui.hover(cx, cy, cw, 52));
			ui.card(g, cx, cy, cw, 52, hv, sel ? 1f : own ? 0.5f : 0f);
			String win = ResourcepackMixer.winner(e, a.textures.get(e));
			thumb(g, win, e, cx + cw / 2 - 16, cy + 4, 32);
			String n = shortName(e);
			n = n.substring(n.lastIndexOf('/') + 1);
			float k = Math.max(0.55f, Math.min(0.75f, (cw - 6) / Math.max(1, Draw.width(n))));
			n = Draw.fit(n, (int) ((cw - 6) / k));
			Draw.text(g, n, cx + (cw - Draw.width(n) * k) / 2, cy + 40, k, Draw.c(sel ? p.text() : p.muted(), 1f));
			if (own) {
				Draw.icon(g, "check", cx + cw - 12, cy + 3, 9, Draw.c(p.accent2(), 1f));
			}
			if (hv > 0.5f && ui.hover(cx, cy, cw, 52)) {
				ui.hint(g, shortName(e) + "\n" + nice(win));
			}
			ui.zone("mt_" + shortName(e), cx, cy, cw, 52, false, (mx, my) -> entry = sel ? "" : e, null);
		}
		if (found.isEmpty()) {
			ui.centered(g, "No textures found", x + w / 2f, y + 12, p.muted());
			y += 30;
		}
		y += (shown + cols - 1) / cols * 56 + 2;
		if (pages > 1) {
			ui.iconButton(g, "mt_prev", x + w / 2f - 60, y, 16, "back", false, () -> sheet--);
			String t = (sheet + 1) + " / " + pages + "  (" + found.size() + ")";
			ui.centered(g, t, x + w / 2f, y + 4, p.muted());
			ui.iconButton(g, "mt_next", x + w / 2f + 44, y, 16, "right", false, () -> sheet++);
			y += 22;
		}
		ui.button(g, "mt_own", x, y, (w - 5) / 2f, 16, "Open folder of my textures", "folder", () -> ui.folder(ResourcepackMixer.ownDir()));
		ui.button(g, "mt_exp", x + (w + 5) / 2f, y, (w - 5) / 2f, 16, "Open export folder", "folder", () -> ui.folder(ResourcepackMixer.exportDir()));
		y += 21;
		return y + ui.para(g, "To import an own picture, select a texture and drop a PNG file onto this window. Mixed packs contain it automatically.", x + 4, y, w - 8, p.muted()) + 6;
	}

	/** Big preview of one texture from every pack. */
	private int selected(GuiGraphics g, ResourcepackMixer.Analysis a, int x, int y, int w) {
		Theme.Palette p = Ui.p();
		VoidConfig cfg = VoidConfig.get();
		List<String> sources = a.textures.get(entry);
		if (sources == null) {
			entry = "";
			return y;
		}
		String win = ResourcepackMixer.winner(entry, sources);
		int cols = Math.max(2, Math.min(5, w / 104));
		int rows = (sources.size() + cols - 1) / cols;
		int h = 38 + rows * 88;
		ui.card(g, x, y, w, h, 0f, 0.7f);
		Draw.text(g, Draw.fit(shortName(entry), w - 40), x + 8, y + 7, Draw.c(p.text(), 1f));
		ui.iconButton(g, "ms_close", x + w - 21, y + 3, 15, "close", false, () -> entry = "");
		float cw = (w - 12f - 5f * (cols - 1)) / cols;
		for (int i = 0; i < sources.size(); i++) {
			String s = sources.get(i);
			float cx = x + 6 + (i % cols) * (cw + 5);
			float cy = y + 21 + (i / cols) * 88;
			boolean on = s.equals(win);
			float hv = Fx.hover("ms:" + i, ui.hover(cx, cy, cw, 82));
			ui.card(g, cx, cy, cw, 82, hv, on ? 1f : 0f);
			thumb(g, s, entry, cx + cw / 2 - 26, cy + 5, 52);
			Thumbs.Thumb t = Thumbs.get(s, entry);
			String size = t == null || t.id() == null ? "" : t.w() + " x " + t.h();
			Draw.text(g, size, cx + (cw - Draw.width(size) * 0.7f) / 2, cy + 60, 0.7f, Draw.c(p.muted(), 1f));
			ui.centeredFit(g, Draw.fit(nice(s), (int) (cw * 1.3f)), cx + cw / 2, cy + 69, cw - 6, on ? 0xFFFFFF : p.muted());
			if (on) {
				Draw.icon(g, "check", cx + 4, cy + 4, 10, Draw.c(0x86EFAC, 1f));
			}
			ui.zone("ms_" + s, cx, cy, cw, 82, false, (mx, my) -> {
				cfg.mixFiles.put(entry, s);
				ui.changed();
				ui.saveNow();
			}, null);
			ui.iconButton(g, "ms_exp" + i, cx + cw - 17, cy + 3, 14, "upload", false, () -> {
				Path f = ResourcepackMixer.exportTexture(s, entry);
				if (f == null) {
					Notify.error("Could not do that");
				} else {
					Notify.push(Notify.Kind.SAVED, "Texture exported", f.getFileName().toString());
				}
			});
			if (s.equals(ResourcepackMixer.OWN)) {
				ui.iconButton(g, "ms_del", cx + cw - 17, cy + 19, 14, "trash", false, () -> {
					ResourcepackMixer.removeOwn(entry);
					Thumbs.clear();
					changed();
				});
			}
		}
		boolean own = cfg.mixFiles.containsKey(entry);
		ui.text(g, own ? "Chosen by hand" : "Automatic choice", x + 8, y + h - 13, own ? p.light() : p.muted());
		if (own) {
			ui.button(g, "ms_auto", x + w - 106, y + h - 17, 100, 14, "Automatic", "reset", () -> {
				cfg.mixFiles.remove(entry);
				ui.changed();
				ui.saveNow();
			});
		}
		return y + h;
	}

	/** Files dropped onto the window. */
	void drop(List<Path> files) {
		if (entry.isEmpty() || files.isEmpty()) {
			tab = 1;
			Notify.error("Choose a texture first");
			return;
		}
		String bad = ResourcepackMixer.importTexture(entry, files.get(0));
		if (bad != null) {
			Notify.error(bad);
			return;
		}
		Thumbs.clear();
		changed();
		Notify.push(Notify.Kind.SAVED, "Texture imported", files.get(0).getFileName().toString());
	}

	// ----- check -------------------------------------------------------------------------------------

	private int check(GuiGraphics g, int x, int y, int w) {
		Theme.Palette p = Ui.p();
		ResourcepackMixer.Analysis a = ResourcepackMixer.analysis();
		if (a == null) {
			return y + ui.para(g, "Select a pack in the first tab.", x + 4, y + 4, w - 8, p.muted()) + 10;
		}
		y = ui.section(g, "Compatibility", x, y, w);
		y += ui.para(g, String.format(tr("This game uses pack format %d."), PackCheck.game()), x + 4, y, w - 8, p.muted()) + 4;
		for (PackCheck.Format f : a.formats) {
			int c = f.fits() == 1 ? 0x86EFAC : f.fits() == 0 ? 0xFFB347 : 0xFF7A93;
			ui.card(g, x + 2, y, w - 4, 20, 0f, f.fits() == 1 ? 0.5f : 0f);
			Draw.icon(g, f.fits() == 1 ? "check" : "warn", x + 8, y + 5, 10, Draw.c(c, 1f));
			Draw.text(g, Draw.fit(f.pack(), w / 2), x + 24, y + 6, Draw.c(p.text(), 1f));
			String t = f.fits() < 0 ? tr("pack.mcmeta is missing or damaged") : tr("Format") + " " + f.text() + (f.fits() == 1 ? "" : "  -  " + tr("other version"));
			float k = Math.min(1f, (w / 2f - 40) / Math.max(1, Draw.width(t)));
			Draw.text(g, t, x + w - 10 - Draw.width(t) * k, y + 6 + (1 - k) * 4, k, Draw.c(c, 1f));
			y += 23;
		}
		y = ui.section(g, "Damaged files", x, y + 3, w);
		List<PackCheck.Problem> list = a.problems;
		if (list == null) {
			ui.text(g, "Checking ...", x + 4, y, p.muted());
			return y + 20;
		}
		if (list.isEmpty()) {
			Draw.icon(g, "check", x + 5, y - 1, 11, Draw.c(0x86EFAC, 1f));
			ui.text(g, "All pictures and text files are fine.", x + 20, y + 1, 0x86EFAC);
			return y + 20;
		}
		for (PackCheck.Problem q : list) {
			Draw.icon(g, "warn", x + 5, y, 10, Draw.c(0xFF7A93, 1f));
			Draw.text(g, Draw.fit(nice(q.pack()) + ": " + shortName(q.entry()), w - 26), x + 20, y, Draw.c(p.text(), 1f));
			Draw.text(g, tr(q.reason()), x + 20, y + 10, 0.8f, Draw.c(p.muted(), 1f));
			y += 21;
		}
		return y + 4;
	}
}
