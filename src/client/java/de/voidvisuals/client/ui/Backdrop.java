package de.voidvisuals.client.ui;

import de.voidvisuals.client.Perf;
import de.voidvisuals.client.VoidConfig;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;

/** The living background: nebula, stars, dust, lights, beams and waves. All positions are pure functions of time. */
public final class Backdrop {
	private static final int MAX = 260;
	private static final float[][] SEED = new float[MAX][6];

	static {
		Random r = new Random(17);
		for (float[] s : SEED) {
			for (int i = 0; i < s.length; i++) {
				s[i] = r.nextFloat();
			}
		}
	}

	private Backdrop() {
	}

	private static float frac(float v) {
		return v - (float) Math.floor(v);
	}

	private static int count(int base) {
		return Math.min(MAX, Math.round(base * VoidConfig.f("backdrop.density") * Math.min(1.5f, Perf.factor()) * (VoidConfig.i("perf.background") == 1 ? 0.35f : 1f)));
	}

	/** Draws the background into a rectangle. a = opacity of the whole picture. */
	public static void draw(GuiGraphics g, int x, int y, int w, int h, float a) {
		if (w <= 0 || h <= 0) {
			return;
		}
		Theme.Palette p = Theme.p();
		boolean own = VoidConfig.i("backdrop.bg") == 1;
		float bright = VoidConfig.f("backdrop.bright");
		int top = shade(own ? VoidConfig.i("backdrop.top") : p.top(), bright);
		int bottom = shade(own ? VoidConfig.i("backdrop.bottom") : p.bottom(), bright);
		float t = Fx.time() * VoidConfig.f("backdrop.speed");
		float glow = VoidConfig.f("backdrop.glow") * a;
		boolean low = Perf.low() || VoidConfig.i("perf.background") == 1;
		float size = Math.max(w, h);

		g.fillGradient(x, y, x + w, y + h, Theme.argb(top, a), Theme.argb(bottom, a));
		if (VoidConfig.i("perf.background") == 2) {
			// only the colors
			return;
		}
		g.enableScissor(x, y, x + w, y + h);

		int nebula = VoidConfig.i("backdrop.nebula");
		if (nebula > 0) {
			float k = VoidConfig.f("backdrop.power") * a;
			int c2 = nebula == 1 ? p.accent() : p.accent2();
			cloud(g, x + w * (0.22f + 0.05f * sin(t * 0.13f)), y + h * (0.30f + 0.06f * sin(t * 0.17f + 1)), size * 0.46f, p.accent(), 0.26f * k);
			cloud(g, x + w * (0.80f + 0.05f * sin(t * 0.11f + 2)), y + h * (0.66f + 0.07f * sin(t * 0.15f + 3)), size * 0.50f, c2, 0.20f * k);
			if (!low) {
				cloud(g, x + w * (0.52f + 0.08f * sin(t * 0.09f + 4)), y + h * (0.92f + 0.04f * sin(t * 0.19f)), size * 0.40f, p.accent(), 0.22f * k);
				cloud(g, x + w * (0.95f + 0.04f * sin(t * 0.12f + 5)), y + h * (0.10f + 0.05f * sin(t * 0.14f + 2)), size * 0.30f, p.light(), 0.09f * k);
			}
			if (nebula == 3) {
				galaxy(g, x + w * 0.5f, y + h * 0.46f, size * 0.34f, t, p, k);
			}
		}
		if (on("beams") && !low) {
			for (int i = 0; i < 4; i++) {
				float sway = sin(t * 0.18f + i * 1.7f);
				float cx = x + w * (0.12f + 0.25f * i) + sway * w * 0.03f;
				Draw.spin(g, Draw.BEAM, cx + sin(0.25f) * h * 0.4f, y + h * 0.42f, w * 0.10f, h * 1.25f, -0.25f + sway * 0.05f,
					Theme.argb(i % 2 == 0 ? p.light() : p.accent2(), (0.055f + 0.03f * sin(t * 0.5f + i)) * glow));
			}
		}
		if (on("stars")) {
			for (int i = 0; i < count(110); i++) {
				float[] s = SEED[i];
				float tw = 0.35f + 0.65f * Math.abs(sin(t * (0.4f + s[2]) + s[3] * 6.3f));
				float r = 0.5f + s[4] * 0.6f;
				Draw.tex(g, Draw.DISC, x + s[0] * w - r, y + s[1] * h - r, r * 2, r * 2, Theme.argb(Theme.mix(0xFFFFFF, p.light(), s[5]), tw * 0.8f * a));
			}
		}
		if (on("dust")) {
			for (int i = 0; i < count(60); i++) {
				float[] s = SEED[MAX - 1 - i];
				float px = frac(s[0] + t * (0.004f + 0.008f * s[2])) * (w + 8) - 4;
				float py = s[1] * h + sin(t * 0.4f + s[3] * 6.3f) * 6f;
				Draw.tex(g, Draw.DISC, x + px, y + py, 1f, 1f, Theme.argb(p.accent2(), (0.2f + 0.3f * s[4]) * a));
			}
		}
		if (on("particles")) {
			for (int i = 0; i < count(26); i++) {
				float[] s = SEED[(i * 7 + 3) % MAX];
				float life = frac(s[1] + t * (0.018f + 0.03f * s[2]));
				float px = x + s[0] * w + sin(t * 0.6f + s[3] * 6.3f) * 10f;
				float py = y + h + 6 - life * (h + 12);
				float fade = Math.min(1f, Math.min(life, 1f - life) * 5f);
				int c = Theme.mix(p.accent(), p.accent2(), s[4]);
				Draw.orb(g, px, py, 5f + 4f * s[5], Theme.argb(c, 0.30f * fade * glow));
				Draw.tex(g, Draw.DISC, px - 0.9f, py - 0.9f, 1.8f, 1.8f, Theme.argb(Theme.mix(c, 0xFFFFFF, 0.55f), 0.85f * fade * a));
			}
		}
		if (on("orbs")) {
			for (int i = 0; i < count(7); i++) {
				float[] s = SEED[(i * 13 + 40) % MAX];
				float px = x + w * (s[0] + 0.06f * sin(t * 0.21f + s[2] * 6.3f));
				float py = y + h * (s[1] + 0.07f * sin(t * 0.27f + s[3] * 6.3f));
				float r = 10f + 16f * s[4];
				Draw.orb(g, px, py, r, Theme.argb(p.light(), (0.10f + 0.06f * sin(t * 0.8f + s[5] * 6.3f)) * glow));
			}
		}
		if (on("waves") && !low) {
			for (int k = 0; k < 2; k++) {
				int c = k == 0 ? p.accent() : p.accent2();
				float base = y + h * (0.80f + 0.07f * k);
				float step = Math.max(5f, w / 110f);
				float old = wave(0, t, k);
				for (float px = step; px < w; px += step) {
					float now = wave(px, t, k);
					float edge = Math.min(1f, Math.min(px, w - px) / (w * 0.2f));
					Draw.segment(g, x + px - step, base + old, x + px, base + now, 5f, Theme.argb(c, 0.16f * edge * a));
					Draw.segment(g, x + px - step, base + old, x + px, base + now, 1.5f, Theme.argb(Theme.mix(c, 0xFFFFFF, 0.3f), 0.6f * edge * a));
					old = now;
				}
			}
		}
		if (on("sparkles")) {
			for (int i = 0; i < count(9); i++) {
				float[] s = SEED[(i * 11 + 90) % MAX];
				float cycle = t * (0.16f + 0.12f * s[2]) + s[3];
				float life = frac(cycle);
				float n = (float) Math.floor(cycle);
				float px = x + frac(s[0] + n * 0.377f) * w;
				float py = y + frac(s[1] + n * 0.619f) * h;
				float k = (float) Math.sin(Math.PI * life);
				Draw.shape(g, "sparkle", px, py, (5f + 7f * s[4]) * k, life * 0.9f, Theme.argb(Theme.mix(p.light(), 0xFFFFFF, 0.5f), k * 0.9f * a));
			}
		}
		if (on("shooting") && t > 0) {
			float cycle = t / 6.5f;
			float life = frac(cycle) * 6f;
			float n = (float) Math.floor(cycle);
			if (life < 1f) {
				float sx = x + w * (0.15f + 0.7f * frac(n * 0.618f)) + life * w * 0.28f;
				float sy = y + h * (0.05f + 0.3f * frac(n * 0.377f)) + life * h * 0.28f;
				float k = (float) Math.sin(Math.PI * life) * a;
				float angle = (float) Math.atan2(h * 0.28f, w * 0.28f);
				float len = w * 0.11f;
				Draw.spin(g, Draw.RAMP, sx - (float) Math.cos(angle) * len / 2, sy - (float) Math.sin(angle) * len / 2, len, 1.4f, angle + (float) Math.PI, Theme.argb(0xFFFFFF, 0.8f * k));
				Draw.orb(g, sx, sy, 5f, Theme.argb(p.light(), k));
			}
		}
		g.disableScissor();
		// darker edges
		g.fillGradient(x, y, x + w, y + h / 5, Theme.argb(0x000000, 0.35f * a), 0);
		g.fillGradient(x, y + h - h / 5, x + w, y + h, 0, Theme.argb(0x000000, 0.30f * a));
	}

	private static float wave(float px, float t, int k) {
		return sin(px * 0.016f + t * (0.7f + 0.2f * k) + k * 2f) * 7f + sin(px * 0.031f - t * 0.5f) * 4f;
	}

	private static void galaxy(GuiGraphics g, float cx, float cy, float r, float t, Theme.Palette p, float a) {
		Draw.orb(g, cx, cy, r * 0.42f, Theme.argb(p.light(), 0.30f * a));
		for (int i = 0; i < count(130); i++) {
			float[] s = SEED[i];
			float d = (float) Math.pow(s[0], 0.7);
			double angle = d * 5.2 + (i % 2) * Math.PI + (s[1] - 0.5) * 0.9 + t * 0.05 / (0.25 + d);
			float px = cx + (float) Math.cos(angle) * d * r * 1.25f;
			float py = cy + (float) Math.sin(angle) * d * r * 0.55f;
			float q = 0.6f + s[2];
			Draw.tex(g, Draw.DISC, px - q / 2, py - q / 2, q, q, Theme.argb(Theme.mix(0xFFFFFF, i % 3 == 0 ? p.accent2() : p.accent(), d), (1f - d * 0.6f) * 0.9f * Math.min(1f, a)));
		}
	}

	private static boolean on(String key) {
		return VoidConfig.flag("backdrop." + key);
	}

	private static float sin(float v) {
		return (float) Math.sin(v);
	}

	private static void cloud(GuiGraphics g, float cx, float cy, float r, int rgb, float a) {
		Draw.orb(g, cx, cy, r, Theme.argb(rgb, a));
	}

	private static int shade(int rgb, float k) {
		return k <= 1f ? Theme.mix(0x000000, rgb, k) : Theme.mix(rgb, 0xFFFFFF, (k - 1f) * 0.5f);
	}
}
