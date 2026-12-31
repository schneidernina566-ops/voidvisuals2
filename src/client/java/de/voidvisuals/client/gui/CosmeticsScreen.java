package de.voidvisuals.client.gui;

import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.Modules;
import de.voidvisuals.client.Setting;
import de.voidvisuals.client.Notify;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.badges.Badge;
import de.voidvisuals.client.badges.Badges;
import de.voidvisuals.client.VoidVisualsClient;
import de.voidvisuals.client.cosmetics.Cards;
import de.voidvisuals.client.cosmetics.Catalog;
import de.voidvisuals.client.cosmetics.Cosmetic;
import de.voidvisuals.client.cosmetics.Creations;
import de.voidvisuals.client.cosmetics.Doll;
import de.voidvisuals.client.cosmetics.Importer;
import de.voidvisuals.client.cosmetics.ModelData;
import de.voidvisuals.client.cosmetics.Opt;
import de.voidvisuals.client.cosmetics.Options;
import de.voidvisuals.client.cosmetics.Outfit;
import de.voidvisuals.client.cosmetics.Slot;
import de.voidvisuals.client.cosmetics.Wardrobe;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

/** Cosmetics Studio: wardrobe with 3D cards, turnable player, outfits, creator, import and settings. */
public final class CosmeticsScreen extends Window {
	enum Page {
		BACK("Void Visuals", "back", null), ALL("All", "grid", null), FAVORITES("Favorites", "heart", null), CAPE(Slot.CAPE), HAT(Slot.HAT), WINGS(Slot.WINGS), BACKS(Slot.BACK), PET(Slot.PET), HEAD(Slot.HEAD),
		MASK(Slot.MASK), BANDANA(Slot.BANDANA), TRAIL(Slot.TRAIL), AURA(Slot.AURA), ANIMATED("Animated Cosmetics", "film", null), NEW("New in 2.2", "sparkles", null), CUSTOM("Custom Cosmetics", "logo", null),
		BADGES("Badges", "badge", null), OUTFITS("Outfits", "hanger", null), CREATOR("Cosmetic Creator", "brush", null), IMPORT("Import", "folder", null), SETTINGS("Settings", "gear", null), ITEM("", "", null);

		final String label;
		final String icon;
		final Slot slot;

		Page(String label, String icon, Slot slot) {
			this.label = label;
			this.icon = icon;
			this.slot = slot;
		}

		Page(Slot slot) {
			this(slot.title, slot.icon, slot);
		}

		boolean grid() {
			return slot != null || this == ALL || this == FAVORITES || this == ANIMATED || this == NEW || this == CUSTOM;
		}

		/** Small gaps group the entries of the sidebar. */
		int gap() {
			return this == BACK ? 0 : ordinal() < BADGES.ordinal() ? 5 : 10;
		}
	}

	private static Page lastPage = Page.ALL;
	private static final Doll DOLL = new Doll();
	private static boolean spin;
	/** How far the picture moves up while zooming: hats need more room above the head. */
	private static float lift = 0.72f;

	Page page = lastPage;
	private Page before = Page.ALL;
	/** Cosmetic on the options page. */
	private Cosmetic item;
	/** Cosmetic under the mouse, shown on the player without putting it on. */
	private Cosmetic trying;
	private Cosmetic tryNext;
	private long trySince;
	/** Design that is being made or checked, shown instead of the worn one. */
	Cosmetic draft;
	private Options draftOptions;
	private final Map<String, Float> angles = new HashMap<>();
	private final List<Cards.Card> cards = new ArrayList<>();
	private final Creator creator = new Creator(this);
	private final BadgesPage badges = new BadgesPage(this);
	private List<Importer.Entry> files = List.of();
	private boolean turning;
	private double turnX;
	private double turnY;
	private int previewX;
	private int previewW;
	private long shownAt = Util.getMillis();

	public CosmeticsScreen(Screen parent) {
		super("Cosmetics Studio", parent, parent instanceof Window);
		pageAt = Util.getMillis();
		Catalog.preload();
	}

	@Override
	protected void init() {
		boxes.clear();
		if (page == Page.IMPORT) {
			files = Importer.scan();
		}
	}

	@Override
	public void onClose() {
		if (page == Page.ITEM) {
			setPage(before);
			return;
		}
		minecraft.setScreen(parent instanceof Window ? null : parent);
	}

	@Override
	public void removed() {
		super.removed();
		Wardrobe.save();
	}

	private void back() {
		saveNow();
		minecraft.setScreen(parent instanceof Window ? parent : new VoidScreen(null));
	}

	void setPage(Page p) {
		if (p == Page.BACK) {
			back();
			return;
		}
		if (p != page) {
			pageAt = Util.getMillis();
			scroll = 0;
			target = 0;
		}
		page = p;
		if (p != Page.ITEM) {
			item = null;
			lastPage = p;
		}
		draft = null;
		draftOptions = null;
		confirm = "";
		openChoice = "";
		status = "";
		clearFocus();
		if (p == Page.IMPORT) {
			files = Importer.scan();
		}
		if (p == Page.CREATOR) {
			creator.opened();
		}
		int row = p.ordinal() * 19 + p.gap();
		int room = winH - HEAD - FOOT - 8;
		if (p != Page.ITEM && winH > 0) {
			sideTarget = row < sideTarget ? row : Math.max(sideTarget, row + 26 - room);
		}
	}

	/** Opens the options of one cosmetic. */
	void open(Cosmetic c) {
		if (page != Page.ITEM) {
			before = page;
		}
		setPage(Page.ITEM);
		item = c;
		focus(c.slot);
	}

	/** Turns the player so that the changed part can be seen. */
	void focus(Slot s) {
		boolean behind = s == Slot.CAPE || s == Slot.WINGS || s == Slot.BACK;
		DOLL.yaw = behind ? 155 : s == Slot.TRAIL ? 70 : 20;
		DOLL.zoom = s.onHead() || s == Slot.PET ? 1.7f : 1;
		lift = s == Slot.HAT ? 1.45f : s.onHead() || s == Slot.PET ? 0.95f : 0.72f;
	}

	/** Shows an unfinished design on the player. */
	void showDraft(Cosmetic c) {
		if (draft != c) {
			draft = c;
			draftOptions = c == null ? null : new Options(c);
		}
	}

	/** Message about a change of the look. */
	private static void told(String title, String text) {
		Notify.push(Notify.Kind.COSMETICS, title, text);
	}

	private void wear(Cosmetic c, float x, float y) {
		boolean on = Wardrobe.toggle(c);
		told(c.name, on ? "Now worn" : "Taken off");
		flipped(on, x, y);
	}

	// ----- frame -------------------------------------------------------------------------------------

	@Override
	int sidebarWidth() {
		int widest = 0;
		for (Page q : Page.values()) {
			widest = Math.max(widest, font.width(tr(q.label)));
		}
		return Math.min(widest + 44, winW * 30 / 100);
	}

	@Override
	float barX() {
		return previewX - 5;
	}

	@Override
	void header(GuiGraphics g) {
		Theme.Palette p = p();
		int x = winX + 9;
		int y = winY + 6;
		Draw.orb(g, x + 8, y + 8, 17, Draw.c(p.accent(), 0.75f * Fx.pulse(1)));
		Draw.icon(g, "hanger", x - 1, y - 1 + Fx.floating(0) * 0.6f, 18, Draw.c(Theme.mix(p.light(), 0xFFFFFF, 0.55f), 1f));
		String title = tr("Cosmetics Studio");
		flowing(g, title, x + 22, y, 1f);
		Draw.text(g, "Void Visuals v" + VoidVisuals.VERSION, x + 22, y + 10, 0.75f, Draw.c(p.muted(), 1f));
		String worn = tr("Worn") + " " + Wardrobe.now().items.size();
		int px = x + 32 + font.width(title);
		int pw = font.width(worn) + 12;
		Draw.gradH(g, px, y + 1, pw, 14, 7, Draw.c(p.accent(), 0.55f), Draw.c(p.accent2(), 0.40f));
		Draw.line(g, px, y + 1, pw, 14, 7, Draw.c(p.light(), 0.6f));
		Draw.text(g, worn, px + 6, y + 4, Draw.c(p.text(), 1f));
		int bx = winX + winW - 24;
		iconButton(g, "close", bx, y - 1, 17, "close", false, () -> minecraft.setScreen(null));
		Page[] tools = {Page.SETTINGS, Page.IMPORT, Page.CREATOR, Page.OUTFITS, Page.FAVORITES};
		for (Page q : tools) {
			bx -= 20;
			if (bx < px + pw + 6) {
				break;
			}
			int at = bx;
			iconButton(g, "tool_" + q, bx, y - 1, 17, q.icon, page == q, () -> setPage(q));
			if (hover(at, y - 1, 17, 17)) {
				hint(g, q.label);
			}
		}
		Draw.tex(g, Draw.BAND, winX + 8, winY + HEAD - 1, winW - 16, 1, Draw.c(p.accent(), 0.8f));
	}

	private int count(Page q) {
		int n = 0;
		if (q.grid()) {
			for (Cosmetic c : Catalog.all()) {
				if (in(q, c)) {
					n++;
				}
			}
		}
		return n;
	}

	private static boolean in(Page q, Cosmetic c) {
		return switch (q) {
			case ALL -> true;
			case FAVORITES -> Wardrobe.favorite(c);
			case ANIMATED -> c.animated;
			case NEW -> c.fresh;
			case CUSTOM -> c.custom;
			default -> c.slot == q.slot;
		};
	}

	@Override
	void sidebar(GuiGraphics g) {
		Theme.Palette p = p();
		int x = winX + 5;
		int w = sideW - 8;
		int top = winY + HEAD + 2;
		int bottom = winY + winH - FOOT - 1;
		Page[] all = Page.values();
		sideMax = Math.max(0, (all.length - 1) * 19 + 14 - (bottom - top));
		sideTarget = Math.max(0, Math.min(sideMax, sideTarget));
		sideScroll = Fx.to("cside.scroll", sideTarget, "anim.page", 16f);
		clipTop = top;
		clipBottom = bottom;
		g.enableScissor(winX, top, winX + sideW, bottom);
		float y0 = top + 3 - sideScroll;
		Page shown = page == Page.ITEM ? before : page;
		float hy = y0 + Fx.to("cside.mark", shown.ordinal() * 19 + shown.gap(), "anim.page", 17f);
		Draw.glow(g, x + 2, hy, w - 4, 17, 8, Draw.c(p.accent(), 0.55f * Fx.pulse(2)));
		Draw.gradH(g, x, hy, w, 17, 5, Draw.c(p.accent(), 0.85f), Draw.c(p.accent2(), 0.28f));
		Draw.shine(g, x, hy, w, 17, 5, 0.10f);
		Draw.line(g, x, hy, w, 17, 5, Draw.c(p.light(), 0.55f));
		Draw.round(g, x + 1.5f, hy + 4, 2, 9, 1, Draw.c(0xFFFFFF, 1f));
		for (Page q : all) {
			if (q == Page.ITEM) {
				continue;
			}
			float y = y0 + q.ordinal() * 19 + q.gap();
			if (q == Page.ALL || q == Page.BADGES) {
				Draw.tex(g, Draw.BAND, x + 4, y - 3.5f, w - 8, 1, Draw.c(p.accent(), 0.6f));
			}
			boolean sel = q == shown;
			float hv = Fx.hover("cside:" + q, hover(x, y, w, 17));
			float on = Fx.to("csideon:" + q, sel ? 1f : 0f, "anim.page", 12f);
			if (hv > 0.01f && !sel) {
				Draw.fadeRight(g, x, y, w, 17, 5, Draw.c(p.accent2(), 0.10f * hv));
				Draw.round(g, x, y, w, 17, 5, Draw.c(p.accent(), 0.16f * hv));
			}
			Fx.sweep(g, "cside:" + q, x, y, w, 17);
			float push = 2.5f * hv * (1f - on) + 2f * on;
			boolean used = q.slot != null && Wardrobe.now().get(q.slot) != null;
			Draw.icon(g, q.icon, x + 5 + push, y + 2.5f, 12, Draw.c(Theme.mix(Theme.mix(p.muted(), p.light(), Math.max(hv, used ? 0.8f : 0)), 0xFFFFFF, on), 1f));
			int n = count(q);
			String c = n > 0 ? String.valueOf(n) : "";
			Draw.text(g, Draw.fit(tr(q.label), w - 26 - font.width(c)), x + 20 + push, y + 5, Draw.c(Theme.mix(p.muted(), p.text(), Math.max(hv, on)), 1f));
			if (n > 0) {
				Draw.text(g, c, x + w - 5 - font.width(c), y + 5, Draw.c(Theme.mix(p.border(), p.light(), 0.4f + 0.6f * on), 1f));
			}
			if (used) {
				Draw.orb(g, x + 16 + push, y + 4.5f, 3.4f, Draw.c(p.accent2(), 1f));
				Draw.tex(g, Draw.DISC, x + 14.7f + push, y + 3.2f, 2.6f, 2.6f, Draw.c(0xFFFFFF, 1f));
			}
			zone("side_" + q, x, y, w, 18, false, (mx, my) -> setPage(q), null);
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
		String left = tr(VoidConfig.flag("cosmetics.on") ? "Only you can see your cosmetics" : "Cosmetics are switched off");
		Draw.icon(g, "eye", winX + 9, y + 4.5f, 10, Draw.c(p.muted(), 1f));
		Draw.text(g, Draw.fit(left, winW / 2), winX + 22, y + 6, Draw.c(p.muted(), 1f));
		String hint = tr(page == Page.ITEM ? "Esc = back" : page.grid() ? "Click = wear, right click = options" : "");
		if (winX + winW - 10 - font.width(hint) > winX + 34 + font.width(left)) {
			Draw.text(g, hint, winX + winW - 10 - font.width(hint), y + 6, Draw.c(p.muted(), 0.8f));
		}
	}

	@Override
	void content(GuiGraphics g) {
		int x = winX + sideW + 6;
		int all = winW - sideW - 15;
		int top = winY + HEAD + 5;
		int bottom = winY + winH - FOOT - 2;
		previewW = Math.max(98, Math.min(214, all * 36 / 100));
		previewX = x + all - previewW + 2;
		int w = all - previewW - 6;
		cards.clear();
		tryNext = null;
		int area = top;
		if (page.grid()) {
			box(g, "csearch", x, top, w, 32, "Search cosmetics ...", "", t -> target = 0);
			if (boxText("csearch").isEmpty()) {
				Draw.icon(g, "search", x + w - 14, top + 3, 10, Draw.c(p().muted(), 0.9f));
			}
			top += 21;
		}
		clipTop = top;
		clipBottom = bottom;
		float in = pageIn();
		float keep = Draw.alpha;
		Draw.alpha = keep * in;
		g.enableScissor(x - 5, top, x + w + 5, bottom);
		int y = top + 3 - Math.round(scroll) + Math.round((1f - in) * 14f);
		int end = switch (page) {
			case ITEM -> options(g, x, y, w);
			case BADGES -> badges.draw(g, x, y, w);
			case OUTFITS -> outfits(g, x, y, w);
			case CREATOR -> creator.draw(g, x, y, w, bottom - top);
			case IMPORT -> imports(g, x, y, w);
			case SETTINGS -> settings(g, x, y, w);
			default -> grid(g, x, y, w, top, bottom);
		};
		g.disableScissor();
		Draw.alpha = keep;
		scrolled(end - y + 6, top, bottom);
		clipTop = 0;
		clipBottom = height;
		if (tryNext != trying) {
			// try on after a short moment, so that the player does not flicker while the mouse moves
			if (trySince == 0) {
				trySince = Util.getMillis();
			}
			if (Util.getMillis() - trySince > (trying == null ? 160 : 90)) {
				trying = tryNext;
				trySince = 0;
			}
		} else {
			trySince = 0;
		}
		stage(g, previewX, area, previewW, bottom - area);
	}

	// ----- cards -------------------------------------------------------------------------------------

	private int grid(GuiGraphics g, int x, int y, int w, int top, int bottom) {
		String q = boxText("csearch").trim().toLowerCase(Locale.ROOT);
		List<Cosmetic> list = new ArrayList<>();
		for (Slot s : Slot.values()) {
			for (Cosmetic c : Catalog.of(s)) {
				if (in(page, c) && (q.isEmpty() || (c.name + "\n" + tr(c.name) + "\n" + tr(c.slot.title) + "\n" + c.slot.title).toLowerCase(Locale.ROOT).contains(q))) {
					list.add(c);
				}
			}
		}
		if (list.isEmpty()) {
			Draw.icon(g, page == Page.FAVORITES ? "heartline" : "search", x + w / 2f - 12, y + 18, 24, Draw.c(p().muted(), 0.8f));
			String none = !q.isEmpty() ? "Nothing found" : page == Page.FAVORITES ? "Click the heart on a card to keep it here" : page == Page.CUSTOM ? "Make your own cape or hat in the creator" : "Nothing found";
			for (var line : font.split(net.minecraft.network.chat.Component.literal(tr(none)), w - 20)) {
				g.drawCenteredString(font, line, x + w / 2, y + 50, Draw.c(p().muted(), 1f));
			}
			if (page == Page.CUSTOM && q.isEmpty()) {
				button(g, "to_creator", x + w / 2f - 60, y + 66, 120, 17, "Cosmetic Creator", "brush", () -> setPage(Page.CREATOR));
				return y + 90;
			}
			return y + 70;
		}
		int cols = Math.max(2, (w + 6) / 84);
		float cw = (w - 6f * (cols - 1)) / cols;
		float ch = Math.min(100, cw * 1.12f);
		for (int i = 0; i < list.size(); i++) {
			float cy = y + (i / cols) * (ch + 6);
			if (cy + ch > top - 8 && cy < bottom + 8) {
				card(g, list.get(i), x + (i % cols) * (cw + 6), cy, cw, ch, i);
			}
		}
		if (openAmount() >= 1f) {
			Cards.draw(g, cards, x - 3, top, x + w + 3, bottom, Fx.dt);
		}
		g.nextStratum();
		for (int i = 0; i < list.size(); i++) {
			float cy = y + (i / cols) * (ch + 6);
			if (cy + ch > top - 8 && cy < bottom + 8) {
				front(g, list.get(i), x + (i % cols) * (cw + 6), cy, cw, ch);
			}
		}
		return y + (int) (((list.size() + cols - 1) / cols) * (ch + 6));
	}

	private static float angle(Slot s) {
		return switch (s) {
			case CAPE -> 158;
			case WINGS -> 172;
			case BACK -> 150;
			case TRAIL -> 62;
			case AURA -> 18;
			default -> 26;
		};
	}

	/** Background of a card and its 3D picture. */
	private void card(GuiGraphics g, Cosmetic c, float x, float y, float w, float h, int i) {
		Theme.Palette p = p();
		boolean hot = hover(x, y, w, h);
		boolean worn = Wardrobe.wears(c);
		float hv = Fx.hover("c:" + c.id, hot);
		float lit = Fx.to("con:" + c.id, worn ? 1f : 0f, "anim.toggle", 10f);
		float ly = y - 1.5f * hv;
		if (lit > 0.01f) {
			Draw.glow(g, x, ly, w, h, 10, Draw.c(p.accent2(), 0.55f * lit * Fx.pulse(i)));
		}
		card(g, x, ly, w, h, hv, lit);
		Draw.orb(g, x + w / 2, ly + h * 0.42f, w * (0.42f + 0.06f * hv), Draw.c(Theme.mix(p.accent(), p.accent2(), lit), 0.24f + 0.22f * Math.max(hv, lit)));
		Draw.tex(g, Draw.RING, x + w * 0.2f, ly + h * 0.70f, w * 0.6f, h * 0.10f, Draw.c(p.light(), 0.20f + 0.35f * hv));
		Fx.sweep(g, "c:" + c.id, x, ly, w, h);
		// turns while the mouse is on it, otherwise it only sways
		float a = angles.getOrDefault(c.id, 0f);
		if (hot) {
			a += Fx.dt * 120;
			tryNext = c;
		} else {
			a = a % 360;
			a += ((a > 180 ? 360 : 0) - a) * Math.min(1, Fx.dt * 7);
		}
		angles.put(c.id, a);
		float sway = VoidConfig.flag("cosmetics.fast") ? 0 : 11 * (float) Math.sin(Fx.time() * 0.9f + i * 0.7f);
		cards.add(new Cards.Card(c, Wardrobe.options(c), x + 5, ly + 8, w - 10, h - 25, angle(c.slot) + sway + a, -9, 1 + 0.08f * hv));
		float hx = x + w - 15;
		zone("c_" + c.id, x, y, w, h, false, (mx, my) -> wear(c, (float) mx, (float) my), (mx, my) -> open(c));
		zone("fav_" + c.id, hx - 1, y + 1, 15, 14, false, (mx, my) -> {
			boolean on = !Wardrobe.favorite(c);
			Wardrobe.favorite(c, on);
			if (on) {
				Fx.burst((float) mx, (float) my, 8, "heart");
			}
		}, null);
		zone("opt_" + c.id, hx - 1, y + h - 30, 15, 14, false, (mx, my) -> open(c), null);
	}

	/** Everything that lies in front of the 3D picture. */
	private void front(GuiGraphics g, Cosmetic c, float x, float y, float w, float h) {
		Theme.Palette p = p();
		float hv = Fx.hover("c:" + c.id, hover(x, y, w, h));
		float lit = Fx.to("con:" + c.id, Wardrobe.wears(c) ? 1f : 0f, "anim.toggle", 10f);
		float ly = y - 1.5f * hv;
		boolean fav = Wardrobe.favorite(c);
		float fh = Fx.hover("cf:" + c.id, hover(x + w - 16, y + 1, 15, 14));
		if (fav || hv > 0.02f) {
			float s = 9 + 2 * fh;
			Draw.icon(g, fav ? "heart" : "heartline", x + w - 9 - s / 2, ly + 8 - s / 2, s, Draw.c(fav ? 0xFF7DB8 : p.light(), fav ? 1f : hv));
		}
		if (hv > 0.02f) {
			float oh = Fx.hover("co:" + c.id, hover(x + w - 16, y + h - 30, 15, 14));
			Draw.icon(g, "gear", x + w - 14, ly + h - 28, 10, Draw.c(Theme.mix(p.muted(), 0xFFFFFF, oh), hv));
			if (oh > 0.5f) {
				hint(g, "Options");
			}
		}
		if (c.animated) {
			Draw.icon(g, "film", x + 4, ly + 4, 8, Draw.c(p.light(), 0.75f));
		} else if (c.custom) {
			Draw.icon(g, "brush", x + 4, ly + 4, 8, Draw.c(p.light(), 0.75f));
		}
		Draw.round(g, x + 2, ly + h - 15, w - 4, 13, 4, Draw.c(Theme.mix(p.panel(), 0x000000, 0.25f), 0.72f));
		if (lit > 0.01f) {
			Draw.gradH(g, x + 2, ly + h - 15, w - 4, 13, 4, Draw.c(p.accent(), 0.85f * lit), Draw.c(p.accent2(), 0.65f * lit));
			Draw.icon(g, "check", x + 4, ly + h - 12.5f, 8, Draw.c(0xFFFFFF, lit));
		}
		centeredFit(g, c.name, x + w / 2 + 4 * lit, ly + h - 12, w - 10 - 10 * lit, Theme.mix(p.muted(), p.text(), Math.max(0.55f + 0.45f * hv, lit)));
	}

	// ----- the player on the right -------------------------------------------------------------------

	/** The current look plus the thing that is being tried on or edited. */
	private Outfit shown() {
		Cosmetic extra = draft != null ? draft : trying != null ? trying : page == Page.ITEM ? item : null;
		if (extra == null || Wardrobe.wears(extra)) {
			return Wardrobe.now();
		}
		Outfit o = new Outfit("");
		o.items.putAll(Wardrobe.now().items);
		o.items.put(extra.slot, new Outfit.Item(extra, extra == draft ? draftOptions : Wardrobe.options(extra)));
		return o;
	}

	private void stage(GuiGraphics g, int x, int y, int w, int h) {
		Theme.Palette p = p();
		card(g, x, y, w, h, 0, 0.35f);
		int wornH = 32;
		int low = y + h - wornH - 31;
		float cx = x + w / 2f;
		float floor = low - 13;
		// room for tall hats and things that float above the head
		float tall = Fx.to("doll.tall", shown().get(Slot.HAT) != null || DOLL.action == 3 ? 2.95f : 2.4f, "anim.page", 6f);
		float size = Math.max(16, Math.min((floor - y - 16) / tall, w / 1.75f));
		// stage: light from above, rings on the floor and the shadow of the player
		Draw.orb(g, cx, y + (floor - y) * 0.52f, w * 0.62f, Draw.c(p.accent(), 0.40f * Fx.pulse(0)));
		Draw.tex(g, Draw.BEAM, cx - w * 0.30f, y + 2, w * 0.60f, floor - y - 2, Draw.c(Theme.mix(p.light(), 0xFFFFFF, 0.3f), 0.17f));
		for (int i = 0; i < 3; i++) {
			float r = w * (0.24f + 0.065f * i);
			Draw.tex(g, Draw.RING, cx - r, floor - r * 0.26f, r * 2, r * 0.52f, Draw.c(Theme.mix(p.accent(), p.accent2(), i / 2f), 0.55f - 0.15f * i));
		}
		float shade = Math.max(0.35f, 1 - DOLL.height() * 0.6f);
		float zoom = Math.min(1.35f, DOLL.shownZoom());
		Draw.orb(g, cx, floor, w * 0.17f * shade * zoom, Draw.c(0x000000, 0.0f));
		Draw.tex(g, Draw.ORB, cx - size * 0.42f * shade * zoom, floor - size * 0.13f * shade * zoom, size * 0.84f * shade * zoom, size * 0.26f * shade * zoom, Draw.c(0x000000, 0.75f * shade));
		if (spin && !turning) {
			DOLL.yaw += Fx.dt * 32;
		}
		if (openAmount() >= 1f) {
			float in = Fx.out(Math.min(1, (Util.getMillis() - shownAt) / 350f));
			// feet on the floor; with more zoom the picture moves up to the head
			float z = DOLL.shownZoom();
			float mid = (y + 3 + low) / 2f;
			float focus = (floor - mid) / (size * Math.max(0.2f, z));
			if (z > 1) {
				focus += (z - 1) * Fx.to("doll.lift", lift, "anim.page", 9f);
			}
			float lookX = (mouseX - cx) / Math.max(40, w);
			float lookY = (mouseY - (floor - size * 1.7f)) / Math.max(40, h * 0.6f);
			DOLL.draw(g, shown(), x + 2, y + 2, x + w - 2, low, size * (0.86f + 0.14f * in), focus, lookX, lookY, Fx.dt);
		}
		g.nextStratum();
		zone("-doll", x + 2, y + 2, w - 4, low - y - 2, true, (mx, my) -> {
			if (turning) {
				DOLL.yaw += (float) (mx - turnX) * 1.1f;
				DOLL.pitch = Math.max(-50, Math.min(50, DOLL.pitch + (float) (my - turnY) * 0.6f));
			}
			turning = true;
			turnX = mx;
			turnY = my;
		}, null);
		if (trying != null && !Wardrobe.wears(trying)) {
			String t = tr("Preview") + ": " + tr(trying.name);
			centeredFit(g, t, cx, y + 5, w - 10, p.light());
		} else if (page == Page.ITEM && item != null) {
			centeredFit(g, item.name, cx, y + 5, w - 10, p.text());
		} else {
			nameTag(g, cx, y + 5, w - 12);
		}
		float side = x + w - 17;
		iconButton(g, "spin", side, low - 47, 14, "rotate", spin, () -> spin = !spin);
		iconButton(g, "turn", side, low - 32, 14, "user", false, () -> DOLL.yaw = Math.floorMod(Math.round(DOLL.yaw), 360) > 90 && Math.floorMod(Math.round(DOLL.yaw), 360) < 270 ? 20 : 160);
		iconButton(g, "view", side, low - 17, 14, "reset", false, () -> {
			DOLL.yaw = 20;
			DOLL.pitch = -6;
			DOLL.zoom = 1;
			lift = 0.72f;
		});
		if (hover(side, low - 47, 14, 44)) {
			hint(g, mouseY < low - 33 ? "Turn by itself" : mouseY < low - 18 ? "Front / back" : "Reset the view");
		}
		// movements
		float cw = (w - 12f) / 3;
		for (int i = 0; i < Doll.ACTIONS.length; i++) {
			int a = i;
			chip(g, "act_" + i, x + 4 + (i % 3) * (cw + 2), low + 1 + (i / 3) * 14, cw, 12.5f, Doll.ACTIONS[i], DOLL.action == i, () -> DOLL.action = a);
		}
		// what is worn, one field per place
		float fw = (w - 8f) / 5;
		float fy = y + h - wornH;
		for (Slot s : Slot.values()) {
			int i = s.ordinal();
			float sx = x + 4 + (i % 5) * fw;
			float sy = fy + (i / 5) * 15;
			Outfit.Item it = Wardrobe.now().get(s);
			float hv = Fx.hover("slot:" + s, hover(sx, sy, fw - 2, 13.5f));
			float on = Fx.to("sloton:" + s, it != null ? 1f : 0f, "anim.toggle", 11f);
			Draw.round(g, sx, sy, fw - 2, 13.5f, 4, Draw.c(Theme.mix(p.panel(), p.accent(), 0.08f + 0.45f * on + 0.2f * hv), 0.92f));
			Draw.line(g, sx, sy, fw - 2, 13.5f, 4, Draw.c(Theme.mix(p.border(), p.light(), Math.max(on * 0.8f, hv)), 0.85f));
			Draw.icon(g, s.icon, sx + fw / 2 - 6, sy + 1.8f, 10, Draw.c(Theme.mix(p.muted(), 0xFFFFFF, Math.max(on, hv * 0.6f)), 1f));
			if (hv > 0.5f) {
				g.setTooltipForNextFrame(font, font.split(net.minecraft.network.chat.Component.literal(tr(s.title) + ": " + (it == null ? tr("empty") : tr(it.c().name) + "\n" + tr("Right click = take off"))), 170), mouseX, mouseY);
			}
			zone("slot_" + s, sx, sy, fw - 2, 13.5f, false, (mx, my) -> {
				if (it != null) {
					open(it.c());
				} else {
					setPage(pageOf(s));
				}
			}, (mx, my) -> {
				if (it != null) {
					told(it.c().name, "Taken off");
				}
				Wardrobe.takeOff(s);
			});
		}
	}

	/** Own name with the badge in front of it, as others with the mod see it. */
	private void nameTag(GuiGraphics g, float cx, float y, float room) {
		String name = minecraft.getUser().getName();
		Badge b = Badges.of(minecraft.player != null ? minecraft.player.getUUID() : minecraft.getUser().getProfileId(), name);
		if (b == null) {
			centeredFit(g, name, cx, y, room, p().muted());
			return;
		}
		String s = Draw.fit(name, (int) room - 13);
		float left = cx - (font.width(s) + 12) / 2f;
		Badges.draw(g, b, left + 4.5f, y + 3.5f, 10, 1f);
		Draw.text(g, s, left + 12, y, Draw.c(p().text(), 1f));
	}

	private static Page pageOf(Slot s) {
		for (Page q : Page.values()) {
			if (q.slot == s) {
				return q;
			}
		}
		return Page.ALL;
	}

	// ----- options of one cosmetic -------------------------------------------------------------------

	private int options(GuiGraphics g, int x, int y, int w) {
		Theme.Palette p = p();
		if (item == null) {
			setPage(before);
			return y;
		}
		Cosmetic c = item;
		Options o = Wardrobe.options(c);
		iconButton(g, "back", x, y, 16, "back", false, () -> setPage(before));
		Draw.text(g, Draw.fit(tr(c.name), w - 60), x + 21, y, Draw.c(p.text(), 1f));
		Draw.text(g, tr(c.slot.title) + (c.animated ? " \u00b7 " + tr("Animated") : "") + (c.custom ? " \u00b7 " + tr("Own design") : ""), x + 21, y + 10, 0.8f, Draw.c(p.muted(), 1f));
		boolean fav = Wardrobe.favorite(c);
		iconButton(g, "fav_item", x + w - 18, y, 16, fav ? "heart" : "heartline", fav, () -> Wardrobe.favorite(c, !fav));
		y += 23;
		boolean on = Wardrobe.wears(c);
		float bw = (w - 6) / 2f;
		button(g, "wear", x, y, bw, 18, on ? "Take off" : "Wear", on ? "close" : "check", () -> wear(c, x + bw / 2, clipTop + 40));
		button(g, "reset_item", x + bw + 6, y, bw, 18, "Reset options", "reset", () -> {
			o.reset();
			Wardrobe.save();
			say("The options are back to normal", false);
		});
		y += 24;
		if (c.custom) {
			y = own(g, c, x, y, w);
		}
		y = statusLine(g, x, y);
		if (c.loading()) {
			centered(g, "Loading ...", x + w / 2f, y + 10, p.muted());
			return y + 30;
		}
		y = rows(g, c, o, x, y, w, "Size and shape", Opt.STYLE, Opt.SHAPE, Opt.SIDE, Opt.SIZE, Opt.WIDTH, Opt.LENGTH, Opt.INTENSITY, Opt.DENSITY, Opt.LIFE, Opt.GROUND);
		y = rows(g, c, o, x, y, w, "Position", Opt.X, Opt.Y, Opt.Z, Opt.PITCH, Opt.YAW, Opt.ROLL);
		y = rows(g, c, o, x, y, w, "Colors", Opt.MODE, Opt.GRAD, Opt.C1, Opt.C2, Opt.C3, Opt.FLOW, Opt.TINT, Opt.OPACITY, Opt.GLOW);
		y = rows(g, c, o, x, y, w, "Movement and effects", Opt.SPEED, Opt.FLAP, Opt.SPREAD, Opt.SWAY, Opt.SOFT, Opt.WIND, Opt.FX);
		return y;
	}

	/** Rename, change and delete an own design. */
	private int own(GuiGraphics g, Cosmetic c, int x, int y, int w) {
		box(g, "rename_" + c.id, x, y, w - 100, 28, "Name", c.name, t -> {
		});
		button(g, "rename", x + w - 95, y - 1, 95, 17, "Rename", "pencil", () -> {
			Creations.rename(c, drafts.getOrDefault("rename_" + c.id, c.name));
			say("Saved", false);
		});
		y += 21;
		float bw = (w - 6) / 2f;
		if (c.editable()) {
			button(g, "edit", x, y, bw, 17, "Change design", "brush", () -> {
				setPage(Page.CREATOR);
				creator.edit(c);
			});
		}
		button(g, "export_design", c.editable() ? x + bw + 6 : x, y, bw, 17, "Export design", "upload", () -> {
			try {
				say(String.format(tr("Saved as %s"), Creations.export(c).getFileName()), false);
				folder(Wardrobe.folder().resolve("designs"));
			} catch (IOException | ModelData.Invalid e) {
				VoidVisuals.LOGGER.error("Design could not be exported", e);
				say("The file could not be written", true);
			}
		});
		if (c.editable()) {
			y += 20;
		}
		boolean sure = confirm.equals("del" + c.id);
		button(g, "delete", c.editable() ? x : x + bw + 6, y, bw, 17, sure ? "Click again" : "Delete", "trash", () -> {
			if (!sure) {
				confirm = "del" + c.id;
				return;
			}
			Creations.delete(c);
			setPage(Page.CUSTOM);
		});
		return y + 24;
	}

	private int rows(GuiGraphics g, Cosmetic c, Options o, int x, int y, int w, String title, Opt... opts) {
		boolean first = true;
		for (Opt opt : opts) {
			if (!c.slot.opts.contains(opt) || !c.uses(opt, o)) {
				continue;
			}
			if (first) {
				y = section(g, title, x, y + 3, w);
				first = false;
			}
			y += row(g, "o_" + opt, opt.set, o.get(opt), x, y, w, v -> o.put(opt, v));
		}
		return first ? y : y + 4;
	}

	/** Row for a value that is not stored in the normal settings. */
	int row(GuiGraphics g, String id, Setting s, double value, int x, int y, int w, java.util.function.DoubleConsumer set) {
		switch (s.type) {
			case TOGGLE -> toggleRow(g, id, x, y, w, s.label, value > 0.5, () -> set.accept(value > 0.5 ? 0 : 1));
			case SLIDER -> slider(g, id, x, y, w, s.label, (float) ((value - s.min) / (s.max - s.min)), s.format(value), f -> set.accept(s.clean(s.min + f * (s.max - s.min))));
			case COLOR -> colorRow(g, id, x, y, w, s.label, (int) value, set::accept);
			case CHOICE -> {
				return 2 + choice(g, id, x, y, w, s.label, s.choices, (int) value, set::accept);
			}
			default -> {
			}
		}
		return 20;
	}

	/** Changes on this page belong to the wardrobe and not to the normal settings file. */
	@Override
	void saveNow() {
		if (dirty) {
			Wardrobe.save();
		}
		super.saveNow();
	}

	// ----- outfits -----------------------------------------------------------------------------------

	private int outfits(GuiGraphics g, int x, int y, int w) {
		Theme.Palette p = p();
		y += para(g, "Save up to ten looks and change between them with one click.", x + 2, y, w - 4, p.muted()) + 4;
		y = statusLine(g, x, y);
		cards.clear();
		for (int i = 0; i < Wardrobe.OUTFITS; i++) {
			y = outfit(g, i, x, y, w) + 6;
		}
		y = section(g, "Get an outfit", x, y + 2, w);
		float bw = (w - 6) / 2f;
		button(g, "outfit_paste", x, y, bw, 18, "From the clipboard", "download", () -> {
			Outfit o = Wardrobe.read(minecraft.keyboardHandler.getClipboard());
			take(o, "The clipboard contains no outfit");
		});
		button(g, "outfit_folder", x + bw + 6, y, bw, 18, "Open folder", "folder", () -> folder(Wardrobe.folder().resolve("outfits")));
		y += 23;
		y += para(g, "You can also drop an exported file onto this window. Own designs are only recognized on the computer where they were made.", x + 2, y, w - 4, p.muted());
		return y;
	}

	private void take(Outfit o, String none) {
		if (o == null) {
			say(none, true);
			return;
		}
		int at = Wardrobe.add(o, -1);
		if (at < 0) {
			say("All ten places are full. Delete an outfit first.", true);
		} else {
			say(o.missing > 0 ? "Outfit added, some parts are not available here" : "Outfit added", false);
		}
	}

	private int outfit(GuiGraphics g, int i, int x, int y, int w) {
		Theme.Palette p = p();
		Outfit o = Wardrobe.outfit(i);
		boolean active = o != null && Wardrobe.active() == i;
		float hv = Fx.hover("outfit" + i, hover(x, y, w, 44));
		card(g, x, y, w, 44, hv, active ? 1 : 0.1f);
		Draw.gradV(g, x + 5, y + 6, 20, 32, 5, Draw.c(p.accent(), o == null ? 0.18f : 0.75f), Draw.c(p.accent2(), o == null ? 0.10f : 0.55f));
		String n = String.valueOf(i + 1);
		Draw.text(g, n, x + 15 - font.width(n) * 0.7f, y + 16, 1.4f, Draw.c(o == null ? p.muted() : 0xFFFFFF, 1f));
		float tx = x + 31;
		if (o == null) {
			text(g, "Empty place", tx, y + 9, p.muted());
			button(g, "store" + i, tx, y + 21, Math.min(150, w - 40), 17, "Save current look", "plus", () -> {
				if (Wardrobe.now().empty()) {
					say("Put something on first", true);
				} else {
					Wardrobe.store(i);
					say("Outfit saved", false);
				}
			});
			return y + 44;
		}
		EditBox b = box(g, "oname" + i, tx, y + 5, Math.min(130, w - 120), 24, "Name", o.name, t -> Wardrobe.rename(i, t));
		if (!b.isFocused() && !b.getValue().equals(o.name)) {
			b.setValue(o.name);
		}
		float ix = x + w - 5;
		for (Slot s : Slot.values()) {
			if (o.get(s) != null) {
				ix -= 11;
				if (ix < tx + Math.min(130, w - 120) + 6) {
					break;
				}
				Draw.icon(g, s.icon, ix, y + 8, 10, Draw.c(p.light(), 0.9f));
			}
		}
		float bx = tx;
		float room = x + w - 5 - tx;
		float load = Math.min(84, room - 5 * 18 - 4);
		button(g, "load" + i, bx, y + 23, load, 16, active ? "Worn" : "Put on", load < 60 ? null : "check", () -> {
			Wardrobe.apply(i);
			told(o.name, "Outfit loaded");
			say("Outfit loaded", false);
		});
		bx += load + 4;
		String[] icons = {"download", "copy", "upload", "folder", "trash"};
		String[] hints = {"Overwrite with the current look", "Duplicate", "Copy as text", "Export as file", confirm.equals("odel" + i) ? "Click again to delete" : "Delete"};
		for (int k = 0; k < icons.length; k++) {
			int what = k;
			float at = bx + k * 18;
			iconButton(g, "oact" + i + "_" + k, at, y + 23, 16, icons[k], k == 4 && confirm.equals("odel" + i), () -> outfitAction(i, what));
			if (hover(at, y + 23, 16, 16)) {
				hint(g, hints[k]);
			}
		}
		return y + 44;
	}

	private void outfitAction(int i, int what) {
		Outfit o = Wardrobe.outfit(i);
		switch (what) {
			case 0 -> {
				Wardrobe.store(i);
				say("Outfit saved", false);
			}
			case 1 -> say(Wardrobe.duplicate(i) < 0 ? "All ten places are full. Delete an outfit first." : "Outfit duplicated", Wardrobe.outfit(i) == null);
			case 2 -> {
				minecraft.keyboardHandler.setClipboard(Wardrobe.code(o));
				say("Copied. Send the text to a friend with Void Visuals.", false);
			}
			case 3 -> {
				try {
					say(String.format(tr("Saved as %s"), Wardrobe.export(i).getFileName()), false);
				} catch (IOException e) {
					VoidVisuals.LOGGER.error("Outfit could not be exported", e);
					say("The file could not be written", true);
				}
			}
			default -> {
				if (confirm.equals("odel" + i)) {
					Wardrobe.delete(i);
					confirm = "";
					drafts.remove("oname" + i);
					removeBox("oname" + i);
					say("Outfit deleted", false);
				} else {
					confirm = "odel" + i;
				}
			}
		}
	}

	private void removeBox(String id) {
		EditBox b = boxes.remove(id);
		if (b != null) {
			removeWidget(b);
		}
	}

	// ----- import ------------------------------------------------------------------------------------

	private int imports(GuiGraphics g, int x, int y, int w) {
		Theme.Palette p = p();
		y += para(g, "Drop PNG or JSON files onto this window, or put them into the import folder.", x + 2, y, w - 4, p.muted()) + 4;
		float bw = (w - 6) / 2f;
		button(g, "import_folder", x, y, bw, 18, "Open folder", "folder", () -> folder(Importer.folder()));
		button(g, "import_scan", x + bw + 6, y, bw, 18, "Search again", "reset", () -> {
			files = Importer.scan();
			say(files.isEmpty() ? "The import folder is empty" : "Files checked", files.isEmpty());
		});
		y += 24;
		y = statusLine(g, x, y);
		y = section(g, "Files", x, y, w);
		if (files.isEmpty()) {
			y += para(g, "No files yet.", x + 4, y, w - 8, p.muted()) + 4;
		}
		for (Importer.Entry e : files) {
			boolean ok = e.error == null;
			String text = ok ? "" : String.format(tr(e.error), (Object[]) e.args);
			int lines = ok ? 0 : font.split(net.minecraft.network.chat.Component.literal(text), w - 34).size();
			int h = ok ? 42 : 22 + lines * 10;
			float hv = Fx.hover("file:" + e.file, hover(x, y, w, h));
			card(g, x, y, w, h, hv, draft != null && draft == e.preview ? 1 : 0);
			Draw.icon(g, ok ? e.slot.icon : "close", x + 6, y + 5, 13, Draw.c(ok ? p.light() : 0xFF8FA6, 1f));
			Draw.text(g, Draw.fit(e.name, w - 90), x + 25, y + 5, Draw.c(p.text(), 1f));
			if (ok) {
				String info = e.model && e.slot != Slot.CAPE ? tr("Cubes") + " " + e.info : e.info;
				Draw.text(g, info, x + w - 6 - font.width(info) * 0.8f, y + 6, 0.8f, Draw.c(p.muted(), 1f));
				float third = (w - 31 - 8) / 3f;
				button(g, "try_" + e.file, x + 25, y + 20, third, 16, "Try on", "eye", () -> {
					showDraft(draft == e.preview ? null : e.preview);
					if (draft != null) {
						focus(e.slot);
					}
				});
				if (e.model && !e.design) {
					button(g, "place_" + e.file, x + 25 + third + 4, y + 20, third, 16, e.slot.one, e.slot.icon, () -> {
						Slot[] all = Slot.values();
						Slot next = e.slot;
						do {
							next = all[(next.ordinal() + 1) % all.length];
						} while (!next.model());
						Importer.slot(e, next);
						showDraft(e.preview);
						focus(next);
					});
				}
				button(g, "take_" + e.file, x + 25 + (third + 4) * 2, y + 20, third, 16, "Import", "download", () -> {
					try {
						Cosmetic c = Importer.take(e);
						Wardrobe.wear(c);
						open(c);
						say("Imported", false);
					} catch (IOException | ModelData.Invalid x2) {
						VoidVisuals.LOGGER.warn("Import failed: {}", x2.toString());
						say("The file could not be read", true);
					}
				});
			} else {
				int ty = y + 18;
				for (var line : font.split(net.minecraft.network.chat.Component.literal(text), w - 34)) {
					g.drawString(font, line, x + 25, ty, Draw.c(0xFF8FA6, 1f), true);
					ty += 10;
				}
			}
			y += h + 5;
		}
		y = section(g, "What works", x, y + 4, w);
		for (String s : new String[] {"Capes: PNG files like the ones of the game (64 x 32 and larger) or any upright picture.", "Animated capes: several pictures below each other in one PNG, optional with a .mcmeta file.",
			"Hats, wings, masks and more: block or item models (JSON, for example from Blockbench) with one PNG texture of the same name.", "Designs of friends: the file from \"Export design\", it contains everything.", "Limits: 4 MB per file, pictures up to 1024 pixels wide, 1024 cubes per model. Files with errors are never loaded."}) {
			Draw.tex(g, Draw.DISC, x + 3, y + 3, 3, 3, Draw.c(p.accent2(), 1f));
			y += para(g, s, x + 10, y, w - 14, p.muted()) + 3;
		}
		return y;
	}

	@Override
	public void onFilesDrop(List<Path> paths) {
		// an exported outfit
		for (Path q : paths) {
			try {
				if (q.toString().toLowerCase(Locale.ROOT).endsWith(".json") && Files.size(q) < 200_000) {
					Outfit o = Wardrobe.read(Files.readString(q, StandardCharsets.UTF_8));
					if (o != null) {
						setPage(Page.OUTFITS);
						take(o, "");
						return;
					}
				}
			} catch (IOException | RuntimeException e) {
				VoidVisuals.LOGGER.warn("Dropped file could not be read: {}", e.toString());
			}
		}
		int n = Importer.drop(paths);
		setPage(Page.IMPORT);
		say(n == 0 ? "Only PNG and JSON files can be used" : "Files checked", n == 0);
	}

	// ----- settings ----------------------------------------------------------------------------------

	private int settings(GuiGraphics g, int x, int y, int w) {
		y = section(g, "General", x, y, w);
		y = group(g, x, y, w, "on", "hide_own", "other_capes", "others");
		if (VoidConfig.i("cosmetics.others") == 2) {
			y = players(g, x, y, w);
		}
		y = section(g, "Visible parts", x, y + 4, w);
		y = group(g, x, y, w, "show_capes", "show_hats", "show_wings", "show_back", "show_pets", "show_face", "show_trails", "show_auras");
		y = section(g, "Quality", x, y + 4, w);
		y = group(g, x, y, w, "particles", "animation", "range", "auto", "fast");
		y = section(g, "Armor and elytra", x, y + 4, w);
		y = group(g, x, y, w, "armor", "elytra");
		y += 6;
		button(g, "clear_look", x, y, Math.min(170, w), 18, "Take everything off", "close", Wardrobe::clear);
		return y + 24;
	}

	private int group(GuiGraphics g, int x, int y, int w, String... keys) {
		for (String k : keys) {
			y += setting(g, Modules.SETTINGS.get("cosmetics." + k), x, y, w);
		}
		return y;
	}

	private int players(GuiGraphics g, int x, int y, int w) {
		Theme.Palette p = p();
		y += para(g, "These players wear an outfit on your screen. They don't notice anything.", x + 6, y + 2, w - 10, p.muted()) + 5;
		for (Map.Entry<String, String> e : new ArrayList<>(Wardrobe.playerNames().entrySet())) {
			int o = Wardrobe.playerOutfit(e.getKey());
			Draw.icon(g, "user", x + 6, y + 3, 11, Draw.c(p.light(), 1f));
			Draw.text(g, Draw.fit(e.getValue(), w - 150), x + 21, y + 5, Draw.c(p.text(), 1f));
			String label = o < 0 ? tr("Current look") : Wardrobe.outfit(o) == null ? "Outfit " + (o + 1) + " (" + tr("empty") + ")" : Wardrobe.outfit(o).name;
			button(g, "pl_" + e.getKey(), x + w - 122, y + 1, 102, 16, label, "hanger", () -> Wardrobe.assign(e.getKey(), o >= Wardrobe.OUTFITS - 1 ? -1 : o + 1));
			iconButton(g, "plx_" + e.getKey(), x + w - 17, y + 1, 16, "trash", false, () -> Wardrobe.assign(e.getKey(), -2));
			y += 20;
		}
		box(g, "player_name", x + 4, y + 1, w - 100, 32, "Player name", "", t -> {
		});
		button(g, "player_add", x + w - 92, y, 92, 17, "Add", "plus", () -> {
			String n = boxText("player_name").strip();
			if (!n.isEmpty()) {
				Wardrobe.assign(n, -1);
				setBox("player_name", "");
			}
		});
		return y + 24;
	}

	// ----- input -------------------------------------------------------------------------------------

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		turning = false;
		creator.release();
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (picker != null) {
			return true;
		}
		if (sideMax > 0 && x >= winX && x < winX + sideW) {
			sideTarget = Math.max(0, Math.min(sideMax, sideTarget - (float) scrollY * 19f));
			return true;
		}
		if (x >= previewX && x < previewX + previewW && y > winY + HEAD) {
			DOLL.zoom = Math.max(0.6f, Math.min(3.2f, DOLL.zoom * (float) Math.pow(1.12, scrollY)));
			return true;
		}
		target = Math.max(0, Math.min(maxScroll, target - (float) scrollY * 30f));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
			if (picker != null) {
				picker.close();
				return true;
			}
			if (page == Page.ITEM) {
				setPage(before);
			} else {
				back();
			}
			return true;
		}
		boolean typing = getFocused() instanceof EditBox;
		if (!typing && page == Page.CREATOR && creator.key(event)) {
			return true;
		}
		if (!typing && VoidVisualsClient.openKey != null && VoidVisualsClient.openKey.matches(event)) {
			minecraft.setScreen(null);
			return true;
		}
		return super.keyPressed(event);
	}

	// ----- for the tests -----------------------------------------------------------------------------

	static Doll doll() {
		return DOLL;
	}
}
