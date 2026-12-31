package de.voidvisuals.client.cosmetics;

import static de.voidvisuals.client.cosmetics.Paint.clamp;
import static de.voidvisuals.client.cosmetics.Paint.cos;
import static de.voidvisuals.client.cosmetics.Paint.fract;
import static de.voidvisuals.client.cosmetics.Paint.hash;
import static de.voidvisuals.client.cosmetics.Paint.mix;
import static de.voidvisuals.client.cosmetics.Paint.sin;

/** Special parts of the auras that came with version 2.2. Origin: middle of the body, y 24 = ground. */
final class AuraParts {
	private AuraParts() {
	}

	/** True when this kind of aura has parts of its own here. */
	static boolean draw(Sprites s, String kind, Options o, float t, float size, int c1, int c2, float power, float amount) {
		float p = Math.min(1.3f, power);
		switch (kind) {
			case "sakura" -> blossoms(s, o, t, size, c1, c2, p);
			case "nature" -> leaves(s, o, t, size, c1, c2, p);
			case "water" -> {
				ribbon(s, o, c1, c2, t, 0, 12.5f * size, 9, 4.2f, 1.9f, 1.5f, 0.75f * p);
				ribbon(s, o, c1, c2, -t, 3.1416f, 11.5f * size, 14, 3.4f, 1.9f, 1.2f, 0.65f * p);
			}
			case "holy" -> light(s, o, t, size, c1, c2, p);
			case "blood" -> moon(s, o, t, size, c1, c2, p);
			case "music" -> bars(s, o, t, size, c1, c2, p);
			case "wind" -> {
				int n = Math.max(3, Math.round(6 * Math.min(1.2f, amount)));
				for (int i = 0; i < n; i++) {
					float k = fract(t * 0.22f + i / (float) n);
					float r = (10 + 3 * hash(i + 4)) * size;
					ribbon(s, o, c1, c2, t * (1.8f + 0.5f * hash(i)), i * 1.1f, r, 23 - 32 * k, 1.2f, 1, 0.75f, 0.85f * p * clamp(k * 5) * clamp((1 - k) * 4));
				}
			}
			case "cyber" -> scan(s, o, t, size, c1, c2, p);
			case "toxic" -> puddle(s, o, t, size, c1, c2, p);
			case "planets" -> planets(s, o, t, size, c1, c2, p);
			default -> {
				return false;
			}
		}
		return true;
	}

	/** Comet like band around the body. waves and height bend it up and down. */
	private static void ribbon(Sprites s, Options o, int c1, int c2, float turn, float start, float r, float y, float height, float waves, float width, float a) {
		int n = 22;
		float px = 0;
		float py = 0;
		float pz = 0;
		for (int i = 0; i <= n; i++) {
			float k = i / (float) n;
			float ang = start + turn * 1.3f + k * 4.6f;
			float x = cos(ang) * r;
			float z = sin(ang) * r;
			float h = y + height * sin(ang * waves + turn);
			if (i > 0) {
				s.line(px, py, pz, x, h, z, width * (0.25f + 0.75f * k), Sprites.BAND, o.between(c1, c2, k, turn), a * k * k);
				s.line(px, py, pz, x, h, z, width * 0.35f * k, Sprites.BAND, mix(c2, 0xFFFFFF, 0.6f), a * k * k);
			}
			px = x;
			py = h;
			pz = z;
		}
		s.add(px, py, pz, width * 2.1f, 0, Sprites.GLOW, c2, a);
	}

	private static void blossoms(Sprites s, Options o, float t, float size, int c1, int c2, float p) {
		for (int i = 0; i < 10; i++) {
			float ang = i * 0.6283f + t * 0.25f;
			float r = (12.5f + 1.5f * sin(t * 0.9f + i * 1.9f)) * size;
			float open = 0.75f + 0.25f * sin(t * 1.4f + i * 2.3f);
			int c = o.between(c1, c2, i % 2 == 0 ? 0.25f : 0.8f, t);
			s.flat(cos(ang) * r, 23.2f - 0.02f * i, sin(ang) * r, 2.4f * open * size, t * 0.6f + i, -40 - Sprites.BLOSSOM, c, 0.95f * p);
			s.add(cos(ang) * r, 22.5f, sin(ang) * r, 2.6f, 0, Sprites.GLOW, c, 0.35f * p);
		}
		for (int i = 0; i < 3; i++) {
			float ang = i * 2.0944f - t * 0.8f;
			s.add(cos(ang) * 11.5f * size, 6 + 3 * sin(t + i * 2), sin(ang) * 11.5f * size, 1.7f, t + i, Sprites.BLOSSOM, o.between(c1, c2, 0.5f, t), p);
		}
	}

	private static void leaves(Sprites s, Options o, float t, float size, int c1, int c2, float p) {
		int n = 16;
		for (int i = 0; i < n; i++) {
			float ang = i * 6.2831855f / n;
			float grow = 0.72f + 0.28f * sin(t * 0.9f + i * 1.7f);
			float r = 10.5f * size + (i % 2) * 1.4f;
			float x = cos(ang) * r;
			float z = sin(ang) * r;
			float h = (4.2f + 2.6f * hash(i + 3)) * grow;
			float sway = 0.9f * sin(t * 1.3f + i);
			int c = o.between(c1, c2, 0.15f + 0.7f * hash(i + 8), t);
			s.line(x, 24, z, x * 1.05f + sway, 24 - h, z * 1.05f, 0.28f, Sprites.BAND, mix(c, 0x1E3A1E, 0.35f), 0.95f * p);
			s.add(x * 1.05f + sway - 0.7f, 24 - h, z * 1.05f, 1.35f * grow, -0.2f, Sprites.LEAF, c, p);
			s.add(x * 1.03f + sway + 0.6f, 24 - h * 0.6f, z * 1.03f, 1.05f * grow, -1.5f, Sprites.LEAF, mix(c, c2, 0.4f), p);
		}
	}

	private static void light(Sprites s, Options o, float t, float size, int c1, int c2, float p) {
		for (int i = 0; i < 9; i++) {
			float ang = i * 0.698f + t * 0.18f;
			float k = 0.5f + 0.5f * sin(t * 1.1f + i * 2.4f);
			float r = (11 + 2 * (i % 2)) * size;
			s.line(cos(ang) * r, 24.5f, sin(ang) * r, cos(ang) * r, 24 - 20 - 13 * k, sin(ang) * r, 1.5f, Sprites.BEAM, o.between(c1, c2, k, t), (0.18f + 0.4f * k) * p);
		}
		float y = -12.5f + 0.6f * sin(t * 1.5f);
		s.flat(0, y, 0, 6 * size, 0, -2, mix(c2, 0xFFFFFF, 0.3f), 0.95f * p);
		s.flat(0, y + 0.05f, 0, 5.4f * size, 0, -2, c1, 0.8f * p);
		s.add(0, y, 0, 8, 0, Sprites.GLOW, c1, 0.3f * p);
	}

	private static void moon(Sprites s, Options o, float t, float size, int c1, int c2, float p) {
		float x = 9 * cos(t * 0.35f) * size;
		float z = 9 * sin(t * 0.35f) * size;
		float y = -15 + 0.8f * sin(t * 0.9f);
		s.add(x, y, z, 9, 0, Sprites.GLOW, c1, 0.6f * p);
		s.add(x, y, z, 3.6f, 0, Sprites.DOT, c1, p);
		s.add(x, y, z, 3.6f, 0.5f + 0.1f * sin(t), Sprites.MOON, c2, p);
		for (int i = 0; i < 8; i++) {
			float k = fract(t * 0.35f + hash(i) * 3);
			float ang = i * 0.7854f + t * 0.12f;
			float r = 12.5f * size;
			// drops that rise from the ground circle
			s.add(cos(ang) * r, 24 - 15 * k, sin(ang) * r, 1.1f * (1.2f - k), 3.1416f, Sprites.DROP, o.between(c1, c2, k, t), clamp(k * 6) * (1 - k) * p);
		}
	}

	private static void bars(Sprites s, Options o, float t, float size, int c1, int c2, float p) {
		int n = 28;
		float r = 12.5f * size;
		for (int i = 0; i < n; i++) {
			float a0 = i * 6.2831855f / n;
			float a1 = a0 + 0.17f;
			float beat = Math.abs(sin(t * 3.1f + i * 0.9f) * 0.5f + sin(t * 5.3f + i * 2.3f) * 0.3f + sin(t * 1.7f + i) * 0.2f);
			float top = 23.8f - 1.4f - 9.5f * beat;
			int c = o.between(c1, c2, 0.5f + 0.5f * sin(a0 * 2 + t), t);
			s.wall(cos(a0) * r, sin(a0) * r, cos(a1) * r, sin(a1) * r, 23.8f, top, c, p);
			s.line(cos(a0) * r, top, sin(a0) * r, cos(a1) * r, top, sin(a1) * r, 0.22f, Sprites.BAND, mix(c, 0xFFFFFF, 0.4f), p);
		}
	}

	private static void scan(Sprites s, Options o, float t, float size, int c1, int c2, float p) {
		float r = 12 * size;
		for (int ring = 0; ring < 2; ring++) {
			float k = 0.5f + 0.5f * sin(t * 1.1f + ring * 3.1416f);
			float y = 23 - 31 * k;
			int c = ring == 0 ? c1 : c2;
			for (int i = 0; i < 6; i++) {
				float a0 = i * 1.0472f + t * 0.3f * (ring == 0 ? 1 : -1);
				float a1 = a0 + 1.0472f;
				s.line(cos(a0) * r, y, sin(a0) * r, cos(a1) * r, y, sin(a1) * r, 0.3f, Sprites.BAND, mix(c, 0xFFFFFF, 0.35f), p);
				s.wall(cos(a0) * r, sin(a0) * r, cos(a1) * r, sin(a1) * r, y, y + (cos(t * 1.1f + ring * 3.1416f) > 0 ? 5 : -5), c, 0.42f * p);
				s.add(cos(a0) * r, y, sin(a0) * r, 0.7f, 0, Sprites.SQUARE, c2, p);
			}
		}
		for (int i = 0; i < 7; i++) {
			float ang = i * 0.8976f - t * 0.4f;
			float blink = sin(t * 2.2f + i * 1.9f);
			s.add(cos(ang) * 14.5f * size, 12 + 9 * sin(i * 2.1f), sin(ang) * 14.5f * size, 1.8f, 0, Sprites.HEXAGON, o.between(c1, c2, hash(i), t), clamp(0.45f + 0.6f * blink) * p);
		}
	}

	private static void puddle(Sprites s, Options o, float t, float size, int c1, int c2, float p) {
		for (int i = 0; i < 6; i++) {
			float ang = i * 1.0472f + 0.3f * sin(t * 0.4f + i);
			float r = 7.5f * size;
			s.flat(cos(ang) * r, 23.5f - 0.03f * i, sin(ang) * r, (6 + 1.2f * sin(t * 1.2f + i * 2)) * size, i, -1, mix(c1, 0x000000, 0.2f), 0.55f * p);
		}
		for (int i = 0; i < 9; i++) {
			float k = fract(t * (0.35f + 0.2f * hash(i)) + hash(i + 20));
			float ang = hash(i * 3 + (int) (t * (0.35f + 0.2f * hash(i)) + hash(i + 20)) * 17) * 6.283f;
			float r = (3 + 9 * hash(i + 40)) * size;
			boolean pop = k > 0.82f;
			float rad = pop ? 1.6f + (k - 0.82f) * 9 : 1.6f * clamp(k * 2.2f);
			s.add(cos(ang) * r, 23.4f - Math.min(k, 0.82f) * 3, sin(ang) * r, rad, 0, pop ? Sprites.RING : Sprites.BUBBLE, o.between(c1, c2, 0.7f, t), (pop ? (1 - k) * 5.5f : 1) * p);
		}
	}

	private static void planets(Sprites s, Options o, float t, float size, int c1, int c2, float p) {
		int[] own = {0, 0x7DD3FC, 0xFCA56B, 0};
		for (int i = 0; i < 4; i++) {
			float r = (9.5f + 2.3f * i) * size;
			float tilt = i % 2 == 0 ? 0.24f : -0.20f;
			float y = 7 + 2.4f * i;
			float px = r;
			float pz = 0;
			for (int k = 1; k <= 26; k++) {
				float ang = k * 0.24166f;
				float x = cos(ang) * r;
				float z = sin(ang) * r;
				s.line(px, y + px * tilt, pz, x, y + x * tilt, z, 0.13f, Sprites.BAND, o.between(c1, c2, i / 3f, t), 0.45f * p);
				px = x;
				pz = z;
			}
			float ang = t * (1.25f - 0.25f * i) * (i % 2 == 0 ? 1 : -1) + i * 2;
			float x = cos(ang) * r;
			float z = sin(ang) * r;
			int c = own[i] == 0 || o.i(Opt.MODE) != 0 ? o.between(c1, c2, i / 3f, t) : own[i];
			float big = 1.5f + 0.45f * ((i * 2 + 1) % 4);
			s.add(x, y + x * tilt, z, big * 2, 0, Sprites.GLOW, c, 0.5f * p);
			s.add(x, y + x * tilt, z, i == 3 ? big * 1.5f : big * 0.8f, 0, i == 3 ? Sprites.PLANET : Sprites.DOT, c, p);
			s.add(x - big * 0.22f, y + x * tilt - big * 0.25f, z, big * 0.42f, 0, Sprites.GLOW, 0xFFFFFF, 0.8f * p);
		}
	}
}
