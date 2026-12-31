package de.voidvisuals.client.cosmetics;

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import de.voidvisuals.client.Setting;
import java.util.List;

/** Builds a hat out of a few choices. The result uses the same file format as all other models. */
public final class HatBuilder {
	/** The questions of the creator. Values are kept in the recipe under the key. */
	public static final List<Setting> PARTS = List.of(
		Setting.choice("shape", "Basic shape", 1, "Cap", "Top hat", "Cone", "Crown", "Ring", "Dome", "Wide hat", "Headband"),
		Setting.slider("height", "Height", 1, 16, 0.5, 8, "px"), Setting.percent("width", "Width", 0.8, 1.4, 1), Setting.slider("brim", "Brim", 0, 6, 0.5, 2, "px"),
		Setting.slider("lean", "Lean of the tip", -45, 45, 1, 0, "°"), Setting.slider("points", "Points of the crown", 3, 16, 1, 8, ""),
		Setting.color("c1", "Main color", 0x7C3AED), Setting.color("c2", "Pattern color", 0xE9D5FF), Setting.color("c3", "Decoration color", 0xF3BE3C),
		Setting.choice("pattern", "Pattern", 0, "Plain", "Stripes", "Rings", "Dots", "Checks", "Stars", "Gradient", "Knitted", "Galaxy", "Energy", "Rainbow", "Flames"),
		Setting.toggle("band", "Band around the hat", true),
		Setting.choice("front", "Front decoration", 1, "None", "Star", "Gem", "Heart", "Flower", "Moon", "Bolt"),
		Setting.choice("top", "On top", 0, "None", "Pompon", "Star", "Crystal", "Flame"),
		Setting.choice("side", "On the sides", 0, "None", "Cat ears", "Bunny ears", "Horns", "Feather", "Small wings"),
		Setting.choice("fx", "Particles", 1, "None", "Sparkles", "Embers", "Snow", "Hearts", "Notes", "Petals", "Stars", "Bubbles"));

	private static final int SIZE = 128;
	private static final String[] FX = {"", "sparkle", "ember", "snow", "heart", "note", "petal", "star", "bubble"};

	/** Area of the texture. */
	private record Tile(int x, int y, int w, int h) {
	}

	private static final Tile MAIN = new Tile(0, 0, 64, 64);
	private static final Tile BAND = new Tile(64, 0, 64, 12);
	private static final Tile BRIM = new Tile(64, 12, 64, 36);
	private static final Tile DECO = new Tile(64, 48, 32, 32);
	private static final Tile SOFT = new Tile(96, 48, 32, 32);
	private static final Tile FRONT = new Tile(64, 80, 24, 24);
	private static final Tile TOP = new Tile(88, 80, 24, 24);
	private static final Tile INNER = new Tile(0, 64, 32, 32);
	private static final Tile FLAME = new Tile(32, 64, 24, 24);

	public final JsonObject json = new JsonObject();
	public final int[] px = new int[SIZE * SIZE];
	private final JsonArray bones = new JsonArray();
	private final JsonArray cubes = new JsonArray();
	private final JsonArray regions = new JsonArray();
	private final JsonObject r;

	private HatBuilder(JsonObject recipe) {
		r = recipe;
	}

	/** Recipe with the default answers. */
	public static JsonObject fresh() {
		JsonObject o = new JsonObject();
		PARTS.forEach(s -> o.addProperty(s.key, s.def));
		return o;
	}

	public static double get(JsonObject recipe, String key) {
		for (Setting s : PARTS) {
			if (s.key.equals(key)) {
				return recipe.has(key) && recipe.get(key).isJsonPrimitive() && recipe.get(key).getAsJsonPrimitive().isNumber() ? s.clean(recipe.get(key).getAsDouble()) : s.def;
			}
		}
		return 0;
	}

	private int i(String key) {
		return (int) get(r, key);
	}

	private float f(String key) {
		return (float) get(r, key);
	}

	public static HatBuilder build(JsonObject recipe) {
		HatBuilder b = new HatBuilder(recipe);
		b.paint();
		b.shape();
		b.json.addProperty("format", 1);
		b.json.addProperty("slot", "hat");
		b.json.add("bones", b.bones);
		b.json.add("cubes", b.cubes);
		b.json.add("regions", b.regions);
		int fx = b.i("fx");
		if (fx > 0) {
			JsonObject e = new JsonObject();
			e.addProperty("t", FX[fx]);
			JsonArray c = new JsonArray();
			c.add(hex(Paint.mix(b.i("c3"), 0xFFFFFF, 0.25f)));
			c.add(hex(b.i("c2")));
			e.add("c", c);
			e.addProperty("n", 7);
			e.add("box", list(-6, 7, -6, 6, 9 + b.f("height"), 6));
			JsonArray all = new JsonArray();
			all.add(e);
			b.json.add("fx", all);
		}
		return b;
	}

	public Creations.Picture picture() {
		return new Creations.Picture(px, SIZE, SIZE);
	}

	private static String hex(int c) {
		return String.format("%06X", c & 0xFFFFFF);
	}

	private static JsonArray list(double... v) {
		JsonArray a = new JsonArray();
		for (double d : v) {
			a.add(Math.round(d * 1000) / 1000.0);
		}
		return a;
	}

	// ----- texture -----------------------------------------------------------------------------------

	private interface Ink {
		int at(int x, int y);
	}

	private void fill(Tile t, Ink ink) {
		for (int y = 0; y < t.h; y++) {
			for (int x = 0; x < t.w; x++) {
				px[(t.y + y) * SIZE + t.x + x] = ink.at(x, y);
			}
		}
	}

	private static int cloth(int c, int x, int y, int seed) {
		float k = 1 + (Paint.hash(x, y, seed) - 0.5f) * 0.13f + 0.07f * Paint.sin(x * 0.85f + Paint.sin(y * 0.22f) * 2);
		return 0xFF000000 | Paint.light(c, k);
	}

	private void paint() {
		int c1 = i("c1");
		int c2 = i("c2");
		int c3 = i("c3");
		int pattern = i("pattern");
		int high = Math.max(6, Math.round(f("height") * 2) + 4);
		fill(MAIN, (x, y) -> {
			int c = switch (pattern) {
				case 1 -> Math.floorMod(x - 32, 8) < 4 ? c1 : c2;
				case 2 -> y / 3 % 2 == 0 ? c1 : c2;
				case 3 -> Math.hypot(Math.floorMod(x + (y / 6 % 2) * 4, 8) - 3.5, y % 6 - 2.5) < 1.7 ? c2 : c1;
				case 4 -> (x / 4 + y / 4) % 2 == 0 ? c1 : c2;
				case 5 -> {
					int cx = Math.floorMod(x + (y / 8 % 2) * 5, 10) - 5;
					int cy = y % 8 - 4;
					yield Math.abs(cx) + Math.abs(cy) < 2 || cx == 0 && Math.abs(cy) < 3 || cy == 0 && Math.abs(cx) < 3 ? c2 : c1;
				}
				case 6 -> Paint.mix(c2, c1, Math.round(Math.min(1, (float) y / high) * 9) / 9f);
				case 7 -> {
					int q = Math.floorMod(x, 4);
					int v = (y + (q < 2 ? q : 3 - q)) % 3;
					yield Paint.light(y / 6 % 2 == 0 ? c1 : c2, v == 0 ? 0.76f : v == 1 ? 1.08f : 0.98f);
				}
				default -> c1;
			};
			return pattern >= 8 ? 0xFFEBEBEB : cloth(c, x, y, 3);
		});
		if (pattern >= 8) {
			region(MAIN, pattern == 8 ? "galaxy" : pattern == 9 ? "energy" : pattern == 10 ? "rainbow" : "flame", c1, c2);
		}
		fill(BAND, (x, y) -> cloth(Paint.light(c3, y < 1 ? 1.2f : y > 4 ? 0.8f : 1), x, y, 5));
		fill(BRIM, (x, y) -> cloth(Paint.light(pattern >= 8 ? Paint.mix(c1, 0x120A20, 0.35f) : c1, 0.86f), x, y, 7));
		fill(DECO, (x, y) -> {
			float d = x + 0.7f * y;
			return 0xFF000000 | Paint.light(c3, 0.92f + 0.45f * (float) Math.exp(-(d - 9) * (d - 9) / 14) + (Paint.hash(x, y, 9) - 0.5f) * 0.08f - 0.008f * y);
		});
		fill(SOFT, (x, y) -> 0xFF000000 | Paint.light(c2, 0.88f + 0.26f * Paint.noise(x * 0.5f, y * 0.5f, 4)));
		fill(INNER, (x, y) -> 0xFF000000 | Paint.light(Paint.mix(c2, 0xF9A8D4, 0.55f), 0.94f + 0.1f * Paint.hash(x, y, 2)));
		picture(FRONT, i("front"), c3);
		picture(TOP, 1, c3);
		if (i("top") == 4) {
			fill(FLAME, (x, y) -> 0xFFFFFFFF);
			region(FLAME, "flame", Paint.mix(c3, 0xFF5A1E, 0.4f), Paint.mix(c2, 0xFFE36B, 0.6f));
		}
	}

	/** Small picture with transparent background. */
	private void picture(Tile t, int kind, int c) {
		Paint.Canvas mask = new Paint.Canvas(t.w, t.h);
		float m = t.w / 2f;
		switch (kind) {
			case 1 -> mask.star(m, m + 0.8f, m - 0.5f, 0.46f, 5, 0, 0xFFFFFF, 1);
			case 2 -> mask.poly(0xFFFFFF, 1, m, 1, t.w - 2, m - 3, m, t.h - 1, 2, m - 3);
			case 3 -> mask.disc(m - 4.6f, m - 3.6f, 5.6f, 0xFFFFFF, 1).disc(m + 4.6f, m - 3.6f, 5.6f, 0xFFFFFF, 1).poly(0xFFFFFF, 1, 2.4f, m - 0.6f, t.w - 2.4f, m - 0.6f, m, t.h - 2);
			case 4 -> {
				for (int i = 0; i < 6; i++) {
					mask.disc(m + 6.4f * Paint.cos(i * 1.0472f), m + 6.4f * Paint.sin(i * 1.0472f), 4.1f, 0xFFFFFF, 1);
				}
				mask.disc(m, m, 4, 0xFFFFFF, 1);
			}
			case 5 -> mask.disc(m, m, m - 1, 0xFFFFFF, 1).disc(m + 5, m - 3, m - 3.4f, 0, 1);
			case 6 -> mask.poly(0xFFFFFF, 1, m + 3, 1, m - 7, m + 2, m - 1, m + 2, m - 4, t.h - 1, m + 7, m - 3, m + 1, m - 3);
			default -> {
			}
		}
		fill(t, (x, y) -> {
			if ((mask.px[y * t.w + x] & 255) < 128) {
				return 0;
			}
			boolean edge = x == 0 || y == 0 || x == t.w - 1 || y == t.h - 1 || (mask.px[y * t.w + x - 1] & 255) < 128 || (mask.px[y * t.w + x + 1] & 255) < 128 || (mask.px[(y - 1) * t.w + x] & 255) < 128 || (mask.px[(y + 1) * t.w + x] & 255) < 128;
			boolean heart = kind == 4 && Math.hypot(x + 0.5 - m, y + 0.5 - m) < 3.6;
			return 0xFF000000 | Paint.light(heart ? i("c2") : c, edge && !heart ? 0.7f : 1.22f - 0.5f * y / t.h + (x + y < t.w * 0.75f ? 0.10f : 0));
		});
	}

	private void region(Tile t, String fx, int a, int b) {
		JsonObject o = new JsonObject();
		o.add("r", list(t.x, t.y, t.w, t.h));
		o.addProperty("fx", fx);
		JsonArray c = new JsonArray();
		c.add(hex(a));
		c.add(hex(b));
		o.add("c", c);
		regions.add(o);
	}

	// ----- shape -------------------------------------------------------------------------------------

	private int bone(int parent, double x, double y, double z, double rx, double ry, double rz, String... drivers) {
		JsonObject o = new JsonObject();
		o.addProperty("n", "b" + bones.size());
		o.addProperty("p", parent);
		o.add("o", list(x, y, z));
		o.add("r", list(rx, ry, rz));
		if (drivers.length > 0) {
			JsonArray a = new JsonArray();
			for (String d : drivers) {
				a.add(com.google.gson.JsonParser.parseString(d));
			}
			o.add("a", a);
		}
		bones.add(o);
		return bones.size() - 1;
	}

	private static String swing(double k) {
		return "{\"d\":\"swing\",\"k\":" + k + "}";
	}

	/** Box around a center. top: distance of its upper edge from the upper edge of the hat, for continuous patterns. */
	private void box(int bone, double cx, double cy, double cz, double w, double h, double d, double rx, double ry, double rz, Tile t, double top, double glow, String faces) {
		JsonObject o = new JsonObject();
		o.addProperty("b", bone);
		o.add("f", list(cx - w / 2, cy - h / 2, cz - d / 2));
		o.add("s", list(w, h, d));
		if (rx != 0 || ry != 0 || rz != 0) {
			o.add("r", list(rx, ry, rz));
			o.add("o", list(cx, cy, cz));
		}
		if (glow > 0) {
			o.addProperty("g", glow);
		}
		JsonArray uv = new JsonArray();
		double[][] size = {{w, h}, {w, h}, {d, h}, {d, h}, {w, d}, {w, d}};
		for (int i = 0; i < 6; i++) {
			if (faces.indexOf("nsewud".charAt(i)) < 0) {
				uv.add(JsonNull.INSTANCE);
				continue;
			}
			double pw = Math.max(1, Math.min(t.w, size[i][0] * 2));
			double ph = Math.max(1, Math.min(t.h, size[i][1] * 2));
			double u = t.x + (t.w - pw) / 2;
			double v = t.y + (i < 4 ? Math.max(0, Math.min(t.h - ph, top * 2)) : (t.h - ph) / 2);
			uv.add(list(u, v, u + pw, v + ph));
		}
		o.add("uv", uv);
		cubes.add(o);
	}

	private void box(int bone, double cx, double cy, double cz, double w, double h, double d, Tile t, double top, double glow) {
		box(bone, cx, cy, cz, w, h, d, 0, 0, 0, t, top, glow, "nsewud");
	}

	/** Round plate out of crossing boxes. */
	private void disc(int bone, double cy, double r, double h, Tile t, double top, double glow) {
		double[][] f = r > 5.4 ? new double[][] {{1, 0.42}, {0.84, 0.80}, {0.42, 1}} : new double[][] {{1, 0.74}, {0.74, 1}};
		for (int i = 0; i < f.length; i++) {
			box(bone, 0, cy, 0, 2 * r * f[i][0], h - 0.07 * i, 2 * r * f[i][1], t, top, glow);
		}
	}

	private void shape() {
		int root = bone(-1, 0, 0, 0, 0, 0, 0);
		int shape = i("shape");
		double r0 = 4.95 * f("width");
		double h = f("height");
		double brim = f("brim");
		double lean = f("lean");
		double glow = i("pattern") >= 8 ? 1 : 0;
		double base = 7.0;
		int tip = root;
		double end = h;
		double topR = r0;
		switch (shape) {
			case 2, 0, 5 -> {
				// every level sits on its own bone, so the hat can bend and swing
				int n = shape == 2 ? Math.max(3, (int) Math.round(h / 1.9)) : Math.max(2, (int) Math.round(h / 1.6));
				double step = h / n;
				int b = root;
				double y = base;
				for (int k = 0; k < n; k++) {
					double q = (double) k / Math.max(1, n - 1);
					double rad = shape == 2 ? r0 * (1 - q * 0.88) : r0 * Math.sqrt(Math.max(0.10, 1 - q * q * (shape == 5 ? 0.80 : 0.62)));
					double bend = k == 0 ? 0 : lean / Math.max(1, n - 1);
					b = bone(b, 0, y, 0, 0, 0, -bend, swing(Math.round((shape == 2 ? 0.30 * q : 0.03 * q) * 100) / 100.0));
					disc(b, step / 2, rad, step * 1.08, MAIN, h - (k + 1) * step, glow);
					y = step;
					topR = rad;
				}
				tip = b;
				end = step;
			}
			case 3 -> {
				int n = i("points");
				double low = Math.max(1.2, h * 0.38);
				ring(root, base + low / 2 + 0.2, r0, low, 0.9, MAIN, h - low, glow);
				ring(root, base + 0.2, r0 + 0.12, 0.45, 1.1, DECO, 0, 0);
				ring(root, base + low + 0.1, r0 + 0.1, 0.4, 1.05, DECO, 0, 0);
				for (int k = 0; k < n; k++) {
					double a = 2 * Math.PI * k / n;
					double x = Math.sin(a) * r0;
					double z = -Math.cos(a) * r0;
					double s = h - low;
					double w = Math.min(2.6, 2 * Math.PI * r0 / n * 0.85);
					double deg = -Math.toDegrees(a);
					box(root, x, base + low + s * 0.28, z, w, s * 0.6, 0.8, 0, deg, 0, MAIN, h - low - s * 0.6, glow, "nsewud");
					box(root, x, base + low + s * 0.68, z, w * 0.6, s * 0.44, 0.72, 0, deg, 0, MAIN, 0, glow, "nsewud");
					box(root, x, base + low + s * 1.0, z, Math.min(1.1, w * 0.6), 1.0, 1.0, 45, deg, 0, DECO, 0, 0.3, "nsewud");
				}
				end = base + h;
				brim = 0;
			}
			case 4 -> {
				int b = bone(root, 0, 10.5 + h * 0.2, 0, 8, 0, 0, "{\"d\":\"bob\",\"a\":0.4,\"s\":0.25}");
				int s = bone(b, 0, 0, 0, 0, 0, 0, "{\"d\":\"spin\",\"x\":\"y\",\"s\":0.07}");
				ring(s, 0, r0 * 0.95, Math.max(0.6, h * 0.12), 0.9, MAIN, 0, Math.max(0.8, glow));
				ring(s, 0, r0 * 0.95, Math.max(0.3, h * 0.06), 1.2, DECO, 0, 0.8);
				tip = b;
				end = 0.5;
				brim = 0;
			}
			case 7 -> {
				ring(root, 6.4, Math.max(4.9, r0), Math.min(3, Math.max(1, h * 0.25)), 0.5, MAIN, 0, glow);
				end = 8;
				base = 5;
				brim = 0;
			}
			case 6 -> {
				disc(root, base + h * 0.35, r0, h * 0.7, MAIN, h * 0.3, glow);
				disc(root, base + h * 0.8, r0 * 0.9, h * 0.36, MAIN, 0, glow);
				end = base + h * 0.98;
				topR = r0 * 0.9;
				for (int e = -1; e <= 1; e += 2) {
					int b = bone(root, e * (r0 + 0.2), base + 0.4, 0, 0, 0, e * 26);
					box(b, e * (brim * 0.5 + 0.4), 0, 0, brim + 1.6, 0.6, (r0 + brim) * 1.7, BRIM, 0, 0);
				}
			}
			default -> {
				disc(root, base + h * 0.35, r0 * 0.96, h * 0.7, MAIN, h * 0.3, glow);
				disc(root, base + h * 0.83, r0, h * 0.36, MAIN, 0, glow);
				end = base + h * 1.01;
			}
		}
		if (brim > 0) {
			disc(root, base + 0.4, r0 + brim, 0.75, BRIM, 0, 0);
		}
		if (i("band") > 0 && shape != 3 && shape != 4) {
			double y = shape == 7 ? 6.4 : base + (brim > 0 ? 1.5 : 0.7);
			ring(root, y, (shape == 2 ? r0 * 0.99 : r0) + 0.12, shape == 7 ? 0.7 : 1.5, 0.6, BAND, 0, 0);
		}
		double fy = shape == 7 ? 6.4 : shape == 3 ? base + Math.max(1.2, h * 0.38) / 2 + 0.2 : shape == 4 ? 0 : base + (brim > 0 ? 1.6 : 1.4);
		if (i("front") > 0) {
			boolean hang = shape == 4;
			double fz = hang ? -r0 * 0.95 - 0.8 : -r0 - (shape == 3 ? 0.75 : 0.62);
			box(hang ? tip : root, 0, fy, fz, 3.4, 3.4, 0.36, 0, 0, 0, FRONT, 0, 0.6, "ns");
			box(hang ? tip : root, 0, fy, fz + 0.12, 3.4, 3.4, 0, 0, 0, 0, FRONT, 0, 0.6, "ns");
		}
		if (i("top") > 0) {
			int b = bone(tip, 0, end, 0, 0, 0, 0, swing(0.5));
			switch (i("top")) {
				case 1 -> {
					box(b, 0, 1.3, 0, 3.2, 2.4, 2.4, SOFT, 0, 0);
					box(b, 0, 1.3, 0, 2.4, 3.2, 2.3, SOFT, 0, 0);
					box(b, 0, 1.3, 0, 2.3, 2.3, 3.2, SOFT, 0, 0);
				}
				case 2 -> {
					box(b, 0, 1.9, 0, 3.8, 3.8, 0.5, 0, 0, 0, TOP, 0, 0.9, "ns");
					box(b, 0, 1.6, 0, 1.4, 1.4, 0.44, DECO, 0, 0.9);
				}
				case 3 -> {
					box(b, 0, 1.4, 0, 1.6, 3.2, 1.6, 0, 45, 0, DECO, 0, 0.7, "nsewud");
					box(b, 0, 3.3, 0, 0.9, 1.4, 0.9, 0, 45, 0, DECO, 0, 0.8, "nsewud");
				}
				default -> {
					box(b, 0, 1.2, 0, 2.2, 2.6, 2.2, FLAME, 0, 1);
					box(b, 0, 3.0, 0, 1.4, 1.8, 1.4, FLAME, 0, 1);
					box(b, 0, 4.2, 0, 0.7, 1.2, 0.7, FLAME, 0, 1);
				}
			}
		}
		sides(root, r0, shape, h);
	}

	private void ring(int bone, double cy, double r, double h, double d, Tile t, double top, double glow) {
		int n = 12;
		double w = 2 * r * Math.tan(Math.PI / n) * 1.06;
		for (int k = 0; k < n; k++) {
			double a = 2 * Math.PI * k / n;
			// square with round corners, so that a ring fits around the square head
			double m = Math.min(1.16, 1 / Math.max(Math.abs(Math.sin(a)), Math.abs(Math.cos(a))));
			box(bone, r * m * Math.sin(a), cy, -r * m * Math.cos(a), w * 1.12, h - 0.02 * (k % 2), d, 0, -Math.toDegrees(a), 0, t, top, glow, "nsewud");
		}
	}

	private void sides(int root, double r0, int shape, double h) {
		double y = 7.4;
		switch (i("side")) {
			case 1 -> {
				for (int e = -1; e <= 1; e += 2) {
					int b = bone(root, e * 3.2, y + 0.4, -0.4, -4, e * -10, e * -16, "{\"d\":\"twitch\",\"x\":\"z\",\"a\":" + e * -16 + ",\"s\":0.2}", swing(0.1));
					double[][] q = {{4.0, 1.4}, {3.3, 1.3}, {2.5, 1.2}, {1.6, 1.1}, {0.8, 0.9}};
					double at = 0;
					for (double[] s : q) {
						box(b, e * at * 0.1, at + s[1] / 2, 0, s[0], s[1] + 0.05, 1.4 - at * 0.1, SOFT, at, 0);
						at += s[1];
					}
					box(b, e * 0.1, 1.5, -0.72, 2.2, 2.6, 0.24, INNER, 0, 0);
				}
			}
			case 2 -> {
				for (int e = -1; e <= 1; e += 2) {
					int b = bone(root, e * 2.4, y + 0.6, 0, -4, 0, e * -10, swing(0.35));
					box(b, 0, 2.6, 0, 2.4, 5.4, 1.2, SOFT, 0, 0);
					box(b, 0, 2.8, -0.6, 1.3, 4.4, 0.2, INNER, 0, 0);
					int t = bone(b, 0, 5.2, 0, 0, 0, e > 0 ? -60 : 0, swing(0.5));
					box(t, 0, 1.6, 0, 2.2, 3.6, 1.1, SOFT, 0, 0);
					box(t, 0, 3.6, 0, 1.3, 1.0, 1.0, SOFT, 0, 0);
				}
			}
			case 3 -> {
				for (int e = -1; e <= 1; e += 2) {
					int b = bone(root, e * (r0 - 0.6), y, -0.8, 0, 0, e * -64);
					for (int k = 0; k < 7; k++) {
						double w = 2.3 - 0.29 * k;
						box(b, 0, 0.7, 0, w, 1.6, w, DECO, k, k > 4 ? 0.5 : 0);
						b = bone(b, 0, 1.35, 0, -3, 0, e * 13);
					}
				}
			}
			case 4 -> {
				int b = bone(root, r0 - 0.3, y, 0.6, -24, -30, -14, swing(0.45));
				box(b, 0, 1.6, 0, 1.0, 3.2, 0.24, SOFT, 0, 0);
				box(b, 0.1, 4.2, 0, 1.7, 3.6, 0.22, SOFT, 4, 0);
				box(b, 0.1, 6.4, 0, 1.0, 1.4, 0.2, SOFT, 8, 0);
				box(b, 0, 3.4, -0.14, 0.3, 6.4, 0.1, DECO, 0, 0);
			}
			case 5 -> {
				for (int e = -1; e <= 1; e += 2) {
					int b = bone(root, e * (r0 + 0.1), y + 0.4, 0.4, 0, e * -30, 0, "{\"d\":\"sin\",\"x\":\"y\",\"a\":" + e * 18 + ",\"s\":0.6}");
					for (int k = 0; k < 4; k++) {
						double a = 62 - k * 27;
						double l = 5.4 - k * 0.7;
						double c = Math.cos(Math.toRadians(a));
						double s = Math.sin(Math.toRadians(a));
						box(b, e * c * l * 0.55, s * l * 0.55, 0.1 * k, 1.5, l, 0.3, 0, 0, e * (a - 90), SOFT, 0, 0, "nsewud");
					}
				}
			}
			default -> {
			}
		}
	}
}
