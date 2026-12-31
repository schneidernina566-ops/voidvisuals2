package de.voidvisuals.client.cosmetics;

/** Color math, noise and the moving surfaces (galaxy, energy, flames ...) of all cosmetics. Plain Java, no game classes. */
public final class Paint {
	private static final float[] SIN = new float[4096];
	private static final int[] LIGHTS = {0xFF4D5E, 0xFFD34D, 0x5CFF8A, 0x5CB8FF, 0xE879F9};

	static {
		for (int i = 0; i < SIN.length; i++) {
			SIN[i] = (float) Math.sin(i * Math.PI * 2 / SIN.length);
		}
	}

	private Paint() {
	}

	public static float sin(float a) {
		return SIN[(int) Math.floor(a * 651.8986f) & 4095];
	}

	public static float cos(float a) {
		return sin(a + 1.5707964f);
	}

	public static float clamp(float v) {
		return v < 0 ? 0 : Math.min(v, 1);
	}

	/** Smooth step between two edges. */
	public static float step(float a, float b, float v) {
		float t = clamp((v - a) / (b - a));
		return t * t * (3 - 2 * t);
	}

	public static float fract(float v) {
		return v - (float) Math.floor(v);
	}

	/** Random number 0..1 that is always the same for the same input. */
	public static float hash(int n) {
		n = (n << 13) ^ n;
		n = n * (n * n * 15731 + 789221) + 1376312589;
		return (n & 0x7fffffff) / 2147483648f;
	}

	public static float hash(int x, int y, int seed) {
		return hash(x * 374761393 + y * 668265263 + seed * 69069);
	}

	/** Soft value noise 0..1. */
	public static float noise(float x, float y, int seed) {
		int xi = (int) Math.floor(x);
		int yi = (int) Math.floor(y);
		float fx = x - xi;
		float fy = y - yi;
		fx = fx * fx * (3 - 2 * fx);
		fy = fy * fy * (3 - 2 * fy);
		float a = hash(xi, yi, seed) + (hash(xi + 1, yi, seed) - hash(xi, yi, seed)) * fx;
		float b = hash(xi, yi + 1, seed) + (hash(xi + 1, yi + 1, seed) - hash(xi, yi + 1, seed)) * fx;
		return a + (b - a) * fy;
	}

	public static float fbm(float x, float y, int seed) {
		return noise(x, y, seed) * 0.55f + noise(x * 2.1f, y * 2.1f, seed + 1) * 0.29f + noise(x * 4.3f, y * 4.3f, seed + 2) * 0.16f;
	}

	public static int mix(int a, int b, float t) {
		if (t <= 0) {
			return a & 0xFFFFFF;
		}
		if (t >= 1) {
			return b & 0xFFFFFF;
		}
		int k = (int) (t * 256);
		int r = (a >> 16 & 255) + (((b >> 16 & 255) - (a >> 16 & 255)) * k >> 8);
		int g = (a >> 8 & 255) + (((b >> 8 & 255) - (a >> 8 & 255)) * k >> 8);
		int c = (a & 255) + (((b & 255) - (a & 255)) * k >> 8);
		return r << 16 | g << 8 | c;
	}

	/** Brightness change: below 1 darker, above 1 brighter. */
	public static int light(int c, float k) {
		int r = Math.min(255, Math.max(0, (int) ((c >> 16 & 255) * k)));
		int g = Math.min(255, Math.max(0, (int) ((c >> 8 & 255) * k)));
		int b = Math.min(255, Math.max(0, (int) ((c & 255) * k)));
		return r << 16 | g << 8 | b;
	}

	/** Adds light of a color. */
	public static int add(int c, int o, float k) {
		int r = Math.min(255, (c >> 16 & 255) + (int) ((o >> 16 & 255) * k));
		int g = Math.min(255, (c >> 8 & 255) + (int) ((o >> 8 & 255) * k));
		int b = Math.min(255, (c & 255) + (int) ((o & 255) * k));
		return r << 16 | g << 8 | b;
	}

	public static float luma(int c) {
		return ((c >> 16 & 255) * 0.35f + (c >> 8 & 255) * 0.5f + (c & 255) * 0.15f) / 255f;
	}

	public static int rainbow(float h) {
		float r = 0.5f + 0.5f * cos(6.2832f * h);
		float g = 0.5f + 0.5f * cos(6.2832f * (h + 0.33f));
		float b = 0.5f + 0.5f * cos(6.2832f * (h + 0.67f));
		return (int) (51 + 204 * r) << 16 | (int) (51 + 204 * g) << 8 | (int) (51 + 204 * b);
	}

	/** Gives a painted color another hue, light and dark parts stay visible. */
	public static int tint(int c, int to, float strength) {
		float max = Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255)) / 255f;
		float l = luma(c) * 0.5f + max * 0.5f;
		int t = l < 0.72f ? light(to, l / 0.72f * 0.98f + 0.02f) : mix(to, 0xFFFFFF, (l - 0.72f) / 0.28f * 0.75f);
		return mix(c, t, strength);
	}

	/**
	 * Color of a moving surface. x and y are pixels of the texture, h is the height of the area (flames and lights
	 * start at its upper edge).
	 */
	public static int surface(String fx, int x, int y, int w, int h, float t, int a, int b) {
		switch (fx) {
			case "galaxy" -> {
				float n = 0.5f + 0.25f * sin(x * 0.31f + t + 2 * sin(y * 0.17f)) + 0.25f * sin(y * 0.27f - t * 0.7f + 2 * sin(x * 0.13f + 1));
				int c = mix(0x0B0420, mix(a, b, 0.5f + 0.5f * sin(x * 0.11f - y * 0.09f + t * 0.3f)), n * 1.1f - 0.15f);
				float star = hash(x, y, 7);
				return star > 0.965f ? mix(c, 0xFFFFFF, 0.35f + 0.65f * (0.5f + 0.5f * sin(t * 3 + star * 900))) : c;
			}
			case "energy" -> {
				float n = Math.abs(sin(x * 0.28f + 2.2f * sin(y * 0.19f + t * 1.6f)) + sin(y * 0.34f - t * 2.2f)) * 0.5f;
				return mix(mix(light(a, 0.45f), a, n * 1.6f), mix(b, 0xFFFFFF, 0.5f), 1 - n * 5);
			}
			case "flame" -> {
				float n = 0.5f + 0.5f * sin(x * 0.8f + 3 * sin(y * 0.3f + t * 5));
				float v = clamp((float) y / Math.max(1, h - 1));
				return mix(mix(a, b, v + n * 0.4f - 0.2f), 0xFFF7B3, v * 1.4f - 0.7f + n * 0.25f);
			}
			case "rainbow" -> {
				return rainbow((x + y) * 0.035f + t * 0.2f);
			}
			case "aurora" -> {
				return mix(a, b, 0.5f + 0.5f * sin(x * 0.2f + sin(y * 0.1f + t) * 2));
			}
			case "lights" -> {
				int c = LIGHTS[Math.floorMod(x * 7 + y * 13 + (int) (t * 1.4f), LIGHTS.length)];
				return light(c, 0.7f + 0.3f * sin(t * 5 + x));
			}
			case "neon" -> {
				return mix(a, b, 0.5f + 0.5f * sin(x * 0.16f + y * 0.16f - t * 3));
			}
			case "visor" -> {
				float bar = Math.max(0.5f, Math.abs(sin(x * 0.9f + t * 3) * sin(x * 0.37f - t * 2)) * h * 0.5f);
				return Math.abs(y - (h - 1) / 2f) <= bar ? mix(a, b, (float) x / Math.max(1, w - 1)) : (y & 1) == 0 ? 0x160A2A : 0x221338;
			}
			default -> {
				return mix(a, b, 0.5f + 0.5f * sin(t * 2));
			}
		}
	}

	/** Small picture that the cape designs draw on. */
	public static final class Canvas {
		public final int w;
		public final int h;
		/** Colors without alpha. */
		public final int[] px;

		public Canvas(int w, int h) {
			this.w = w;
			this.h = h;
			px = new int[w * h];
		}

		public interface Shade {
			int at(float x, float y, int old);
		}

		public Canvas each(Shade s) {
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					px[y * w + x] = s.at(x + 0.5f, y + 0.5f, px[y * w + x]);
				}
			}
			return this;
		}

		public Canvas gradient(int top, int bottom) {
			return each((x, y, o) -> mix(top, bottom, y / h));
		}

		public Canvas blend(int x, int y, int c, float a) {
			if (x >= 0 && y >= 0 && x < w && y < h && a > 0) {
				px[y * w + x] = mix(px[y * w + x], c, a);
			}
			return this;
		}

		private interface Distance {
			float to(float x, float y);
		}

		/** Everything closer than 0 is filled, the edge is smooth. */
		private Canvas fill(float x0, float y0, float x1, float y1, int c, float a, Distance d) {
			for (int y = Math.max(0, (int) y0 - 1); y <= Math.min(h - 1, (int) y1 + 1); y++) {
				for (int x = Math.max(0, (int) x0 - 1); x <= Math.min(w - 1, (int) x1 + 1); x++) {
					blend(x, y, c, clamp(0.5f - d.to(x + 0.5f, y + 0.5f)) * a);
				}
			}
			return this;
		}

		public Canvas disc(float cx, float cy, float r, int c, float a) {
			return fill(cx - r, cy - r, cx + r, cy + r, c, a, (x, y) -> (float) Math.hypot(x - cx, y - cy) - r);
		}

		public Canvas ring(float cx, float cy, float r, float width, int c, float a) {
			return fill(cx - r - width, cy - r - width, cx + r + width, cy + r + width, c, a, (x, y) -> Math.abs((float) Math.hypot(x - cx, y - cy) - r) - width / 2);
		}

		public Canvas line(float x0, float y0, float x1, float y1, float width, int c, float a) {
			float dx = x1 - x0;
			float dy = y1 - y0;
			float l = Math.max(0.0001f, dx * dx + dy * dy);
			return fill(Math.min(x0, x1) - width, Math.min(y0, y1) - width, Math.max(x0, x1) + width, Math.max(y0, y1) + width, c, a, (x, y) -> {
				float t = clamp(((x - x0) * dx + (y - y0) * dy) / l);
				return (float) Math.hypot(x - x0 - t * dx, y - y0 - t * dy) - width / 2;
			});
		}

		/** Star with n points, inner is the size of the notches (0..1). */
		public Canvas star(float cx, float cy, float r, float inner, int n, float turn, int c, float a) {
			double half = Math.PI / n;
			float ix = r * inner * (float) Math.sin(half);
			float iy = r * inner * (float) Math.cos(half);
			float ex = ix;
			float ey = iy - r;
			float len = (float) Math.hypot(ex, ey);
			return fill(cx - r, cy - r, cx + r, cy + r, c, a, (x, y) -> {
				double ang = Math.atan2(x - cx, cy - y) - turn;
				ang = Math.abs(ang - Math.round(ang / (2 * half)) * 2 * half);
				float d = (float) Math.hypot(x - cx, y - cy);
				float px = d * (float) Math.sin(ang);
				float py = d * (float) Math.cos(ang);
				return (ex * (py - r) - ey * px) / len;
			});
		}

		/** Polygon with sharp corners. */
		public Canvas poly(int c, float a, float... p) {
			float x0 = 999;
			float y0 = 999;
			float x1 = -999;
			float y1 = -999;
			for (int i = 0; i < p.length; i += 2) {
				x0 = Math.min(x0, p[i]);
				x1 = Math.max(x1, p[i]);
				y0 = Math.min(y0, p[i + 1]);
				y1 = Math.max(y1, p[i + 1]);
			}
			return fill(x0, y0, x1, y1, c, a, (x, y) -> {
				boolean in = false;
				for (int i = 0, j = p.length - 2; i < p.length; j = i, i += 2) {
					if (p[i + 1] > y != p[j + 1] > y && x < (p[j] - p[i]) * (y - p[i + 1]) / (p[j + 1] - p[i + 1]) + p[i]) {
						in = !in;
					}
				}
				return in ? -1 : 1;
			});
		}

		/** Soft light. */
		public Canvas glow(float cx, float cy, float r, int c, float a) {
			for (int y = Math.max(0, (int) (cy - r)); y <= Math.min(h - 1, (int) (cy + r)); y++) {
				for (int x = Math.max(0, (int) (cx - r)); x <= Math.min(w - 1, (int) (cx + r)); x++) {
					float d = 1 - (float) Math.hypot(x + 0.5f - cx, y + 0.5f - cy) / r;
					if (d > 0) {
						px[y * w + x] = add(px[y * w + x], c, d * d * a);
					}
				}
			}
			return this;
		}

		/** Small cross shaped star, size 0 = one pixel. */
		public Canvas twinkle(int x, int y, float size, int c, float a) {
			blend(x, y, c, a);
			for (int i = 1; i <= size; i++) {
				float k = a * (1 - i / (size + 1)) * 0.8f;
				blend(x + i, y, c, k);
				blend(x - i, y, c, k);
				blend(x, y + i, c, k);
				blend(x, y - i, c, k);
			}
			return this;
		}

		/** Many random stars, they blink when t changes. */
		public Canvas stars(int n, int seed, int c, float t, float y0, float y1) {
			for (int i = 0; i < n; i++) {
				float k = 0.55f + 0.45f * sin(t * (1 + 2 * hash(seed + i * 5)) + i * 2.4f);
				twinkle((int) (hash(seed + i * 5 + 1) * w), (int) ((y0 + (y1 - y0) * hash(seed + i * 5 + 2)) * h), hash(seed + i * 5 + 3) > 0.8f ? 2 * k : 0, mix(c, 0xFFFFFF, hash(seed + i * 5 + 4)), k);
			}
			return this;
		}

		/** Border on the sides and the lower edge. */
		public Canvas trim(int c, int width) {
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					int d = Math.min(Math.min(x, w - 1 - x), h - 1 - y);
					if (d < width) {
						px[y * w + x] = light(c, d == 0 ? 0.78f : d == width - 1 ? 0.88f : 1.08f);
					}
				}
			}
			return this;
		}

		/** Light and shadow of soft folds, so that the cloth does not look flat. */
		public Canvas folds(float k) {
			return each((x, y, o) -> light(o, 1 + k * (sin(x * 0.52f + sin(y * 0.05f) * 1.3f) * 0.6f + sin(x * 0.23f + 2 + y * 0.03f) * 0.4f) * Math.min(1, 0.4f + y / h)));
		}
	}
}
