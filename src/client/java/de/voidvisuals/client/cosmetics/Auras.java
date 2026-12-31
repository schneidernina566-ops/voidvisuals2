package de.voidvisuals.client.cosmetics;

import static de.voidvisuals.client.cosmetics.Paint.clamp;
import static de.voidvisuals.client.cosmetics.Paint.cos;
import static de.voidvisuals.client.cosmetics.Paint.fract;
import static de.voidvisuals.client.cosmetics.Paint.hash;
import static de.voidvisuals.client.cosmetics.Paint.mix;
import static de.voidvisuals.client.cosmetics.Paint.sin;

import java.util.List;
import org.joml.Vector3f;

/** Auras, trails and the small effects that belong to single items. Nothing is stored: every particle follows from the time. */
final class Auras {
	/** circle: picture on the ground (-3 none). style: default animation. kind: special parts of this aura. */
	record Def(String id, String name, int c1, int c2, int[] cells, int circle, int style, String kind) {
		/** All colors of the rainbow as long as the colors were not changed. */
		boolean colorful() {
			return id.equals("rainbow") || id.equals("confetti");
		}
	}

	static final List<Def> AURAS = List.of(
		new Def("purple", "Purple Aura", 0x8B35FF, 0xE9B8FF, new int[] {Sprites.EMBER, Sprites.SPARKLE}, 0, 0, "purple"),
		new Def("void", "Void Aura", 0x5B21B6, 0xC026FF, new int[] {Sprites.SMOKE, Sprites.EMBER, Sprites.RUNE}, 1, 2, "void"),
		new Def("galaxy", "Galaxy Aura", 0x7C3AED, 0xFF8AE2, new int[] {Sprites.SPARKLE, Sprites.EMBER, Sprites.STAR}, 1, 1, "galaxy"),
		new Def("fire", "Fire Aura", 0xFF5A1E, 0xFFD34D, new int[] {Sprites.FLAME, Sprites.EMBER}, -1, 3, "fire"),
		new Def("ice", "Ice Aura", 0x6CC8FF, 0xE4F8FF, new int[] {Sprites.SNOW, Sprites.SHARD}, 2, 0, "ice"),
		new Def("lightning", "Lightning Aura", 0xA78BFA, 0xF5F0FF, new int[] {Sprites.EMBER, Sprites.SPARKLE}, 0, 4, "lightning"),
		new Def("crystal", "Crystal Aura", 0xB07BFF, 0xF1E4FF, new int[] {Sprites.SHARD, Sprites.SPARKLE}, 2, 1, "crystal"),
		new Def("star", "Star Aura", 0xFFD86B, 0xFFF6D0, new int[] {Sprites.STAR, Sprites.SPARKLE}, 3, 2, "star"),
		new Def("shadow", "Shadow Aura", 0x1E1030, 0x6D28D9, new int[] {Sprites.SMOKE, Sprites.SMOKE, Sprites.EMBER}, 1, 3, "shadow"),
		new Def("rainbow", "Rainbow Aura", 0xFF5CA8, 0x5CC8FF, new int[] {Sprites.EMBER, Sprites.SPARKLE, Sprites.STAR}, 3, 2, "rainbow"),
		new Def("sakura", "Sakura Aura", 0xFF9AC6, 0xFFE3F0, new int[] {Sprites.PETAL, Sprites.PETAL, Sprites.BLOSSOM}, 4, 0, "sakura"),
		new Def("nature", "Nature Aura", 0x4CAF50, 0xD6F58A, new int[] {Sprites.LEAF, Sprites.EMBER}, 4, 2, "nature"),
		new Def("water", "Water Aura", 0x2F8FE0, 0xBFF3FF, new int[] {Sprites.BUBBLE, Sprites.DROP}, 5, 3, "water"),
		new Def("holy", "Holy Aura", 0xFFD86B, 0xFFF8DC, new int[] {Sprites.FEATHER, Sprites.SPARKLE, Sprites.EMBER}, 7, 0, "holy"),
		new Def("blood_moon", "Blood Moon Aura", 0xB3122E, 0xFF7A6B, new int[] {Sprites.EMBER, Sprites.SMOKE}, 0, 3, "blood"),
		new Def("music", "Music Aura", 0xC04DFF, 0x4DE8FF, new int[] {Sprites.NOTE, Sprites.NOTE, Sprites.SPARKLE}, -1, 0, "music"),
		new Def("wind", "Wind Aura", 0x9FE8D8, 0xF4FFFC, new int[] {Sprites.FEATHER, Sprites.LEAF, Sprites.SPARKLE}, 1, 2, "wind"),
		new Def("cyber", "Cyber Aura", 0x22D3EE, 0xF04DFF, new int[] {Sprites.SQUARE, Sprites.EMBER}, 6, 3, "cyber"),
		new Def("toxic", "Toxic Aura", 0x59C22E, 0xD9FF5C, new int[] {Sprites.BUBBLE, Sprites.BUBBLE, Sprites.SMOKE}, -1, 3, "toxic"),
		new Def("planets", "Planet Aura", 0x7C5CFF, 0xFFD27A, new int[] {Sprites.SPARKLE, Sprites.STAR, Sprites.EMBER}, 3, 0, "planets"));

	/** Trails: kind up, fall, float, still or spark. cells are also the names of the particles in the world. */
	static final List<Def> TRAILS = List.of(
		new Def("star", "Star Trail", 0xFFD86B, 0xFFF1B8, new int[] {Sprites.STAR, Sprites.SPARKLE}, -3, 0, "float"),
		new Def("heart", "Heart Trail", 0xFF6FB5, 0xFFC2DF, new int[] {Sprites.HEART}, -3, 0, "up"),
		new Def("flame", "Flame Trail", 0xFF5A1E, 0xFFD34D, new int[] {Sprites.FLAME, Sprites.EMBER}, -3, 0, "up"),
		new Def("snow", "Snow Trail", 0xCFEFFF, 0xFFFFFF, new int[] {Sprites.SNOW}, -3, 0, "fall"),
		new Def("petal", "Petal Trail", 0xF9A8D4, 0xE9D5FF, new int[] {Sprites.PETAL}, -3, 0, "fall"),
		new Def("rainbow", "Rainbow Trail", 0xFF5CA8, 0x5CC8FF, new int[] {Sprites.EMBER, Sprites.SPARKLE}, -3, 0, "float"),
		new Def("void", "Void Trail", 0x4C1D95, 0xC026FF, new int[] {Sprites.SMOKE, Sprites.EMBER}, -3, 0, "up"),
		new Def("electric", "Electric Trail", 0x8B8BFF, 0xF0ECFF, new int[] {Sprites.BOLT, Sprites.SPARKLE}, -3, 0, "spark"),
		new Def("notes", "Music Trail", 0xC084FC, 0x67E8F9, new int[] {Sprites.NOTE}, -3, 0, "up"),
		new Def("crystal", "Crystal Trail", 0xB07BFF, 0xF1E4FF, new int[] {Sprites.SHARD, Sprites.SPARKLE}, -3, 0, "fall"),
		new Def("bubble", "Bubble Trail", 0x7DD3FC, 0xE0F7FF, new int[] {Sprites.BUBBLE}, -3, 0, "up"),
		new Def("leaf", "Autumn Trail", 0xE0702A, 0xF7C948, new int[] {Sprites.LEAF}, -3, 0, "fall"),
		new Def("feather", "Feather Trail", 0xF4EEFF, 0xC4B5FD, new int[] {Sprites.FEATHER}, -3, 0, "fall"),
		new Def("pixel", "Pixel Trail", 0x8B35FF, 0x5CE0F0, new int[] {Sprites.SQUARE}, -3, 0, "float"),
		new Def("moon", "Moon Trail", 0xFFF1B8, 0xA5B4FC, new int[] {Sprites.MOON, Sprites.SPARKLE}, -3, 0, "float"),
		new Def("comet", "Comet Trail", 0x60A5FA, 0xF0F9FF, new int[] {Sprites.COMET, Sprites.EMBER}, -3, 0, "still"),
		new Def("rune", "Rune Trail", 0xA855F7, 0xF0ABFC, new int[] {Sprites.RUNE, Sprites.EMBER}, -3, 0, "up"),
		new Def("smoke", "Smoke Trail", 0x6B6480, 0xC9C2DE, new int[] {Sprites.SMOKE}, -3, 0, "up"),
		new Def("butterfly", "Butterfly Trail", 0xF472B6, 0x7DD3FC, new int[] {Sprites.BUTTERFLY}, -3, 0, "up"),
		new Def("coin", "Gold Trail", 0xF3B52C, 0xFFE9A0, new int[] {Sprites.COIN, Sprites.SPARKLE}, -3, 0, "spark"),
		new Def("clover", "Lucky Trail", 0x3FAE4A, 0xB6F08A, new int[] {Sprites.CLOVER}, -3, 0, "fall"),
		new Def("confetti", "Confetti Trail", 0xFF5CA8, 0x5CC8FF, new int[] {Sprites.SQUARE, Sprites.DOT, Sprites.STAR}, -3, 0, "spark"),
		new Def("paw", "Paw Trail", 0xF9A8D4, 0xC4A1FF, new int[] {Sprites.PAW}, -3, 0, "still"),
		new Def("galaxy", "Galaxy Trail", 0x7C3AED, 0xFF8AE2, new int[] {Sprites.SPARKLE, Sprites.EMBER, Sprites.PLANET, Sprites.STAR}, -3, 0, "float"),
		new Def("toxic", "Toxic Trail", 0x59C22E, 0xD9FF5C, new int[] {Sprites.BUBBLE, Sprites.SMOKE}, -3, 0, "up"));

	private Auras() {
	}

	// ----- effects of items --------------------------------------------------------------------------

	/** Particles of one model. The origin is the place where the item is worn, lag = how far the air is behind. */
	static void item(Sprites s, ModelData m, Options o, float time, Vector3f lag, float amount) {
		int mode = o.i(Opt.MODE);
		float t = time * o.f(Opt.SPEED);
		int c1 = o.c1(t);
		int c2 = o.c2(t);
		float k = o.f(Opt.FX);
		for (int e = 0; e < m.effects.length; e++) {
			ModelData.Effect f = m.effects[e];
			for (int side = 0; side < (f.both() ? 2 : 1); side++) {
				float flip = side == 0 ? 1 : -1;
				if (f.type().equals("glow")) {
					int c = mode == 0 ? f.colors()[0] : mix(f.colors()[0], c1, o.f(Opt.TINT));
					float pulse = 0.82f + 0.18f * sin(t * 1.7f + e);
					s.add(f.at()[0] * flip, -f.at()[1], f.at()[2], f.r() * pulse, 0, Sprites.GLOW, c, f.a() * pulse * Math.min(1.4f, k));
					continue;
				}
				int n = Math.round(f.n() * amount * k * (f.both() ? 0.5f : 1));
				for (int i = 0; i < n; i++) {
					one(s, f, i + side * 50 + e * 100, flip, t, mode == 0 ? -1 : c1, c2, o, lag);
				}
			}
		}
	}

	private static void one(Sprites s, ModelData.Effect f, int i, float flip, float t, int c1, int c2, Options o, Vector3f lag) {
		String type = f.type();
		float speed = switch (type) {
			case "sparkle" -> 0.55f;
			case "bolt" -> 2.2f;
			case "ember" -> 0.42f;
			case "steam" -> 0.6f;
			case "note", "heart", "bubble" -> 0.33f;
			default -> 0.27f;
		} * (0.75f + 0.5f * hash(i * 13 + 1));
		float p = t * speed + hash(i * 13 + 2);
		int turn = (int) Math.floor(p);
		float life = p - turn;
		int r = i * 131 + turn * 7919;
		int col = f.colors()[(int) (hash(r + 9) * f.colors().length) % f.colors().length];
		if (c1 >= 0) {
			col = mix(col, o.between(c1, c2, hash(r + 9), t), o.f(Opt.TINT));
		}
		float[] b = f.box();
		float x = (b[0] + (b[3] - b[0]) * hash(r + 3)) * flip;
		float y = -(b[1] + (b[4] - b[1]) * hash(r + 4));
		float z = b[2] + (b[5] - b[2]) * hash(r + 5);
		float fade = clamp(life * 5) * clamp((1 - life) * 3);
		float size = 0.75f + 0.5f * hash(r + 6);
		float wave = sin(life * 6 + hash(r + 7) * 6.28f);
		// what floats in the air stays behind a moving player
		float back = life * 9;
		x += lag.x * back;
		y += lag.y * back;
		z += lag.z * back;
		switch (type) {
			case "ember" -> s.add(x + wave * 0.6f, y - life * 5, z, 0.55f * size * (1 - life * 0.5f), 0, Sprites.EMBER, col, fade);
			case "petal", "leaf", "feather", "snow" -> s.add(x + wave * 1.4f, y + life * 9, z + 0.8f * sin(life * 5 + i), (type.equals("feather") ? 1.25f : 0.8f) * size, life * 3 * (i % 2 == 0 ? 1 : -1) + wave * 0.5f, Sprites.cell(type), col, fade * 0.95f);
			case "note", "heart", "bubble" -> s.add(x + wave * 1.1f, y - life * 7, z, 1.15f * size * clamp(life * 4), wave * 0.25f, Sprites.cell(type), col, fade);
			case "smoke" -> s.add(x + wave * 0.8f, y - life * 5, z + life * 1.5f, (1.6f + 2.4f * life) * size, life * 1.2f + i, i % 3 == 0 ? Sprites.SMOKE : i % 3 == 1 ? 24 : 25, col, fade * 0.55f);
			case "steam" -> s.add(x + wave * 0.6f, y - life * 9, z, (0.7f + 2.2f * life) * size, life + i, Sprites.STEAM, col, fade * 0.5f);
			case "star" -> s.add(x + wave * 0.8f, y - life * 2, z, 0.95f * size * sin(life * 3.1416f), t * 0.8f + i, Sprites.STAR, col, fade);
			case "bolt" -> {
				if (life < 0.4f) {
					float a = hash(r + 3) * 6.283f;
					float l = f.r() * (0.6f + 0.6f * hash(r + 4));
					float bx = f.at()[0] * flip;
					float by = -f.at()[1];
					float e = hash(r + 5) * 2.6f - 1.3f;
					s.line(bx + cos(a) * l * 0.25f, by + e, f.at()[2], bx + cos(a) * l, by + sin(a) * l, f.at()[2] + hash(r + 6) * 2, 1.5f, i % 3 == 0 ? 12 : 19 + i % 3, col, (0.4f - life) * 2.5f);
				}
			}
			default -> {
				float k = sin(life * 3.1416f);
				s.add(x, y, z, 1.15f * size * k, t * 0.5f + i, Sprites.SPARKLE, col, k);
			}
		}
	}

	/** Particles along the lower edge of a cape. */
	static void cape(Sprites s, Cosmetic c, Options o, Motion.Pose pose, float amount) {
		String type = c.cape != null ? c.cape.fx() : "sparkle";
		float t = pose.time * o.f(Opt.SPEED);
		int c1 = o.c1(t);
		int c2 = o.c2(t);
		int n = Math.round(9 * amount * o.f(Opt.FX));
		int cell = Sprites.cell(type);
		for (int i = 0; i < n; i++) {
			float p = t * (0.35f + 0.25f * hash(i * 7)) + hash(i * 7 + 1);
			int turn = (int) Math.floor(p);
			float life = p - turn;
			int r = i * 57 + turn * 911;
			// start somewhere on the hem, move away from the body
			float u = hash(r) * (pose.cols - 1.001f);
			int row = Math.min(pose.rows - 1, (int) ((0.45f + 0.55f * hash(r + 1)) * pose.rows));
			int a = (row * pose.cols + (int) u) * 3;
			int b = a + 3;
			float f = u - (int) u;
			float x = pose.cape[a] + (pose.cape[b] - pose.cape[a]) * f;
			float y = pose.cape[a + 1] + (pose.cape[b + 1] - pose.cape[a + 1]) * f;
			float z = pose.cape[a + 2] + (pose.cape[b + 2] - pose.cape[a + 2]) * f;
			Vector3f lag = pose.body[3];
			float fade = clamp(life * 5) * clamp((1 - life) * 2.5f);
			boolean dark = type.equals("smoke");
			float size = (type.equals("ember") || type.equals("square") ? 0.55f : dark ? 2.2f : type.equals("bolt") ? 1.9f : 0.95f) * (0.7f + 0.6f * hash(r + 2));
			s.add(x + lag.x * life * 11 + sin(life * 5 + i) * 0.7f, y - life * (type.equals("shard") ? -4 : 3) + lag.y * life * 8, z + 0.8f + life * 1.8f + lag.z * life * 11, size * (dark ? 0.7f + life : 1 - life * 0.4f), type.equals("bolt") ? hash(r + 3) * 6 : life * 2 + i, cell, o.between(c1, c2, 0.35f + 0.65f * hash(r + 4), t), fade * (dark ? 0.45f : 0.95f));
		}
	}

	// ----- auras -------------------------------------------------------------------------------------

	private static int color(Def d, Options o, int c1, int c2, float at, float t) {
		return d.kind().equals("rainbow") && o.i(Opt.MODE) == 0 || o.i(Opt.MODE) == 3 ? Paint.rainbow(at + t * 0.12f) : o.between(c1, c2, at, t);
	}

	/** Origin: middle of the body, y 24 = ground. */
	static void aura(Sprites s, Def d, Options o, float time, Vector3f lag, float amount) {
		float t = time * o.f(Opt.SPEED);
		int c1 = o.c1(t);
		int c2 = o.c2(t);
		float size = o.f(Opt.SIZE);
		float power = o.f(Opt.INTENSITY);
		s.alpha = o.f(Opt.OPACITY);
		int style = o.i(Opt.STYLE);
		String kind = d.kind();
		boolean dark = kind.equals("shadow");
		float breath = 0.85f + 0.15f * sin(t * 1.6f);
		// light behind and below the player
		s.add(0, 10, 0, 17 * size * breath, 0, Sprites.GLOW, dark ? c2 : c1, 0.26f * Math.min(1.5f, power));
		s.flat(0, 23.7f, 0, 15 * size, 0, -1, dark ? c2 : c1, 0.65f * Math.min(1.4f, power));
		if (o.on(Opt.GROUND) && d.circle() > -3) {
			float r = 14.5f * size;
			int g = color(d, o, c1, c2, 0.6f, t);
			if (d.circle() >= 0) {
				s.flat(0, 23.6f, 0, r, t * 0.5f, d.circle(), g, 0.95f * Math.min(1, power));
				if (d.circle() == 0) {
					s.flat(0, 23.45f, 0, r * 0.62f, -t * 0.9f, 0, mix(g, 0xFFFFFF, 0.4f), 0.6f * Math.min(1, power));
				} else if (d.circle() == 1) {
					s.flat(0, 23.45f, 0, r * 0.7f, t * 1.1f, 1, mix(g, 0xFFFFFF, 0.3f), 0.5f * Math.min(1, power));
				}
			}
			for (int i = 0; i < 2; i++) {
				float k = fract(t * 0.32f + i * 0.5f);
				s.flat(0, 23.3f, 0, r * (0.35f + 0.85f * k), 0, -2, g, (1 - k) * 0.6f * Math.min(1, power));
			}
		}
		if (style == 4 || kind.equals("lightning")) {
			pulse(s, d, o, t, size, c1, c2, power * (style == 4 ? 1 : 0.6f));
		}
		if (kind.equals("fire")) {
			flames(s, t, size, c1, c2, power, amount);
		} else if (kind.equals("lightning")) {
			bolts(s, t, size, c1, c2, power, amount);
		} else if (kind.equals("crystal") || kind.equals("ice")) {
			crystals(s, t, size, c1, c2, power);
		} else if (kind.equals("galaxy")) {
			arms(s, t, size, c1, c2, power);
		} else {
			AuraParts.draw(s, kind, o, t, size, c1, c2, power, amount);
		}
		int n = Math.round((dark ? 26 : 34) * amount * o.f(Opt.DENSITY));
		for (int i = 0; i < n; i++) {
			float h1 = hash(i * 17 + 3);
			float h2 = hash(i * 17 + 4);
			float h3 = hash(i * 17 + 5);
			int cell = d.cells()[i % d.cells().length];
			if (cell == Sprites.RUNE) {
				cell += i / 3 % 4;
			}
			float x;
			float y;
			float z;
			float a = 1;
			float p;
			switch (style) {
				case 1 -> {
					// three tilted orbits
					int ring = i % 3;
					float ang = i * 6.2831855f / Math.max(1, n) * 3 + t * (ring == 1 ? -1.1f : 0.9f + 0.3f * ring);
					float r = (12.5f + 1.5f * ring) * size;
					float tilt = ring == 0 ? 0.42f : ring == 1 ? -0.5f : 0.05f;
					x = cos(ang) * r;
					z = sin(ang) * r;
					y = 9 + ring * 3 - 3 + x * tilt + sin(t * 1.3f + ring * 2) * 1.2f;
					p = h1;
					a = 0.55f + 0.45f * sin(ang * 2 + t);
				}
				case 2 -> {
					// two spirals that wind upwards
					float k = fract(h1 + t * 0.16f);
					float ang = k * 9.5f + (i % 2) * 3.1416f + t * 0.8f;
					float r = (12.5f - 3.5f * k + h2) * size;
					x = cos(ang) * r;
					z = sin(ang) * r;
					y = 24 - k * 34;
					p = k;
					a = clamp(k * 6) * clamp((1 - k) * 4);
				}
				case 3 -> {
					float k = fract(h1 + t * (0.26f + 0.18f * h2));
					float ang = h3 * 6.2831855f;
					float r = (5.5f + 7.5f * h2) * size;
					x = cos(ang) * r + sin(k * 6 + i) * 0.9f;
					z = sin(ang) * r + cos(k * 5 + i) * 0.9f;
					y = 24 - k * (kind.equals("shadow") ? 24 : 32);
					p = k;
					a = clamp(k * 6) * clamp((1 - k) * 2.2f);
				}
				case 4 -> {
					float k = fract(h1 * 0.25f + t * 0.45f);
					float ang = h2 * 6.2831855f;
					float r = (4 + 15 * k) * size;
					x = cos(ang) * r;
					z = sin(ang) * r;
					y = 22 - 22 * h3 - 2 * k;
					p = k;
					a = clamp(k * 6) * clamp((1 - k) * 2.5f);
				}
				default -> {
					float k = fract(h1 + t * (0.15f + 0.12f * h2));
					float ang = h3 * 6.2831855f + t * 0.35f * (i % 2 == 0 ? 1 : -1);
					float r = (9.5f + 5 * h2) * size;
					boolean falls = kind.equals("ice") || kind.equals("sakura") || kind.equals("holy");
					x = cos(ang) * r;
					z = sin(ang) * r;
					y = falls ? -12 + k * 35 : 23 - k * 33;
					p = k;
					a = clamp(k * 5) * clamp((1 - k) * 4);
				}
			}
			float drag = 5 * (0.4f + h2);
			x += lag.x * drag;
			y += lag.y * drag;
			z += lag.z * drag;
			boolean smoke = cell == Sprites.SMOKE;
			boolean upright = cell == Sprites.FLAME || cell == Sprites.NOTE || cell == Sprites.DROP || cell == Sprites.SQUARE || cell >= Sprites.RUNE && cell < Sprites.RUNE + 4;
			float big = switch (cell) {
				case Sprites.SMOKE -> 3.6f + 2 * p;
				case Sprites.FLAME -> 1.7f * (1.2f - p * 0.7f);
				case Sprites.EMBER -> 0.62f;
				case Sprites.SQUARE -> 0.5f;
				case Sprites.SHARD, Sprites.STAR -> 1.2f;
				case Sprites.SPARKLE -> 1.25f * (0.6f + 0.4f * sin(t * 4 + i));
				default -> 1.15f;
			} * (0.75f + 0.5f * h3);
			float turn = upright ? sin(t * 2 + i) * 0.15f : t * (0.4f + h1) * (i % 2 == 0 ? 1 : -1) + i;
			int col = smoke && !dark ? mix(c1, 0x000000, 0.35f) : color(d, o, c1, c2, dark && !smoke ? 1 : h2, t);
			s.add(x, y, z, big * (0.6f + 0.4f * size), turn, smoke && i % 2 == 0 ? 24 : cell, col, a * (smoke ? 0.42f : 0.95f) * Math.min(1.3f, power));
		}
		s.alpha = 1;
	}

	/** Walls of light that run outwards. */
	private static void pulse(Sprites s, Def d, Options o, float t, float size, int c1, int c2, float power) {
		for (int w = 0; w < 2; w++) {
			float k = fract(t * 0.45f + w * 0.5f);
			float r = (5 + 13 * k) * size;
			float a = (1 - k) * 0.55f * Math.min(1.3f, power);
			for (int i = 0; i < 20; i++) {
				float a0 = i * 0.31416f;
				float a1 = a0 + 0.31416f;
				s.wall(cos(a0) * r, sin(a0) * r, cos(a1) * r, sin(a1) * r, 23.8f, 23.8f - 6 * (1 - k * 0.6f), color(d, o, c1, c2, i / 20f, t), a);
			}
		}
	}

	private static void flames(Sprites s, float t, float size, int c1, int c2, float power, float amount) {
		int n = Math.max(8, Math.round(18 * Math.min(1.3f, amount)));
		for (int i = 0; i < n; i++) {
			float ang = i * 6.2831855f / n + 0.2f * sin(t + i);
			float f = 0.7f + 0.3f * sin(t * 7 + i * 2.1f) * sin(t * 4.3f + i);
			float h = 3.6f * f * (0.8f + 0.5f * hash(i));
			float x = cos(ang) * 9.5f * size;
			float z = sin(ang) * 9.5f * size;
			s.add(x, 24 - h * 0.8f, z, h, 0.12f * sin(t * 5 + i), Sprites.FLAME, c1, 0.75f * Math.min(1.2f, power));
			s.add(x, 24 - h * 0.55f, z, h * 0.6f, 0.12f * sin(t * 6 + i), Sprites.FLAME, c2, 0.9f * Math.min(1.2f, power));
		}
	}

	private static void bolts(Sprites s, float t, float size, int c1, int c2, float power, float amount) {
		int n = Math.max(3, Math.round(8 * Math.min(1.5f, amount)));
		for (int i = 0; i < n; i++) {
			float p = t * 1.9f + hash(i * 5) * 3;
			int k = (int) Math.floor(p);
			float life = p - k;
			if (life > 0.38f) {
				continue;
			}
			int r = i * 71 + k * 1013;
			float a0 = hash(r) * 6.283f;
			float a1 = a0 + 0.7f + hash(r + 1) * 0.9f;
			float y0 = 23 - 26 * hash(r + 2);
			float y1 = y0 + 9 * (hash(r + 3) - 0.5f);
			float rad = (8.5f + 4 * hash(r + 4)) * size;
			float bright = (0.38f - life) * 2.6f * Math.min(1.3f, power);
			float mx = cos((a0 + a1) / 2) * rad * 1.12f;
			float mz = sin((a0 + a1) / 2) * rad * 1.12f;
			float my = (y0 + y1) / 2 + 2 * (hash(r + 5) - 0.5f);
			int cell = i % 3 == 0 ? 12 : 19 + i % 3;
			int next = cell == 12 ? 20 : cell == 20 ? 21 : 12;
			s.line(cos(a0) * rad, y0, sin(a0) * rad, mx, my, mz, 1.7f, cell, c1, bright);
			s.line(mx, my, mz, cos(a1) * rad, y1, sin(a1) * rad, 1.7f, next, c1, bright);
			s.line(cos(a0) * rad, y0, sin(a0) * rad, mx, my, mz, 0.9f, cell, c2, bright);
			s.line(mx, my, mz, cos(a1) * rad, y1, sin(a1) * rad, 0.9f, next, c2, bright);
			s.add(cos(a1) * rad, y1, sin(a1) * rad, 2.2f, 0, Sprites.GLOW, c2, bright * 0.7f);
		}
	}

	/** Big shards that circle around the player. */
	private static void crystals(Sprites s, float t, float size, int c1, int c2, float power) {
		for (int i = 0; i < 6; i++) {
			float ang = i * 1.0472f + t * 0.55f;
			float r = 13 * size;
			float x = cos(ang) * r;
			float z = sin(ang) * r;
			float y = 9 + 2.2f * sin(t * 1.2f + i * 1.7f);
			s.add(x, y, z, 4.2f, 0, Sprites.GLOW, c1, 0.35f * Math.min(1.3f, power));
			s.add(x, y, z, 2.6f, 0.18f * sin(t + i), Sprites.SHARD, mix(c1, c2, 0.5f + 0.5f * sin(t * 2 + i)), Math.min(1, power));
		}
	}

	/** Arms of a galaxy around the hips. */
	private static void arms(Sprites s, float t, float size, int c1, int c2, float power) {
		for (int a = 0; a < 3; a++) {
			for (int i = 0; i < 14; i++) {
				float k = i / 13f;
				float ang = a * 2.0944f + k * 2.6f + t * 0.7f;
				float r = (6 + 11 * k) * size;
				s.add(cos(ang) * r, 12 + sin(ang) * r * 0.28f, sin(ang) * r, 1.9f * (1.15f - k * 0.6f), 0, Sprites.GLOW, mix(c1, c2, k), 0.55f * (1 - k * 0.6f) * Math.min(1.3f, power));
			}
		}
		for (int i = 0; i < 3; i++) {
			float ang = i * 2.0944f - t * 0.5f;
			s.add(cos(ang) * 15 * size, 5 + 4 * i, sin(ang) * 15 * size, 1.5f - 0.2f * i, 0, Sprites.DOT, i == 0 ? c2 : i == 1 ? 0x8AD8FF : 0xFFE28A, Math.min(1, power));
		}
	}

	// ----- trails ------------------------------------------------------------------------------------

	/** Trail for the preview: the player runs on the spot, so the particles fly backwards. */
	static void trail(Sprites s, Def d, Options o, float time, float speed, float amount) {
		float t = time * o.f(Opt.SPEED);
		int c1 = o.c1(t);
		int c2 = o.c2(t);
		float life = o.f(Opt.LIFE);
		float flow = Math.max(1.6f, Math.min(6, speed)) * 16;
		// only a hint of the trail while the player stands still
		int n = Math.round(30 * amount * o.f(Opt.DENSITY) * Math.min(1.6f, 0.5f + life * 0.4f) * Math.min(1, 0.35f + speed * 0.3f));
		s.alpha = o.f(Opt.OPACITY);
		for (int i = 0; i < n; i++) {
			float p = time / life * (0.85f + 0.3f * hash(i * 11)) + hash(i * 11 + 1);
			int turn = (int) Math.floor(p);
			float k = p - turn;
			int r = i * 97 + turn * 1361;
			float x = (hash(r) - 0.5f) * 7;
			float z = 2 + k * life * flow * 0.55f;
			float y = 22.5f - 5 * hash(r + 1);
			switch (d.kind()) {
				case "up" -> y -= k * 9;
				case "fall" -> y = 13 + 10 * k - 8 * hash(r + 1);
				case "spark" -> {
					x += (hash(r + 5) - 0.5f) * 8 * k;
					y -= 9 * k * (1 - k) * 3;
				}
				case "still" -> y = 22.5f - 3 * hash(r + 1);
				default -> y -= 3 * sin(k * 3.1416f);
			}
			x += sin(k * 6 + i) * 1.2f;
			int cell = d.cells()[i % d.cells().length];
			if (cell == Sprites.RUNE) {
				cell += i / 2 % 4;
			}
			boolean smoke = cell == Sprites.SMOKE;
			float size = (cell == Sprites.EMBER || cell == Sprites.SQUARE || cell == Sprites.DOT ? 0.7f : smoke ? 2.4f + 2.6f * k : cell == Sprites.FLAME ? 1.9f * (1 - k * 0.6f) : 1.35f) * o.f(Opt.SIZE) * (0.75f + 0.5f * hash(r + 2));
			float a = clamp(k * 8) * clamp((1 - k) * 2.2f);
			int col = d.colorful() && o.i(Opt.MODE) == 0 || o.i(Opt.MODE) == 3 ? Paint.rainbow(k * 0.8f + t * 0.1f) : o.between(c1, c2, hash(r + 3), t);
			boolean upright = switch (cell) {
				case Sprites.FLAME, Sprites.HEART, Sprites.NOTE, Sprites.BUTTERFLY, Sprites.COIN, Sprites.PAW, Sprites.PLANET, Sprites.BUBBLE -> true;
				default -> cell >= Sprites.RUNE && cell < Sprites.RUNE + 4;
			};
			if (o.f(Opt.GLOW) > 0.05f && !smoke) {
				s.add(x, y, z, size * 2.3f, 0, Sprites.GLOW, col, a * 0.35f * o.f(Opt.GLOW));
			}
			s.add(x, y, z, size, upright ? 0.2f * sin(t * 3 + i) : t * 1.5f * (i % 2 == 0 ? 1 : -1) + i, smoke && i % 2 == 0 ? 25 : cell, col, a * (smoke ? 0.5f : 1));
		}
		s.alpha = 1;
	}
}
