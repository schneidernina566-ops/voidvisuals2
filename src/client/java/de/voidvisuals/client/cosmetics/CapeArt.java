package de.voidvisuals.client.cosmetics;

import static de.voidvisuals.client.cosmetics.Paint.add;
import static de.voidvisuals.client.cosmetics.Paint.clamp;
import static de.voidvisuals.client.cosmetics.Paint.cos;
import static de.voidvisuals.client.cosmetics.Paint.fbm;
import static de.voidvisuals.client.cosmetics.Paint.fract;
import static de.voidvisuals.client.cosmetics.Paint.hash;
import static de.voidvisuals.client.cosmetics.Paint.light;
import static de.voidvisuals.client.cosmetics.Paint.mix;
import static de.voidvisuals.client.cosmetics.Paint.noise;
import static de.voidvisuals.client.cosmetics.Paint.rainbow;
import static de.voidvisuals.client.cosmetics.Paint.sin;
import static de.voidvisuals.client.cosmetics.Paint.step;

import de.voidvisuals.client.cosmetics.Paint.Canvas;
import java.util.List;
import java.util.stream.Stream;

/** The built-in cape designs. Every design is painted by code, so colors and speed can be changed. */
public final class CapeArt {
	/** Size of the outer side in pixels: 10 x 16 model pixels, four times as fine. */
	public static final int W = 40;
	public static final int H = 64;

	public interface Painter {
		/** t is 0 for a still picture, otherwise the time in seconds. */
		void paint(Canvas c, float t, int a, int b);
	}

	/** glow: the picture shines in the dark. fx: sprite that floats around the hem. */
	public record Design(String id, String name, boolean animated, boolean glow, int c1, int c2, String fx, Painter painter) {
	}

	/** The first 20 designs. */
	private static final List<Design> FIRST = List.of(
		new Design("void", "Void Cape", false, false, 0x6D28D9, 0xC084FC, "ember", CapeArt::voidCape),
		new Design("purple", "Purple Cape", false, false, 0x7C3AED, 0xE9D5FF, "sparkle", CapeArt::purple),
		new Design("lunar", "Lunar Cape", false, false, 0x4338CA, 0xFFF3C4, "sparkle", CapeArt::lunar),
		new Design("galaxy", "Galaxy Cape", false, false, 0x7C3AED, 0xF472D0, "sparkle", (c, t, a, b) -> galaxy(c, 0, a, b)),
		new Design("amethyst", "Amethyst Cape", false, false, 0x9333EA, 0xF0DBFF, "shard", CapeArt::amethyst),
		new Design("neon", "Neon Cape", false, true, 0xFF3DF2, 0x35E0FF, "square", CapeArt::neon),
		new Design("crystal", "Crystal Cape", false, false, 0x8B7BFF, 0xCFF3FF, "shard", CapeArt::crystal),
		new Design("shadow", "Shadow Cape", false, false, 0x3B1F63, 0xB44DFF, "smoke", CapeArt::shadow),
		new Design("royal", "Royal Cape", false, false, 0x6B1FB0, 0xF3BE3C, "sparkle", CapeArt::royal),
		new Design("aurora", "Aurora Cape", false, false, 0x34F5B5, 0xA855F7, "sparkle", (c, t, a, b) -> aurora(c, 2.4f, a, b)),
		new Design("galaxy_animated", "Galaxy Animation", true, true, 0x7C3AED, 0xF472D0, "sparkle", CapeArt::galaxy),
		new Design("purple_energy", "Purple Energy", true, true, 0x8B35FF, 0xF0ABFC, "ember", CapeArt::energy),
		new Design("neon_flow", "Neon Flow", true, true, 0xD946EF, 0x35E0FF, "square", CapeArt::neonFlow),
		new Design("lightning", "Lightning Cape", true, true, 0x4C1D95, 0xD8B4FE, "bolt", CapeArt::lightning),
		new Design("cosmic_particles", "Cosmic Particles", true, true, 0x5B21B6, 0x7DD3FC, "ember", CapeArt::cosmic),
		new Design("animated_stars", "Animated Stars", true, true, 0x312E81, 0xFFE9A8, "star", CapeArt::shootingStars),
		new Design("void_portal", "Void Portal", true, true, 0x7C3AED, 0xE879F9, "smoke", CapeArt::portal),
		new Design("aurora_waves", "Aurora Waves", true, true, 0x34F5B5, 0xA855F7, "sparkle", CapeArt::aurora),
		new Design("rainbow_flow", "Rainbow Flow", true, true, 0xFF5CA8, 0x5CC8FF, "sparkle", CapeArt::rainbowFlow),
		new Design("digital_glitch", "Digital Glitch", true, true, 0xE879F9, 0x22D3EE, "square", CapeArt::glitch));

	/** All designs, the ones of version 2.2 come last. */
	public static final List<Design> ALL = Stream.concat(FIRST.stream(), CapeDesigns.NEW.stream()).toList();

	private CapeArt() {
	}

	private static void voidCape(Canvas c, float t, int a, int b) {
		int dark = mix(0x07030F, a, 0.10f);
		c.each((x, y, o) -> {
			float s = fbm(x * 0.09f, y * 0.07f, 3);
			return mix(mix(dark, light(a, 0.55f), y / H * 0.55f), light(a, 0.95f), Math.max(0, s - 0.48f) * 1.5f);
		});
		c.stars(16, 40, b, 0, 0, 1);
		c.glow(20, 24, 19, a, 0.75f);
		c.ring(20, 24, 12.5f, 1.5f, b, 1).ring(20, 24, 14.8f, 0.7f, b, 0.6f);
		for (int i = 0; i < 8; i++) {
			c.line(20 + 14.5f * cos(i * 0.7854f), 24 + 14.5f * sin(i * 0.7854f), 20 + 17 * cos(i * 0.7854f), 24 + 17 * sin(i * 0.7854f), 1, b, 0.8f);
		}
		c.star(20, 25, 10.6f, 0.46f, 5, 0, light(b, 0.72f), 1).star(20, 24.6f, 9.2f, 0.46f, 5, 0, b, 1).star(20, 24.2f, 4.6f, 0.46f, 5, 0, 0xFFFFFF, 0.85f);
		c.folds(0.16f).trim(mix(a, b, 0.45f), 2);
	}

	private static void purple(Canvas c, float t, int a, int b) {
		c.gradient(light(a, 1.12f), light(a, 0.62f));
		c.each((x, y, o) -> {
			float u = Math.abs(fract(x / 10f) - 0.5f) * 10;
			float v = Math.abs(fract(y / 12f) - 0.5f) * 12;
			float d = Math.abs(u * 1.2f + v - 6);
			float leaf = Math.abs(u * 1.5f + v * 0.7f - 1.9f);
			return add(o, b, d < 0.6f ? 0.18f : leaf < 0.7f ? 0.26f : 0);
		});
		c.poly(light(a, 0.5f), 1, 20, 12, 33, 28, 20, 47, 7, 28).poly(b, 1, 20, 14.2f, 31, 28, 20, 44.6f, 9, 28).poly(light(a, 0.72f), 1, 20, 16.8f, 29, 28, 20, 42, 11, 28);
		c.glow(20, 28, 9, b, 0.4f).star(20, 28.4f, 7.4f, 0.4f, 4, 0, b, 1).star(20, 28.4f, 3.4f, 0.4f, 4, 0, 0xFFFFFF, 1);
		c.folds(0.18f).trim(b, 3);
		c.each((x, y, o) -> Math.min(Math.min(x, W - x), H - y) < 3 && ((int) (x / 2) + (int) (y / 2)) % 2 == 0 && Math.min(Math.min(x, W - x), H - y) > 1 ? mix(o, a, 0.45f) : o);
	}

	private static void lunar(Canvas c, float t, int a, int b) {
		c.gradient(mix(0x080616, a, 0.22f), mix(0x1B0F3A, a, 0.75f)).stars(30, 90, b, 0, 0, 0.8f);
		c.glow(20, 22, 21, b, 0.42f).disc(20, 22, 11, b, 1);
		c.each((x, y, o) -> {
			float d = (float) Math.hypot(x - 20, y - 22);
			if (d > 11.4f) {
				return o;
			}
			float shade = noise(x * 0.35f, y * 0.35f, 5);
			return light(o, shade > 0.62f ? 0.86f : 1);
		});
		c.disc(25.4f, 18.6f, 9.6f, mix(0x120B2C, a, 0.38f), 1).stars(5, 300, b, 0, 0.2f, 0.36f).star(27.4f, 20.4f, 3.4f, 0.36f, 4, 0, b, 1);
		c.each((x, y, o) -> {
			float n = fbm(x * 0.10f + 3, y * 0.16f, 21) * step(36, 62, y) * 1.6f;
			return mix(o, mix(a, 0xE9E4FF, 0.55f), n > 0.62f ? 0.85f : n > 0.5f ? 0.55f : n > 0.4f ? 0.25f : 0);
		});
		c.folds(0.14f).trim(mix(a, b, 0.5f), 2);
	}

	/** Spiral galaxy, also the moving version. */
	private static void galaxy(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			float n = fbm(x * 0.075f + t * 0.05f, y * 0.06f - t * 0.07f, 11);
			float m = fbm(x * 0.09f - t * 0.04f, y * 0.075f + 4, 31);
			int col = mix(0x0A0420, a, step(0.35f, 0.75f, n) * 0.85f);
			col = add(col, b, step(0.5f, 0.8f, m) * 0.55f);
			float dx = (x - 20) / 1.05f;
			float dy = (y - 28) / 1.35f;
			float r = (float) Math.hypot(dx, dy);
			float ang = (float) Math.atan2(dy, dx);
			float arm = 0.5f + 0.5f * sin(ang * 2 + (float) Math.log(r + 1) * 4.2f - t * 0.9f);
			float k = arm * arm * clamp(1.15f - r / 19f) * (0.7f + 0.5f * noise(x * 0.5f, y * 0.5f, 9));
			col = add(col, mix(b, 0xFFFFFF, 0.35f), k * 0.95f);
			return add(col, 0xFFF1FF, clamp(1 - r / 5.5f) * 1.1f);
		});
		c.stars(34, 500, b, t * 1.6f, 0, 1).folds(0.12f).trim(mix(a, b, 0.4f), 2);
	}

	private static void amethyst(Canvas c, float t, int a, int b) {
		int n = 34;
		float[] px = new float[n];
		float[] py = new float[n];
		for (int i = 0; i < n; i++) {
			px[i] = (i % 5 + 0.2f + 0.6f * hash(i * 3 + 1)) * 8;
			py[i] = (i / 5 + 0.1f + 0.8f * hash(i * 3 + 2)) * 9.4f;
		}
		c.each((x, y, o) -> {
			float d1 = 999;
			float d2 = 999;
			int id = 0;
			for (int i = 0; i < n; i++) {
				float d = (x - px[i]) * (x - px[i]) + (y - py[i]) * (y - py[i]) * 0.8f;
				if (d < d1) {
					d2 = d1;
					d1 = d;
					id = i;
				} else if (d < d2) {
					d2 = d;
				}
			}
			float edge = (float) (Math.sqrt(d2) - Math.sqrt(d1));
			float side = (x - px[id]) * 0.07f - (y - py[id]) * 0.10f;
			float k = 0.45f + 0.55f * hash(id * 7 + 5) + side;
			int col = k < 0.8f ? light(a, 0.25f + k * 0.95f) : mix(a, b, (k - 0.8f) * 1.3f);
			return edge < 0.8f ? mix(col, b, 0.75f) : edge < 1.6f ? mix(col, b, 0.22f) : col;
		});
		c.stars(9, 71, b, 0, 0, 1).folds(0.08f).trim(light(a, 0.55f), 2);
	}

	private static void neon(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> mix(0x0B0518, mix(0x0B0518, a, 0.28f), y < 36 ? y / 36 : 0));
		c.stars(14, 610, b, 0, 0, 0.5f).glow(20, 26, 18, a, 0.5f);
		for (int i = 0; i < 7; i++) {
			float y = 14.5f + i * 3.2f;
			float half = (float) Math.sqrt(Math.max(0, 121 - (y - 25) * (y - 25)));
			c.line(20 - half + 1, y, 20 + half - 1, y, 2.5f - i * 0.2f, mix(0xFFE27A, a, i / 5f), 1);
		}
		c.each((x, y, o) -> y > 36 ? mix(0x0B0518, a, 0.10f) : o);
		for (int i = -6; i <= 6; i++) {
			c.line(20 + i * 2.6f, 36, 20 + i * 12f, 64, 0.9f, b, 0.85f);
		}
		for (float y = 36, s = 1.6f; y < 64; y += s, s *= 1.42f) {
			c.line(0, y, 40, y, 0.9f, b, 0.9f);
		}
		c.each((x, y, o) -> Math.abs(y - 36) < 4 ? add(o, b, (1 - Math.abs(y - 36) / 4) * 0.35f) : o);
		c.trim(a, 2);
	}

	private static void crystal(Canvas c, float t, int a, int b) {
		c.gradient(mix(0x130B33, a, 0.45f), mix(a, b, 0.35f));
		c.each((x, y, o) -> add(o, b, fbm(x * 0.08f, y * 0.05f, 77) * 0.28f));
		float[][] s = {{6, 30, 7, -5}, {33, 26, 8, 6}, {14, 40, 6, -2}, {27, 38, 7, 3}, {20, 18, 10, 0}, {2, 44, 6, -4}, {38, 44, 6, 4}, {11, 49, 6, -6}, {30, 50, 6, 5}, {20, 46, 7, 1}};
		for (float[] q : s) {
			float x = q[0] - q[3];
			float w = q[2] / 2;
			float top = q[1];
			c.poly(light(a, 0.55f), 1, q[0], top - 1.4f, q[0] + w + 0.9f, top + 8, x + w + 0.9f, 66, x - w - 0.9f, 66, q[0] - w - 0.9f, top + 8);
			c.poly(mix(a, b, 0.72f), 1, q[0], top, q[0] - w, top + 8, x - w, 66, x, 66, q[0] - w * 0.1f, top + 9);
			c.poly(mix(a, b, 0.26f), 1, q[0], top, q[0] + w, top + 8, x + w, 66, x, 66, q[0] - w * 0.1f, top + 9);
			c.line(q[0], top, q[0] - w * 0.1f, top + 9, 0.8f, 0xFFFFFF, 0.9f).line(q[0] - w * 0.1f, top + 9, x, 66, 0.8f, 0xFFFFFF, 0.55f);
		}
		c.stars(12, 33, b, 0, 0, 0.75f).folds(0.08f).trim(mix(a, b, 0.6f), 1);
	}

	private static void shadow(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			float n = fbm(x * 0.08f, y * 0.06f, 55);
			float m = fbm(x * 0.14f, y * 0.05f, 56);
			return mix(mix(0x050308, light(a, 0.65f), n * 0.85f), a, step(0.58f, 0.8f, m) * step(20, 60, y) * 0.9f);
		});
		for (int i = 0; i < 7; i++) {
			float x = 3 + i * 5.7f;
			float len = 10 + 16 * hash(i + 900);
			for (int k = 0; k < 12; k++) {
				c.disc(x + sin(k * 0.6f + i) * 1.6f, 64 - len * k / 11f, 2.4f * (1 - k / 13f), mix(0x050308, a, 0.25f), 0.8f);
			}
		}
		for (int s = -1; s <= 1; s += 2) {
			c.glow(20 + s * 7, 24, 10, b, 0.65f);
			c.poly(b, 1, 20 + s * 2.6f, 26.4f, 20 + s * 6, 22.6f, 20 + s * 12.4f, 20, 20 + s * 10.6f, 25, 20 + s * 6.4f, 27.6f);
			c.poly(mix(b, 0xFFFFFF, 0.75f), 1, 20 + s * 4.6f, 25.6f, 20 + s * 7, 23.4f, 20 + s * 10, 22, 20 + s * 8.8f, 25, 20 + s * 6.4f, 26.4f);
		}
		c.poly(b, 0.85f, 9, 35, 13, 38, 17, 36, 20, 39, 23, 36, 27, 38, 31, 35, 28, 42, 24, 40, 20, 44, 16, 40, 12, 42);
		c.folds(0.14f);
	}

	private static void royal(Canvas c, float t, int a, int b) {
		c.gradient(light(a, 1.1f), light(a, 0.6f));
		for (int j = 0; j < 6; j++) {
			for (int i = 0; i < 5; i++) {
				float x = 4 + i * 8 + (j % 2) * 4;
				float y = 17 + j * 8.4f;
				if (x > 37 || Math.hypot(x - 20, (y - 34) * 0.9f) < 14) {
					continue;
				}
				c.star(x, y, 3, 0.36f, 4, 0, b, 0.85f).disc(x, y, 0.8f, 0xFFF3C4, 0.9f);
			}
		}
		c.ring(20, 34, 12.4f, 1.2f, b, 1).glow(20, 34, 12, b, 0.22f);
		int d = light(b, 0.72f);
		c.poly(d, 1, 11.4f, 40.6f, 9.8f, 28.4f, 15, 33, 20, 24.6f, 25, 33, 30.2f, 28.4f, 28.6f, 40.6f).poly(b, 1, 12.4f, 39.4f, 11.2f, 30.8f, 15.4f, 34.6f, 20, 27, 24.6f, 34.6f, 28.8f, 30.8f, 27.6f, 39.4f);
		c.disc(9.8f, 27.8f, 1.6f, b, 1).disc(20, 24, 1.8f, b, 1).disc(30.2f, 27.8f, 1.6f, b, 1).disc(20, 36.4f, 1.7f, 0xE0244E, 1).disc(15.4f, 37, 1.2f, 0x5CB8FF, 1).disc(24.6f, 37, 1.2f, 0x5CB8FF, 1);
		c.folds(0.18f).trim(b, 2);
		c.each((x, y, o) -> {
			float edge = 10 + 1.2f * sin(x * 0.9f);
			if (y > edge) {
				return y < edge + 1.4f ? light(o, 0.62f) : o;
			}
			int fur = light(0xF6F1FF, 0.92f + 0.10f * noise(x * 0.8f, y * 0.8f, 4) - (y > edge - 1.5f ? 0.12f : 0));
			int i = (int) (x / 6);
			float cx = i * 6 + 3;
			float cy = i % 2 == 0 ? 3.6f : 6.6f;
			return Math.abs(x - cx) < 0.9f && y > cy - 1.6f && y < cy + 1.6f ? 0x2A1B40 : fur;
		});
	}

	private static void aurora(Canvas c, float t, int a, int b) {
		c.gradient(0x070A24, 0x1A1245);
		c.stars(26, 220, 0xDDEBFF, t * 1.2f, 0, 0.7f);
		c.each((x, y, o) -> {
			int col = o;
			for (int i = 0; i < 3; i++) {
				float base = 24 + i * 9 + 6 * sin(x * 0.11f + t * 0.7f + i * 2.1f) + 3 * sin(x * 0.27f - t * 0.9f + i);
				float d = base - y;
				float ray = 0.65f + 0.35f * sin(x * 1.1f + 3 * sin(t * 0.5f + i) + i * 4);
				float k = d < 0 ? clamp(1 + d / 2.5f) : clamp(1 - d / (17 + 4 * sin(x * 0.3f + t)));
				col = add(col, mix(a, b, clamp(d / 17 + 0.12f * i)), k * k * ray * 0.85f);
			}
			return col;
		});
		c.each((x, y, o) -> {
			float m1 = 52 - 6 * Math.abs(sin(x * 0.13f + 0.6f)) - 2 * noise(x * 0.4f, 1, 3);
			float m2 = 58 - 5 * Math.abs(sin(x * 0.19f + 2.2f)) - 2 * noise(x * 0.5f, 5, 8);
			return y > m2 ? 0x05050F : y > m1 ? mix(0x0D1130, a, 0.10f) : o;
		});
		c.folds(0.10f).trim(mix(a, b, 0.5f), 1);
	}

	private static void energy(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			float wx = x + 4 * sin(y * 0.11f + t * 1.1f) + 2 * sin(y * 0.27f - t * 1.7f);
			float n = Math.abs(sin(wx * 0.30f + 1.7f * sin(y * 0.09f - t * 0.8f)) + 0.7f * sin(y * 0.16f + wx * 0.12f + t * 1.9f));
			float m = Math.abs(sin(wx * 0.17f - y * 0.13f + t * 1.3f) + 0.5f * sin(wx * 0.41f + t));
			int col = mix(light(a, 0.16f), light(a, 0.62f), fbm(x * 0.08f, y * 0.08f + t * 0.35f, 5));
			col = add(col, a, clamp(1 - n * 1.6f) * 0.9f);
			col = add(col, b, clamp(1 - n * 4.6f));
			return add(col, b, clamp(1 - m * 6) * 0.8f);
		});
		c.folds(0.08f).trim(mix(a, b, 0.35f + 0.3f * sin(t * 2)), 2);
	}

	private static void neonFlow(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> (x % 5 < 1 || y % 5 < 1) ? 0x140A28 : 0x0A0516);
		int[][] paths = {{4, 0, 4, 18, 12, 26, 12, 64}, {10, 0, 10, 10, 20, 20, 20, 40, 6, 54, 6, 64}, {20, 0, 20, 12, 30, 22, 30, 36, 20, 46, 20, 64}, {28, 0, 28, 14, 36, 22, 36, 64}, {36, 0, 36, 10, 30, 16, 30, 16}, {27, 64, 27, 52, 33, 46, 33, 40}};
		for (int i = 0; i < paths.length; i++) {
			int[] p = paths[i];
			int col = i % 2 == 0 ? a : b;
			float total = 0;
			for (int k = 2; k < p.length; k += 2) {
				total += (float) Math.hypot(p[k] - p[k - 2], p[k + 1] - p[k - 1]);
			}
			float pos = 0;
			for (int k = 2; k < p.length; k += 2) {
				float len = (float) Math.hypot(p[k] - p[k - 2], p[k + 1] - p[k - 1]);
				c.line(p[k - 2], p[k - 1], p[k], p[k + 1], 3.2f, col, 0.16f).line(p[k - 2], p[k - 1], p[k], p[k + 1], 1.1f, light(col, 0.55f), 1);
				for (float s = 0; s < len; s += 0.8f) {
					float f = fract((pos + s) / 46f - t * 0.55f + i * 0.37f);
					float g = f > 0.72f ? (f - 0.72f) / 0.28f : 0;
					if (g > 0) {
						float x = p[k - 2] + (p[k] - p[k - 2]) * s / len;
						float y = p[k - 1] + (p[k + 1] - p[k - 1]) * s / len;
						c.glow(x, y, 3.4f, col, g * 0.16f).disc(x, y, 0.75f, mix(col, 0xFFFFFF, g * 0.8f), g);
					}
				}
				pos += len;
			}
			c.disc(p[0], p[1] + 1, 1.8f, col, 1).disc(p[p.length - 2], p[p.length - 1] - (p[p.length - 1] == 64 ? 1 : 0), 1.8f, col, 1);
		}
		c.trim(mix(a, b, 0.5f + 0.5f * sin(t * 1.5f)), 1);
	}

	private static void lightning(Canvas c, float t, int a, int b) {
		int strike = (int) Math.floor(t * 1.1f);
		float age = fract(t * 1.1f);
		float flash = age < 0.5f ? (1 - age * 2) * (0.6f + 0.4f * sin(age * 60)) : 0;
		c.each((x, y, o) -> {
			float n = fbm(x * 0.07f + t * 0.16f, y * 0.10f, 91);
			int col = mix(0x07040F, a, clamp(n * 1.5f - 0.25f) * (1 - y / H * 0.35f));
			return add(col, b, flash * 0.22f * clamp(n * 2 - 0.5f));
		});
		for (int q = 0; q < 2; q++) {
			int seed = strike * 31 + q * 977 + 5;
			float k = q == 0 ? flash : age > 0.35f && age < 0.75f ? 1 - (age - 0.35f) / 0.4f : 0;
			if (k <= 0) {
				continue;
			}
			float x = 8 + 24 * hash(seed);
			float y = 0;
			for (int i = 0; i < 11; i++) {
				float nx = Math.max(3, Math.min(37, x + (hash(seed + i * 3 + 1) - 0.5f) * 15));
				float ny = y + 4 + 3.6f * hash(seed + i * 3 + 2);
				c.line(x, y, nx, ny, 5, b, 0.14f * k).line(x, y, nx, ny, 1.7f, b, k).line(x, y, nx, ny, 0.8f, 0xFFFFFF, k);
				if (hash(seed + i * 3 + 3) > 0.62f) {
					c.line(nx, ny, nx + (hash(seed + i) - 0.5f) * 16, ny + 6, 0.9f, b, 0.8f * k);
				}
				x = nx;
				y = ny;
			}
		}
		c.folds(0.10f).trim(mix(light(a, 1.2f), b, 0.25f + flash * 0.6f), 2);
	}

	private static void cosmic(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			float n = fbm(x * 0.07f - t * 0.05f, y * 0.055f + t * 0.10f, 61);
			return add(mix(0x080318, a, n * 0.9f), b, step(0.58f, 0.85f, fbm(x * 0.06f + 9, y * 0.07f + t * 0.06f, 62)) * 0.35f);
		});
		for (int i = 0; i < 46; i++) {
			float depth = 0.35f + 0.65f * hash(i * 9 + 1);
			float y = 66 - fract(hash(i * 9 + 2) + t * 0.10f * depth * (0.8f + hash(i * 9 + 5))) * 70;
			float x = hash(i * 9 + 3) * W + 2.6f * sin(t * 0.9f + i);
			int col = mix(b, i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0xF0ABFC : b, 0.7f);
			for (int k = 1; k < 5; k++) {
				c.blend((int) x, (int) (y + k * 1.2f), col, 0.34f * depth * (1 - k / 5f));
			}
			c.glow(x, y, 1.6f + 2.2f * depth, col, 0.5f * depth).disc(x, y, 0.45f + 0.55f * depth, mix(col, 0xFFFFFF, 0.5f), 0.95f);
		}
		c.folds(0.08f).trim(mix(a, b, 0.4f), 2);
	}

	private static void shootingStars(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> add(mix(0x070618, a, 0.18f + 0.6f * y / H), 0x7C3AED, fbm(x * 0.06f, y * 0.05f, 44) * 0.28f));
		c.stars(48, 1200, b, t * 2.4f, 0, 1);
		for (int i = 0; i < 5; i++) {
			float k = 0.5f + 0.5f * sin(t * 1.7f + i * 1.9f);
			float x = 6 + 28 * hash(i * 3 + 700);
			float y = 7 + i * 11.5f;
			c.glow(x, y, 6, b, 0.35f * k).star(x, y, 2.6f + 1.5f * k, 0.42f, 5, t * 0.5f + i, b, 0.6f + 0.4f * k);
		}
		for (int i = 0; i < 3; i++) {
			float p = t * 0.42f + i * 0.37f;
			int n = (int) Math.floor(p);
			float f = fract(p) * 1.9f;
			if (f > 1) {
				continue;
			}
			float x = -6 + 30 * hash(n * 17 + i + 60) + f * 36;
			float y = 44 * hash(n * 17 + i + 61) + f * 24;
			for (int k = 0; k < 14; k++) {
				c.disc(x - k * 1.15f, y - k * 0.77f, 1.1f - k * 0.06f, mix(0xFFFFFF, b, k / 8f), (1 - k / 14f) * sin(f * 3.1416f));
			}
		}
		c.folds(0.08f).trim(mix(a, b, 0.35f), 2);
	}

	private static void portal(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			float dx = x - 20;
			float dy = (y - 28) / 1.28f;
			float r = (float) Math.hypot(dx, dy);
			float ang = (float) Math.atan2(dy, dx);
			float s = sin(ang * 3 + r * 0.55f - t * 2.2f + sin(r * 0.3f + t)) * 0.5f + 0.5f;
			float s2 = sin(ang * 5 - r * 0.42f - t * 1.3f) * 0.5f + 0.5f;
			float edge = clamp(1 - Math.abs(r - 15.5f - 0.8f * sin(ang * 6 + t * 3)) / 2.4f);
			int col = r < 15.5f ? mix(0x04010A, a, clamp(r / 15 - 0.12f) * (0.35f + 0.65f * s)) : mix(0x090414, light(a, 0.8f), clamp(1.5f - r / 24) * (0.35f + 0.4f * s2));
			col = add(col, b, r < 15.5f ? s2 * s2 * clamp(r / 13 - 0.2f) * 0.6f : 0);
			return add(col, mix(b, 0xFFFFFF, 0.3f), edge);
		});
		for (int i = 0; i < 16; i++) {
			float f = fract(hash(i + 40) - t * 0.22f);
			float r = 3 + 24 * f;
			float ang = hash(i + 90) * 6.283f + t * 0.9f + (1 - f) * 2.5f;
			c.disc(20 + r * cos(ang), 28 + r * 1.28f * sin(ang), 0.5f + f * 0.7f, 0xF7E8FF, clamp(f * 1.6f));
		}
		c.folds(0.07f).trim(mix(a, b, 0.4f), 1);
	}

	private static void rainbowFlow(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			float h = y * 0.017f + 0.055f * sin(x * 0.16f + t * 1.3f) + 0.03f * sin(x * 0.33f - y * 0.07f + t * 1.9f) - t * 0.13f;
			int col = mix(rainbow(h), mix(a, b, 0.5f + 0.5f * sin(h * 6.283f)), 0.42f);
			float line = Math.abs(fract(h * 6) - 0.5f);
			return line > 0.45f ? mix(col, 0xFFFFFF, 0.55f) : light(col, 0.84f + 0.30f * line);
		});
		c.stars(12, 41, 0xFFFFFF, t * 2, 0, 1).folds(0.12f);
	}

	private static void glitch(Canvas c, float t, int a, int b) {
		int f = (int) Math.floor(t * 9);
		c.each((x, y, o) -> {
			int col = (int) y % 2 == 0 ? 0x0C0718 : 0x120A24;
			float d = hash((int) (x / 2), (int) (y / 3), (int) (t * 3));
			return d > 0.965f ? mix(col, d > 0.982f ? a : b, 0.7f) : col;
		});
		Canvas s = new Canvas(W, H);
		s.star(20, 26, 13.5f, 0.46f, 5, 0, 0xFFFFFF, 1).star(20, 26, 9, 0.46f, 5, 0, 0, 1).ring(20, 26, 16.4f, 1.4f, 0xFFFFFF, 1);
		for (int i = 0; i < 5; i++) {
			s.line(8, 50 + i * 2.4f, 8 + 24 * hash(f / 3 * 13 + i), 50 + i * 2.4f, 1, 0xFFFFFF, 1);
		}
		boolean broken = hash(f / 4 + 77) > 0.45f;
		c.each((x, y, o) -> {
			int row = (int) (y / 4);
			int shift = broken && hash(row, f, 5) > 0.68f ? (int) ((hash(row, f, 6) - 0.5f) * 18) : 0;
			int off = broken ? 2 : 1;
			int xi = (int) x;
			int yi = (int) y;
			float r = at(s, xi + shift - off, yi);
			float g = at(s, xi + shift, yi);
			float l = at(s, xi + shift + off, yi);
			int col = add(add(o, a, r * 0.9f), b, l * 0.9f);
			return g > 0 && r > 0 && l > 0 ? mix(col, 0xFFFFFF, g * 0.8f) : col;
		});
		if (broken) {
			for (int i = 0; i < 3; i++) {
				int y = (int) (hash(f * 7 + i) * H);
				int h = 1 + (int) (hash(f * 7 + i + 50) * 3);
				int col = i % 2 == 0 ? a : b;
				for (int yy = y; yy < Math.min(H, y + h); yy++) {
					for (int x = 0; x < W; x++) {
						c.blend(x, yy, col, 0.55f);
					}
				}
			}
		}
		float scan = fract(t * 0.35f) * (H + 14) - 7;
		c.each((x, y, o) -> add(o, b, clamp(1 - Math.abs(y - scan) / 5) * 0.32f)).trim(mix(a, b, broken ? hash(f) : 0.5f), 1);
	}

	private static float at(Canvas s, int x, int y) {
		return x < 0 || y < 0 || x >= s.w || y >= s.h ? 0 : (s.px[y * s.w + x] & 255) / 255f;
	}

	/**
	 * Outline of the cape. u: -1..1 from left to right, v: 0..1 from top to bottom. Returns false where the cloth ends.
	 * 0 straight, 1 rounded, 2 swallowtail, 3 pointed, 4 torn, 5 wavy.
	 */
	public static boolean inside(int shape, float u, float v) {
		return switch (shape) {
			case 1 -> v < 0.72f || u * u * 0.96f + (v - 0.72f) * (v - 0.72f) / 0.0784f < 1;
			case 2 -> v < 0.66f + 0.34f * Math.min(1, Math.abs(u) * 1.25f + 0.02f);
			case 3 -> v < 0.70f + 0.30f * (1 - Math.abs(u));
			case 4 -> v < 0.80f + 0.20f * Paint.noise((u + 1) * 7, 2, 9) - 0.10f * Paint.hash((int) ((u + 1) * 20) + 60) && !(Math.hypot(u - 0.45f, (v - 0.62f) * 1.6f) < 0.10f) && !(Math.hypot(u + 0.5f, (v - 0.74f) * 1.6f) < 0.07f);
			case 5 -> v < 0.93f + 0.06f * Paint.sin((u + 1) * 9.42f);
			default -> true;
		};
	}
}
