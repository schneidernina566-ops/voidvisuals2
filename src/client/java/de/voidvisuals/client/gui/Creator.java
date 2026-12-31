package de.voidvisuals.client.gui;

import com.google.gson.JsonObject;
import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.Setting;
import de.voidvisuals.client.cosmetics.CapeArt;
import de.voidvisuals.client.cosmetics.CapeImage;
import de.voidvisuals.client.cosmetics.Cosmetic;
import de.voidvisuals.client.cosmetics.Creations;
import de.voidvisuals.client.cosmetics.HatBuilder;
import de.voidvisuals.client.cosmetics.ModelData;
import de.voidvisuals.client.cosmetics.Paint;
import de.voidvisuals.client.cosmetics.Slot;
import de.voidvisuals.client.cosmetics.Textures;
import de.voidvisuals.client.cosmetics.Wardrobe;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** Paints capes pixel by pixel and builds hats out of parts. The player on the right wears the design at once. */
final class Creator {
	private static final int[] SIZES = {10, 20, 40};
	private static final int[] PALETTE = {0x1B1029, 0x4C1D95, 0x7C3AED, 0xA855F7, 0xD8B4FE, 0xFFFFFF, 0xF472B6, 0xE0244E, 0xF97316, 0xFFD34D, 0x34D399, 0x22D3EE, 0x3B82F6, 0x1E3A8A, 0x8C5A38, 0x6B7280};
	private static final String[] TOOLS = {"pencil", "eraser", "bucket", "picker"};
	private static final String[] TOOL_NAMES = {"Pencil", "Eraser", "Fill", "Pick a color"};
	private static final String[] STAMPS = {"Star", "Moon", "Heart", "Crown", "Bolt", "Diamond", "Ring", "Sparkle"};
	private static final String[] FILLS = {"Plain", "Gradient", "Stripes", "Checks", "Dots", "Stars", "Border", "Fog"};
	private static final String[] OVERLAYS = {"", "galaxy", "energy", "aurora", "flame", "rainbow", "neon"};
	private static final String[] OVERLAY_NAMES = {"None", "Galaxy", "Energy", "Aurora", "Flames", "Rainbow", "Neon"};
	private static final int HISTORY = 40;

	private final CosmeticsScreen ui;
	private static int tab;

	// the drawing is kept while the game runs
	private static int size = 20;
	private static int[] px = fresh(20);
	private static final ArrayDeque<int[]> UNDO = new ArrayDeque<>();
	private static final ArrayDeque<int[]> REDO = new ArrayDeque<>();
	private static int overlay;
	private static int color = 0xD8B4FE;
	private static int second = 0x7C3AED;
	private static int tool;
	private static int stamp = -1;
	private static int brush = 1;
	private static boolean mirror = true;
	private static Cosmetic oldCape;
	private static Cosmetic oldHat;
	private static JsonObject recipe = HatBuilder.fresh();
	private static int version;

	private boolean stroke;
	private int lastX;
	private int lastY;
	private boolean capeDirty = true;
	private boolean hatDirty = true;
	private Cosmetic cape;
	private Cosmetic hat;

	Creator(CosmeticsScreen ui) {
		this.ui = ui;
	}

	private static int rows(int s) {
		return s * 16 / 10;
	}

	private static int[] fresh(int s) {
		int[] p = new int[s * rows(s)];
		for (int i = 0; i < p.length; i++) {
			p[i] = 0xFF000000 | Paint.mix(0x7C3AED, 0x2E1065, (float) (i / s) / rows(s));
		}
		return p;
	}

	/** The page was opened or the part changed: show the side of the player that is worked on. */
	void opened() {
		capeDirty = true;
		hatDirty = true;
		ui.focus(tab == 0 ? Slot.CAPE : Slot.HAT);
	}

	/** Opens an own design again. */
	void edit(Cosmetic c) {
		if (c.slot == Slot.CAPE && c.image() != null) {
			tab = 0;
			CapeImage i = c.image();
			int s = i.w == 10 || i.w == 20 ? i.w : 40;
			remember();
			size = s;
			px = new int[s * rows(s)];
			for (int y = 0; y < rows(s); y++) {
				for (int x = 0; x < s; x++) {
					px[y * s + x] = i.frames[0][Math.min(i.h - 1, y * i.h / rows(s)) * i.w + Math.min(i.w - 1, x * i.w / s)];
				}
			}
			UNDO.clear();
			REDO.clear();
			overlay = Math.max(0, Arrays.asList(OVERLAYS).indexOf(i.overlay));
			if (overlay > 0) {
				color = i.c1;
				second = i.c2;
			}
			oldCape = c;
			ui.setBox("cape_name", c.name);
		} else if (c.recipe != null) {
			tab = 1;
			recipe = c.recipe.deepCopy();
			oldHat = c;
			ui.setBox("hat_name", c.name);
		}
		opened();
	}

	int draw(GuiGraphics g, int x, int y, int w, int h) {
		float tw = (w - 4) / 2f;
		ui.chip(g, "tab_cape", x, y, tw, 16, "Cape painter", tab == 0, () -> {
			tab = 0;
			opened();
		});
		ui.chip(g, "tab_hat", x + tw + 4, y, tw, 16, "Hat builder", tab == 1, () -> {
			tab = 1;
			opened();
		});
		y += 21;
		return tab == 0 ? capeTab(g, x, y, w, h - 21) : hatTab(g, x, y, w);
	}

	/** Name, save and save as copy. */
	private int saveRow(GuiGraphics g, int x, int y, int w, String box, Cosmetic old, Runnable fresh) {
		boolean known = old != null && de.voidvisuals.client.cosmetics.Catalog.get(old.id) != null;
		boolean narrow = w < 270;
		int bw = narrow ? (w - 25) / 2 : 78;
		ui.box(g, box, x, y, narrow ? w : w - bw * 2 - 26, 28, "Name of the design", "", t -> {
		});
		int by = narrow ? y + 20 : y - 1;
		int bx = narrow ? x : x + w - bw * 2 - 22;
		ui.button(g, "save_design", bx, by, bw, 17, "Save", "check", () -> save(known ? old : null));
		ui.button(g, "save_copy", bx + bw + 4, by, bw, 17, known ? "Copy" : "New", known ? "copy" : "plus", () -> {
			if (known) {
				save(null);
			} else {
				fresh.run();
			}
		});
		ui.iconButton(g, "new_design", x + w - 16, by, 16, "trash", false, fresh);
		if (ui.hover(x + w - 16, by, 16, 16)) {
			ui.hint(g, "Start again");
		}
		y = by - y > 5 ? y + 20 : y;
		return ui.statusLine(g, x, y + 21);
	}

	private void save(Cosmetic old) {
		try {
			Cosmetic c;
			if (tab == 0) {
				String name = ui.boxText("cape_name").isBlank() ? "My cape" : ui.boxText("cape_name");
				CapeImage image = image();
				if (image.empty()) {
					ui.say("The picture is completely transparent", true);
					return;
				}
				c = Creations.saveCape(old, name, image, null);
				oldCape = c;
			} else {
				String name = ui.boxText("hat_name").isBlank() ? "My hat" : ui.boxText("hat_name");
				HatBuilder b = HatBuilder.build(recipe);
				c = Creations.saveModel(old, Slot.HAT, name, b.json, b.picture(), recipe.deepCopy());
				oldHat = c;
			}
			Wardrobe.wear(c);
			ui.open(c);
			ui.say("Saved. You find it under Custom Cosmetics.", false);
		} catch (IOException | ModelData.Invalid e) {
			VoidVisuals.LOGGER.error("Design could not be saved", e);
			ui.say("The file could not be written", true);
		}
	}

	// ----- cape --------------------------------------------------------------------------------------

	private static CapeImage image() {
		return new CapeImage(new int[][] {px.clone()}, size, rows(size), 0.1f, OVERLAYS[overlay], color, second);
	}

	private void remember() {
		UNDO.push(px.clone());
		while (UNDO.size() > HISTORY) {
			UNDO.removeLast();
		}
		REDO.clear();
	}

	private void painted() {
		version++;
		capeDirty = true;
	}

	private void undo() {
		step(UNDO, REDO);
	}

	private void redo() {
		step(REDO, UNDO);
	}

	private void step(ArrayDeque<int[]> from, ArrayDeque<int[]> to) {
		if (from.isEmpty()) {
			return;
		}
		to.push(px.clone());
		px = from.pop();
		for (int s : SIZES) {
			if (s * rows(s) == px.length) {
				size = s;
			}
		}
		painted();
	}

	private int capeTab(GuiGraphics g, int x, int y, int w, int h) {
		Theme.Palette p = Ui.p();
		y = saveRow(g, x, y, w, "cape_name", oldCape, () -> {
			remember();
			px = fresh(size);
			overlay = 0;
			oldCape = null;
			ui.setBox("cape_name", "");
			painted();
		});
		int cw = Math.max(80, Math.min(Math.min(w * 46 / 100, 170), (h - 30) * 10 / 16));
		cw = cw / size * size > 60 ? cw / size * size : cw;
		int ch = cw * 16 / 10;
		// canvas
		Draw.glow(g, x, y, cw, ch, 8, Draw.c(p.accent(), 0.35f));
		for (int i = 0; i < 8; i++) {
			for (int j = 0; j < 13; j++) {
				Draw.round(g, x + i * cw / 8f, y + j * ch / 13f, cw / 8f, ch / 13f, 0, Draw.c((i + j) % 2 == 0 ? 0x3A3050 : 0x2A2238, 1f));
			}
		}
		Draw.tex(g, Textures.picture("painter", px, size, rows(size), version), x, y, cw, ch, Draw.c(0xFFFFFF, 1f));
		int lines = size == 40 ? 10 : size;
		for (int i = 1; i < lines; i++) {
			Draw.round(g, x + (float) i * cw / lines, y, 0.5f, ch, 0, Draw.c(0xFFFFFF, 0.10f));
		}
		for (int i = 1; i < lines * 16 / 10; i++) {
			Draw.round(g, x, y + i * ch / (lines * 1.6f), cw, 0.5f, 0, Draw.c(0xFFFFFF, 0.10f));
		}
		if (mirror) {
			Draw.round(g, x + cw / 2f - 0.5f, y, 1, ch, 0, Draw.c(p.accent2(), 0.7f));
		}
		Draw.line(g, x - 1, y - 1, cw + 2, ch + 2, 2, Draw.c(p.light(), 0.8f));
		float cell = (float) cw / size;
		if (ui.hover(x, y, cw, ch)) {
			int cx = (int) ((ui.mouseX - x) / cell);
			int cy = (int) ((ui.mouseY - y) / cell);
			float bs = stamp >= 0 ? size * 0.42f : tool < 2 ? brush : 1;
			float off = (float) Math.floor(bs / 2);
			Draw.line(g, x + (cx - off) * cell, y + (cy - off) * cell, bs * cell, bs * cell, 1, Draw.c(0xFFFFFF, 0.9f));
		}
		int top = y;
		int cwf = cw;
		ui.zone("paint", x, y, cw, ch, true, (mx, my) -> paint((int) Math.floor((mx - x) / cell), (int) Math.floor((my - top) / cell)), null);

		// tools on the right
		int tx = x + cw + 8;
		int tw = w - cw - 8;
		int ty = y;
		for (int i = 0; i < TOOLS.length; i++) {
			int t = i;
			ui.iconButton(g, "tool" + i, tx + i * 19, ty, 17, TOOLS[i], tool == i && stamp < 0, () -> {
				tool = t;
				stamp = -1;
			});
			if (ui.hover(tx + i * 19, ty, 17, 17)) {
				ui.hint(g, TOOL_NAMES[i]);
			}
		}
		int second_ = tw >= 19 * 7 ? 0 : 19;
		int ex = second_ == 0 ? tx + 19 * 4 : tx;
		ty += second_;
		ui.iconButton(g, "mirror", ex, ty, 17, "mirror", mirror, () -> mirror = !mirror);
		ui.iconButton(g, "undo", ex + 19, ty, 17, "undo", false, this::undo);
		ui.iconButton(g, "redo", ex + 38, ty, 17, "redo", false, this::redo);
		if (ui.hover(ex, ty, 55, 17)) {
			ui.hint(g, ui.mouseX < ex + 18 ? "Mirror left and right" : ui.mouseX < ex + 37 ? "Undo" : "Redo");
		}
		ty += 21;
		// colors: front color, second color, palette
		swatch(g, "color1", tx, ty, 26, 18, color, true, () -> ui.picker = new ColorPicker(ui, Ui.tr("Color 1"), color, c -> {
			color = c;
			capeDirty = true;
		}));
		swatch(g, "color2", tx + 29, ty, 26, 18, second, false, () -> ui.picker = new ColorPicker(ui, Ui.tr("Color 2"), second, c -> {
			second = c;
			capeDirty = true;
		}));
		ui.iconButton(g, "swap", tx + 58, ty, 17, "reset", false, () -> {
			int c = color;
			color = second;
			second = c;
			capeDirty = true;
		});
		for (int i = 0; i < 3 && tx + 80 + i * 17 < x + w - 12; i++) {
			int b = i + 1;
			ui.chip(g, "brush" + b, tx + 79 + i * 17, ty + 1, 15, 15, String.valueOf(b), brush == b, () -> brush = b);
		}
		ty += 23;
		int per = Math.max(4, Math.min(16, (tw + 2) / 14));
		for (int i = 0; i < PALETTE.length; i++) {
			int c = PALETTE[i];
			swatch(g, "pal" + i, tx + (i % per) * 14, ty + (i / per) * 14, 12, 12, c, color == c, () -> {
				color = c;
				capeDirty = true;
			});
		}
		ty += (PALETTE.length + per - 1) / per * 14 + 4;
		ty = chips(g, "Stamps", STAMPS, tx, ty, tw, stamp, i -> stamp = stamp == i ? -1 : i);
		ty = chips(g, "Fill the cape", FILLS, tx, ty, tw, -1, this::fill);

		y = Math.max(y + ch, ty) + 8;
		y = ui.section(g, "Design", x, y, w);
		y += 2 + ui.choice(g, "overlay", x, y, w, "Moving light", OVERLAY_NAMES, overlay, i -> {
			overlay = i;
			capeDirty = true;
		});
		String[] names = {"10 x 16", "20 x 32", "40 x 64"};
		y += 2 + ui.choice(g, "canvas", x, y, w, "Fineness", names, size == 10 ? 0 : size == 20 ? 1 : 2, i -> resize(SIZES[i]));
		String[] base = new String[CapeArt.ALL.size() + 1];
		base[0] = "Own drawing";
		for (int i = 0; i < CapeArt.ALL.size(); i++) {
			base[i + 1] = CapeArt.ALL.get(i).name();
		}
		y += 2 + ui.choice(g, "template", x, y, w, "Start with", base, 0, this::template);
		y += ui.para(g, "The moving light uses color 1 and color 2. Shape, size and wind can be changed after saving.", x + 4, y + 2, w - 8, p.muted()) + 6;

		if (capeDirty) {
			capeDirty = false;
			cape = Creations.draft(image());
		}
		ui.showDraft(cape);
		return y;
	}

	private void swatch(GuiGraphics g, String id, float x, float y, float w, float h, int c, boolean on, Runnable click) {
		float hv = Fx.hover("sw:" + id, ui.hover(x, y, w, h));
		if (hv > 0.01f || on) {
			Draw.glow(g, x, y, w, h, 5, Draw.c(c, 0.4f + 0.4f * hv));
		}
		Draw.round(g, x, y, w, h, 3, Draw.c(c, 1f));
		Draw.line(g, x, y, w, h, 3, Draw.c(on ? 0xFFFFFF : Theme.mix(c, 0xFFFFFF, 0.35f + 0.4f * hv), on ? 1f : 0.7f));
		ui.zone(id, x, y, w, h, false, (mx, my) -> click.run(), null);
	}

	private int chips(GuiGraphics g, String title, String[] names, int x, int y, int w, int on, java.util.function.IntConsumer click) {
		Draw.text(g, Ui.tr(title), x, y, 0.85f, Draw.c(Ui.p().muted(), 1f));
		y += 10;
		int cols = w >= 190 ? 4 : w >= 120 ? 3 : 2;
		float cw = (w - 3f * (cols - 1)) / cols;
		for (int i = 0; i < names.length; i++) {
			int k = i;
			ui.chip(g, title + i, x + (i % cols) * (cw + 3), y + (i / cols) * 15, cw, 13, names[i], on == i, () -> click.accept(k));
		}
		return y + (names.length + cols - 1) / cols * 15 + 4;
	}

	private void paint(int x, int y) {
		if (!stroke) {
			remember();
			stroke = true;
			lastX = x;
			lastY = y;
			if (stamp >= 0) {
				stampAt(x, y);
				painted();
				return;
			}
			if (tool == 2) {
				bucket(x, y);
				if (mirror) {
					bucket(size - 1 - x, y);
				}
				painted();
				return;
			}
		} else if (stamp >= 0 || tool == 2) {
			return;
		}
		if (tool == 3) {
			if (x >= 0 && y >= 0 && x < size && y < rows(size) && px[y * size + x] >>> 24 > 0) {
				color = px[y * size + x] & 0xFFFFFF;
				capeDirty = true;
			}
			return;
		}
		int n = Math.max(1, Math.max(Math.abs(x - lastX), Math.abs(y - lastY)));
		for (int i = 0; i <= n; i++) {
			dot(lastX + Math.round((x - lastX) * (float) i / n), lastY + Math.round((y - lastY) * (float) i / n));
		}
		lastX = x;
		lastY = y;
		painted();
	}

	private void dot(int x, int y) {
		int c = tool == 1 ? 0 : 0xFF000000 | color;
		int off = brush / 2;
		for (int j = 0; j < brush; j++) {
			for (int i = 0; i < brush; i++) {
				set(x + i - off, y + j - off, c);
				if (mirror) {
					set(size - 1 - (x + i - off), y + j - off, c);
				}
			}
		}
	}

	private static void set(int x, int y, int c) {
		if (x >= 0 && y >= 0 && x < size && y < rows(size)) {
			px[y * size + x] = c;
		}
	}

	private static void bucket(int x, int y) {
		if (x < 0 || y < 0 || x >= size || y >= rows(size)) {
			return;
		}
		int from = px[y * size + x];
		int to = 0xFF000000 | color;
		if (from == to) {
			return;
		}
		ArrayDeque<int[]> open = new ArrayDeque<>();
		open.push(new int[] {x, y});
		while (!open.isEmpty()) {
			int[] q = open.pop();
			if (q[0] < 0 || q[1] < 0 || q[0] >= size || q[1] >= rows(size) || px[q[1] * size + q[0]] != from) {
				continue;
			}
			px[q[1] * size + q[0]] = to;
			open.push(new int[] {q[0] + 1, q[1]});
			open.push(new int[] {q[0] - 1, q[1]});
			open.push(new int[] {q[0], q[1] + 1});
			open.push(new int[] {q[0], q[1] - 1});
		}
	}

	private void stampAt(int cx, int cy) {
		Paint.Canvas m = new Paint.Canvas(size, rows(size));
		float x = mirror && Math.abs(cx - size / 2f) < size * 0.12f ? size / 2f : cx + 0.5f;
		float y = cy + 0.5f;
		float r = size * 0.24f;
		switch (stamp) {
			case 0 -> m.star(x, y + r * 0.08f, r, 0.46f, 5, 0, 0xFFFFFF, 1);
			case 1 -> m.disc(x, y, r, 0xFFFFFF, 1).disc(x + r * 0.5f, y - r * 0.3f, r * 0.82f, 0, 1);
			case 2 -> m.disc(x - r * 0.46f, y - r * 0.34f, r * 0.52f, 0xFFFFFF, 1).disc(x + r * 0.46f, y - r * 0.34f, r * 0.52f, 0xFFFFFF, 1).poly(0xFFFFFF, 1, x - r * 0.92f, y - r * 0.08f, x + r * 0.92f, y - r * 0.08f, x, y + r * 0.95f);
			case 3 -> m.poly(0xFFFFFF, 1, x - r * 0.8f, y + r * 0.7f, x - r, y - r * 0.45f, x - r * 0.45f, y + r * 0.05f, x, y - r * 0.8f, x + r * 0.45f, y + r * 0.05f, x + r, y - r * 0.45f, x + r * 0.8f, y + r * 0.7f);
			case 4 -> m.poly(0xFFFFFF, 1, x + r * 0.25f, y - r, x - r * 0.65f, y + r * 0.18f, x - r * 0.05f, y + r * 0.18f, x - r * 0.3f, y + r, x + r * 0.65f, y - r * 0.22f, x + r * 0.05f, y - r * 0.22f, x + r * 0.5f, y - r);
			case 5 -> m.poly(0xFFFFFF, 1, x, y - r, x + r * 0.7f, y, x, y + r, x - r * 0.7f, y);
			case 6 -> m.ring(x, y, r * 0.85f, Math.max(1, r * 0.26f), 0xFFFFFF, 1);
			default -> m.star(x, y, r, 0.22f, 4, 0, 0xFFFFFF, 1);
		}
		boolean twice = mirror && x != size / 2f;
		int[] before = px.clone();
		for (int j = 0; j < rows(size); j++) {
			for (int i = 0; i < size; i++) {
				if ((m.px[j * size + i] & 255) > 120) {
					px[j * size + i] = 0xFF000000 | color;
					if (twice) {
						px[j * size + size - 1 - i] = 0xFF000000 | color;
					}
				}
			}
		}
		if (Arrays.equals(before, px)) {
			UNDO.poll();
		}
	}

	private void fill(int kind) {
		remember();
		int h = rows(size);
		Paint.Canvas c = new Paint.Canvas(size, h);
		int a = color;
		int b = second;
		float u = size / 10f;
		switch (kind) {
			case 0 -> c.each((x, y, o) -> a);
			case 1 -> c.gradient(a, b);
			case 2 -> c.each((x, y, o) -> (int) (x / u) % 2 == 0 ? a : b);
			case 3 -> c.each((x, y, o) -> ((int) (x / u / 2) + (int) (y / u / 2)) % 2 == 0 ? a : b);
			case 4 -> c.each((x, y, o) -> Math.hypot(x / u % 2 - 1, y / u % 2 - 1) < 0.62 ? b : a);
			case 5 -> {
				c.each((x, y, o) -> a);
				for (int i = 0; i < 26; i++) {
					c.twinkle(ThreadLocalRandom.current().nextInt(size), ThreadLocalRandom.current().nextInt(h), size >= 20 ? ThreadLocalRandom.current().nextInt(3) : 0, b, 1);
				}
			}
			case 6 -> {
				for (int i = 0; i < px.length; i++) {
					c.px[i] = px[i] & 0xFFFFFF;
				}
				c.each((x, y, o) -> Math.min(Math.min(x, size - x), Math.min(y + 0.01f, h - y)) < u * 0.95f ? a : o);
			}
			default -> {
				int seed = ThreadLocalRandom.current().nextInt(1000);
				c.each((x, y, o) -> Paint.mix(a, b, Paint.step(0.3f, 0.7f, Paint.fbm(x / u * 0.5f, y / u * 0.4f, seed))));
			}
		}
		for (int i = 0; i < px.length; i++) {
			px[i] = kind == 6 && px[i] >>> 24 == 0 && c.px[i] == 0 ? 0 : 0xFF000000 | c.px[i];
		}
		painted();
	}

	private void resize(int s) {
		if (s == size) {
			return;
		}
		remember();
		int[] n = new int[s * rows(s)];
		for (int y = 0; y < rows(s); y++) {
			for (int x = 0; x < s; x++) {
				n[y * s + x] = px[y * size / s * size + x * size / s];
			}
		}
		px = n;
		size = s;
		painted();
	}

	private void template(int i) {
		if (i == 0) {
			return;
		}
		CapeArt.Design d = CapeArt.ALL.get(i - 1);
		remember();
		Paint.Canvas c = new Paint.Canvas(CapeArt.W, CapeArt.H);
		d.painter().paint(c, d.animated() ? 1.3f : 0, d.c1(), d.c2());
		size = 40;
		px = new int[c.px.length];
		for (int k = 0; k < px.length; k++) {
			px[k] = 0xFF000000 | c.px[k];
		}
		painted();
	}

	// ----- hat ---------------------------------------------------------------------------------------

	private int hatTab(GuiGraphics g, int x, int y, int w) {
		y = saveRow(g, x, y, w, "hat_name", oldHat, () -> {
			recipe = HatBuilder.fresh();
			oldHat = null;
			ui.setBox("hat_name", "");
			hatDirty = true;
		});
		ui.button(g, "surprise", x, y, w, 18, "Surprise me", "sparkles", this::surprise);
		y += 24;
		int shape = (int) HatBuilder.get(recipe, "shape");
		for (Setting s : HatBuilder.PARTS) {
			boolean fits = switch (s.key) {
				case "brim" -> shape != 3 && shape != 4 && shape != 7;
				case "lean" -> shape == 0 || shape == 2 || shape == 5;
				case "points" -> shape == 3;
				case "band" -> shape != 3 && shape != 4;
				default -> true;
			};
			if (s.key.equals("c1")) {
				y = ui.section(g, "Colors and pattern", x, y + 4, w);
			} else if (s.key.equals("shape")) {
				y = ui.section(g, "Shape", x, y, w);
			} else if (s.key.equals("front")) {
				y = ui.section(g, "Decoration", x, y + 4, w);
			}
			if (fits) {
				y += ui.row(g, "hat_" + s.key, s, HatBuilder.get(recipe, s.key), x, y, w, v -> {
					recipe.addProperty(s.key, v);
					hatDirty = true;
				});
			}
		}
		if (hatDirty) {
			hatDirty = false;
			try {
				hat = Creations.draft(HatBuilder.build(recipe));
			} catch (ModelData.Invalid e) {
				VoidVisuals.LOGGER.error("Hat could not be built", e);
			}
		}
		if (hat != null) {
			ui.showDraft(hat);
		}
		return y;
	}

	private void surprise() {
		ThreadLocalRandom r = ThreadLocalRandom.current();
		for (Setting s : HatBuilder.PARTS) {
			double v = switch (s.type) {
				case COLOR -> Theme.hsv(r.nextFloat() < 0.6f ? 0.68f + r.nextFloat() * 0.25f : r.nextFloat(), 0.35f + 0.5f * r.nextFloat(), 0.6f + 0.4f * r.nextFloat()) & 0xFFFFFF;
				case TOGGLE -> r.nextInt(2);
				case CHOICE -> r.nextInt(s.choices.length);
				default -> s.clean(s.min + r.nextDouble() * (s.max - s.min));
			};
			if (s.key.equals("lean")) {
				v = s.clean(v * 0.6);
			} else if (s.key.equals("height")) {
				v = s.clean(4 + r.nextDouble() * 9);
			}
			recipe.addProperty(s.key, v);
		}
		hatDirty = true;
	}

	// ----- input -------------------------------------------------------------------------------------

	void release() {
		stroke = false;
	}

	boolean key(KeyEvent e) {
		if (tab == 0 && e.hasControlDown()) {
			if (e.key() == GLFW.GLFW_KEY_Z || e.key() == GLFW.GLFW_KEY_Y) {
				// German keyboards have Y and Z swapped, so the printed letter decides
				String name = GLFW.glfwGetKeyName(e.key(), e.scancode());
				boolean z = name == null ? e.key() == GLFW.GLFW_KEY_Z : name.equalsIgnoreCase("z");
				if (z && !e.hasShiftDown()) {
					undo();
				} else {
					redo();
				}
				return true;
			}
		}
		return false;
	}
}
