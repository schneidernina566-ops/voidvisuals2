package de.voidvisuals.client.hud;

import com.mojang.blaze3d.platform.InputConstants;
import de.voidvisuals.client.Keys;
import de.voidvisuals.client.Lang;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fonts;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Shows the keys of the player as key caps. The names always come from the controls of the game, so changed
 * bindings, mouse buttons and special keys show up at once. A key that does two things is shown only once.
 */
public final class Keystrokes {
	/** One key cap. cps: line below the name, null for none. */
	public record Cap(String id, String label, float x, float y, float w, float h, boolean down, String cps) {
	}

	private Keystrokes() {
	}

	/** All key caps with their place. Also used by the tests. */
	public static List<Cap> caps(Minecraft mc) {
		var o = mc.options;
		float s = 20 * VoidConfig.f("keystrokes.size");
		float gap = VoidConfig.f("keystrokes.gap");
		float full = 3 * s + 2 * gap;
		List<Cap> r = new ArrayList<>();
		Set<InputConstants.Key> shown = new HashSet<>();
		add(r, shown, "up", o.keyUp, s + gap, 0, s, s, false);
		float y = s + gap;
		add(r, shown, "left", o.keyLeft, 0, y, s, s, false);
		add(r, shown, "down", o.keyDown, s + gap, y, s, s, false);
		add(r, shown, "right", o.keyRight, 2 * (s + gap), y, s, s, false);
		y += s + gap;
		if (VoidConfig.flag("keystrokes.mouse")) {
			y = pair(r, shown, "attack", o.keyAttack, "use", o.keyUse, y, full, s, gap, VoidConfig.flag("keystrokes.cps"));
		}
		if (VoidConfig.flag("keystrokes.jump") && add(r, shown, "jump", o.keyJump, 0, y, full, s * 0.7f, false)) {
			y += s * 0.7f + gap;
		}
		if (VoidConfig.flag("keystrokes.extra")) {
			pair(r, shown, "sneak", o.keyShift, "sprint", o.keySprint, y, full, s * 0.8f, gap, false);
		}
		return r;
	}

	/** Two caps side by side. When one of them is not there, the other one gets the whole width. */
	private static float pair(List<Cap> r, Set<InputConstants.Key> shown, String a, KeyMapping ka, String b, KeyMapping kb, float y, float full, float h, float gap, boolean cps) {
		boolean first = !ka.isUnbound() && !shown.contains(Keys.bound(ka));
		boolean second = !kb.isUnbound() && !shown.contains(Keys.bound(kb)) && !(first && Keys.bound(kb).equals(Keys.bound(ka)));
		float half = first && second ? (full - gap) / 2 : full;
		if (first) {
			add(r, shown, a, ka, 0, y, half, h, cps);
		}
		if (second) {
			add(r, shown, b, kb, first ? half + gap : 0, y, half, h, cps);
		}
		return first || second ? y + h + gap : y;
	}

	private static boolean add(List<Cap> r, Set<InputConstants.Key> shown, String id, KeyMapping m, float x, float y, float w, float h, boolean cps) {
		if (m.isUnbound() || !shown.add(Keys.bound(m))) {
			return false;
		}
		String label = Keys.label(m);
		r.add(new Cap(id, label.equals("SPACE") ? Lang.tr("SPACE") : label, x, y, w, h, Keys.down(m), cps ? Keys.cps(m) + " CPS" : null));
		return true;
	}

	static void draw(GuiGraphics g, Minecraft mc) {
		HudLayout.use("keys");
		List<Cap> caps = caps(mc);
		float w = 1;
		float h = 1;
		for (Cap c : caps) {
			w = Math.max(w, c.x + c.w);
			h = Math.max(h, c.y + c.h);
		}
		if (caps.isEmpty()) {
			return;
		}
		HudLayout.element(g, "keys", w, h, q -> {
			for (Cap c : caps) {
				cap(q, c);
			}
		});
	}

	/** The same caps inside the menu, centered and not taller than room. Some keys light up by themselves. */
	public static void preview(GuiGraphics g, Minecraft mc, float cx, float cy, float room) {
		HudLayout.use("keys");
		List<Cap> caps = caps(mc);
		float w = 1;
		float h = 1;
		for (Cap c : caps) {
			w = Math.max(w, c.x + c.w);
			h = Math.max(h, c.y + c.h);
		}
		float s = Math.min(1f, room / h);
		g.pose().pushMatrix();
		g.pose().translate(cx - w * s / 2, cy - h * s / 2);
		g.pose().scale(s, s);
		int lit = (int) (Fx.time() * 1.6f) % Math.max(1, caps.size());
		for (int i = 0; i < caps.size(); i++) {
			Cap c = caps.get(i);
			cap(g, new Cap("p_" + c.id, c.label, c.x, c.y, c.w, c.h, i == lit, c.cps));
		}
		g.pose().popMatrix();
		HudLayout.style = HudStyle.DEFAULT;
	}

	private static int color(String id) {
		return switch (VoidConfig.i("keystrokes.colors")) {
			case 1 -> VoidConfig.i("keystrokes.color");
			case 2 -> VoidConfig.i("keystrokes.c_" + (id.startsWith("p_") ? id.substring(2) : id));
			case 3 -> Theme.hsv(Fx.time() * 0.12f + Math.floorMod(id.hashCode(), 9) / 9f, 0.6f, 1f);
			default -> HudLayout.style.accent >= 0 ? HudLayout.style.accent : Theme.p().accent();
		};
	}

	private static void cap(GuiGraphics g, Cap k) {
		Theme.Palette p = Theme.p();
		HudStyle st = HudLayout.style;
		int color = color(k.id);
		int second = VoidConfig.i("keystrokes.colors") == 0 && st.accent < 0 ? p.accent2() : Theme.mix(color, 0xFFFFFF, 0.3f);
		int anim = VoidConfig.i("keystrokes.anim");
		float d = Fx.to("H:key:" + k.id, k.down ? 1f : 0f, "keystrokes.speed", 22f);
		if (anim == 3) {
			d = k.down ? 1f : 0f;
		}
		g.pose().pushMatrix();
		if (anim == 1 && d > 0f) {
			// the cap goes down like a real key
			float s = 1f - 0.08f * d;
			g.pose().translate(k.x + k.w / 2, k.y + k.h / 2);
			g.pose().scale(s, s);
			g.pose().translate(-k.x - k.w / 2, -k.y - k.h / 2);
		}
		if (d > 0.02f) {
			Draw.glow(g, k.x, k.y, k.w, k.h, 8, Draw.c(color, 0.7f * d));
		}
		float back = VoidConfig.f("keystrokes.back");
		int base = st.back >= 0 ? st.back : p.panel();
		Draw.round(g, k.x, k.y, k.w, k.h, 4, Draw.c(base, back));
		if (anim == 2 && d > 0f) {
			// light that grows from the middle
			float r = Math.max(k.w, k.h) * 0.75f * d;
			Draw.round(g, k.x + k.w / 2 - Math.min(k.w / 2, r), k.y + k.h / 2 - Math.min(k.h / 2, r), Math.min(k.w, 2 * r), Math.min(k.h, 2 * r), 4, Draw.c(color, 0.95f * d));
		} else {
			Draw.gradV(g, k.x, k.y, k.w, k.h, 4, Draw.c(second, 0.9f * d), Draw.c(color, 0.95f * d));
		}
		if (VoidConfig.flag("keystrokes.frame")) {
			Draw.line(g, k.x, k.y, k.w, k.h, 4, Draw.c(Theme.mix(Theme.mix(p.border(), color, 0.35f), 0xFFFFFF, 0.6f * d), 0.9f));
		}
		int text = Theme.mix(st.text >= 0 ? st.text : p.text(), VoidConfig.i("keystrokes.pressed"), d);
		float room = k.w - 4;
		float size = Math.min(1f, room / Math.max(1, Fonts.width(k.label, st.font))) * Math.min(1.4f, Math.max(0.75f, k.h / 20f));
		size = Math.min(size, room / Math.max(1, Fonts.width(k.label, st.font)));
		boolean two = k.cps != null;
		float ty = k.y + (k.h - 8 * size) / 2 + 0.5f - (two ? k.h * 0.17f : 0);
		put(g, k.label, k, ty, size, text, st);
		if (two) {
			float small = Math.min(0.62f * k.h / 20f, room / Math.max(1, Fonts.width(k.cps, st.font)));
			put(g, k.cps, k, k.y + k.h * 0.62f, small, Theme.mix(text, base, 0.2f), st);
		}
		g.pose().popMatrix();
	}

	private static void put(GuiGraphics g, String s, Cap k, float y, float size, int rgb, HudStyle st) {
		float w = Fonts.width(s, st.font) * size;
		if (st.glow > 0.02f) {
			Draw.glow(g, k.x + (k.w - w) / 2, y + 1, w, 6 * size, 5 + 3 * st.glow, Draw.c(rgb, 0.45f * st.glow));
		}
		Draw.text(g, Fonts.of(s, st.font), k.x + (k.w - w) / 2 + 0.5f * size, y, size, Draw.c(rgb, 1f), st.shadow);
	}
}
