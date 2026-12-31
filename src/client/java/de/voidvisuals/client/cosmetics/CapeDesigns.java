package de.voidvisuals.client.cosmetics;

import static de.voidvisuals.client.cosmetics.CapeArt.H;
import static de.voidvisuals.client.cosmetics.CapeArt.W;
import static de.voidvisuals.client.cosmetics.Paint.add;
import static de.voidvisuals.client.cosmetics.Paint.clamp;
import static de.voidvisuals.client.cosmetics.Paint.cos;
import static de.voidvisuals.client.cosmetics.Paint.fbm;
import static de.voidvisuals.client.cosmetics.Paint.fract;
import static de.voidvisuals.client.cosmetics.Paint.hash;
import static de.voidvisuals.client.cosmetics.Paint.light;
import static de.voidvisuals.client.cosmetics.Paint.mix;
import static de.voidvisuals.client.cosmetics.Paint.noise;
import static de.voidvisuals.client.cosmetics.Paint.sin;
import static de.voidvisuals.client.cosmetics.Paint.step;

import de.voidvisuals.client.cosmetics.CapeArt.Design;
import de.voidvisuals.client.cosmetics.Paint.Canvas;
import java.util.List;

/** The 25 cape designs that came with version 2.2, painted by code like the first 20. */
final class CapeDesigns {
	static final List<Design> NEW = List.of(
		new Design("sunset", "Sunset Cape", false, false, 0xFF5E8A, 0xFFC46B, "sparkle", CapeDesigns::sunset),
		new Design("sakura", "Sakura Cape", false, false, 0x3A2358, 0xFFB3D4, "petal", CapeDesigns::sakura),
		new Design("koi", "Koi Cape", false, false, 0x12556E, 0xFF7A3D, "bubble", CapeDesigns::koi),
		new Design("ocean", "Ocean Cape", false, false, 0x1C5FA8, 0xDDF6FF, "bubble", CapeDesigns::ocean),
		new Design("phoenix", "Phoenix Cape", false, false, 0x7A1420, 0xFFB52E, "ember", CapeDesigns::phoenix),
		new Design("dragon_scale", "Dragon Scale Cape", false, false, 0x1F7A5A, 0xB8F5C8, "shard", CapeDesigns::scales),
		new Design("night_forest", "Night Forest Cape", false, false, 0x123A45, 0xCFF5E2, "sparkle", CapeDesigns::forest),
		new Design("knight", "Knight Cape", false, false, 0x2A3F8F, 0xD9DEEC, "sparkle", CapeDesigns::knight),
		new Design("neon_city", "Neon City Cape", false, true, 0xB026FF, 0x2EE6FF, "square", CapeDesigns::city),
		new Design("frost", "Frost Cape", false, false, 0x2B6CB8, 0xF1FBFF, "snow", CapeDesigns::frost),
		new Design("rose", "Rose Cape", false, false, 0x2A1020, 0xE0244E, "petal", CapeDesigns::rose),
		new Design("low_poly", "Prism Cape", false, false, 0x5B2FD6, 0xFF7AC6, "shard", CapeDesigns::prism),
		new Design("carbon", "Carbon Cape", false, false, 0x2A2A36, 0xA855F7, "square", CapeDesigns::carbon),
		new Design("inferno", "Inferno Cape", true, true, 0xE0321A, 0xFFD24A, "ember", CapeDesigns::inferno),
		new Design("code_rain", "Code Rain", true, true, 0x7C3AED, 0xE9D5FF, "square", CapeDesigns::codeRain),
		new Design("deep_sea", "Deep Sea", true, true, 0x0E3F7A, 0x7DF9FF, "bubble", CapeDesigns::deepSea),
		new Design("snowfall", "Snowfall", true, false, 0x23407A, 0xFFFFFF, "snow", CapeDesigns::snowfall),
		new Design("heartbeat", "Heartbeat", true, true, 0x3A0F26, 0xFF4D7A, "heart", CapeDesigns::heartbeat),
		new Design("equalizer", "Equalizer", true, true, 0x9B3DFF, 0x35E0FF, "note", CapeDesigns::equalizer),
		new Design("lava_lamp", "Lava Lamp", true, true, 0x5A1E9E, 0xFF7A4D, "ember", CapeDesigns::lavaLamp),
		new Design("plasma", "Plasma", true, true, 0x8B35FF, 0x35E0C8, "sparkle", CapeDesigns::plasma),
		new Design("clockwork", "Clockwork", true, false, 0x4A3222, 0xE0A64A, "sparkle", CapeDesigns::clockwork),
		new Design("fireflies", "Fireflies", true, true, 0x14352E, 0xE9FF7A, "ember", CapeDesigns::fireflies),
		new Design("black_hole", "Black Hole", true, true, 0xFF8A3D, 0xFFF0C9, "smoke", CapeDesigns::blackHole),
		new Design("falling_petals", "Falling Petals", true, false, 0x6A3A8F, 0xFFC2DD, "petal", CapeDesigns::petals));

	private CapeDesigns() {
	}

	/** Five petals around a yellow centre. */
	private static void blossom(Canvas c, float x, float y, float r, float turn, int col) {
		for (int i = 0; i < 5; i++) {
			float ang = turn + i * 1.2566f;
			c.disc(x + 0.62f * r * cos(ang), y + 0.62f * r * sin(ang), r * 0.52f, i % 2 == 0 ? col : light(col, 0.93f), 1);
		}
		c.disc(x, y, r * 0.3f, light(col, 0.72f), 1).disc(x, y, r * 0.16f, 0xFFE27A, 1);
	}

	private static float d(float x, float y, float cx, float cy) {
		return (float) Math.hypot(x - cx, y - cy);
	}

	private static void sunset(Canvas c, float t, int a, int b) {
		int sky = mix(0x2A1458, a, 0.25f);
		c.each((x, y, o) -> y < 26 ? mix(sky, a, y / 26) : mix(a, b, clamp((y - 26) / 14)));
		c.stars(12, 77, 0xFFE9F5, 0, 0, 0.25f).glow(20, 34, 22, b, 0.5f).disc(20, 34, 10, mix(b, 0xFFFFFF, 0.45f), 1);
		for (int i = 0; i < 4; i++) {
			c.line(7, 32 + i * 3.1f, 33, 32 + i * 3.1f, 0.5f + i * 0.28f, mix(a, b, 0.5f), 1);
		}
		for (int i = 0; i < 3; i++) {
			float cx = 6 + i * 13;
			float cy = 14 + (i % 2) * 6;
			c.line(cx - 5, cy, cx + 6, cy, 1.4f, mix(a, 0xFFFFFF, 0.35f), 0.55f).line(cx - 2, cy + 1.6f, cx + 9, cy + 1.6f, 1, mix(a, 0xFFFFFF, 0.25f), 0.45f);
		}
		c.each((x, y, o) -> {
			float far = 45 - 5 * Math.abs(sin(x * 0.16f + 1)) - 2 * noise(x * 0.35f, 2, 5);
			float near = 53 - 6 * Math.abs(sin(x * 0.11f + 2.4f)) - 2 * noise(x * 0.4f, 7, 6);
			return y > near ? mix(0x1A0B33, a, 0.08f) : y > far ? mix(0x3A1758, a, 0.35f) : o;
		});
		float[] trunk = {33, 60, 32, 52, 30.4f, 45, 28, 39};
		for (int i = 2; i < trunk.length; i += 2) {
			c.line(trunk[i - 2], trunk[i - 1], trunk[i], trunk[i + 1], 1.5f, 0x12071F, 1);
		}
		for (float[] q : new float[][] {{-8, 1}, {-6, -4}, {-1, -6}, {5, -5}, {8, 0}, {5, 4}}) {
			c.line(28, 39, 28 + q[0] * 0.6f, 39 + q[1] - 1, 1.5f, 0x12071F, 1).line(28 + q[0] * 0.6f, 39 + q[1] - 1, 28 + q[0], 39 + q[1] + 2.4f, 1, 0x12071F, 1);
		}
		c.folds(0.12f).trim(mix(a, b, 0.6f), 1);
	}

	private static void sakura(Canvas c, float t, int a, int b) {
		c.gradient(light(a, 1.5f), light(a, 0.65f)).glow(29, 15, 17, b, 0.42f).disc(29, 15, 8, mix(b, 0xFFFFFF, 0.72f), 1);
		int wood = mix(0x1A0D16, a, 0.2f);
		float[][] w = {{-2, 50, 9, 43, 3.4f}, {9, 43, 17, 33, 2.8f}, {17, 33, 28, 28, 2.1f}, {28, 28, 38, 19, 1.5f}, {17, 33, 14, 21, 1.6f}, {14, 21, 19, 12, 1.1f}, {28, 28, 35, 34, 1.2f}, {9, 43, 20, 46, 1.6f}, {20, 46, 29, 43, 1.1f}, {14, 21, 7, 16, 1}};
		for (float[] q : w) {
			c.line(q[0], q[1], q[2], q[3], q[4], wood, 1);
		}
		float[][] f = {{38, 19, 3.4f}, {31, 26, 3.8f}, {24, 29, 3.2f}, {35, 34, 3.6f}, {19, 12, 3.8f}, {14.6f, 20, 3.2f}, {7, 16, 3.4f}, {17.6f, 32, 3.4f}, {29, 43, 3.8f}, {21, 46, 3}, {10, 41, 3.2f}, {13, 26, 2.6f}, {34, 24, 2.6f}, {2, 47, 3}};
		for (int i = 0; i < f.length; i++) {
			blossom(c, f[i][0], f[i][1], f[i][2], i * 1.7f, i % 3 == 0 ? mix(b, 0xFFFFFF, 0.45f) : b);
		}
		for (int i = 0; i < 12; i++) {
			float x = 3 + 34 * hash(i * 5 + 81);
			float y = 49 + 13 * hash(i * 5 + 82);
			c.line(x, y, x + 1.6f, y + 0.8f * (i % 2 == 0 ? 1 : -1), 1.3f, i % 2 == 0 ? b : light(b, 0.85f), 0.95f);
		}
		c.folds(0.12f).trim(mix(a, b, 0.55f), 1);
	}

	/** Fish seen from above. dir is the direction of the head. */
	private static void fish(Canvas c, float x, float y, float s, float dir, int body, int spot) {
		float dx = cos(dir);
		float dy = sin(dir);
		for (int i = 11; i >= 0; i--) {
			float k = i / 11f;
			float bend = sin(k * 3.4f) * 2.2f * s * k;
			float px = x - dx * k * 13 * s - dy * bend;
			float py = y - dy * k * 13 * s + dx * bend;
			if (i == 11) {
				for (int e = -1; e <= 1; e += 2) {
					c.poly(mix(body, 0xFFFFFF, 0.35f), 0.95f, px, py, px - dx * 5 * s - dy * e * 3.4f * s, py - dy * 5 * s + dx * e * 3.4f * s, px - dx * 2.2f * s, py - dy * 2.2f * s);
				}
			}
			if (i == 3) {
				for (int e = -1; e <= 1; e += 2) {
					c.poly(mix(body, 0xFFFFFF, 0.35f), 0.9f, px, py, px - dy * e * 6 * s - dx * 2.6f * s, py + dx * e * 6 * s - dy * 2.6f * s, px - dx * 3 * s, py - dy * 3 * s);
				}
			}
			c.disc(px, py, s * (i == 0 ? 2.1f : 3 * (1 - k * k * 0.8f)), i % 5 < 2 ? spot : body, 1);
		}
		for (int e = -1; e <= 1; e += 2) {
			c.disc(x - dy * e * 1.5f * s, y + dx * e * 1.5f * s, 0.55f * s, 0x120A1E, 1);
		}
	}

	private static void koi(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			float n = Math.abs(sin(x * 0.3f + 2 * sin(y * 0.13f)) + sin(y * 0.24f + 1.6f * sin(x * 0.17f)));
			return add(mix(light(a, 1.15f), light(a, 0.5f), y / H), 0xBFF3FF, clamp(1 - n * 4) * 0.24f);
		});
		for (float[] q : new float[][] {{7, 10, 5}, {33, 58, 5.4f}, {5, 50, 3.8f}, {34, 7, 3.4f}}) {
			c.disc(q[0], q[1], q[2], 0x2F8A54, 1).ring(q[0], q[1], q[2] - 0.6f, 0.7f, 0x6FCB7A, 0.9f).poly(mix(a, 0, 0.35f), 0.9f, q[0], q[1], q[0] + q[2] + 1, q[1] - 1.8f, q[0] + q[2] + 1, q[1] + 1.4f);
		}
		blossom(c, 9, 8.6f, 3, 0.4f, 0xFFC2DD);
		fish(c, 10.5f, 19, 1.1f, -2.1f, 0xFFF6EC, b);
		fish(c, 30, 49, 1.1f, 1.05f, b, 0xFFF6EC);
		c.ring(20, 32, 4.4f, 0.6f, 0xDDF9FF, 0.6f).ring(20, 32, 7.4f, 0.5f, 0xDDF9FF, 0.35f).folds(0.10f).trim(mix(a, b, 0.5f), 1);
	}

	private static void ocean(Canvas c, float t, int a, int b) {
		c.gradient(mix(a, 0xFFFFFF, 0.55f), mix(a, 0xFFFFFF, 0.25f)).disc(29, 12, 5.4f, 0xFFF3C4, 1).glow(29, 12, 13, 0xFFF3C4, 0.4f);
		for (int row = 0; row < 7; row++) {
			float y = 22 + row * 6.8f;
			int col = light(mix(mix(a, b, 0.32f), a, row / 3f), row < 4 ? 1 : 1 - (row - 3) * 0.14f);
			float shift = (row % 2) * 6.5f;
			c.each((x, yy, o) -> yy > y + 3.6f ? col : o);
			for (int i = -1; i < 4; i++) {
				float cx = i * 13 + shift;
				c.disc(cx + 6.5f, y + 5.4f, 6.4f, col, 1);
				c.ring(cx + 6.5f, y + 5.4f, 5.7f, 1.3f, b, 0.95f).ring(cx + 6.5f, y + 5.4f, 3.4f, 0.8f, mix(col, b, 0.55f), 0.9f).disc(cx + 6.5f, y + 5.4f, 1.4f, mix(col, b, 0.55f), 0.9f);
			}
			c.each((x, yy, o) -> yy > y + 9.2f ? col : o);
		}
		c.folds(0.12f).trim(light(b, 0.95f), 1);
	}

	private static void phoenix(Canvas c, float t, int a, int b) {
		c.gradient(light(a, 1.15f), light(a, 0.45f)).glow(20, 26, 22, b, 0.42f);
		for (int i = 0; i < 24; i++) {
			float ang = i * 0.2618f;
			c.line(20 + 17 * cos(ang), 26 + 17 * sin(ang), 20 + (i % 2 == 0 ? 25 : 21) * cos(ang), 26 + (i % 2 == 0 ? 25 : 21) * sin(ang), 0.8f, b, 0.35f);
		}
		int hot = mix(b, 0xFFFFFF, 0.55f);
		int warm = mix(a, b, 0.62f);
		for (int s = -1; s <= 1; s += 2) {
			for (int i = 0; i < 7; i++) {
				float ang = -1.45f + i * 0.30f;
				float len = 18.5f - i * 1.5f;
				float ex = 20 + s * (3 + len * cos(ang) * 0.92f);
				float ey = 25 + len * sin(ang) + i * 0.5f;
				c.line(20 + s * 2, 25 + i * 0.7f, ex, ey, 3 - i * 0.18f, i % 2 == 0 ? warm : b, 1).line(20 + s * 2, 25 + i * 0.7f, ex, ey, 0.8f, hot, 0.8f);
			}
			for (int i = 0; i < 3; i++) {
				float px = 20;
				float py = 32;
				for (int k = 1; k <= 7; k++) {
					float nx = 20 + s * ((1.2f + i * 1.6f) * sin(k * 0.42f + i * 0.5f) * 2.1f);
					float ny = 32 + k * (3.7f - i * 0.45f);
					c.line(px, py, nx, ny, 2.2f - k * 0.17f, i == 1 ? b : warm, 1);
					px = nx;
					py = ny;
				}
				c.disc(px, py, 1.8f, b, 1).disc(px, py, 0.8f, 0xFFFFFF, 0.9f);
			}
		}
		c.poly(warm, 1, 20, 14, 24.4f, 24, 20, 37, 15.6f, 24).poly(b, 1, 20, 17, 23, 24.6f, 20, 33, 17, 24.6f).disc(20, 14.4f, 2.9f, b, 1);
		c.poly(hot, 1, 20.6f, 13.4f, 25.6f, 15.2f, 20.6f, 16.2f).disc(20.9f, 13.8f, 0.6f, 0x2A0A10, 1);
		c.line(19, 12, 16.4f, 7.6f, 1.1f, hot, 1).line(20, 11.6f, 20, 6.4f, 1.1f, hot, 1).line(21, 12, 23.4f, 8, 1.1f, hot, 1);
		c.folds(0.12f).trim(b, 2);
	}

	private static void scales(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> light(a, 0.3f));
		for (int row = 11; row >= 0; row--) {
			for (int i = -1; i < 7; i++) {
				float x = i * 7 + (row % 2) * 3.5f + 2;
				float y = row * 5.7f;
				float k = 0.55f + 0.4f * noise(x * 0.09f, y * 0.06f, 14) + 0.25f * (1 - Math.abs(x - 20) / 20f);
				int col = light(mix(a, b, clamp((1 - Math.abs(x - 20) / 13f) * 0.35f)), k);
				c.poly(light(a, 0.22f), 1, x - 4.1f, y, x + 4.1f, y, x + 3.6f, y + 5, x, y + 9.6f, x - 3.6f, y + 5);
				c.poly(col, 1, x - 3.4f, y, x, y, x, y + 8.4f, x - 3, y + 4.6f).poly(light(col, 0.78f), 1, x, y, x + 3.4f, y, x + 3, y + 4.6f, x, y + 8.4f);
				c.line(x, y + 1, x, y + 7.6f, 0.7f, mix(col, b, 0.55f), 0.8f);
			}
		}
		for (int i = 0; i < 6; i++) {
			float y = 6 + i * 9.4f;
			c.poly(light(b, 0.6f), 1, 16.6f, y, 23.4f, y, 20, y + 8.6f).poly(b, 1, 17.4f, y, 20, y, 20, y + 7.4f).poly(light(b, 0.85f), 1, 20, y, 22.6f, y, 20, y + 7.4f);
		}
		c.folds(0.10f).trim(light(b, 0.75f), 1);
	}

	private static void fir(Canvas c, float x, float base, float s, int col) {
		c.line(x, base, x, base - 5 * s, 1.1f * s, light(col, 0.7f), 1);
		for (int i = 0; i < 4; i++) {
			float y = base - 2.4f * s - i * 4 * s;
			float w = (5.6f - i * 1.15f) * s;
			c.poly(col, 1, x - w, y, x + w, y, x, y - 6.4f * s);
		}
	}

	private static void forest(Canvas c, float t, int a, int b) {
		c.gradient(mix(0x060D1C, a, 0.45f), mix(a, b, 0.35f)).stars(26, 410, b, 0, 0, 0.42f).glow(12, 16, 16, b, 0.38f).disc(12, 16, 6.4f, b, 1).disc(10.4f, 14.6f, 1.2f, light(b, 0.86f), 1).disc(14, 18, 1.5f, light(b, 0.88f), 1);
		for (int i = 0; i < 9; i++) {
			fir(c, 1 + i * 5, 50 + 2 * sin(i * 2.1f), 0.95f + 0.25f * hash(i + 31), mix(a, b, 0.22f));
		}
		c.each((x, y, o) -> y > 40 && y < 56 ? mix(o, b, 0.32f * clamp(fbm(x * 0.08f, y * 0.16f, 17) * 2 - 0.6f)) : o);
		c.glow(21, 48, 13, mix(a, b, 0.6f), 0.55f);
		for (int i = 0; i < 6; i++) {
			if (i == 2 || i == 3) {
				continue;
			}
			fir(c, 3 + i * 7.4f, 62 + 2 * hash(i + 60), 1.35f + 0.35f * hash(i + 70), light(a, 0.42f));
		}
		c.each((x, y, o) -> y > 59 + sin(x * 0.4f) ? light(a, 0.28f) : o);
		int deer = light(a, 0.16f);
		c.poly(deer, 1, 15.6f, 48.6f, 24.6f, 48, 25.4f, 52.4f, 15.4f, 53);
		c.line(16.2f, 52, 15.8f, 60, 1.1f, deer, 1).line(18, 52, 18, 60, 1.1f, deer, 1).line(23, 52, 23, 60, 1.1f, deer, 1).line(24.8f, 52, 25.2f, 60, 1.1f, deer, 1).line(24, 49, 27, 43.6f, 2.2f, deer, 1).line(26.8f, 43.4f, 29.8f, 44.4f, 1.8f, deer, 1);
		c.line(26.6f, 42.6f, 25, 38, 0.8f, deer, 1).line(25.6f, 40, 23, 38.4f, 0.8f, deer, 1).line(27.4f, 42.6f, 29, 38, 0.8f, deer, 1).line(28.4f, 40, 31, 38.6f, 0.8f, deer, 1);
		c.folds(0.10f).trim(mix(a, b, 0.4f), 1);
	}

	private static void knight(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> light(x < 20 ^ y < 32 ? a : mix(a, 0x0B0F24, 0.45f), 1.1f - 0.35f * y / H));
		c.line(20, 0, 20, 64, 0.8f, b, 0.6f).line(0, 32, 40, 32, 0.8f, b, 0.6f);
		int steel = b;
		int dark = light(b, 0.6f);
		int gold = 0xF0B93A;
		for (int s = -1; s <= 1; s += 2) {
			c.line(20 - s * 14, 50, 20 + s * 13, 14, 3, dark, 1).line(20 - s * 14, 50, 20 + s * 13, 14, 1.6f, steel, 1).line(20 - s * 13.6f, 43.4f, 20 - s * 7.6f, 48, 2, gold, 1).disc(20 - s * 14.6f, 51, 1.7f, gold, 1);
		}
		c.poly(light(gold, 0.7f), 1, 8.4f, 18, 31.6f, 18, 31.6f, 34, 28, 42, 20, 48.6f, 12, 42, 8.4f, 34);
		c.poly(gold, 1, 9.4f, 19, 30.6f, 19, 30.6f, 33.6f, 27.2f, 41.2f, 20, 47.2f, 12.8f, 41.2f, 9.4f, 33.6f);
		c.poly(light(a, 1.25f), 1, 11.4f, 21, 20, 21, 20, 44.6f, 14.4f, 40, 11.4f, 33).poly(light(a, 0.8f), 1, 20, 21, 28.6f, 21, 28.6f, 33, 25.6f, 40, 20, 44.6f);
		c.poly(steel, 1, 14, 36, 13, 26.6f, 16.8f, 30, 20, 24, 23.2f, 30, 27, 26.6f, 26, 36).line(14, 37.6f, 26, 37.6f, 1.5f, steel, 1).disc(20, 33, 1.4f, gold, 1).disc(16.2f, 33.6f, 1, gold, 1).disc(23.8f, 33.6f, 1, gold, 1);
		c.each((x, y, o) -> y > 8.4f && y < 11.4f ? (Math.floorMod((int) (x + y), 6) < 3 ? gold : light(gold, 0.62f)) : y > 54 && y < 57 ? (Math.floorMod((int) (x - y), 6) < 3 ? gold : light(gold, 0.62f)) : o);
		c.folds(0.16f).trim(gold, 1);
	}

	private static void city(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> mix(0x080414, mix(a, 0xFF4D9A, 0.35f), clamp(y / 46) * 0.62f)).stars(16, 930, 0xFFFFFF, 0, 0, 0.35f).glow(28, 20, 16, b, 0.45f).ring(28, 20, 7, 1.2f, b, 1).ring(28, 20, 4.6f, 0.6f, b, 0.6f);
		for (int layer = 0; layer < 2; layer++) {
			int col = layer == 0 ? mix(0x160A30, a, 0.32f) : 0x0B0618;
			float x = layer == 0 ? -2 : -1;
			for (int i = 0; x < 41; i++) {
				float w = 4 + 4 * hash(i * 7 + layer * 90 + 3);
				float top = (layer == 0 ? 26 : 38) + 13 * hash(i * 7 + layer * 90 + 4);
				float x0 = x;
				int id = i + layer * 50;
				c.each((px, py, o) -> {
					if (px < x0 || px >= x0 + w || py < top) {
						return o;
					}
					if (py < top + 0.9f || px < x0 + 0.8f) {
						return mix(col, id % 2 == 0 ? a : b, layerGlow(id));
					}
					boolean pane = (int) (px - x0) % 2 == 1 && (int) (py - top) % 3 == 1;
					float on = hash((int) px, (int) py, id);
					return pane && on > 0.5f ? mix(col, on > 0.85f ? 0xFFE27A : id % 2 == 0 ? b : a, 0.92f) : col;
				});
				if (hash(id + 5) > 0.55f) {
					c.line(x0 + w / 2, top, x0 + w / 2, top - 4, 0.6f, col, 1).disc(x0 + w / 2, top - 4.4f, 0.8f, 0xFF4D6E, 1);
				}
				x += w + 0.4f;
			}
		}
		c.line(9, 41, 9, 55, 3.4f, 0x0B0618, 1).line(7.4f, 41.4f, 7.4f, 54.6f, 0.7f, a, 1).line(10.6f, 41.4f, 10.6f, 54.6f, 0.7f, a, 1);
		for (int i = 0; i < 4; i++) {
			c.disc(9, 43 + i * 3.3f, 0.9f, b, 1);
		}
		c.each((x, y, o) -> y > 60 ? mix(0x0B0618, (int) (x + 2) % 5 < 2 ? b : a, 0.55f * (1 - (y - 60) / 6)) : o).trim(mix(a, b, 0.4f), 1);
	}

	private static float layerGlow(int id) {
		return id % 3 == 0 ? 0.85f : 0.4f;
	}

	/** Six arms with small branches. */
	private static void flake(Canvas c, float x, float y, float r, float turn, float w, int col, float alpha) {
		for (int i = 0; i < 6; i++) {
			float ang = turn + i * 1.0472f;
			float dx = cos(ang);
			float dy = sin(ang);
			c.line(x, y, x + dx * r, y + dy * r, w, col, alpha);
			for (int k = 1; k <= (r > 6 ? 3 : 1); k++) {
				float p = r * (r > 6 ? 0.28f + 0.22f * k : 0.6f);
				float l = r * (r > 6 ? 0.34f - 0.07f * k : 0.34f);
				for (int e = -1; e <= 1; e += 2) {
					c.line(x + dx * p, y + dy * p, x + dx * p + l * cos(ang + e * 0.95f), y + dy * p + l * sin(ang + e * 0.95f), w * 0.8f, col, alpha);
				}
			}
		}
	}

	private static void frost(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			float n = fbm(x * 0.10f, y * 0.08f, 19);
			return mix(mix(light(a, 0.62f), a, y / H), b, 0.18f * n + 0.55f * step(46, 66, y + 8 * n));
		});
		c.glow(20, 26, 20, b, 0.3f);
		flake(c, 20, 26, 14.4f, 0.5236f, 1.3f, b, 1);
		c.star(20, 26, 4, 0.55f, 6, 0, mix(a, b, 0.6f), 1).disc(20, 26, 1.3f, 0xFFFFFF, 1);
		float[][] s = {{6, 8, 3.6f}, {34, 9, 3}, {5, 43, 3}, {35, 45, 3.8f}, {20, 52, 3}, {10, 57, 2.4f}, {29, 58, 2.6f}, {20, 6, 2.4f}};
		for (float[] q : s) {
			flake(c, q[0], q[1], q[2], 0.2f, 0.7f, b, 0.75f);
		}
		for (int i = 0; i < 10; i++) {
			float x = i * 4.4f;
			float len = 3 + 5 * hash(i + 412);
			c.poly(mix(a, b, 0.86f), 1, x - 2, 0, x + 2.4f, 0, x, len + 2);
		}
		c.folds(0.10f).trim(mix(a, b, 0.8f), 1);
	}

	private static void rose(Canvas c, float t, int a, int b) {
		c.gradient(light(a, 1.7f), light(a, 0.7f));
		c.each((x, y, o) -> (Math.floorMod((int) (x + y), 9) == 0 || Math.floorMod((int) (x - y), 9) == 0) ? add(o, b, 0.13f) : o);
		int green = 0x2F7A45;
		float[][] st = {{20, 28, 19, 40}, {19, 40, 22, 50}, {22, 50, 20, 62}};
		for (float[] q : st) {
			c.line(q[0], q[1], q[2], q[3], 1.7f, light(green, 0.75f), 1);
		}
		for (float[] q : new float[][] {{19.4f, 41, 9, 36, 1}, {21.4f, 47, 32, 42, 1}, {21, 55, 11, 52, 1}}) {
			float mx = (q[0] + q[2]) / 2;
			float my = (q[1] + q[3]) / 2;
			float nx = (q[3] - q[1]) * 0.36f;
			float ny = -(q[2] - q[0]) * 0.36f;
			c.poly(green, 1, q[0], q[1], mx + nx, my + ny, q[2], q[3], mx - nx, my - ny).line(q[0], q[1], q[2], q[3], 0.7f, 0x7CC58A, 0.9f);
		}
		c.line(18.6f, 36, 16.6f, 35, 1, light(green, 0.7f), 1).line(21.6f, 52, 23.8f, 51.4f, 1, light(green, 0.7f), 1);
		c.glow(20, 21, 17, b, 0.35f);
		float[][] p = {{20, 21, 11, 0.50f}, {13.4f, 23, 6.4f, 0.72f}, {26.6f, 23, 6.4f, 0.66f}, {20, 28, 6.8f, 0.80f}, {15, 16, 6, 0.86f}, {25, 16, 6, 0.80f}, {20, 21, 7.4f, 0.62f}, {17.6f, 20, 5.2f, 0.95f}, {22.4f, 20.6f, 5, 0.86f}, {20, 21, 4.2f, 0.6f}, {19.4f, 20.2f, 3, 1.1f}, {20.2f, 20.8f, 1.7f, 0.7f}};
		for (float[] q : p) {
			c.disc(q[0], q[1], q[2], light(b, q[3] * 0.72f), 1).disc(q[0] - 0.3f, q[1] - 0.7f, q[2] - 0.9f, light(b, q[3]), 1);
		}
		c.each((x, y, o) -> {
			float r = d(x, y, 20, 21);
			float ang = (float) Math.atan2(y - 21, x - 20);
			return r < 8 && fract(r / 2.7f - ang / 6.2832f) < 0.16f ? light(o, 0.6f) : o;
		});
		c.folds(0.12f).trim(b, 2);
	}

	private static void prism(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			float size = 10;
			float row = (float) Math.floor(y / size);
			float u = (x + (Math.floorMod((int) row, 2) == 0 ? 0 : size / 2)) / size;
			float v = y / size - row;
			float fu = fract(u);
			boolean up = Math.abs(fu - 0.5f) * 2 < v;
			int id = (int) (Math.floor(u) * 2 + (up ? 0 : fu < 0.5f ? -1 : 1)) + (int) row * 57;
			float k = 0.72f + 0.5f * hash(id * 3 + 9);
			int col = mix(a, b, clamp(y / H * 1.1f - 0.1f + (hash(id * 5 + 1) - 0.5f) * 0.45f));
			float shine = up ? 1.08f - 0.2f * fu : 0.9f + 0.2f * fu;
			return Math.abs(Math.abs(fu - 0.5f) * 2 - v) < 0.08f ? mix(light(col, k), 0xFFFFFF, 0.22f) : light(col, k * shine);
		});
		c.stars(7, 260, 0xFFFFFF, 0, 0, 1).folds(0.07f).trim(mix(b, 0xFFFFFF, 0.3f), 1);
	}

	private static void carbon(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			int i = Math.floorMod((int) x + ((int) (y / 2) % 2) * 2, 4);
			float k = i < 2 ? 0.7f + 0.22f * i : 1.25f - 0.16f * (i - 2);
			return light(a, k * (1.12f - 0.3f * Math.abs(x - 20) / 20) * ((int) y % 2 == 0 ? 1 : 0.86f));
		});
		for (int e = 0; e < 2; e++) {
			float w = e == 0 ? 2.8f : 1.4f;
			int col = e == 0 ? light(b, 0.42f) : b;
			c.line(8, 0, 8, 38, w, col, 1).line(8, 38, 20, 52, w, col, 1).line(20, 52, 32, 38, w, col, 1).line(32, 38, 32, 0, w, col, 1);
		}
		c.line(12, 0, 12, 36, 0.6f, b, 0.5f).line(28, 0, 28, 36, 0.6f, b, 0.5f).glow(20, 27, 13, b, 0.32f);
		c.poly(light(b, 0.4f), 1, 20, 17, 28, 22, 28, 32, 20, 37, 12, 32, 12, 22).poly(0x14121C, 1, 20, 18.6f, 26.7f, 22.8f, 26.7f, 31.2f, 20, 35.4f, 13.3f, 31.2f, 13.3f, 22.8f);
		c.poly(b, 1, 15.6f, 22.6f, 18, 22.6f, 20, 28.6f, 22, 22.6f, 24.4f, 22.6f, 21, 32, 19, 32);
		for (int i = 0; i < 3; i++) {
			c.line(3, 56 + i * 2.6f, 13 - i * 2.4f, 56 + i * 2.6f, 1, b, 0.9f - i * 0.25f).line(37, 56 + i * 2.6f, 27 + i * 2.4f, 56 + i * 2.6f, 1, b, 0.9f - i * 0.25f);
		}
		c.trim(light(a, 1.4f), 1);
	}

	private static void inferno(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			float rise = (H - y) / H;
			float n = fbm(x * 0.13f + 0.6f * sin(y * 0.1f + t), y * 0.085f + t * 2.4f, 3);
			float m = fbm(x * 0.24f, y * 0.14f + t * 3.6f, 8);
			float f = n * 0.75f + m * 0.45f - rise * 0.62f + 0.12f;
			int col = mix(0x12040A, light(a, 0.55f), step(0.02f, 0.28f, f));
			col = mix(col, a, step(0.2f, 0.42f, f));
			col = mix(col, b, step(0.38f, 0.62f, f));
			return mix(col, 0xFFFBE0, step(0.62f, 0.88f, f));
		});
		for (int i = 0; i < 18; i++) {
			float k = fract(hash(i * 4 + 1) + t * (0.24f + 0.2f * hash(i * 4 + 2)));
			float x = 40 * hash(i * 4 + 3) + 3 * sin(t * 2 + i * 1.7f);
			c.glow(x, 62 - 60 * k, 2.6f, a, 0.5f * (1 - k)).disc(x, 62 - 60 * k, 0.75f, b, 1 - k);
		}
		c.trim(mix(a, b, 0.35f + 0.25f * sin(t * 6)), 1);
	}

	private static final int[] GLYPHS = {0b111101101101111, 0b010110010010111, 0b111001111100111, 0b101101111001001, 0b111100111001111, 0b111001010010010, 0b010101010101010, 0b101010111010101, 0b110011110011110, 0b100111001111100, 0b111010111010111, 0b001111101111100};

	private static void codeRain(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> mix(0x06030F, a, 0.10f + 0.10f * y / H));
		for (int col = 0; col < 10; col++) {
			float speed = 7 + 9 * hash(col * 3 + 40);
			float head = fract(hash(col * 3 + 41) + t * speed / 92) * 92 / 6;
			for (int row = 0; row < 11; row++) {
				float behind = head - row;
				if (behind < 0 || behind > 7) {
					continue;
				}
				int g = GLYPHS[(int) (hash(col * 131 + row * 17 + (int) (t * (behind < 1 ? 8 : 0.7f) + hash(col * 9 + row))) * GLYPHS.length) % GLYPHS.length];
				int ink = behind < 1 ? 0xFFFFFF : mix(b, a, behind / 5);
				float k = behind < 1 ? 1 : 1 - behind / 7.5f;
				for (int i = 0; i < 15; i++) {
					if ((g >> (14 - i) & 1) == 1) {
						c.blend(col * 4 + i % 3, row * 6 + i / 3, ink, k);
					}
				}
				if (behind < 1) {
					c.glow(col * 4 + 1.5f, row * 6 + 2.5f, 5, b, 0.45f);
				}
			}
		}
		c.trim(mix(a, b, 0.25f + 0.15f * sin(t * 2)), 1);
	}

	private static void deepSea(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			float ray = clamp(sin((x + y * 0.5f) * 0.22f + sin(t * 0.4f) * 1.5f) * 0.6f + sin((x + y * 0.5f) * 0.41f - t * 0.3f) * 0.4f);
			return add(mix(light(a, 1.5f), light(a, 0.28f), y / H), b, ray * 0.34f * clamp(1 - y / 46));
		});
		for (int i = 0; i < 3; i++) {
			float x = 9 + i * 11.5f + 2.4f * sin(t * 0.5f + i * 2);
			float y = 16 + (i % 2) * 17 + 3 * sin(t * 0.8f + i * 1.7f);
			float pump = 1 + 0.12f * sin(t * 2.4f + i);
			int col = i == 1 ? mix(b, 0xF0ABFC, 0.75f) : b;
			for (int k = 0; k < 5; k++) {
				float px = x - 3 + k * 1.5f;
				float py = y + 1;
				for (int j = 1; j <= 6; j++) {
					float nx = x - 3 + k * 1.5f + sin(t * 2 - j * 0.7f + k) * j * 0.28f;
					float ny = y + 1 + j * 1.9f;
					c.line(px, py, nx, ny, 0.7f, col, 0.75f * (1 - j / 7f));
					px = nx;
					py = ny;
				}
			}
			c.glow(x, y, 9, col, 0.45f);
			c.each((px, py, o) -> {
				float dd = (float) Math.hypot((px - x) / (4.6f * pump), (py - y - 1) / 4.6f);
				return py < y + 1.6f && dd < 1 ? mix(o, mix(col, 0xFFFFFF, clamp(1 - dd * 1.3f) * 0.7f), 0.82f) : o;
			});
		}
		for (int i = 0; i < 14; i++) {
			float k = fract(hash(i * 5 + 11) + t * (0.08f + 0.08f * hash(i * 5 + 12)));
			c.ring(40 * hash(i * 5 + 13) + 1.4f * sin(t * 1.6f + i), 60 - 60 * k, 0.8f + hash(i * 5 + 14), 0.6f, b, 0.7f);
		}
		for (int i = 0; i < 8; i++) {
			float px = 2 + i * 5.2f;
			float py = 64;
			for (int k = 1; k <= 6; k++) {
				float nx = 2 + i * 5.2f + sin(t * 1.1f + k * 0.6f + i) * k * 0.35f;
				float ny = 64 - k * (1.5f + 1.1f * hash(i + 77));
				c.line(px, py, nx, ny, 1.8f - k * 0.2f, i % 2 == 0 ? 0x1E8A6A : 0x146B5C, 1);
				px = nx;
				py = ny;
			}
		}
		c.folds(0.06f).trim(mix(a, b, 0.4f), 1);
	}

	private static void snowfall(Canvas c, float t, int a, int b) {
		c.gradient(mix(0x0B1430, a, 0.5f), mix(a, b, 0.32f)).stars(12, 555, 0xFFFFFF, t, 0, 0.4f);
		c.each((x, y, o) -> {
			float far = 44 - 6 * Math.abs(sin(x * 0.12f + 0.4f)) - 2 * noise(x * 0.3f, 3, 2);
			return y > far ? mix(a, b, y < far + 3 ? 0.62f : 0.24f) : o;
		});
		for (int i = 0; i < 5; i++) {
			fir(c, 4 + i * 8.4f, 57 + 2 * (i % 2), 1 + 0.35f * hash(i + 15), mix(0x12383A, a, 0.2f));
		}
		int wall = 0x5A3B30;
		c.poly(wall, 1, 15, 50, 26, 50, 26, 59, 15, 59).poly(mix(b, a, 0.08f), 1, 13, 51, 20.5f, 44, 28, 51).poly(light(wall, 0.7f), 1, 23, 43, 25, 43, 25, 47.6f, 23, 46);
		c.poly(0xFFD66B, 1, 17, 52.4f, 20, 52.4f, 20, 55.4f, 17, 55.4f).glow(18.5f, 54, 6, 0xFFD66B, 0.4f + 0.08f * sin(t * 5)).poly(light(wall, 0.6f), 1, 22, 53, 24.4f, 53, 24.4f, 59, 22, 59);
		for (int i = 0; i < 4; i++) {
			float k = fract(i / 4f + t * 0.16f);
			c.disc(24 + 3 * sin(k * 5 + i) * k + k * 4, 42 - k * 15, 1 + 2 * k, mix(b, a, 0.35f), 0.5f * (1 - k));
		}
		c.each((x, y, o) -> y > 58 + 1.2f * sin(x * 0.3f) ? mix(b, a, 0.10f + 0.12f * noise(x * 0.4f, y * 0.4f, 6)) : o);
		for (int i = 0; i < 46; i++) {
			float depth = 0.4f + 0.6f * hash(i * 6 + 1);
			float y = fract(hash(i * 6 + 2) + t * 0.11f * depth) * 68 - 2;
			float x = Math.floorMod((int) ((hash(i * 6 + 3) * 40 + 3 * sin(t * 0.8f + i) + t * 1.4f) * 10), 400) / 10f;
			c.disc(x, y, 0.4f + 0.75f * depth, b, 0.6f + 0.4f * depth);
		}
		c.folds(0.08f).trim(mix(a, b, 0.7f), 1);
	}

	private static float beat(float u) {
		float x = fract(u) * 40;
		float v = 1.6f * (float) Math.exp(-(x - 9) * (x - 9) / 5) - 2.6f * (float) Math.exp(-(x - 15) * (x - 15) / 0.9f);
		return v + 12 * (float) Math.exp(-(x - 17.6f) * (x - 17.6f) / 0.9f) - 6 * (float) Math.exp(-(x - 20.2f) * (x - 20.2f) / 1) + 2.8f * (float) Math.exp(-(x - 28) * (x - 28) / 8);
	}

	private static void heart(Canvas c, float cx, float cy, float s, int col, float alpha) {
		c.each((x, y, o) -> {
			float u = (x - cx) / s;
			float v = (cy - y) / s + 0.18f;
			float q = u * u + v * v - 1;
			float f = q * q * q - u * u * v * v * v;
			return f < 0 ? mix(o, col, alpha * clamp(-f * 12 + 0.35f)) : o;
		});
	}

	private static void heartbeat(Canvas c, float t, int a, int b) {
		float pulse = (float) Math.pow(Math.max(0, sin(t * 6.2832f * 0.9f)), 6) + 0.55f * (float) Math.pow(Math.max(0, sin(t * 6.2832f * 0.9f - 1.3f)), 8);
		c.each((x, y, o) -> {
			int col = mix(light(a, 0.45f), a, y / H);
			return (int) x % 5 == 0 || (int) y % 5 == 0 ? add(col, b, 0.13f) : col;
		});
		c.glow(20, 21, 18 + 5 * pulse, b, 0.4f + 0.35f * pulse);
		heart(c, 20, 21, 8.4f + 1.3f * pulse, light(b, 0.62f), 1);
		heart(c, 20, 21, 7.2f + 1.3f * pulse, b, 1);
		c.disc(16.4f, 17.6f, 1.5f, 0xFFFFFF, 0.75f);
		float px = 0;
		float py = 48 - beat(0);
		for (float x = 0.5f; x <= 40; x += 0.5f) {
			float y = 48 - beat(x / 40);
			float age = fract(t * 0.45f - x / 40);
			float k = 0.22f + 0.78f * (float) Math.pow(1 - age, 2.2f);
			c.line(px, py, x, y, 2.6f, b, 0.16f * k).line(px, py, x, y, 1, mix(b, 0xFFFFFF, k * 0.5f), k);
			px = x;
			py = y;
		}
		float hx = fract(t * 0.45f) * 40;
		c.glow(hx, 48 - beat(hx / 40), 5, b, 0.8f).disc(hx, 48 - beat(hx / 40), 1.1f, 0xFFFFFF, 1).trim(mix(a, b, 0.55f + 0.45f * pulse), 1);
	}

	private static void equalizer(Canvas c, float t, int a, int b) {
		c.gradient(0x0A0618, mix(0x0A0618, a, 0.35f));
		for (int i = 0; i < 9; i++) {
			float x = 2.4f + i * 4;
			float v = 0.18f + 0.82f * Math.abs(sin(t * (2.1f + 0.6f * hash(i + 3)) + i * 1.3f) * 0.6f + sin(t * 4.3f + i * 2.2f) * 0.4f) * (0.65f + 0.35f * sin(i * 0.35f + 0.2f));
			float peak = 0.18f + 0.82f * Math.abs(sin((t - 0.18f) * (2.1f + 0.6f * hash(i + 3)) + i * 1.3f) * 0.6f + sin((t - 0.18f) * 4.3f + i * 2.2f) * 0.4f) * (0.65f + 0.35f * sin(i * 0.35f + 0.2f));
			int bars = Math.round(v * 14);
			for (int k = 0; k < 14; k++) {
				float y = 43 - k * 2.6f;
				boolean on = k < bars;
				int col = mix(a, b, k / 13f);
				c.poly(on ? col : light(col, 0.18f), 1, x, y, x + 3.1f, y, x + 3.1f, y + 1.8f, x, y + 1.8f);
				if (on && k < 5) {
					c.poly(col, 0.24f * (1 - k / 5f), x, 48 + k * 2.6f, x + 3.1f, 48 + k * 2.6f, x + 3.1f, 49.8f + k * 2.6f, x, 49.8f + k * 2.6f);
				}
			}
			float py = 43 - Math.max(bars, Math.round(peak * 14)) * 2.6f;
			c.line(x, py + 0.4f, x + 3, py + 0.4f, 0.9f, 0xFFFFFF, 0.9f);
		}
		c.line(0, 46.4f, 40, 46.4f, 0.8f, mix(a, b, 0.5f), 0.9f).trim(mix(a, b, 0.5f + 0.5f * sin(t * 3)), 1);
	}

	private static void lavaLamp(Canvas c, float t, int a, int b) {
		float[][] q = new float[8][3];
		for (int i = 0; i < q.length; i++) {
			q[i][0] = 20 + 13 * sin(t * (0.20f + 0.10f * hash(i + 5)) + i * 2.3f);
			q[i][1] = 32 + 32 * sin(t * (0.28f + 0.12f * hash(i + 9)) + i * 1.9f);
			q[i][2] = 4.2f + 3.4f * hash(i + 13);
		}
		c.each((x, y, o) -> {
			float f = 0;
			for (float[] p : q) {
				f += p[2] * p[2] / ((x - p[0]) * (x - p[0]) + (y - p[1]) * (y - p[1]) + 1);
			}
			f += 14 / ((66 - y) * (66 - y) + 6) * 3 + 14 / ((y + 2) * (y + 2) + 6) * 2;
			int back = add(mix(light(a, 0.35f), a, y / H), b, clamp(f * 0.45f) * 0.35f);
			int blob = mix(mix(a, b, 0.72f), mix(b, 0xFFF0B8, 0.6f), clamp((f - 1) * 0.55f));
			return mix(back, light(blob, 0.92f + 0.16f * (1 - y / H)), step(0.86f, 1.06f, f));
		});
		c.folds(0.05f).trim(mix(a, b, 0.35f), 1);
	}

	private static void plasma(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			float v = sin(x * 0.19f + t) + sin(y * 0.13f - t * 1.2f) + sin((x + y) * 0.11f + t * 0.7f) + sin((float) Math.hypot(x - 20 - 10 * sin(t * 0.5f), y - 32 - 16 * cos(t * 0.4f)) * 0.30f - t * 1.6f);
			float k = 0.5f + 0.5f * sin(v * 1.6f);
			int col = mix(mix(a, 0xFF4DB8, 0.5f + 0.5f * sin(v + t * 0.3f)), b, k);
			float band = Math.abs(fract(v * 0.9f) - 0.5f);
			return band < 0.05f ? mix(col, 0xFFFFFF, 0.5f) : light(col, 0.72f + 0.4f * k);
		});
		c.folds(0.06f).trim(mix(a, b, 0.5f + 0.5f * sin(t)), 1);
	}

	private static void gear(Canvas c, float x, float y, float r, int teeth, float turn, int col) {
		int dark = light(col, 0.5f);
		c.each((px, py, o) -> {
			float dd = d(px, py, x, y);
			if (dd > r + 1.6f) {
				return o;
			}
			float ang = (float) Math.atan2(py - y, px - x) - turn;
			float tooth = sin(ang * teeth) > 0 ? r : r * 0.82f;
			if (dd > tooth + 0.8f) {
				return o;
			}
			if (dd > tooth - 0.2f) {
				return dark;
			}
			float spoke = Math.abs(sin(ang * 2)) * dd;
			boolean hole = dd < r * 0.60f && dd > r * 0.24f && spoke > r * 0.14f;
			boolean pin = dd < r * 0.11f;
			return hole ? mix(o, 0x120A06, 0.55f) : pin ? dark : light(col, 0.82f + 0.30f * (y - py) / r + (dd > r * 0.66f && dd < r * 0.72f ? -0.22f : 0));
		});
	}

	private static void clockwork(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> light(a, 0.55f + 0.35f * fbm(x * 0.2f, y * 0.05f, 71) - 0.15f * Math.abs(x - 20) / 20));
		gear(c, 7, 49, 10, 10, -t * 0.6f, light(b, 0.55f));
		gear(c, 35, 12, 9, 9, t * 0.66f, light(b, 0.55f));
		gear(c, 33, 50, 8.4f, 9, t * 0.7f, mix(b, 0xB0603A, 0.7f));
		gear(c, 5, 9, 7, 8, -t * 0.8f, mix(b, 0xB0603A, 0.7f));
		c.disc(20, 28, 13.4f, light(b, 0.5f), 1).disc(20, 28, 12.4f, b, 1).disc(20, 28, 10.6f, 0xFFF4DC, 1);
		for (int i = 0; i < 12; i++) {
			float ang = i * 0.5236f;
			c.line(20 + 8.2f * cos(ang), 28 + 8.2f * sin(ang), 20 + 9.8f * cos(ang), 28 + 9.8f * sin(ang), i % 3 == 0 ? 1.5f : 0.8f, 0x3A2418, 1);
		}
		gear(c, 20, 31.6f, 4.4f, 8, t * 1.4f, light(b, 1.05f));
		float hour = t * 0.12f - 2.3f;
		float minute = t * 0.7f - 0.6f;
		c.line(20, 28, 20 + 5.2f * cos(hour), 28 + 5.2f * sin(hour), 1.7f, 0x3A2418, 1).line(20, 28, 20 + 8.2f * cos(minute), 28 + 8.2f * sin(minute), 1.1f, 0x3A2418, 1);
		float tick = (float) Math.floor(t) * 0.5236f * 0.2f * 5 / 5;
		c.line(20, 28, 20 + 8.8f * cos(tick), 28 + 8.8f * sin(tick), 0.6f, 0xC0303A, 1).disc(20, 28, 1.2f, 0xC0303A, 1);
		float swing = 0.42f * sin(t * 2.4f);
		float px = 20 + 17 * sin(swing);
		float py = 42 + 14 * cos(swing);
		c.line(20, 41, px, py, 1, light(b, 0.7f), 1).disc(px, py, 3.4f, light(b, 0.55f), 1).disc(px, py, 2.6f, light(b, 1.1f), 1).disc(px - 0.8f, py - 0.8f, 0.8f, 0xFFF6DF, 0.9f);
		c.folds(0.06f).trim(b, 1);
	}

	private static void fireflies(Canvas c, float t, int a, int b) {
		c.gradient(mix(0x050B14, a, 0.5f), a).stars(18, 130, 0xDFFFE9, t * 0.8f, 0, 0.35f);
		c.each((x, y, o) -> add(o, b, 0.10f * clamp(fbm(x * 0.06f + t * 0.05f, y * 0.10f, 23) * 2 - 0.8f) * step(24, 50, y)));
		for (int i = 0; i < 30; i++) {
			float x0 = i * 1.4f;
			float h = 6 + 13 * hash(i + 90);
			float sway = sin(t * 0.9f + i * 0.5f) * 1.6f;
			c.line(x0, 65, x0 + sway * 0.4f, 65 - h * 0.55f, 1.3f, light(a, i % 2 == 0 ? 0.35f : 0.55f), 1).line(x0 + sway * 0.4f, 65 - h * 0.55f, x0 + sway + (hash(i) - 0.5f) * 3, 65 - h, 0.8f, light(a, i % 2 == 0 ? 0.35f : 0.55f), 1);
		}
		for (int i = 0; i < 17; i++) {
			float x = 20 + 17 * sin(t * (0.18f + 0.16f * hash(i * 3 + 1)) + i * 2.1f) + 2 * sin(t * 1.3f + i);
			float y = 34 + 25 * sin(t * (0.15f + 0.14f * hash(i * 3 + 2)) + i * 1.3f) + 1.6f * cos(t * 1.7f + i);
			float k = clamp(0.35f + 0.8f * sin(t * (1.2f + hash(i * 3)) + i * 2.7f));
			c.glow(x, y, 5.4f, b, 0.7f * k).disc(x, y, 0.95f, mix(b, 0xFFFFFF, 0.5f), 0.25f + 0.75f * k);
		}
		c.folds(0.08f).trim(mix(a, b, 0.35f), 1);
	}

	private static void blackHole(Canvas c, float t, int a, int b) {
		c.each((x, y, o) -> {
			float dx = x - 20;
			float dy = y - 30;
			float r = (float) Math.hypot(dx, dy);
			float bend = 1 + 26 / (r * r + 14);
			float n = fbm(dx * bend * 0.07f + 5, dy * bend * 0.06f + 3, 41);
			return add(mix(0x04030A, 0x1B1033, n), a, step(0.55f, 0.85f, n) * 0.16f);
		});
		c.stars(34, 780, b, t, 0, 1);
		c.glow(20, 30, 24, a, 0.5f);
		c.each((x, y, o) -> {
			float dx = x - 20;
			float dy = y - 30;
			float r = (float) Math.hypot(dx, dy);
			if (r < 7.2f) {
				return 0x010103;
			}
			float ring = clamp(1 - Math.abs(r - 8.4f) / 1.5f);
			int col = add(o, mix(a, b, ring), ring * 1.1f);
			float halo = clamp(1 - Math.abs(r - 11) / 4) * (0.45f + 0.25f * sin((float) Math.atan2(dy, dx) * 3 - t * 2.4f));
			return add(col, a, halo);
		});
		c.each((x, y, o) -> {
			float dx = x - 20;
			float dy = (y - 30 - dx * 0.16f) * 4.6f;
			float r = (float) Math.hypot(dx, dy);
			if (r < 7.4f || r > 20 || y < 30 + dx * 0.16f && Math.hypot(dx, y - 30) < 7.4f) {
				return o;
			}
			float ang = (float) Math.atan2(dy, dx);
			float swirl = 0.6f + 0.4f * sin(ang * 3 + r * 0.9f - t * 3.4f) * (0.6f + 0.4f * noise(r * 0.8f, ang * 2 - t, 8));
			float k = clamp((r - 7.4f) / 1.6f) * clamp((20 - r) / 9) * swirl * (dx < 0 ? 1.2f : 0.85f);
			return add(o, mix(a, b, clamp(1.4f - (r - 7) / 9)), k * 1.5f);
		});
		c.trim(mix(a, 0x1B1033, 0.4f), 1);
	}

	private static void petals(Canvas c, float t, int a, int b) {
		c.gradient(light(a, 1.25f), mix(a, b, 0.42f)).glow(20, 20, 20, b, 0.35f).disc(20, 20, 9, mix(b, 0xFFFFFF, 0.6f), 1);
		c.each((x, y, o) -> {
			float hill = 53 - 5 * sin(x * 0.10f + 0.4f);
			return y > hill ? light(a, y < hill + 1.2f ? 0.72f : 0.5f) : o;
		});
		int wood = light(a, 0.28f);
		c.line(33, 56, 32, 44, 3, wood, 1).line(32, 44, 28, 34, 2.2f, wood, 1).line(28, 34, 20, 28, 1.4f, wood, 1).line(32, 44, 37, 34, 1.7f, wood, 1).line(28, 34, 30, 26, 1.3f, wood, 1);
		for (int i = 0; i < 26; i++) {
			float ang = i * 2.4f;
			float r = 2.2f * (float) Math.sqrt(i);
			float sway = 0.5f * sin(t * 1.1f + i);
			c.disc(28.5f + r * 1.25f * cos(ang) + sway, 28 + r * 0.8f * sin(ang), 2.6f, i % 3 == 0 ? mix(b, 0xFFFFFF, 0.4f) : i % 3 == 1 ? b : light(b, 0.84f), 1);
		}
		for (int i = 0; i < 24; i++) {
			float speed = 0.07f + 0.06f * hash(i * 7 + 2);
			float k = fract(hash(i * 7 + 1) + t * speed);
			float x = Math.floorMod((int) ((hash(i * 7 + 3) * 44 - k * 16 + 3 * sin(t * 1.2f + i * 1.9f)) * 10), 440) / 10f - 2;
			float y = k * 70 - 3;
			float turn = t * 2 + i * 1.4f;
			float l = 1.7f;
			c.line(x - l * cos(turn), y - l * 0.6f * sin(turn), x + l * cos(turn), y + l * 0.6f * sin(turn), 1.7f, i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? b : light(b, 0.86f), 0.95f);
		}
		c.folds(0.08f).trim(mix(a, b, 0.7f), 1);
	}
}
