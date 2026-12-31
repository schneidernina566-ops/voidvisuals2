package de.voidvisuals.client.gui;

import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphics;

/** Color window with HSV field, RGB sliders, hex input and saved colors. */
final class ColorPicker {
	private static final int W = 232;
	private static final int H = 168;
	private static final int[] BASE = {0x8B35FF, 0xA855F7, 0x7C3AED, 0xC4A1FF, 0xD8B4FE, 0xE879F9, 0xFF4D9D, 0xFF4D6D, 0xFFB347, 0xFFE066, 0x7CFFB0, 0x4DE8D0, 0x66D9FF, 0x5B8CFF, 0xFFFFFF, 0x808080, 0x000000};

	private final Ui ui;
	private final String title;
	private final int before;
	private final IntConsumer set;
	private float h;
	private float s;
	private float v;
	private int rgb;

	ColorPicker(Ui ui, String title, int start, IntConsumer set) {
		this.ui = ui;
		this.title = title;
		this.before = start;
		this.set = set;
		take(start);
		ui.setBox("-hex", String.format(Locale.ROOT, "%06X", start));
	}

	private void take(int color) {
		rgb = color & 0xFFFFFF;
		float[] a = Theme.toHsv(rgb);
		// keep the hue for grey tones, they have none
		if (a[1] > 0.001f && a[2] > 0.001f) {
			h = a[0];
		}
		s = a[1];
		v = a[2];
	}

	private void apply(boolean updateHex) {
		if (updateHex) {
			ui.setBox("-hex", String.format(Locale.ROOT, "%06X", rgb));
		}
		set.accept(rgb);
	}

	private void hsv() {
		rgb = Theme.hsv(h, s, v);
		apply(true);
	}

	void draw(GuiGraphics g) {
		Theme.Palette p = Theme.p();
		int x = (ui.width - W) / 2;
		int y = (ui.height - H) / 2;
		g.fill(0, 0, ui.width, ui.height, Draw.c(0x000000, 0.45f));
		ui.zone("-outside", 0, 0, ui.width, ui.height, false, (mx, my) -> close(), (mx, my) -> close());
		Draw.glow(g, x, y, W, H, 16, Draw.c(p.accent(), 0.5f));
		Draw.gradV(g, x, y, W, H, 7, Draw.c(p.panel2(), 0.99f), Draw.c(p.panel(), 0.99f));
		Draw.line(g, x, y, W, H, 7, Draw.c(p.accent(), 0.9f));
		ui.zone("-window", x, y, W, H, false, (mx, my) -> { }, null);
		Draw.text(g, title, x + 9, y + 8, Draw.c(p.text(), 1f));
		ui.iconButton(g, "-pclose", x + W - 21, y + 4, 15, "close", false, this::close);

		// saturation / brightness field
		int fx = x + 9;
		int fy = y + 23;
		int fw = 108;
		int fh = 76;
		g.fill(fx, fy, fx + fw, fy + fh, Draw.c(Theme.hsv(h, 1, 1), 1f));
		Draw.tex(g, Draw.RAMP, fx, fy, fw, fh, Draw.c(0xFFFFFF, 1f));
		g.fillGradient(fx, fy, fx + fw, fy + fh, Draw.c(0x000000, 0f), Draw.c(0x000000, 1f));
		Draw.line(g, fx - 1, fy - 1, fw + 2, fh + 2, 2, Draw.c(p.border(), 1f));
		float cx = fx + s * fw;
		float cy = fy + (1 - v) * fh;
		Draw.tex(g, Draw.DISC, cx - 4.5f, cy - 4.5f, 9, 9, Draw.c(0xFFFFFF, 1f));
		Draw.tex(g, Draw.DISC, cx - 3.2f, cy - 3.2f, 6.4f, 6.4f, Draw.c(rgb, 1f));
		ui.zone("-sv", fx, fy, fw, fh, true, (mx, my) -> {
			s = (float) Math.max(0, Math.min(1, (mx - fx) / fw));
			v = 1f - (float) Math.max(0, Math.min(1, (my - fy) / fh));
			hsv();
		}, null);

		// hue bar
		int hx = fx + fw + 7;
		for (int i = 0; i < 6; i++) {
			g.fillGradient(hx, fy + fh * i / 6, hx + 11, fy + fh * (i + 1) / 6, Draw.c(Theme.hsv(i / 6f, 1, 1), 1f), Draw.c(Theme.hsv((i + 1) / 6f, 1, 1), 1f));
		}
		Draw.line(g, hx - 1, fy - 1, 13, fh + 2, 2, Draw.c(p.border(), 1f));
		Draw.round(g, hx - 2, fy + h * fh - 2, 15, 4, 2, Draw.c(0xFFFFFF, 1f));
		ui.zone("-hue", hx - 2, fy, 15, fh, true, (mx, my) -> {
			h = (float) Math.max(0, Math.min(0.9999, (my - fy) / fh));
			hsv();
		}, null);

		// right side: preview, hex, RGB
		int rx = hx + 19;
		int rw = x + W - 9 - rx;
		Draw.round(g, rx, fy, rw / 2f, 15, 3, Draw.c(before, 1f));
		Draw.round(g, rx + rw / 2f, fy, rw / 2f, 15, 3, Draw.c(rgb, 1f));
		Draw.line(g, rx, fy, rw, 15, 3, Draw.c(0xFFFFFF, 0.5f));
		Draw.text(g, "#", rx, fy + 23, Draw.c(p.muted(), 1f));
		var hex = ui.box(g, "-hex", rx + 8, fy + 19, rw - 8, 6, "", "", t -> {
			if (t.matches("[0-9a-fA-F]{6}")) {
				int c = Integer.parseInt(t, 16);
				if (c != rgb) {
					take(c);
					apply(false);
				}
			}
		});
		hex.setFilter(t -> t.matches("[0-9a-fA-F]*"));
		String[] names = {"R", "G", "B"};
		int[] colors = {0xFF5C6C, 0x5CFF8A, 0x5C9CFF};
		for (int i = 0; i < 3; i++) {
			int shift = 16 - 8 * i;
			int val = (rgb >> shift) & 255;
			int ry = fy + 41 + i * 13;
			Draw.text(g, names[i], rx, ry, Draw.c(colors[i], 1f));
			float tx = rx + 9;
			float tw = rw - 30;
			Draw.round(g, tx, ry + 2, tw, 4, 2, Draw.c(0x000000, 0.6f));
			Draw.round(g, tx, ry + 2, Math.max(4, tw * val / 255f), 4, 2, Draw.c(colors[i], 1f));
			Draw.tex(g, Draw.DISC, tx + tw * val / 255f - 3.5f, ry + 0.5f, 7, 7, Draw.c(0xFFFFFF, 1f));
			Draw.text(g, String.valueOf(val), x + W - 9 - Draw.width(String.valueOf(val)), ry, Draw.c(p.muted(), 1f));
			ui.zone("-rgb" + i, tx - 3, ry - 2, tw + 6, 12, true, (mx, my) -> {
				int n = (int) Math.round(Math.max(0, Math.min(1, (mx - tx) / tw)) * 255);
				take(rgb & ~(255 << shift) | n << shift);
				apply(true);
			}, null);
		}

		// palettes
		int py = fy + fh + 9;
		swatches(g, x + 9, py, BASE, false);
		List<Integer> saved = VoidConfig.get().savedColors;
		int[] own = saved.stream().mapToInt(Integer::intValue).toArray();
		swatches(g, x + 9, py + 16, own, true);
		ui.button(g, "-save", x + 9, y + H - 24, 104, 16, "Save color", "plus", () -> {
			if (!saved.contains(rgb)) {
				saved.add(rgb);
				while (saved.size() > 17) {
					saved.remove(0);
				}
				ui.changed();
			}
		});
		ui.button(g, "-ok", x + W - 113, y + H - 24, 104, 16, "Done", null, this::close);
	}

	private void swatches(GuiGraphics g, int x, int y, int[] colors, boolean own) {
		if (own && colors.length == 0) {
			Draw.text(g, Ui.tr("Your saved colors appear here."), x, y + 2, Draw.c(Theme.p().muted(), 1f));
			return;
		}
		for (int i = 0; i < colors.length; i++) {
			int c = colors[i];
			float sx = x + i * 12.6f;
			float hv = Fx.hover("sw" + own + i, ui.hover(sx, y, 11, 11));
			if (hv > 0.01f) {
				Draw.glow(g, sx, y, 11, 11, 6, Draw.c(c, 0.8f * hv));
			}
			Draw.round(g, sx, y, 11, 11, 3, Draw.c(c, 1f));
			Draw.line(g, sx, y, 11, 11, 3, Draw.c(0xFFFFFF, c == rgb ? 1f : 0.35f + 0.4f * hv));
			ui.zone("-sw" + own + i, sx, y, 12, 12, false, (mx, my) -> {
				take(c);
				apply(true);
			}, own ? (mx, my) -> {
				VoidConfig.get().savedColors.remove((Integer) c);
				ui.changed();
			} : null);
		}
	}

	void close() {
		ui.picker = null;
		ui.saveNow();
	}
}
