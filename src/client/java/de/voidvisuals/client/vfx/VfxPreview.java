package de.voidvisuals.client.vfx;

import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;

/** Animated preview of an effect inside the menu. Uses the same shapes, colors and options as the game world. */
public final class VfxPreview {
	private VfxPreview() {
	}

	private static float frac(double v) {
		return (float) (v - Math.floor(v));
	}

	private static float seed(int i, int k) {
		return frac(Math.sin(i * 127.1 + k * 311.7) * 43758.5453);
	}

	public static void draw(GuiGraphics g, String id, float x, float y, float w, float h, int limit) {
		Vfx.Look l = new Vfx.Look(id);
		float t = Fx.time() * (0.35f + 0.65f * l.speed);
		float cx = x + w / 2;
		float cy = y + h / 2;
		float r = Math.min(w, h) * 0.42f;
		int n = Math.max(3, Math.min(limit, Math.round(limit * 0.55f * l.amount)));
		int type = switch (id) {
			case "vfx_aura" -> VoidConfig.i("vfx_aura.type") + 10;
			case "vfx_custom" -> VoidConfig.i("vfx_custom.pattern") + 20;
			case "kill_fx" -> VoidConfig.i("kill_fx.type") + 30;
			case "pop_rings", "jump_rings", "mace_fx" -> 1;
			case "vfx_trail", "vfx_projectile" -> 2;
			case "world_dust", "drop_effects" -> 3;
			case "sky_fx" -> 4;
			default -> 0;
		};
		g.enableScissor(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h));
		if (type == 30 && frac(t * 0.6) < 0.35f) {
			float k = 1f - frac(t * 0.6) / 0.35f;
			float px = cx;
			for (int i = 0; i < 6; i++) {
				float nx = cx + (seed(i, (int) Math.floor(t * 0.6)) - 0.5f) * r * 0.9f;
				float y0 = y + h * i / 6f;
				float len = h / 6f;
				Draw.spin(g, Draw.BAND, (px + nx) / 2, y0 + len / 2, 3f, (float) Math.hypot(nx - px, len) + 1f, (float) Math.atan2(px - nx, len), Draw.c(Theme.mix(l.c1, 0xFFFFFF, 0.6f), k));
				px = nx;
			}
			Draw.orb(g, cx, y + h, r, Draw.c(l.c1, 0.5f * k));
		}
		for (int i = 0; i < n; i++) {
			float s0 = seed(i, 1);
			float s1 = seed(i, 2);
			float s2 = seed(i, 3);
			float life = frac(t * 0.7 + s0);
			float px;
			float py;
			double a = s1 * Math.PI * 2;
			switch (type) {
				case 1, 21, 32 -> {
					life = frac(t * 0.8);
					a = Math.PI * 2 * i / n;
					px = cx + (float) Math.cos(a) * r * (0.25f + 1.1f * Fx.out(life));
					py = cy + (float) Math.sin(a) * r * (0.10f + 0.42f * Fx.out(life));
				}
				case 2 -> {
					life = i / (float) n;
					float u = frac(t * 0.35) * 1.35f - life * 0.5f;
					px = x + w * u;
					py = cy + (float) Math.sin(u * 7) * h * 0.16f + (s1 - 0.5f) * 5f;
				}
				case 3 -> {
					px = x + s1 * w + (float) Math.sin(t + s2 * 6.3) * 5f;
					py = y + h - life * h;
				}
				case 4 -> {
					life = i / (float) n * 0.9f;
					float u = frac(t * 0.45) * 1.5f - life * 0.45f;
					px = x + w * u;
					py = y + h * (0.1f + u * 0.7f);
				}
				case 10 -> {
					a = t * 2.4 + Math.PI * 2 * i / n;
					life = 0.25f;
					px = cx + (float) Math.cos(a) * r;
					py = cy + (float) Math.sin(a) * r * 0.35f;
				}
				case 11, 22 -> {
					life = i / (float) n;
					a = t * 2.4 + life * 9;
					px = cx + (float) Math.cos(a) * r * 0.75f;
					py = y + h * (0.95f - life * 0.9f);
				}
				case 12 -> {
					a = t * 1.5 + Math.PI * 2 * i / n;
					life = 0.2f;
					px = cx + (float) Math.cos(a) * r * 0.6f;
					py = y + h * 0.22f + (float) Math.sin(a) * r * 0.16f;
				}
				case 13, 33 -> {
					px = cx + (s1 - 0.5f) * r * 1.5f * (1f - life * 0.6f);
					py = y + h * (0.95f - life * 0.85f);
				}
				case 14 -> {
					float u = (i % (n / 2 + 1)) / (float) (n / 2 + 1);
					float side = i % 2 == 0 ? 1 : -1;
					float flap = 0.75f + 0.25f * (float) Math.sin(t * 3);
					life = u * 0.6f;
					px = cx + side * (4 + u * r * 1.5f) * flap;
					py = cy - (float) Math.sin(u * Math.PI) * r * 0.7f + u * r * 0.5f;
				}
				case 20 -> {
					px = cx + (s1 - 0.5f) * r * 1.8f * life;
					py = y + h * 0.95f - (float) Math.sin(Math.PI * life) * h * 0.8f;
				}
				case 23 -> {
					a = Math.PI * 2 * i / n;
					life = frac(t * 0.6);
					float k = r * 0.055f * (0.6f + 0.5f * Fx.out(life));
					px = cx + (float) (16 * Math.pow(Math.sin(a), 3)) * k;
					py = cy - (float) (13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) * k;
				}
				case 24 -> {
					life = frac(t * 0.6);
					float[] q = star(i / (float) n);
					float k = r * (0.5f + 0.6f * Fx.out(life));
					px = cx + q[0] * k;
					py = cy + q[1] * k;
				}
				default -> {
					float d = Fx.out(life) * r * (0.6f + 0.6f * s2);
					px = cx + (float) Math.cos(a) * d;
					py = cy + (float) Math.sin(a) * d + life * life * 5f;
				}
			}
			float fade = Math.min(1f, life * 8f + 0.25f) * Math.min(1f, (1f - life) * 2f) * l.opacity;
			int c = l.mode == 3 ? l.color(life + s0) : l.color(life);
			float size = 7f * l.size * (0.7f + 0.5f * s2);
			if (l.glow > 0.05f) {
				Draw.orb(g, px, py, size * 1.5f, Draw.c(c, 0.4f * l.glow * fade));
			}
			Draw.shape(g, l.shape, px, py, size, l.shape.equals("heart") || l.shape.equals("bolt") ? 0 : t + s1 * 6f, Draw.c(Theme.mix(c, 0xFFFFFF, 0.15f), fade));
		}
		g.disableScissor();
	}

	/** Point on the outline of a five-pointed star, u = 0..1. */
	public static float[] star(float u) {
		float seg = u * 10f;
		int k = (int) seg;
		float f = seg - k;
		double a0 = -Math.PI / 2 + k * Math.PI / 5;
		double a1 = a0 + Math.PI / 5;
		double r0 = k % 2 == 0 ? 1 : 0.45;
		double r1 = k % 2 == 0 ? 0.45 : 1;
		return new float[] {(float) (Math.cos(a0) * r0 * (1 - f) + Math.cos(a1) * r1 * f), (float) (Math.sin(a0) * r0 * (1 - f) + Math.sin(a1) * r1 * f)};
	}
}
