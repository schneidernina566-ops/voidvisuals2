package de.voidvisuals.client.gui;

import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.Module;
import de.voidvisuals.client.Modules;
import de.voidvisuals.client.Notify;
import de.voidvisuals.client.PerfStats;
import de.voidvisuals.client.Setting;
import de.voidvisuals.client.Updates;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.VoidVisualsClient;
import de.voidvisuals.client.badges.Badge;
import de.voidvisuals.client.badges.Badges;
import de.voidvisuals.client.features.Calculator;
import de.voidvisuals.client.features.Crosshair;
import de.voidvisuals.client.features.Tweaks;
import de.voidvisuals.client.features.Waypoints;
import de.voidvisuals.client.hud.PlayTime;
import de.voidvisuals.client.resourcepacks.ResourcepackMixer;
import de.voidvisuals.client.resourcepacks.Thumbs;
import de.voidvisuals.client.ui.Backdrop;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fonts;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import de.voidvisuals.client.vfx.VfxPreview;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** The Void Visuals menu. */
public final class VoidScreen extends Window {
	private enum Page {
		HOME("Dashboard", "home", null, 0, "Your Void Visuals at a glance"), ALL("All", "grid", null, 1, "Every module in one list"), PVP("PvP", "sword", Module.Category.PVP, 1, "Hits, targets and fights"),
		HUD("HUD & Interface", "layout", Module.Category.HUD, 1, "Everything on top of the picture"), WORLD("World", "globe", Module.Category.WORLD, 1, "Light, sky, trails and auras"),
		ITEMS("Items & Style", "cube", Module.Category.ITEMS, 1, "Items on the ground and in chests"), TOOLS("Tools", "wrench", Module.Category.TOOLS, 1, "Helpers and shortcuts"),
		VFX("VFX Studio", "sparkles", null, 2, "All effects with a live preview"), COSMETICS("Cosmetics Studio", "hanger", null, 2, ""), BADGES("Badges", "badge", null, 2, ""), THEME("Theme Studio", "palette", null, 2, "Colors and glass of the menu"),
		BACKGROUND("Background", "image", null, 2, "The picture behind every menu"), MIXER("Pack Mixer", "layers", null, 2, ""),
		PROFILES("Presets", "user", null, 3, ""), PERFORMANCE("Performance", "gauge", null, 3, ""), SETTINGS("Settings", "gear", null, 3, "Language, animations and more"), ABOUT("About Void Visuals", "info", null, 3, ""),
		LINES("Line System", "line", null, -1, "All lines in the world"), NOTIFY("Notifications", "bell", null, -1, "Small cards when something happened"), DETAIL("", "", null, -1, "");

		final String label;
		final String icon;
		final Module.Category category;
		/** Group in the sidebar, -1 = not in the sidebar. */
		final int group;
		final String text;

		Page(String label, String icon, Module.Category category, int group, String text) {
			this.label = label;
			this.icon = icon;
			this.category = category;
			this.group = group;
			this.text = text;
		}

		boolean grid() {
			return this == ALL || category != null;
		}

		/** Entry of the sidebar that is lit while this page is open. */
		Page side() {
			return group >= 0 ? this : SETTINGS;
		}

		/** Distance from the top of the sidebar. Every group has a small title above it. */
		int row() {
			return side().ordinal() * 19 + side().group * 14;
		}
	}

	private static final String[] GROUPS = {"", "Modules", "Studios", "System"};

	/** Remembered while the game runs, so the menu opens where you left it. */
	private static Page lastPage = Page.HOME;

	private final ItemStack[] previewItems = {new ItemStack(Items.DIAMOND), new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.NETHER_STAR)};

	private Page page = lastPage == Page.DETAIL ? Page.HOME : lastPage;
	private Page before = Page.ALL;
	private Module detail;
	private final PresetsPage presets = new PresetsPage(this);
	private final PerformancePage performance = new PerformancePage(this);
	private final BadgesPage badges = new BadgesPage(this);
	private final AboutPage about = new AboutPage(this);
	private final MixerPage mixer = new MixerPage(this);
	/** Something was changed since the menu was opened. */
	private boolean touched;

	public VoidScreen(Screen parent) {
		super("Void Visuals", parent, false);
	}

	@Override
	protected void init() {
		boxes.clear();
		if (page == Page.MIXER) {
			ResourcepackMixer.rescan();
		}
		presets.refresh();
	}

	@Override
	void changed() {
		super.changed();
		touched = true;
	}

	@Override
	public void removed() {
		super.removed();
		Thumbs.clear();
		if (touched && !(minecraft.screen instanceof HudEditorScreen)) {
			touched = false;
			String active = VoidConfig.get().activeProfile;
			Notify.push(Notify.Kind.SAVED, "Settings saved", active.isEmpty() || !VoidConfig.flag("presets.auto") ? "Everything is stored" : active);
		}
	}

	/** Text fields are built again, for example after a preset was loaded. */
	void forget() {
		rebuildWidgets();
	}

	void copy(String text) {
		minecraft.keyboardHandler.setClipboard(text);
	}

	String minecraftClipboard() {
		return minecraft.keyboardHandler.getClipboard();
	}

	@Override
	public void onFilesDrop(List<Path> paths) {
		if (page == Page.MIXER) {
			mixer.drop(paths);
			return;
		}
		if (page == Page.SETTINGS || paths.stream().allMatch(q -> q.toString().toLowerCase(Locale.ROOT).endsWith(".ttf"))) {
			fonts(paths);
			return;
		}
		setPage(Page.PROFILES);
		presets.drop(paths);
	}

	/** Copies font files into the font folder. */
	private void fonts(List<Path> paths) {
		int n = 0;
		for (Path q : paths) {
			String name = q.getFileName().toString();
			if (!name.toLowerCase(Locale.ROOT).endsWith(".ttf")) {
				continue;
			}
			try {
				java.nio.file.Files.createDirectories(Fonts.dir());
				java.nio.file.Files.copy(q, Fonts.dir().resolve(name), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
				n++;
			} catch (java.io.IOException e) {
				VoidVisuals.LOGGER.warn("The font could not be copied: {}", e.toString());
			}
		}
		List<String> bad = Fonts.scan();
		if (n == 0 || !bad.isEmpty()) {
			Notify.error("This font can not be used");
		} else {
			Notify.push(Notify.Kind.SAVED, "Font added", Fonts.all().get(Fonts.all().size() - 1).name());
		}
	}

	// ----- navigation ----------------------------------------------------------------------------

	private void setPage(Page p) {
		if (p == Page.COSMETICS) {
			saveNow();
			minecraft.setScreen(new CosmeticsScreen(this));
			return;
		}
		if (p != page) {
			pageAt = Util.getMillis();
			scroll = 0;
			target = 0;
		}
		page = p;
		if (p != Page.DETAIL) {
			detail = null;
			lastPage = p;
		}
		confirm = "";
		openChoice = "";
		status = "";
		clearFocus();
		if (p == Page.MIXER) {
			ResourcepackMixer.rescan();
		}
		if (p == Page.PROFILES) {
			presets.refresh();
		}
		if (p != Page.MIXER) {
			Thumbs.clear();
		}
		int row = p.row();
		int room = winH - HEAD - FOOT - 8;
		if (p != Page.DETAIL && winH > 0) {
			sideTarget = row < sideTarget ? row : Math.max(sideTarget, row + 26 - room);
		}
	}

	private void openHudEditor() {
		saveNow();
		minecraft.setScreen(new HudEditorScreen(this));
	}

	private void open(Module m) {
		VoidConfig.get().touch(m.id);
		changed();
		if (m.link != null && !m.link.equals("module")) {
			switch (m.link) {
				case "HUD_EDITOR" -> openHudEditor();
				case "reload" -> {
					saveNow();
					minecraft.reloadResourcePacks();
				}
				default -> setPage(Page.valueOf(m.link));
			}
			return;
		}
		if (page != Page.DETAIL) {
			before = page;
		}
		setPage(Page.DETAIL);
		detail = m;
	}

	private void flip(Module m, float x, float y) {
		VoidConfig cfg = VoidConfig.get();
		boolean on = !cfg.isOn(m.id);
		cfg.set(m.id, on);
		cfg.touch(m.id);
		flipped(on, x, y);
		Notify.module(m.name, on);
		changed();
		saveNow();
	}

	// ----- frame ---------------------------------------------------------------------------------

	@Override
	void header(GuiGraphics g) {
		Theme.Palette p = p();
		int x = winX + 9;
		int y = winY + 6;
		float turn = 0.12f * Fx.floating(0);
		Draw.orb(g, x + 8, y + 8, 17, Draw.c(p.accent(), 0.75f * Fx.pulse(1)));
		g.pose().pushMatrix();
		g.pose().translate(x + 8, y + 8);
		g.pose().rotate(turn);
		Draw.icon(g, "logo", -8.5f, -8.5f, 17, Draw.c(Theme.mix(p.light(), 0xFFFFFF, 0.55f), 1f));
		g.pose().popMatrix();
		flowing(g, "Void Visuals", x + 22, y, 1f);
		Draw.text(g, "v" + VoidVisuals.VERSION, x + 22, y + 10, 0.75f, Draw.c(p.muted(), 1f));

		String active = tr("Active") + " " + Modules.activeCount();
		int px = x + 32 + font.width("Void Visuals");
		int pw = font.width(active) + 12;
		Draw.gradH(g, px, y + 1, pw, 14, 7, Draw.c(p.accent(), 0.55f), Draw.c(p.accent2(), 0.40f));
		Draw.line(g, px, y + 1, pw, 14, 7, Draw.c(p.light(), 0.6f));
		Draw.text(g, active, px + 6, y + 4, Draw.c(p.text(), 1f));

		int bx = winX + winW - 24;
		iconButton(g, "close", bx, y - 1, 17, "close", false, this::onClose);
		String[][] tools = {{"gear", "SETTINGS"}, {"gauge", "PERFORMANCE"}, {"user", "PROFILES"}, {"palette", "THEME"}, {"move", "HUD"}, {"search", "ALL"}};
		for (String[] t : tools) {
			bx -= 20;
			if (bx < px + pw + 6) {
				break;
			}
			iconButton(g, "tool_" + t[0], bx, y - 1, 17, t[0], !t[0].equals("search") && !t[0].equals("move") && page.name().equals(t[1]), () -> {
				if (t[0].equals("move")) {
					openHudEditor();
				} else {
					setPage(Page.valueOf(t[1]));
					if (t[0].equals("search")) {
						focusSearch = true;
					}
				}
			});
		}
		if (Updates.state() == Updates.State.NEW && bx > px + pw + 26) {
			iconButton(g, "tool_bell", bx - 20, y - 1, 17, "bell", true, () -> setPage(Page.ABOUT));
		}
		Draw.tex(g, Draw.BAND, winX + 8, winY + HEAD - 1, winW - 16, 1, Draw.c(p.accent(), 0.8f));
	}

	private boolean focusSearch;

	@Override
	int sidebarWidth() {
		int widest = 0;
		for (Page q : Page.values()) {
			widest = Math.max(widest, font.width(tr(q.label)));
		}
		return Math.min(widest + 50, winW * 34 / 100);
	}

	private static int count(Page q) {
		return q == Page.ALL ? Modules.count(null) : q.category != null ? Modules.count(q.category) : 0;
	}

	@Override
	void sidebar(GuiGraphics g) {
		Theme.Palette p = p();
		int x = winX + 5;
		int w = sideW - 8;
		int top = winY + HEAD + 2;
		int bottom = winY + winH - FOOT - 1;
		sideMax = Math.max(0, Page.ABOUT.row() + 26 - (bottom - top));
		sideTarget = Math.max(0, Math.min(sideMax, sideTarget));
		sideScroll = Fx.to("side.scroll", sideTarget, "anim.page", 16f);
		clipTop = top;
		clipBottom = bottom;
		g.enableScissor(winX, top, winX + sideW, bottom);
		float y0 = top + 3 - sideScroll;

		// one light that slides to the open page
		Page shown = (page == Page.DETAIL ? before : page).side();
		float hy = y0 + Fx.to("side.mark", shown.row(), "anim.page", 17f);
		Draw.glow(g, x + 2, hy, w - 4, 17, 8, Draw.c(p.accent(), 0.55f * Fx.pulse(2)));
		Draw.gradH(g, x, hy, w, 17, 5, Draw.c(p.accent(), 0.85f), Draw.c(p.accent2(), 0.28f));
		Draw.shine(g, x, hy, w, 17, 5, 0.10f);
		Draw.line(g, x, hy, w, 17, 5, Draw.c(p.light(), 0.55f));
		Draw.round(g, x + 1.5f, hy + 4, 2, 9, 1, Draw.c(0xFFFFFF, 1f));

		int group = 0;
		for (Page q : Page.values()) {
			if (q.group < 0) {
				continue;
			}
			float y = y0 + q.row();
			if (q.group != group) {
				group = q.group;
				String t = tr(GROUPS[group]).toUpperCase(Locale.ROOT);
				Draw.text(g, t, x + 5, y - 9, 0.7f, Draw.c(Theme.mix(p.muted(), p.accent(), 0.35f), 1f));
				float lx = x + 9 + font.width(t) * 0.7f;
				Draw.spin(g, Draw.RAMP, (lx + x + w) / 2, y - 6, Math.max(1, x + w - lx), 0.8f, 0f, Draw.c(p.accent(), 0.5f));
			}
			boolean sel = q == shown;
			float hv = Fx.hover("side:" + q, hover(x, y, w, 17));
			float on = Fx.to("sideon:" + q, sel ? 1f : 0f, "anim.page", 12f);
			if (hv > 0.01f && !sel) {
				Draw.fadeRight(g, x, y, w, 17, 5, Draw.c(p.accent2(), 0.10f * hv));
				Draw.round(g, x, y, w, 17, 5, Draw.c(p.accent(), 0.16f * hv));
			}
			Fx.sweep(g, "side:" + q, x, y, w, 17);
			float push = 2.5f * hv * (1f - on) + 2f * on;
			float is = 11 + 1.5f * Math.max(hv, on);
			Draw.icon(g, q.icon, x + 6 + push - (is - 11) / 2, y + 3 - (is - 11) / 2, is, Draw.c(Theme.mix(Theme.mix(p.muted(), p.light(), hv), 0xFFFFFF, on), 1f));
			int n = count(q);
			String c = n > 0 ? String.valueOf(n) : "";
			Draw.text(g, Draw.fit(tr(q.label), w - 28 - font.width(c)), x + 21 + push, y + 5, Draw.c(Theme.mix(p.muted(), p.text(), Math.max(hv, on)), 1f));
			if (n > 0) {
				Draw.text(g, c, x + w - 5 - font.width(c), y + 5, Draw.c(Theme.mix(p.border(), p.light(), 0.4f + 0.6f * on), 1f));
			}
			zone("side_" + q, x, y, w, 18, false, (mx, my) -> {
				if (page != q) {
					Fx.burst(x + 12, y + 8, 9, "sparkle");
				}
				setPage(q);
			}, null);
		}
		g.disableScissor();
		clipTop = 0;
		clipBottom = height;
		scrollbar(g, winX + sideW - 1, top + 2, bottom - top - 4, sideMax, sideScroll, 0.6f);
	}

	@Override
	void footer(GuiGraphics g) {
		Theme.Palette p = p();
		int y = winY + winH - FOOT;
		Draw.tex(g, Draw.BAND, winX + 8, y, winW - 16, 1, Draw.c(p.accent(), 0.6f));
		String by = tr("Made by") + " " + VoidVisuals.AUTHOR;
		Draw.text(g, by, winX + 11, y + 6, Draw.c(p.muted(), 1f));
		String key = VoidVisualsClient.openKey == null ? "K" : VoidVisualsClient.openKey.getTranslatedKeyMessage().getString();
		int kw = font.width(key) + 10;
		int kx = winX + winW - 9 - kw;
		Draw.gradH(g, kx, y + 3, kw, 13, 4, Draw.c(p.accent(), 0.6f), Draw.c(p.accent2(), 0.45f));
		Draw.line(g, kx, y + 3, kw, 13, 4, Draw.c(p.light(), 0.6f));
		Draw.text(g, key, kx + 5, y + 6, Draw.c(p.text(), 1f));
		String hint = tr(page == Page.DETAIL ? "Esc = back" : "Right click = settings");
		if (kx - font.width(hint) - 10 > winX + 20 + font.width(by)) {
			Draw.text(g, hint, kx - 8 - font.width(hint), y + 6, Draw.c(p.muted(), 0.8f));
		}
	}

	// ----- content -------------------------------------------------------------------------------

	@Override
	void content(GuiGraphics g) {
		int x = winX + sideW + 6;
		int w = winW - sideW - 15;
		int top = winY + HEAD + 5;
		int bottom = winY + winH - FOOT - 2;
		if (page.grid()) {
			boolean move = page == Page.HUD;
			int bw = move ? Math.min(92, w / 3) : 0;
			clipTop = 0;
			clipBottom = height;
			EditBox search = box(g, "search", x, top, w - (move ? bw + 6 : 0), 32, "Search modules ...", "", t -> target = 0);
			if (focusSearch) {
				focusSearch = false;
				setFocused(search);
				search.setFocused(true);
			}
			if (boxText("search").isEmpty() && !search.isFocused()) {
				Draw.icon(g, "search", x + w - (move ? bw + 6 : 0) - 14, top + 3, 10, Draw.c(p().muted(), 0.9f));
			}
			if (move) {
				button(g, "move_hud", x + w - bw, top, bw, 16, "Move HUD", "move", this::openHudEditor);
			}
			top += 21;
		}
		clipTop = top;
		clipBottom = bottom;
		float in = Fx.out(VoidConfig.f("anim.page") <= 0 ? 1f : (Util.getMillis() - pageAt) / 260f * VoidConfig.f("anim.page"));
		float keep = Draw.alpha;
		Draw.alpha = keep * in;
		g.enableScissor(x - 5, top, x + w + 5, bottom);
		int y = top + 3 - Math.round(scroll) + Math.round((1f - in) * 14f);
		int end = switch (page) {
			case HOME -> home(g, x, y, w);
			case VFX -> vfx(g, x, y, w);
			case THEME -> theme(g, x, y, w);
			case BACKGROUND -> background(g, x, y, w);
			case MIXER -> mixer.draw(g, x, y, w);
			case PROFILES -> presets.draw(g, x, y, w);
			case PERFORMANCE -> performance.draw(g, x, y, w);
			case BADGES -> badges.draw(g, x, y, w);
			case ABOUT -> about.draw(g, x, y, w);
			case LINES -> lines(g, x, y, w);
			case NOTIFY -> notifications(g, x, y, w);
			case SETTINGS -> settings(g, x, y, w);
			case DETAIL -> detail(g, x, y, w);
			default -> category(g, x, y, w);
		};
		g.disableScissor();
		Draw.alpha = keep;
		clipTop = 0;
		clipBottom = height;
		scrolled(end - y + 6, top, bottom);
	}

	/** Title, number of active modules and the cards of one category. */
	private int category(GuiGraphics g, int x, int y, int w) {
		List<Module> list = matching();
		if (boxText("search").isBlank()) {
			int on = 0;
			int all = 0;
			for (Module m : list) {
				all++;
				on += !m.isLink() && m.on() ? 1 : 0;
			}
			String n = on + " " + tr("of") + " " + all + " " + tr("active");
			int end = head(g, page.icon, page.label, page.text, x, y, w - font.width(n) - 24);
			float bw = font.width(n) + 14;
			Draw.gradH(g, x + w - bw, y + 4, bw, 15, 7, Draw.c(p().accent(), 0.5f), Draw.c(p().accent2(), 0.35f));
			Draw.text(g, n, x + w - bw + 7, y + 8, Draw.c(p().text(), 1f));
			y = end;
		}
		return grid(g, x, y, w, list);
	}

	private List<Module> matching() {
		String q = boxText("search").trim().toLowerCase(Locale.ROOT);
		List<Module> r = new ArrayList<>();
		for (Module m : Modules.ALL) {
			if (q.isEmpty() ? page == Page.ALL || m.category == page.category : matches(m, q)) {
				r.add(m);
			}
		}
		return r;
	}

	/** Searches names, descriptions and options in English and in the menu language. */
	private static boolean matches(Module m, String q) {
		StringBuilder sb = new StringBuilder();
		for (String s : new String[] {m.name, m.description}) {
			sb.append(s).append('\n').append(tr(s)).append('\n');
		}
		for (Setting s : m.settings) {
			sb.append(s.label).append('\n').append(tr(s.label)).append('\n');
		}
		return sb.toString().toLowerCase(Locale.ROOT).contains(q);
	}

	/** Height of a module card and distance to the next one. */
	private static final int CARD = 33;
	private static final int ROW = 38;

	private int grid(GuiGraphics g, int x, int y, int w, List<Module> list) {
		if (list.isEmpty()) {
			centered(g, "No modules found", x + w / 2f, y + 24, p().muted());
			return y + 44;
		}
		int cols = Math.max(1, Math.min(4, (w + 6) / 136));
		float cw = (w - 6f * (cols - 1)) / cols;
		for (int i = 0; i < list.size(); i++) {
			float cy = y + (i / cols) * ROW;
			if (cy + 44 > clipTop && cy - 10 < clipBottom) {
				moduleCard(g, list.get(i), x + (i % cols) * (cw + 6), cy, cw);
			}
		}
		return y + ((list.size() + cols - 1) / cols) * ROW;
	}

	private void moduleCard(GuiGraphics g, Module m, float x, float y, float w) {
		Theme.Palette p = p();
		boolean on = !m.isLink() && m.on();
		boolean hot = hover(x, y, w, CARD);
		float hv = Fx.hover("m:" + m.id, hot);
		float lit = Fx.to("mo:" + m.id, on ? 1f : 0f, "anim.toggle", 10f);
		float ly = y - 1.2f * hv;
		card(g, x, ly, w, CARD, hv, lit);
		Fx.sweep(g, "m:" + m.id, x, ly, w, CARD);
		// the item lies on a small tile that lights up with the module
		Draw.gradV(g, x + 4, ly + 5.5f, 22, 22, 6, Draw.c(Theme.mix(p.panel2(), p.accent(), 0.16f + 0.5f * lit), 0.9f), Draw.c(Theme.mix(p.panel(), p.accent2(), 0.08f + 0.35f * lit), 0.9f));
		Draw.line(g, x + 4, ly + 5.5f, 22, 22, 6, Draw.c(Theme.mix(p.border(), p.light(), 0.6f * lit + 0.3f * hv), 0.7f));
		g.pose().pushMatrix();
		g.pose().translate(x + 15, ly + 16.5f);
		float grow = 1f + 0.08f * hv;
		g.pose().scale(grow, grow);
		g.renderItem(m.icon, -8, -8);
		g.pose().popMatrix();

		boolean more = !m.settings.isEmpty() || hasExtra(m);
		int right = m.isLink() ? 14 : more ? 38 : 27;
		String name = tr(m.name);
		float room = w - 32 - right;
		// long names get two lines, a word that is wider than the card is drawn smaller instead of being torn apart
		boolean two = font.width(name) * 0.85f > room;
		float k = two ? 0.85f : Math.min(1f, room / Math.max(1, font.width(name)));
		if (two) {
			for (String word : name.split(" ")) {
				k = Math.min(k, room / font.width(word));
			}
		}
		int color = Draw.c(Theme.mix(Theme.mix(p.muted(), p.text(), 0.6f), p.text(), Math.max(hv, lit)), 1f);
		if (two) {
			var lines = font.split(Component.literal(name), Math.round(room / k + 0.5f));
			int n = Math.min(2, lines.size());
			if ((color >>> 24) >= 8) {
				g.pose().pushMatrix();
				g.pose().translate(Math.round(x) + 30, Math.round(ly + (CARD - 9.5f * n * k) / 2f) + 1);
				g.pose().scale(k, k);
				for (int i = 0; i < n; i++) {
					g.drawString(font, lines.get(i), 0, Math.round(i * 9.5f), color, true);
				}
				g.pose().popMatrix();
			}
		} else {
			String text = tr(m.description);
			float q = 0.68f;
			Draw.text(g, name, Math.round(x) + 30, Math.round(ly) + 8 + (1 - k) * 4, k, color);
			Draw.text(g, Draw.fit(text, (int) (room / q)), Math.round(x) + 30, Math.round(ly) + 19, q, Draw.c(Theme.mix(p.muted(), p.light(), 0.4f * lit), 0.95f));
		}
		if (hot) {
			g.setTooltipForNextFrame(font, font.split(Component.literal(tr(m.description)), 190), mouseX, mouseY);
		}
		if (m.isLink()) {
			Draw.icon(g, "right", x + w - 14 + hv, ly + CARD / 2f - 5, 10, Draw.c(Theme.mix(p.muted(), p.text(), hv), 1f));
			zone("m_" + m.id, x, y, w, CARD, false, (mx, my) -> open(m), (mx, my) -> open(m));
			return;
		}
		float tx = x + w - (more ? 38 : 27);
		switchShape(g, m.id, tx, ly + CARD / 2f - 6, on);
		zone("m_" + m.id, x, y, w, CARD, false, (mx, my) -> flip(m, tx + 16, y + 16), more ? (mx, my) -> open(m) : null);
		if (more) {
			float ah = Fx.hover("ma:" + m.id, hover(x + w - 15, y, 15, CARD));
			Draw.icon(g, "right", x + w - 14 + ah, ly + CARD / 2f - 5, 10, Draw.c(Theme.mix(p.muted(), p.light(), Math.max(ah, hv * 0.5f)), 1f));
			zone("more_" + m.id, x + w - 15, y, 15, CARD, false, (mx, my) -> open(m), (mx, my) -> open(m));
		}
	}

	private static boolean hasExtra(Module m) {
		return m.id.equals("item_guard") || m.id.equals("waypoints") || m.id.equals("calculator") || m.id.equals("custom_bg");
	}

	// ----- home ----------------------------------------------------------------------------------

	private int home(GuiGraphics g, int x, int y, int w) {
		Theme.Palette p = p();
		int left = 0;
		int viewH = winH - HEAD - FOOT - 14;
		if (minecraft.player != null && w >= 260) {
			left = Math.min(130, w / 3);
			int h = Math.min(viewH, 250);
			card(g, x, y, left, h, 0f, 0.4f);
			Draw.orb(g, x + left / 2f, y + h * 0.55f, left * 0.75f, Draw.c(p.accent(), 0.45f * Fx.pulse(0)));
			for (int i = 0; i < 3; i++) {
				float r = left * (0.26f + 0.05f * i);
				Draw.tex(g, Draw.RING, x + left / 2f - r, y + h - 32 - r * 0.28f, r * 2, r * 0.56f, Draw.c(Theme.mix(p.accent(), p.accent2(), i / 2f), 0.45f - 0.12f * i));
			}
			int size = Math.max(20, Math.min((h - 54) / 2, left / 2 + 6));
			int feet = y + h - 32 - Math.round(Fx.floating(0) * 1.5f);
			if (openAmount() >= 1f) {
				InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 2, Math.max(clipTop, y + 4), x + left - 2, Math.min(clipBottom, feet + 8), size, 0.0625f, mouseX, mouseY, minecraft.player);
			}
			String me = minecraft.player.getName().getString();
			Badge badge = Badges.of(minecraft.player.getUUID(), me);
			float half = font.width(me) / 2f;
			if (badge != null) {
				Badges.draw(g, badge, x + left / 2f - half - 2, y + h - 12.5f, 13, 1f);
			}
			centered(g, me, x + left / 2f + (badge == null ? 0 : 7), y + h - 16, p.text());
			left += 8;
		}
		int rx = x + left;
		int rw = w - left;
		flowing(g, "VOID VISUALS", rx + 2, y + 3, 1.5f);
		String hello = tr("Welcome back") + ", " + minecraft.getUser().getName();
		Draw.text(g, hello, rx + 2, y + 19, Draw.c(p.muted(), 1f));
		int yy = y + 33;

		// four numbers
		VoidConfig cfg = VoidConfig.get();
		int columns = rw >= 300 ? 4 : 2;
		float sw = (rw - 5f * (columns - 1)) / columns;
		int fps = minecraft.getFps();
		Object[][] stats = {{"gauge", "FPS", String.valueOf(fps), PerformancePage.rate(fps)}, {"grid", "Modules active", Modules.activeCount() + " / " + Modules.count(null), p.accent()},
			{"user", "Preset", cfg.activeProfile.isEmpty() ? tr("No preset") : cfg.activeProfile, 0xC4A1FF}, {"clock", "Playtime", PlayTime.format(cfg.playedSeconds), 0x7DD3FC}};
		for (int i = 0; i < stats.length; i++) {
			Object[] t = stats[i];
			stat(g, rx + (i % columns) * (sw + 5), yy + i / columns * 32, sw, 27, (String) t[0], (String) t[1], (String) t[2], (int) t[3]);
		}
		yy += (stats.length + columns - 1) / columns * 32 + 2;

		Object[][] tiles = {{"grid", "Modules", Page.ALL}, {"hanger", "Cosmetics", Page.COSMETICS}, {"sparkles", "Effects", Page.VFX}, {"badge", "Badges", Page.BADGES}, {"user", "Presets", Page.PROFILES}, {"move", "HUD", null}, {"palette", "Themes", Page.THEME}, {"gear", "Setup", Page.SETTINGS}};
		int across = rw >= 380 ? 8 : 4;
		float tw = (rw - 5f * (across - 1)) / across;
		for (int i = 0; i < tiles.length; i++) {
			Object[] t = tiles[i];
			float tx = rx + (i % across) * (tw + 5);
			float ty = yy + i / across * 43;
			String id = "tile_" + t[0];
			float hv = Fx.hover(id, hover(tx, ty, tw, 38));
			card(g, tx, ty - hv * 1.5f, tw, 38, hv, 0.5f);
			Fx.sweep(g, id, tx, ty, tw, 38);
			float is = 15 + 2 * hv;
			Draw.icon(g, (String) t[0], tx + (tw - is) / 2, ty + 5 - hv * 1.5f - (is - 15) / 2, is, Draw.c(Theme.mix(p.light(), 0xFFFFFF, hv), 1f));
			centeredFit(g, (String) t[1], tx + tw / 2, ty + 25 - hv * 1.5f, tw - 5, p.text());
			zone(id, tx, ty, tw, 38, false, (mx, my) -> {
				Fx.burst((float) mx, (float) my, 8, "sparkle");
				if (t[2] == null) {
					openHudEditor();
				} else {
					setPage((Page) t[2]);
				}
			}, null);
		}
		yy += (tiles.length + across - 1) / across * 43 + 3;

		// frame rate and news side by side
		float half = (rw - 6) / 2f;
		float[] line = PerfStats.history();
		float max = 60;
		for (float v : line) {
			max = Math.max(max, v * 1.1f);
		}
		graph(g, rx, yy, half, 44, line, max, p.accent(), p.accent2());
		Draw.text(g, tr("Frame rate"), rx + 6, yy + 5, 0.8f, Draw.c(p.muted(), 1f));
		zone("dash_perf", rx, yy, half, 44, false, (mx, my) -> setPage(Page.PERFORMANCE), null);
		boolean fresh = Updates.state() == Updates.State.NEW;
		float nx = rx + half + 6;
		card(g, nx, yy, half, 44, Fx.hover("dash_news", hover(nx, yy, half, 44)), fresh ? 1f : 0.3f);
		Draw.icon(g, fresh ? "bell" : "info", nx + 6, yy + 6, 11, Draw.c(fresh ? 0xFDE68A : p.light(), 1f));
		Draw.text(g, Draw.fit(fresh ? tr("New version available") + ": " + Updates.info().latest() : tr("New in") + " " + VoidVisuals.VERSION, (int) half - 28), nx + 21, yy + 8, Draw.c(p.text(), 1f));
		var history = Updates.history();
		if (!history.isEmpty()) {
			var lines = font.split(Component.literal(String.join("  \u2022  ", history.get(0).lines())), Math.round((half - 14) / 0.72f));
			for (int i = 0; i < Math.min(2, lines.size()); i++) {
				int c = Draw.c(p.muted(), 1f);
				if ((c >>> 24) >= 8) {
					g.pose().pushMatrix();
					g.pose().translate(nx + 7, yy + 22 + i * 9);
					g.pose().scale(0.72f, 0.72f);
					g.drawString(font, lines.get(i), 0, 0, c, true);
					g.pose().popMatrix();
				}
			}
		}
		zone("dash_news", nx, yy, half, 44, false, (mx, my) -> setPage(Page.ABOUT), null);
		yy += 51;

		List<Module> recent = new ArrayList<>();
		for (String id : cfg.recent) {
			recent.add(Modules.get(id));
		}
		boolean first = recent.isEmpty();
		if (first) {
			for (String id : new String[] {"floor_items", "aura_purple", "keystrokes", "custom_crosshair"}) {
				recent.add(Modules.get(id));
			}
		}
		yy = section(g, first ? "Good to start with" : "Recently used", rx, yy, rw);
		return Math.max(yy, y + Math.min(viewH, 250) - 200) + (grid(g, rx, yy, rw, recent) - yy);
	}

	// ----- one module ----------------------------------------------------------------------------

	private int titleBar(GuiGraphics g, String title, ItemStack icon, String description, int x, int y, int w) {
		iconButton(g, "back", x, y, 18, "back", false, () -> setPage(before));
		if (icon != null) {
			g.renderItem(icon, x + 23, y + 1);
		}
		Draw.text(g, title, x + 43, y + 2, 1.2f, Draw.c(p().text(), 1f));
		return y + 22 + para(g, description, x + 4, y + 22, w - 8, p().muted()) + 5;
	}

	private int detail(GuiGraphics g, int x, int y, int fullW) {
		Module m = detail;
		if (m == null) {
			return y;
		}
		int w = Math.min(fullW, 480);
		if (!m.isLink()) {
			switchShape(g, m.id, x + w - 26, y + 3, m.on());
			zone("onoff", x + w - 32, y, 32, 18, false, (mx, my) -> flip(m, x + w - 10, y + 9), null);
		}
		int yy = titleBar(g, tr(m.name), m.icon, m.description, x, y, w);
		yy = preview(g, m, x, yy, w);
		if (!m.settings.isEmpty()) {
			yy = section(g, "Settings", x, yy, w);
			yy = options(g, m, x, yy, w) + 4;
		}
		yy = extra(g, m, x, yy, w);
		if (!m.settings.isEmpty()) {
			button(g, "reset_module", x, yy, 130, 16, "Reset this module", "reset", () -> {
				VoidConfig.resetGroup(m);
				for (Setting s : m.settings) {
					if (s.type == Setting.Type.TEXT) {
						setBox(s.id, s.defText);
					}
				}
				changed();
				saveNow();
			});
			yy += 22;
		}
		return yy;
	}

	/** All options of a module, options that have no effect right now are left out. */
	int options(GuiGraphics g, Module m, int x, int y, int w) {
		for (Setting s : m.settings) {
			if (useful(m, s)) {
				y += setting(g, s, x, y, w);
			}
		}
		return y;
	}

	private static boolean useful(Module m, Setting s) {
		return switch (s.id) {
			case "theme.c1" -> VoidConfig.i("theme.mode") == 1 || VoidConfig.i("theme.mode") == 2;
			case "theme.c2" -> VoidConfig.i("theme.mode") == 2;
			case "backdrop.top", "backdrop.bottom" -> VoidConfig.i("backdrop.bg") == 1;
			case "world_time.time" -> VoidConfig.i("world_time.preset") == 5;
			case "block_outline.color" -> !VoidConfig.flag("block_outline.rainbow");
			default -> {
				if (m.vfxGroup != null && (s.key.equals("c1") || s.key.equals("c2") || s.key.equals("c3"))) {
					int mode = VoidConfig.i(m.id + ".mode");
					yield mode == 4 || mode == 2 && !s.key.equals("c3") || mode == 1 && s.key.equals("c1");
				}
				if (m.id.equals("keystrokes") && (s.key.equals("color") || s.key.startsWith("c_"))) {
					yield VoidConfig.i("keystrokes.colors") == (s.key.equals("color") ? 1 : 2);
				}
				yield true;
			}
		};
	}

	private void stage(GuiGraphics g, int x, int y, int w, int h) {
		Theme.Palette p = p();
		Draw.gradV(g, x, y, w, h, 5, Draw.c(p.top(), 0.92f), Draw.c(Theme.mix(p.bottom(), p.panel(), 0.35f), 0.92f));
		Draw.orb(g, x + w / 2f, y + h * 0.6f, Math.min(w, h) * 0.9f, Draw.c(p.accent(), 0.16f));
		Draw.line(g, x, y, w, h, 5, Draw.c(p.border(), 0.9f));
	}

	private int preview(GuiGraphics g, Module m, int x, int y, int w) {
		boolean particles = m.vfxGroup != null && !m.vfxGroup.equals("Glow");
		if (m.id.equals("keystrokes")) {
			stage(g, x, y, w, 96);
			de.voidvisuals.client.hud.Keystrokes.preview(g, minecraft, x + w / 2f, y + 48, 86);
			Draw.text(g, tr("Preview"), x + 7, y + 6, Draw.c(p().muted(), 0.9f));
			return y + 103;
		}
		if (!particles && !m.id.equals("custom_crosshair") && !m.id.equals("floor_items")) {
			return y;
		}
		int h = 78;
		stage(g, x, y, w, h);
		if (particles) {
			VfxPreview.draw(g, m.id, x + 2, y + 2, w - 4, h - 4, 40);
		} else if (m.id.equals("custom_crosshair")) {
			Draw.round(g, x + 1, y + 1, w - 2, h - 2, 5, Draw.c(0x8898A8, 0.35f));
			Crosshair.draw(g, x + w / 2, y + h / 2, 0f);
		} else {
			float k = 1.25f * VoidConfig.f("floor_items.scale");
			g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
			for (int i = 0; i < previewItems.length; i++) {
				float px = x + w * (i + 1) / 4f;
				float py = y + h - 9 + 2f * Fx.floating(i);
				Draw.orb(g, px, y + h - 8, 16 * k, Draw.c(p().accent(), 0.4f));
				g.pose().pushMatrix();
				g.pose().translate(px, py);
				g.pose().scale(k, k);
				g.renderItem(previewItems[i], -8, -16);
				g.pose().popMatrix();
			}
			g.disableScissor();
		}
		Draw.text(g, tr("Preview"), x + 7, y + 6, Draw.c(p().muted(), 0.9f));
		return y + h + 7;
	}

	private int extra(GuiGraphics g, Module m, int x, int y, int w) {
		VoidConfig cfg = VoidConfig.get();
		switch (m.id) {
			case "calculator" -> {
				y = section(g, "Calculation", x, y, w);
				box(g, "calc", x + 4, y, w - 8, 80, "27*64+12", "", t -> { });
				boolean example = boxText("calc").isBlank();
				String r = Calculator.solve(example ? "27*64+12" : boxText("calc"));
				y += 24;
				Draw.text(g, "= " + (r == null ? "-" : r), x + 8, y, 1.6f, Draw.c(r == null || example ? Theme.mix(p().muted(), p().panel(), 0.3f) : p().light(), 1f));
				String st = Calculator.stacks(r);
				y += 18;
				if (!st.isEmpty()) {
					text(g, tr("In stacks") + ": " + st, x + 8, y, p().text());
				}
				y += 14;
				y += para(g, "Allowed: + - * / ^ ( ) and %. x also means times.", x + 8, y, w - 12, p().muted()) + 6;
			}
			case "item_guard" -> {
				ItemStack held = minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getMainHandItem();
				y = section(g, "Protected items", x, y, w);
				boolean can = !held.isEmpty() && !cfg.guarded.contains(Tweaks.itemId(held));
				button(g, "guard_add", x + 4, y, Math.min(230, w - 8), 16, held.isEmpty() ? tr("Hold an item to add it") : tr("Protect") + ": " + held.getHoverName().getString(), "plus", () -> {
					if (can) {
						cfg.guarded.add(Tweaks.itemId(held));
						cfg.set("item_guard", true);
						changed();
						saveNow();
					}
				});
				y += 22;
				for (String id : new ArrayList<>(cfg.guarded)) {
					Identifier key = Identifier.tryParse(id);
					ItemStack s = key == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(key));
					card(g, x + 4, y, w - 8, 20, 0, 0.3f);
					if (!s.isEmpty()) {
						g.renderItem(s, x + 8, y + 2);
					}
					Draw.text(g, Draw.fit(s.isEmpty() ? id : s.getHoverName().getString(), w - 60), x + 29, y + 6, Draw.c(p().text(), 1f));
					iconButton(g, "guard_del_" + id, x + w - 23, y + 2, 16, "trash", false, () -> {
						cfg.guarded.remove(id);
						changed();
						saveNow();
					});
					y += 23;
				}
				y += 4;
			}
			case "waypoints" -> {
				y = section(g, "Places in this world", x, y, w);
				if (minecraft.player == null) {
					y += para(g, "Join a world first.", x + 4, y, w, p().muted()) + 6;
					break;
				}
				box(g, "wp", x + 4, y, w - 104, 24, "Name", "", t -> { });
				button(g, "wp_add", x + w - 94, y, 90, 16, "Add here", "plus", () -> {
					Waypoints.add(minecraft, boxText("wp"));
					setBox("wp", "");
					Fx.burst(x + w - 50, clipTop + 30, 10, "star");
				});
				y += 22;
				for (VoidConfig.Waypoint q : Waypoints.here(minecraft)) {
					String id = "wp_" + System.identityHashCode(q);
					card(g, x + 4, y, w - 8, 20, 0, q.visible ? 0.4f : 0f);
					Draw.round(g, x + 9, y + 5, 10, 10, 3, Draw.c(q.color, 1f));
					Draw.line(g, x + 9, y + 5, 10, 10, 3, Draw.c(0xFFFFFF, 0.6f));
					zone(id + "_c", x + 6, y + 2, 16, 16, false, (mx, my) -> picker = new ColorPicker(this, q.name, q.color, c -> {
						q.color = c;
						changed();
					}), null);
					String pos = cfg.isOn("streamer") ? "" : "  " + q.x + " / " + q.y + " / " + q.z;
					Draw.text(g, Draw.fit(q.name + pos, w - 90), x + 24, y + 6, Draw.c(p().text(), 1f));
					switchShape(g, id, x + w - 50, y + 4, q.visible);
					zone(id + "_v", x + w - 52, y + 2, 26, 16, false, (mx, my) -> {
						q.visible = !q.visible;
						changed();
						saveNow();
					}, null);
					iconButton(g, id + "_d", x + w - 23, y + 2, 16, "trash", false, () -> {
						cfg.waypoints.remove(q);
						changed();
						saveNow();
					});
					y += 23;
				}
				y += 4;
			}
			case "custom_bg" -> {
				button(g, "to_bg", x, y, 170, 16, "Open the Background Studio", "palette", () -> setPage(Page.BACKGROUND));
				y += 24;
			}
			default -> {
			}
		}
		return y;
	}

	// ----- VFX studio ----------------------------------------------------------------------------

	private int vfx(GuiGraphics g, int x, int y, int w) {
		y = head(g, "sparkles", "VFX Studio", Page.VFX.text, x, y, w);
		y += para(g, "Every effect is only visible on your screen. Click an effect to change shape, colors, amount, speed, size, glow and opacity.", x + 2, y, w - 6, p().muted()) + 5;
		int cols = Math.max(1, Math.min(4, (w + 6) / 130));
		float cw = (w - 6f * (cols - 1)) / cols;
		for (String group : Modules.VFX_GROUPS) {
			List<Module> list = new ArrayList<>();
			for (Module m : Modules.ALL) {
				if (group.equals(m.vfxGroup)) {
					list.add(m);
				}
			}
			y = section(g, group.equals("Sky") ? "Sky effects" : group, x, y, w);
			if (group.equals("Glow")) {
				y = grid(g, x, y, w, list) + 4;
				continue;
			}
			for (int i = 0; i < list.size(); i++) {
				float cy = y + (i / cols) * 62;
				if (cy + 70 > clipTop && cy - 10 < clipBottom) {
					effectCard(g, list.get(i), x + (i % cols) * (cw + 6), cy, cw);
				}
			}
			y += ((list.size() + cols - 1) / cols) * 62 + 4;
		}
		return y;
	}

	private void effectCard(GuiGraphics g, Module m, float x, float y, float w) {
		Theme.Palette p = p();
		boolean on = m.on();
		float hv = Fx.hover("e:" + m.id, hover(x, y, w, 57));
		float lit = Fx.to("mo:" + m.id, on ? 1f : 0f, "anim.toggle", 10f);
		float ly = y - 1.2f * hv;
		card(g, x, ly, w, 57, hv, lit);
		Draw.round(g, x + 3, ly + 3, w - 6, 34, 4, Draw.c(p.top(), 0.75f));
		Draw.orb(g, x + w / 2, ly + 22, 26, Draw.c(p.accent(), 0.12f + 0.14f * lit));
		VfxPreview.draw(g, m.id, x + 4, ly + 4, w - 8, 32, 16);
		Fx.sweep(g, "e:" + m.id, x, ly, w, 57);
		Draw.text(g, Draw.fit(tr(m.name), (int) w - 38), x + 7, ly + 43, Draw.c(Theme.mix(p.muted(), p.text(), 0.6f + 0.4f * lit), 1f));
		switchShape(g, m.id, x + w - 27, ly + 41, on);
		zone("e_" + m.id, x, y, w, 57, false, (mx, my) -> open(m), (mx, my) -> open(m));
		zone("et_" + m.id, x + w - 32, y + 37, 32, 20, false, (mx, my) -> flip(m, x + w - 12, y + 47), null);
	}

	// ----- themes --------------------------------------------------------------------------------

	private int theme(GuiGraphics g, int x, int y, int w) {
		VoidConfig cfg = VoidConfig.get();
		y = head(g, "palette", "Theme Studio", Page.THEME.text, x, y, w);
		y = section(g, "Themes", x, y, w);
		int cols = Math.max(2, Math.min(5, (w + 6) / 98));
		float cw = (w - 6f * (cols - 1)) / cols;
		for (int i = 0; i < Theme.ALL.size(); i++) {
			Theme.Palette q = Theme.ALL.get(i);
			float cx = x + (i % cols) * (cw + 6);
			float cy = y + (i / cols) * 50;
			boolean sel = q.id().equals(cfg.theme);
			float hv = Fx.hover("th:" + i, hover(cx, cy, cw, 45));
			float on = Fx.to("tho:" + i, sel ? 1f : 0f, "anim.toggle", 10f);
			Draw.glow(g, cx, cy, cw, 45, 8, Draw.c(q.accent(), 0.25f + 0.35f * Math.max(hv, on)));
			Draw.gradV(g, cx, cy, cw, 45, 5, Draw.c(q.top(), 1f), Draw.c(q.bottom(), 1f));
			Draw.orb(g, cx + cw * 0.75f, cy + 12, 20, Draw.c(q.accent2(), 0.4f));
			Draw.orb(g, cx + cw * 0.25f, cy + 28, 24, Draw.c(q.accent(), 0.45f));
			// tiny picture of the menu
			Draw.round(g, cx + 7, cy + 6, cw - 14, 22, 3, Draw.c(q.panel(), 0.9f));
			Draw.gradH(g, cx + 10, cy + 9, 14, 5, 2, Draw.c(q.accent(), 1f), Draw.c(q.accent2(), 1f));
			for (int k = 0; k < 2; k++) {
				Draw.round(g, cx + 10, cy + 16 + k * 5, 14, 3, 1, Draw.c(q.muted(), 0.6f));
				Draw.round(g, cx + 28, cy + 9 + k * 9, cw - 40, 7, 2, Draw.c(q.panel2(), 1f));
				Draw.gradH(g, cx + cw - 21, cy + 11 + k * 9, 6, 3, 1, Draw.c(q.accent(), 1f), Draw.c(q.accent2(), 1f));
			}
			Draw.line(g, cx, cy, cw, 45, 5, Draw.c(Theme.mix(q.border(), sel ? 0xFFFFFF : q.light(), Math.max(hv, on)), 1f));
			String name = Draw.fit(q.name(), (int) cw - 8);
			Draw.text(g, name, (float) Math.floor(cx + (cw - font.width(name)) / 2), cy + 33, Draw.c(0xFFFFFF, 1f));
			Fx.sweep(g, "th:" + i, cx, cy, cw, 45);
			zone("theme_" + q.id(), cx, cy, cw, 45, false, (mx, my) -> {
				cfg.theme = q.id();
				Theme.refresh();
				Fx.burst((float) mx, (float) my, 18, "sparkle");
				changed();
				saveNow();
			}, null);
		}
		y += ((Theme.ALL.size() + cols - 1) / cols) * 50 + 4;
		y = section(g, "Color engine", x, y, w);
		y = options(g, Modules.GROUPS.get("theme"), x, y, Math.min(w, 480)) + 4;
		button(g, "to_background", x, y, 170, 16, "Open the Background Studio", "logo", () -> setPage(Page.BACKGROUND));
		return y + 24;
	}

	private int background(GuiGraphics g, int x, int y, int fullW) {
		VoidConfig cfg = VoidConfig.get();
		int w = Math.min(fullW, 480);
		y = head(g, "image", "Background", Page.BACKGROUND.text, x, y, w);
		int h = 84;
		int cy0 = Math.max(clipTop, y);
		int cy1 = Math.min(clipBottom, y + h);
		if (cy1 > cy0) {
			Backdrop.draw(g, x, y, w, h, Draw.alpha);
		}
		Draw.line(g, x - 1, y - 1, w + 2, h + 2, 2, Draw.c(p().accent(), 1f));
		y += h + 7;
		toggleRow(g, "bg_everywhere", x, y, w, "Use in every menu of the game", cfg.isOn("custom_bg"), () -> cfg.set("custom_bg", !cfg.isOn("custom_bg")));
		y += 22;

		y = section(g, "My backgrounds", x, y, w);
		box(g, "bgname", x + 2, y, w - 104, 24, "Name", "", t -> { });
		button(g, "bg_save", x + w - 96, y, 94, 16, "Save", "plus", () -> {
			String n = boxText("bgname").trim();
			if (n.isEmpty()) {
				say("Enter a name first", true);
				return;
			}
			Map<String, Double> v = new LinkedHashMap<>();
			for (Setting s : Modules.GROUPS.get("backdrop").settings) {
				v.put(s.id, VoidConfig.num(s.id));
			}
			cfg.backgrounds.put(n, v);
			setBox("bgname", "");
			say(tr("Saved") + ": " + n, false);
			changed();
			saveNow();
		});
		y += 20;
		y = statusLine(g, x, y);
		for (String n : new ArrayList<>(cfg.backgrounds.keySet())) {
			button(g, "bgl_" + n, x + 2, y, w - 26, 16, n, null, () -> {
				for (Map.Entry<String, Double> e : cfg.backgrounds.get(n).entrySet()) {
					if (Modules.SETTINGS.containsKey(e.getKey()) && e.getValue() != null) {
						VoidConfig.put(e.getKey(), e.getValue());
					}
				}
				Fx.burst(x + w / 2f, clipTop + 40, 20, "sparkle");
				changed();
				saveNow();
			});
			iconButton(g, "bgd_" + n, x + w - 20, y, 16, "trash", false, () -> {
				cfg.backgrounds.remove(n);
				changed();
				saveNow();
			});
			y += 20;
		}
		y = section(g, "Look", x, y + 4, w);
		y = options(g, Modules.GROUPS.get("backdrop"), x, y, w) + 4;
		button(g, "bg_reset", x, y, 130, 16, "Reset background", "reset", () -> {
			VoidConfig.resetGroup(Modules.GROUPS.get("backdrop"));
			changed();
			saveNow();
		});
		return y + 24;
	}

	// ----- lines and notifications ---------------------------------------------------------------

	private int lines(GuiGraphics g, int x, int y, int fullW) {
		int w = Math.min(fullW, 480);
		y = head(g, "line", "Line System", Page.LINES.text, x, y, w);
		int h = 70;
		stage(g, x, y, w, h);
		linePreview(g, x, y, w, h);
		Draw.text(g, tr("Preview"), x + 7, y + 6, Draw.c(p().muted(), 0.9f));
		y += h + 7;
		y += para(g, "These options count for the block outline, hitboxes, waypoints, item marks, lightning, rings, circles and line trails.", x + 4, y, w - 8, p().muted()) + 5;
		y = options(g, Modules.GROUPS.get("lines"), x, y, w) + 4;
		y = section(g, "Modules with lines", x, y, w);
		List<Module> list = new ArrayList<>();
		for (String id : new String[] {"block_outline", "hitboxes", "line_trail", "energy_rings", "anim_circles", "hit_rings", "aura_lightning", "lightning_trail", "portal_fx", "waypoints", "item_highlight"}) {
			list.add(Modules.get(id));
		}
		y = grid(g, x, y, w, list);
		button(g, "lines_reset", x, y + 2, 130, 16, "Reset", "reset", () -> {
			VoidConfig.resetGroup(Modules.GROUPS.get("lines"));
			changed();
			saveNow();
		});
		return y + 26;
	}

	/** The same rules as in the world: width, light and movement. */
	private void linePreview(GuiGraphics g, int x, int y, int w, int h) {
		int anim = VoidConfig.flag("lines.fast") ? 0 : VoidConfig.i("lines.anim");
		float t = Fx.time() * VoidConfig.f("lines.speed");
		float glow = VoidConfig.flag("lines.fast") ? 0f : VoidConfig.f("lines.glow");
		float a = VoidConfig.f("lines.opacity") * (anim == 1 ? 0.62f + 0.38f * (float) Math.sin(t * 4) : 1f);
		int n = 48;
		float ox = 0;
		float oy = 0;
		for (int i = 0; i <= n; i++) {
			float u = i / (float) n;
			float px = x + 14 + (w - 28) * u;
			float py = y + h / 2f + (float) Math.sin(u * 9 + 0.6f) * h * 0.24f;
			if (i > 0) {
				float k = 0.5f + 0.5f * (float) Math.sin(i * 0.5f - t * 5);
				boolean gap = anim == 3 && Math.floorMod((int) Math.floor(i - t * 6), 5) >= 3;
				if (!gap) {
					int c = Theme.mix(p().accent(), p().accent2(), u);
					float al = a * (anim == 2 ? 0.45f + 0.55f * k * k : 1f);
					float width = 2.2f * VoidConfig.f("lines.width");
					if (glow > 0.03f) {
						Draw.segment(g, ox, oy, px, py, width * 4.5f, Draw.c(c, 0.3f * glow * al));
					}
					Draw.segment(g, ox, oy, px, py, width, Draw.c(anim == 2 ? Theme.mix(c, 0xFFFFFF, 0.45f * k * k) : c, al));
				}
			}
			ox = px;
			oy = py;
		}
	}

	private int notifications(GuiGraphics g, int x, int y, int fullW) {
		int w = Math.min(fullW, 480);
		y = head(g, "bell", "Notifications", Page.NOTIFY.text, x, y, w);
		y = options(g, Modules.GROUPS.get("notify"), x, y, w) + 4;
		button(g, "notify_test", x, y, 150, 17, "Show an example", "bell", () -> Notify.push(Notify.Kind.UPDATE, "Example", "This is how a notification looks"));
		return y + 26;
	}

	// ----- settings ------------------------------------------------------------------------------

	private int settings(GuiGraphics g, int x, int y, int fullW) {
		VoidConfig cfg = VoidConfig.get();
		int w = Math.min(fullW, 480);
		y = head(g, "gear", "Settings", Page.SETTINGS.text, x, y, w);
		y = section(g, "Language", x, y, w);
		y += 2 + choice(g, "language", x, y, w, "Menu language", new String[] {"English", "Deutsch"}, cfg.german() ? 1 : 0, i -> cfg.language = i == 1 ? "de" : "en");
		y = section(g, "Pages", x, y + 4, w);
		float bw = (w - 6) / 2f;
		button(g, "set_perf", x, y, bw, 17, "Performance Center", "gauge", () -> setPage(Page.PERFORMANCE));
		button(g, "set_notify", x + bw + 6, y, bw, 17, "Notifications", "bell", () -> setPage(Page.NOTIFY));
		y += 21;
		button(g, "set_lines", x, y, bw, 17, "Line System", "line", () -> setPage(Page.LINES));
		button(g, "set_hud", x + bw + 6, y, bw, 17, "Move HUD", "move", this::openHudEditor);
		y = section(g, "Fonts for the HUD", x, y + 25, w);
		y += para(g, "Drop a .ttf file onto this page to add an own font. You choose fonts in the HUD editor with a right click on an element.", x + 6, y, w - 10, p().muted()) + 4;
		button(g, "set_fonts", x, y, bw, 17, "Open font folder", "folder", () -> folder(Fonts.dir()));
		button(g, "set_fontscan", x + bw + 6, y, bw, 17, tr("Read fonts again") + " (" + Fonts.all().size() + ")", "reset", () -> {
			if (!Fonts.scan().isEmpty()) {
				Notify.error("This font can not be used");
			}
		});
		y = section(g, "Animations", x, y + 25, w);
		y += para(g, "Each animation has its own speed. x0 switches it off.", x + 6, y, w - 10, p().muted()) + 3;
		y = options(g, Modules.GROUPS.get("anim"), x, y, w);
		y = section(g, "More", x, y + 6, w);
		button(g, "set_reload", x, y, w, 17, "Reload resources", "reset", () -> {
			saveNow();
			minecraft.reloadResourcePacks();
		});
		y += 22;
		button(g, "reset_all", x, y, w, 17, confirm.equals("reset") ? "Click again: reset everything" : "Reset all settings", "trash", () -> {
			if (confirm.equals("reset")) {
				VoidConfig.reset();
				Theme.refresh();
				drafts.clear();
				rebuildWidgets();
				confirm = "";
				Notify.push(Notify.Kind.SAVED, "Settings reset", "The old state is in the backups");
			} else {
				confirm = "reset";
			}
		});
		y += 21;
		text(g, tr("Settings file") + ": config/voidvisuals.json", x + 6, y, p().muted());
		return y + 18;
	}

	// ----- cursor trail and input ----------------------------------------------------------------

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (picker != null) {
			return true;
		}
		if (sideMax > 0 && x >= winX && x < winX + sideW) {
			sideTarget = Math.max(0, Math.min(sideMax, sideTarget - (float) scrollY * 19f));
			return true;
		}
		target = Math.max(0, Math.min(maxScroll, target - (float) scrollY * 26f));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
			if (picker != null) {
				picker.close();
				return true;
			}
			if (page == Page.DETAIL) {
				setPage(before);
				return true;
			}
			if (page.group < 0) {
				setPage(Page.SETTINGS);
				return true;
			}
		}
		boolean typing = getFocused() instanceof EditBox;
		if (!typing && VoidVisualsClient.openKey != null && VoidVisualsClient.openKey.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}
}
