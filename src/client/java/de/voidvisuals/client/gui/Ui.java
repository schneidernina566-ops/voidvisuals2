package de.voidvisuals.client.gui;

import de.voidvisuals.client.Lang;
import de.voidvisuals.client.Setting;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;

/**
 * All controls of the menu. Immediate mode: a control draws itself and registers its click zone in
 * the same call, so what you see is always exactly what you can click.
 */
abstract class Ui extends Screen {
	interface Press {
		void at(double mx, double my);
	}

	record Zone(String id, float x, float y, float w, float h, int clipTop, int clipBottom, boolean drag, Press left, Press right) {
		boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h && my >= clipTop && my < clipBottom;
		}
	}

	final List<Zone> zones = new ArrayList<>();
	final Map<String, EditBox> boxes = new HashMap<>();
	final Map<String, String> drafts = new HashMap<>();
	private final Map<String, Long> pressed = new HashMap<>();

	int mouseX;
	int mouseY;
	int clipTop;
	int clipBottom;
	boolean dirty;
	/** True while a window lies on top, so nothing below reacts to the mouse. */
	boolean blocked;
	Zone active;
	/** Id of the choice that is unfolded at the moment. */
	String openChoice = "";
	ColorPicker picker;

	Ui(String title) {
		super(Component.literal(title));
	}

	static Theme.Palette p() {
		return Theme.p();
	}

	static String tr(String s) {
		return Lang.tr(s);
	}

	void changed() {
		dirty = true;
	}

	void saveNow() {
		if (dirty) {
			VoidConfig.save();
			dirty = false;
		}
	}

	// ----- basics --------------------------------------------------------------------------------

	boolean hover(float x, float y, float w, float h) {
		return !blocked && active == null && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h && mouseY >= clipTop && mouseY < clipBottom;
	}

	void zone(String id, float x, float y, float w, float h, boolean drag, Press left, Press right) {
		if (!blocked) {
			zones.add(new Zone(id, x, y, w, h, clipTop, clipBottom, drag, left, right));
		}
	}

	void text(GuiGraphics g, String s, float x, float y, int rgb) {
		Draw.text(g, tr(s), x, y, Draw.c(rgb, 1f));
	}

	/** Name of an option. It gets smaller before it is cut off, long German words need that. */
	void label(GuiGraphics g, String s, float x, float y, float room) {
		String t = tr(s);
		float k = Math.max(0.7f, Math.min(1f, room / Math.max(1, font.width(t))));
		Draw.text(g, Draw.fit(t, (int) Math.ceil(room / k)), x, y + (1f - k) * 4f, k, Draw.c(p().text(), 1f));
	}

	/** Centered text that gets smaller instead of being cut off. */
	void centeredFit(GuiGraphics g, String s, float cx, float y, float room, int rgb) {
		String t = tr(s);
		float k = Math.min(1f, room / font.width(t));
		Draw.text(g, t, k == 1f ? (float) Math.floor(cx - font.width(t) / 2f) : cx - font.width(t) * k / 2f, y + (1f - k) * 4f, k, Draw.c(rgb, 1f));
	}

	void centered(GuiGraphics g, String s, float cx, float y, int rgb) {
		String t = tr(s);
		Draw.text(g, t, (float) Math.floor(cx - font.width(t) / 2f), y, Draw.c(rgb, 1f));
	}

	/** Text whose colors flow from accent 1 to accent 2. */
	void flowing(GuiGraphics g, String s, float x, float y, float scale) {
		float t = Fx.time() * 0.9f * VoidConfig.f("anim.flow");
		float cx = 0;
		for (int i = 0; i < s.length(); i++) {
			String ch = s.substring(i, i + 1);
			float k = 0.5f + 0.5f * (float) Math.sin(t - i * 0.45f);
			Draw.text(g, ch, x + cx * scale, y, scale, Draw.c(Theme.mix(Theme.mix(p().accent(), 0xFFFFFF, 0.35f), Theme.mix(p().accent2(), 0xFFFFFF, 0.35f), k), 1f));
			cx += font.width(ch);
		}
	}

	/** Wrapped text, returns the used height. */
	int para(GuiGraphics g, String s, float x, float y, int w, int rgb) {
		int used = 0;
		for (FormattedCharSequence line : font.split(Component.literal(tr(s)), Math.max(20, w))) {
			int c = Draw.c(rgb, 1f);
			if ((c >>> 24) >= 8) {
				g.drawString(font, line, Math.round(x), Math.round(y) + used, c, true);
			}
			used += 10;
		}
		return used;
	}

	int section(GuiGraphics g, String title, int x, int y, int w) {
		String t = tr(title).toUpperCase(Locale.ROOT);
		Draw.text(g, t, x, y, Draw.c(p().light(), 1f));
		float lx = x + font.width(t) + 6;
		Draw.spin(g, Draw.RAMP, (lx + x + w) / 2f, y + 4.5f, Math.max(1, x + w - lx), 1f, 0f, Draw.c(p().accent(), 0.7f));
		return y + 14;
	}

	/** Glass card with shadow, light edge and hover glow. */
	void card(GuiGraphics g, float x, float y, float w, float h, float hover, float lit) {
		Theme.Palette p = p();
		if (hover > 0.01f || lit > 0.01f) {
			Draw.glow(g, x, y, w, h, 7 + 3 * hover, Draw.c(p.accent(), 0.30f * hover + 0.10f * lit));
		}
		Draw.gradV(g, x, y, w, h, 5, Draw.c(Theme.mix(p.panel2(), p.accent(), 0.07f + 0.13f * hover), 0.92f), Draw.c(Theme.mix(p.panel(), p.accent(), 0.02f + 0.06f * hover), 0.92f));
		if (lit > 0.01f) {
			Draw.fadeRight(g, x, y, w, h, 5, Draw.c(p.accent(), 0.16f * lit));
		}
		Draw.shine(g, x, y, w, Math.min(h, 14), 5, 0.045f + 0.03f * hover);
		Draw.line(g, x, y, w, h, 5, Draw.c(Theme.mix(p.border(), Theme.mix(p.accent(), p.accent2(), hover), Math.max(hover, lit * 0.55f)), 0.55f + 0.4f * hover));
	}

	/** Shrinks an element for a moment after it was clicked. */
	private void pushPress(GuiGraphics g, String id, float x, float y, float w, float h) {
		g.pose().pushMatrix();
		Long at = pressed.get(id);
		float speed = VoidConfig.f("anim.ripple");
		if (at == null || speed <= 0) {
			return;
		}
		float t = (Util.getMillis() - at) / 170f * speed;
		if (t >= 1f) {
			pressed.remove(id);
			return;
		}
		float s = 1f - 0.045f * (float) Math.sin(Math.PI * t);
		g.pose().translate(x + w / 2, y + h / 2);
		g.pose().scale(s, s);
		g.pose().translate(-x - w / 2, -y - h / 2);
	}

	void button(GuiGraphics g, String id, float x, float y, float w, float h, String label, String icon, Runnable onClick) {
		Theme.Palette p = p();
		float hv = Fx.hover("b:" + id, hover(x, y, w, h));
		pushPress(g, id, x, y, w, h);
		if (hv > 0.01f) {
			Draw.glow(g, x, y, w, h, 9, Draw.c(p.accent(), 0.45f * hv));
		}
		Draw.gradH(g, x, y, w, h, 5, Draw.c(Theme.mix(p.panel2(), p.accent(), 0.30f + 0.45f * hv), 0.96f), Draw.c(Theme.mix(p.panel2(), p.accent2(), 0.14f + 0.46f * hv), 0.96f));
		Draw.shine(g, x, y, w, h, 5, 0.07f);
		Draw.line(g, x, y, w, h, 5, Draw.c(Theme.mix(p.border(), p.light(), 0.25f + 0.6f * hv), 0.9f));
		Fx.sweep(g, "b:" + id, x, y, w, h);
		// long labels get a bit smaller before they are cut off
		float room = w - (icon == null ? 6 : 19);
		float k = Math.max(0.72f, Math.min(1f, room / Math.max(1, font.width(tr(label)))));
		String t = Draw.fit(tr(label), (int) Math.ceil(room / k));
		float tw = font.width(t) * k + (icon == null ? 0 : 13);
		float tx = (float) Math.floor(x + (w - tw) / 2);
		if (icon != null) {
			Draw.icon(g, icon, tx - 1, y + (h - 10) / 2, 10, Draw.c(p.text(), 1f));
			tx += 13;
		}
		Draw.text(g, t, tx, (float) Math.floor(y + (h - 8) / 2) + (1 - k) * 4, k, Draw.c(p.text(), 1f));
		g.pose().popMatrix();
		zone(id, x, y, w, h, false, (mx, my) -> onClick.run(), null);
	}

	void iconButton(GuiGraphics g, String id, float x, float y, float s, String icon, boolean on, Runnable onClick) {
		Theme.Palette p = p();
		float hv = Fx.hover("i:" + id, hover(x, y, s, s) || on);
		pushPress(g, id, x, y, s, s);
		if (hv > 0.01f) {
			Draw.glow(g, x + 1, y + 1, s - 2, s - 2, 7, Draw.c(p.accent(), 0.5f * hv));
			Draw.round(g, x, y, s, s, 5, Draw.c(p.accent(), 0.45f * hv));
		}
		float k = s * (0.62f + 0.08f * hv);
		Draw.icon(g, icon, x + (s - k) / 2, y + (s - k) / 2, k, Draw.c(Theme.mix(p.muted(), p.text(), hv), 1f));
		g.pose().popMatrix();
		zone(id, x, y, s, s, false, (mx, my) -> onClick.run(), null);
	}

	void switchShape(GuiGraphics g, String id, float x, float y, boolean on) {
		Theme.Palette p = p();
		float v = Fx.to("t:" + id, on ? 1f : 0f, "anim.toggle", 13f);
		if (v > 0.01f) {
			Draw.glow(g, x, y, 22, 12, 6, Draw.c(p.accent(), 0.55f * v * Fx.pulse(x)));
		}
		Draw.round(g, x, y, 22, 12, 6, Draw.c(Theme.mix(0x000000, p.panel2(), 0.55f), 0.95f));
		if (v > 0.01f) {
			Draw.gradH(g, x, y, 22, 12, 6, Draw.c(p.accent(), v), Draw.c(p.accent2(), v));
		}
		Draw.line(g, x, y, 22, 12, 6, Draw.c(Theme.mix(p.border(), p.light(), v), 0.9f));
		float stretch = 3f * (float) Math.sin(Math.PI * v);
		float kx = x + 2 + 10 * v - stretch * v;
		Draw.round(g, kx, y + 2, 8 + stretch, 8, 4, Draw.c(Theme.mix(p.muted(), 0xFFFFFF, v), 1f));
	}

	void flipped(boolean nowOn, float x, float y) {
		if (nowOn) {
			Fx.burst(x, y, 12, "sparkle");
		}
	}

	// ----- setting rows --------------------------------------------------------------------------

	private float rowBack(GuiGraphics g, String id, int x, int y, int w, int h) {
		float hv = Fx.hover("r:" + id, hover(x, y, w, h));
		if (hv > 0.01f) {
			Draw.fadeRight(g, x, y, w, h, 4, Draw.c(p().accent(), 0.13f * hv));
			Draw.round(g, x, y + 3, 2, h - 6, 1, Draw.c(p().accent2(), hv));
		}
		return hv;
	}

	void toggleRow(GuiGraphics g, String id, int x, int y, int w, String label, boolean on, Runnable flip) {
		rowBack(g, id, x, y, w, 18);
		label(g, label, x + 6, y + 5, w - 40);
		switchShape(g, id, x + w - 26, y + 3, on);
		zone(id, x, y, w, 18, false, (mx, my) -> {
			flip.run();
			flipped(!on, x + w - 15, y + 9);
			changed();
			saveNow();
		}, null);
	}

	void slider(GuiGraphics g, String id, int x, int y, int w, String label, float f, String value, Consumer<Float> set) {
		Theme.Palette p = p();
		boolean drag = active != null && active.id.equals(id);
		float hv = Fx.hover("r:" + id, hover(x, y, w, 18) || drag);
		if (hv > 0.01f) {
			Draw.fadeRight(g, x, y, w, 18, 4, Draw.c(p.accent(), 0.13f * hv));
			Draw.round(g, x, y + 3, 2, 12, 1, Draw.c(p.accent2(), hv));
		}
		int labelW = Math.min(150, w * 42 / 100);
		label(g, label, x + 6, y + 5, labelW - 9);
		int valueW = 40;
		float tx = x + labelW;
		float tw = w - labelW - valueW - 8;
		f = Math.max(0f, Math.min(1f, f));
		float shown = Fx.to("s:" + id, f, "anim.toggle", 26f);
		Draw.round(g, tx, y + 7, tw, 4, 2, Draw.c(0x000000, 0.55f));
		Draw.line(g, tx, y + 7, tw, 4, 2, Draw.c(p.border(), 0.6f));
		float fw = Math.max(4, tw * shown);
		Draw.gradH(g, tx, y + 7, fw, 4, 2, Draw.c(p.accent(), 1f), Draw.c(p.accent2(), 1f));
		if (hv > 0.05f && fw > 14) {
			// light that runs along the filled part
			float k = (Fx.time() * 0.8f * Math.max(0.2f, VoidConfig.f("anim.flow"))) % 1f;
			g.enableScissor((int) tx, y + 6, Math.round(tx + fw), y + 12);
			Draw.tex(g, Draw.BAND, tx - 14 + (fw + 14) * k, y + 7, 14, 4, Draw.c(0xFFFFFF, 0.65f * hv));
			g.disableScissor();
		}
		float kx = tx + tw * shown;
		Draw.orb(g, kx, y + 9, 9 + 4 * hv, Draw.c(p.accent2(), 0.45f + 0.35f * hv));
		float r = 4f + (drag ? 1f : 0.5f * hv);
		Draw.tex(g, Draw.DISC, kx - r, y + 9 - r, r * 2, r * 2, Draw.c(0xFFFFFF, 1f));
		Draw.tex(g, Draw.DISC, kx - 2, y + 7, 4, 4, Draw.c(p.accent(), 1f));
		Draw.text(g, value, x + w - 4 - font.width(value), y + 5, Draw.c(p.light(), 1f));
		zone(id, tx - 5, y, tw + 10, 18, true, (mx, my) -> {
			set.accept((float) Math.max(0, Math.min(1, (mx - tx) / tw)));
			changed();
		}, null);
	}

	/** Row for any setting. Returns the height it used. */
	int setting(GuiGraphics g, Setting s, int x, int y, int w) {
		switch (s.type) {
			case TOGGLE -> toggleRow(g, s.id, x, y, w, s.label, VoidConfig.flag(s.id), () -> VoidConfig.put(s.id, VoidConfig.flag(s.id) ? 0 : 1));
			case SLIDER -> {
				double v = VoidConfig.num(s.id);
				slider(g, s.id, x, y, w, s.label, (float) ((v - s.min) / (s.max - s.min)), s.id.equals("world_time.time") ? de.voidvisuals.client.hud.HudRenderer.gameTime((long) v) : s.format(v),
					f -> VoidConfig.put(s.id, s.min + f * (s.max - s.min)));
			}
			case COLOR -> colorRow(g, s.id, x, y, w, s.label, VoidConfig.i(s.id), rgb -> {
				VoidConfig.put(s.id, rgb);
				Theme.refresh();
			});
			case CHOICE -> {
				return 2 + choice(g, s.id, x, y, w, s.label, s.choices, VoidConfig.i(s.id), i -> {
					VoidConfig.put(s.id, i);
					Theme.refresh();
				});
			}
			case TEXT -> {
				text(g, s.label, x + 6, y + 5, p().text());
				box(g, s.id, x + w - Math.min(230, w - 60), y + 1, Math.min(230, w - 60), 80, "", VoidConfig.text(s.id), t -> {
					VoidConfig.put(s.id, t);
					changed();
				});
				return 21;
			}
		}
		return 20;
	}

	/** Row with a color field, a click opens the picker. */
	void colorRow(GuiGraphics g, String id, int x, int y, int w, String label, int color, java.util.function.IntConsumer set) {
		rowBack(g, id, x, y, w, 18);
		label(g, label, x + 6, y + 5, w - 94);
		String hex = String.format(Locale.ROOT, "#%06X", color);
		Draw.text(g, hex, x + w - 38 - font.width(hex), y + 5, Draw.c(p().muted(), 1f));
		Draw.glow(g, x + w - 31, y + 3, 27, 12, 6, Draw.c(color, 0.5f));
		Draw.round(g, x + w - 31, y + 3, 27, 12, 4, Draw.c(color, 1f));
		Draw.line(g, x + w - 31, y + 3, 27, 12, 4, Draw.c(0xFFFFFF, 0.7f));
		zone(id, x, y, w, 18, false, (mx, my) -> picker = new ColorPicker(this, tr(label), color, rgb -> {
			set.accept(rgb);
			changed();
		}), null);
	}

	/** Small button with text that can be switched on. */
	void chip(GuiGraphics g, String id, float x, float y, float w, float h, String label, boolean on, Runnable click) {
		Theme.Palette p = p();
		float hv = Fx.hover("chip:" + id, hover(x, y, w, h));
		float o = Fx.to("chipon:" + id, on ? 1f : 0f, "anim.toggle", 13f);
		Draw.round(g, x, y, w, h, 4, Draw.c(Theme.mix(p.panel(), p.accent(), 0.12f + 0.25f * hv), 0.9f));
		if (o > 0.01f) {
			Draw.gradH(g, x, y, w, h, 4, Draw.c(p.accent(), 0.9f * o), Draw.c(p.accent2(), 0.7f * o));
		}
		Draw.line(g, x, y, w, h, 4, Draw.c(Theme.mix(p.border(), p.light(), Math.max(hv, o)), 0.8f));
		centeredFit(g, label, x + w / 2, y + (h - 8) / 2, w - 5, Theme.mix(p.muted(), p.text(), Math.max(hv, o)));
		zone(id, x, y, w, h, false, (mx, my) -> click.run(), null);
	}

	/** Small card with a number: icon, label and value. */
	void stat(GuiGraphics g, float x, float y, float w, float h, String icon, String label, String value, int color) {
		Theme.Palette p = p();
		float hv = Fx.hover("st:" + label + Math.round(x), hover(x, y, w, h));
		card(g, x, y, w, h, hv * 0.6f, 0.25f);
		Draw.round(g, x + 5, y + h / 2 - 8, 16, 16, 5, Draw.c(color, 0.20f));
		Draw.icon(g, icon, x + 7.5f, y + h / 2 - 5.5f, 11, Draw.c(Theme.mix(color, 0xFFFFFF, 0.35f), 1f));
		float room = w - 30;
		String l = tr(label);
		float k = Math.max(0.6f, Math.min(0.78f, room / Math.max(1, font.width(l))));
		Draw.text(g, Draw.fit(l, (int) (room / k)), x + 26, y + h / 2 - 8.5f, k, Draw.c(p.muted(), 1f));
		float q = Math.max(0.65f, Math.min(1f, room / Math.max(1, font.width(value))));
		Draw.text(g, Draw.fit(value, (int) (room / q)), x + 26, y + h / 2 + 0.5f + (1 - q) * 3, q, Draw.c(p.text(), 1f));
	}

	/** Big title of a page with an icon and one line below it. */
	int head(GuiGraphics g, String icon, String title, String text, int x, int y, int w) {
		Theme.Palette p = p();
		Draw.glow(g, x + 1, y + 1, 22, 22, 9, Draw.c(p.accent(), 0.45f * Fx.pulse(0)));
		Draw.gradV(g, x + 1, y + 1, 22, 22, 7, Draw.c(p.accent(), 0.95f), Draw.c(p.accent2(), 0.75f));
		Draw.shine(g, x + 1, y + 1, 22, 11, 7, 0.22f);
		Draw.icon(g, icon, x + 5.5f, y + 5.5f, 13, Draw.c(0xFFFFFF, 1f));
		Draw.text(g, tr(title), x + 30, y + 2, 1.25f, Draw.c(p.text(), 1f));
		String t = tr(text);
		float k = Math.max(0.7f, Math.min(0.85f, (w - 34f) / Math.max(1, font.width(t))));
		Draw.text(g, Draw.fit(t, (int) ((w - 34) / k)), x + 30, y + 15.5f, k, Draw.c(p.muted(), 1f));
		return y + 31;
	}

	/** Line chart of a row of numbers. */
	void graph(GuiGraphics g, float x, float y, float w, float h, float[] v, float max, int color, int color2) {
		Theme.Palette p = p();
		Draw.gradV(g, x, y, w, h, 5, Draw.c(p.top(), 0.85f), Draw.c(p.panel(), 0.85f));
		for (int i = 1; i < 4; i++) {
			Draw.tex(g, Draw.BAND, x + 4, y + h * i / 4f, w - 8, 0.8f, Draw.c(p.border(), 0.5f));
		}
		if (v.length > 1) {
			float step = (w - 8) / (v.length - 1);
			for (int i = 1; i < v.length; i++) {
				float a = y + h - 4 - (h - 10) * Math.min(1f, v[i - 1] / max);
				float b = y + h - 4 - (h - 10) * Math.min(1f, v[i] / max);
				float k = i / (float) v.length;
				int c = Theme.mix(color, color2, k);
				float low = Math.max(a, b);
				g.fillGradient(Math.round(x + 4 + (i - 1) * step), Math.round(low), Math.round(x + 4 + i * step), Math.round(y + h - 3), Draw.c(c, 0.28f), Draw.c(c, 0.02f));
				Draw.segment(g, x + 4 + (i - 1) * step, a, x + 4 + i * step, b, 2.4f, Draw.c(c, 1f));
			}
			float last = y + h - 4 - (h - 10) * Math.min(1f, v[v.length - 1] / max);
			Draw.orb(g, x + w - 4, last, 7, Draw.c(color2, 0.8f * Fx.pulse(1)));
			Draw.tex(g, Draw.DISC, x + w - 5.5f, last - 1.5f, 3, 3, Draw.c(0xFFFFFF, 1f));
		}
		Draw.line(g, x, y, w, h, 5, Draw.c(p.border(), 0.9f));
	}

	/** Opens a folder of this mod on the computer. */
	void folder(java.nio.file.Path p) {
		try {
			java.nio.file.Files.createDirectories(p);
			Util.getPlatform().openPath(p);
		} catch (java.io.IOException e) {
			de.voidvisuals.client.Notify.error("The folder could not be opened");
		}
	}

	void hint(GuiGraphics g, String text) {
		g.setTooltipForNextFrame(font, font.split(Component.literal(tr(text)), 190), mouseX, mouseY);
	}

	/** Drop-down that unfolds inside the page. */
	int choice(GuiGraphics g, String id, int x, int y, int w, String label, String[] options, int value, Consumer<Integer> set) {
		Theme.Palette p = p();
		boolean open = openChoice.equals(id);
		rowBack(g, id, x, y, w, 18);
		int bw = Math.min(126, w * 46 / 100);
		label(g, label, x + 6, y + 5, w - bw - 12);
		float bx = x + w - bw - 2;
		float o = Fx.to("c:" + id, open ? 1f : 0f, "anim.page", 15f);
		float hv = Fx.hover("cb:" + id, hover(bx, y + 1, bw, 16));
		Draw.gradV(g, bx, y + 1, bw, 16, 4, Draw.c(Theme.mix(p.panel2(), p.accent(), 0.2f + 0.25f * hv), 0.95f), Draw.c(Theme.mix(p.panel(), p.accent(), 0.10f + 0.2f * hv), 0.95f));
		Draw.line(g, bx, y + 1, bw, 16, 4, Draw.c(Theme.mix(p.border(), p.light(), Math.max(hv, o)), 0.9f));
		Draw.text(g, Draw.fit(tr(options[Math.max(0, Math.min(options.length - 1, value))]), bw - 20), bx + 6, y + 5, Draw.c(p.text(), 1f));
		g.pose().pushMatrix();
		g.pose().translate(bx + bw - 9, y + 9);
		g.pose().rotate((float) Math.PI * o);
		Draw.icon(g, "down", -5, -5, 10, Draw.c(p.light(), 1f));
		g.pose().popMatrix();
		zone(id, x, y, w, 18, false, (mx, my) -> openChoice = open ? "" : id, (mx, my) -> {
			set.accept((value + 1) % options.length);
			changed();
			saveNow();
		});
		int cols = w >= 300 ? 4 : 3;
		int rows = (options.length + cols - 1) / cols;
		int extra = Math.round((rows * 17 + 4) * o);
		if (extra > 2) {
			g.enableScissor(x, Math.max(clipTop, y + 18), x + w, Math.max(Math.max(clipTop, y + 18), Math.min(clipBottom, y + 18 + extra)));
			int oldBottom = clipBottom;
			clipBottom = Math.min(clipBottom, y + 18 + extra);
			float cw = (w - 8 - 4f * (cols - 1)) / cols;
			for (int i = 0; i < options.length; i++) {
				float cx = x + 4 + (i % cols) * (cw + 4);
				float cy = y + 20 + (i / cols) * 17;
				boolean sel = i == value;
				float h = Fx.hover("co:" + id + i, hover(cx, cy, cw, 15));
				if (sel) {
					Draw.gradH(g, cx, cy, cw, 15, 4, Draw.c(p.accent(), 0.85f), Draw.c(p.accent2(), 0.7f));
				} else {
					Draw.round(g, cx, cy, cw, 15, 4, Draw.c(Theme.mix(p.panel(), p.accent(), 0.12f + 0.4f * h), 0.95f));
				}
				Draw.line(g, cx, cy, cw, 15, 4, Draw.c(Theme.mix(p.border(), p.light(), sel ? 0.8f : h), 0.8f));
				String t = Draw.fit(tr(options[i]), (int) cw - 6);
				Draw.text(g, t, (float) Math.floor(cx + (cw - font.width(t)) / 2), cy + 4, Draw.c(p.text(), 1f));
				int index = i;
				zone(id + "#" + i, cx, cy, cw, 15, false, (mx, my) -> {
					set.accept(index);
					changed();
					saveNow();
				}, null);
			}
			clipBottom = oldBottom;
			g.disableScissor();
		}
		return 18 + extra;
	}

	/** Text field. It keeps its text while the page is scrolled or the window is resized. */
	EditBox box(GuiGraphics g, String id, float x, float y, float w, int maxLength, String hint, String initial, Consumer<String> onChange) {
		EditBox b = boxes.get(id);
		if (b == null) {
			b = new EditBox(font, 0, 0, Math.max(20, Math.round(w) - 10), 12, Component.literal(hint));
			b.setBordered(false);
			b.setMaxLength(maxLength);
			b.setValue(drafts.getOrDefault(id, initial));
			b.moveCursorToStart(false);
			b.setResponder(t -> {
				drafts.put(id, t);
				onChange.accept(t);
			});
			boxes.put(id, b);
			addWidget(b);
		}
		b.setTextColor(0xFFFFFFFF);
		b.setHint(Component.literal(tr(hint)).withColor(Theme.mix(p().muted(), p().panel(), 0.42f)));
		boolean inside = y >= clipTop && y + 16 <= clipBottom && !blocked;
		b.visible = inside;
		b.active = inside;
		float fo = Fx.to("f:" + id, b.isFocused() ? 1f : 0f, "anim.hover", 14f);
		if (fo > 0.01f) {
			Draw.glow(g, x, y, w, 16, 7, Draw.c(p().accent(), 0.5f * fo));
		}
		Draw.round(g, x, y, w, 16, 4, Draw.c(Theme.mix(0x000000, p().panel(), 0.7f), 0.9f));
		Draw.line(g, x, y, w, 16, 4, Draw.c(Theme.mix(p().border(), p().light(), fo), 0.9f));
		b.setPosition(Math.round(x) + 5, Math.round(y) + 4);
		b.setWidth(Math.round(w) - 10);
		if (inside) {
			b.render(g, mouseX, mouseY, 0f);
		}
		return b;
	}

	void setBox(String id, String value) {
		drafts.put(id, value);
		EditBox b = boxes.get(id);
		if (b != null) {
			b.setValue(value);
		}
	}

	String boxText(String id) {
		return drafts.getOrDefault(id, "");
	}

	// ----- mouse ---------------------------------------------------------------------------------

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		for (EditBox b : boxes.values()) {
			if (b.visible && b.isMouseOver(mx, my)) {
				return super.mouseClicked(event, doubleClick);
			}
		}
		clearFocus();
		for (int i = zones.size() - 1; i >= 0; i--) {
			Zone z = zones.get(i);
			if (z.contains(mx, my)) {
				Press action = event.button() == 0 ? z.left : event.button() == 1 ? z.right : null;
				if (action == null) {
					return true;
				}
				if (z.drag) {
					active = z;
				} else if (!z.id.startsWith("-")) {
					Fx.ripple(z.x, z.y, z.w, z.h, (float) mx, (float) my);
					pressed.put(z.id, Util.getMillis());
				}
				action.at(mx, my);
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (active != null) {
			active.left.at(event.x(), event.y());
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (active != null) {
			active = null;
			saveNow();
			return true;
		}
		return super.mouseReleased(event);
	}
}
