package de.voidvisuals.client.cosmetics;

import com.mojang.blaze3d.platform.NativeImage;
import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.VoidConfig;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Textures of all visible cosmetics. They are made when needed, repainted only as often as the quality allows and removed when unused. */
public final class Textures {
	/** Cape texture: outer side, lining and a stripe for the edges. */
	static final int CAPE_W = CapeArt.W * 2 + 4;
	static final int CAPE_H = CapeArt.H;

	private static final class Entry {
		DynamicTexture texture;
		Identifier id;
		long used;
		int step = Integer.MIN_VALUE;
	}

	private static final Map<String, Entry> CACHE = new HashMap<>();
	private static int number;
	/** For the tests: how often a texture was painted. */
	static int painted;

	private Textures() {
	}

	/** Pictures per second of moving textures. */
	static int rate() {
		return switch (Quality.animation()) {
			case 0 -> 8;
			case 1 -> 16;
			case 2 -> 25;
			default -> 40;
		};
	}

	private static Entry entry(String key, int w, int h) {
		Entry e = CACHE.get(key);
		if (e == null) {
			trim(key.substring(0, key.indexOf('#') + 1));
			e = new Entry();
			e.texture = new DynamicTexture("voidvisuals_cosmetic_" + number, w, h, true);
			e.id = Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, "cosmetic/" + number++);
			Minecraft.getInstance().getTextureManager().register(e.id, e.texture);
			CACHE.put(key, e);
		}
		e.used = System.currentTimeMillis();
		return e;
	}

	/** While a color is dragged every step would leave a texture behind, so only the newest ones stay. */
	private static void trim(String prefix) {
		String oldest = null;
		int n = 0;
		for (Map.Entry<String, Entry> e : CACHE.entrySet()) {
			if (e.getKey().startsWith(prefix)) {
				n++;
				if (oldest == null || e.getValue().used < CACHE.get(oldest).used) {
					oldest = e.getKey();
				}
			}
		}
		if (n >= 5 && System.currentTimeMillis() - CACHE.get(oldest).used > 60) {
			Minecraft.getInstance().getTextureManager().release(CACHE.remove(oldest).id);
		}
	}

	/** Texture of a model with colors and moving areas. */
	static Identifier model(Cosmetic c, ModelData m, Options o, float time) {
		if (m.vanilla != null) {
			return m.vanilla;
		}
		int mode = o.i(Opt.MODE);
		Entry e = entry(c.id + "#" + o.look(), m.texW, m.texH);
		boolean flow = mode == 4 && o.on(Opt.FLOW);
		boolean moving = m.regions.length > 0 || mode == 3 || flow;
		int step = moving ? (int) (time * o.f(Opt.SPEED) * rate()) : 0;
		if (e.step == step) {
			return e.id;
		}
		boolean first = e.step == Integer.MIN_VALUE;
		e.step = step;
		painted++;
		NativeImage img = e.texture.getPixels();
		if (img == null) {
			return e.id;
		}
		float t = time * o.f(Opt.SPEED);
		int c1 = o.c1(t);
		int c2 = o.c2(t);
		float tint = mode == 0 ? 0 : o.f(Opt.TINT);
		float[] spots = mode == 4 ? m.spots() : null;
		if (first || mode == 3 || flow) {
			for (int y = 0; y < m.texH; y++) {
				for (int x = 0; x < m.texW; x++) {
					int p = m.pixels[y * m.texW + x];
					int to = spots == null || p >>> 24 == 0 ? c1 : at(o, spots, y * m.texW + x, t);
					img.setPixel(x, y, p >>> 24 == 0 ? 0 : tint > 0 ? p & 0xFF000000 | Paint.tint(p & 0xFFFFFF, to, tint) : p);
				}
			}
		}
		for (ModelData.Region r : m.regions) {
			int a = tint > 0 && spots == null ? Paint.mix(r.c1(), c1, tint) : r.c1();
			int b = tint > 0 && spots == null ? Paint.mix(r.c2(), c2, tint) : r.c2();
			// flames and lights start at the upper edge of their area, the others flow through all areas
			boolean local = r.fx().equals("flame") || r.fx().equals("lights") || r.fx().equals("visor");
			for (int y = 0; y < r.h(); y++) {
				for (int x = 0; x < r.w(); x++) {
					int p = m.pixels[(r.y() + y) * m.texW + r.x() + x];
					if (p >>> 24 != 0) {
						int s = Paint.surface(r.fx(), local ? x : r.x() + x, local ? y : r.y() + y, r.w(), r.h(), t, a, b);
						if (spots != null) {
							s = Paint.tint(s, at(o, spots, (r.y() + y) * m.texW + r.x() + x, t), tint);
						}
						img.setPixel(r.x() + x, r.y() + y, p & 0xFF000000 | Paint.light(s, (p & 255) / 255f));
					}
				}
			}
		}
		e.texture.upload();
		return e.id;
	}

	/** Color of the own gradient for one pixel. */
	private static int at(Options o, float[] spots, int pixel, float t) {
		return o.grad(o.place(spots[pixel * 2], spots[pixel * 2 + 1]), t);
	}

	static Identifier cape(Cosmetic c, Options o, float time) {
		Entry e = entry(c.id + "#" + o.look(), CAPE_W, CAPE_H);
		boolean moving = c.cape != null && c.cape.animated() || c.image != null && c.image.moving() || o.i(Opt.MODE) == 3 || o.gradient() && o.on(Opt.FLOW);
		int step = moving ? (int) (time * o.f(Opt.SPEED) * rate()) : 0;
		if (e.step == step) {
			return e.id;
		}
		e.step = step;
		painted++;
		NativeImage img = e.texture.getPixels();
		if (img != null) {
			paintCape(c, o, moving ? time * o.f(Opt.SPEED) : 0, img);
			e.texture.upload();
		}
		return e.id;
	}

	private static void paintCape(Cosmetic c, Options o, float t, NativeImage img) {
		int c1 = o.c1(t);
		int c2 = o.c2(t);
		int shape = o.i(Opt.SHAPE);
		Paint.Canvas canvas = null;
		if (c.cape != null) {
			canvas = new Paint.Canvas(CapeArt.W, CapeArt.H);
			c.cape.painter().paint(canvas, c.cape.animated() ? t : 0, c1, c2);
		}
		if (canvas != null && o.gradient()) {
			// the design keeps its light and dark parts and gets the colors of the gradient
			int[] px = canvas.px;
			for (int i = 0; i < px.length; i++) {
				px[i] = Paint.tint(px[i], o.grad(o.place((i % CapeArt.W + 0.5f) / CapeArt.W, (i / CapeArt.W + 0.5f) / CapeArt.H), t), 1);
			}
		}
		int lining = Paint.mix(0x120A20, c1, c.image != null ? 0.18f : 0.34f);
		int edge = c.image != null ? 0x2A1B40 : Paint.mix(c1, c2, 0.4f);
		for (int y = 0; y < CAPE_H; y++) {
			float v = (y + 0.5f) / CAPE_H;
			for (int x = 0; x < CapeArt.W; x++) {
				float u = (x + 0.5f) / CapeArt.W;
				boolean in = CapeArt.inside(shape, u * 2 - 1, v);
				int p = canvas != null ? 0xFF000000 | canvas.px[y * CapeArt.W + x] : c.image.at(u, v, t);
				img.setPixel(x, y, in ? p : 0);
				// the lining is seen from the other side, so the shape is mirrored
				float k = 0.92f + 0.10f * Paint.sin(x * 0.55f) + (((x / 4 + y / 4) & 1) == 0 ? 0.03f : 0) - (x < 2 || x > CapeArt.W - 3 || y > CAPE_H - 3 ? 0.18f : 0);
				boolean back = CapeArt.inside(shape, 1 - u * 2, v) && (canvas != null || c.image.at(1 - u, v, t) >>> 24 > 25);
				img.setPixel(CapeArt.W + x, y, back ? 0xFF000000 | Paint.light(lining, k) : 0);
			}
			for (int x = CapeArt.W * 2; x < CAPE_W; x++) {
				img.setPixel(x, y, 0xFF000000 | Paint.light(edge, 0.9f + 0.1f * Paint.sin(y * 0.8f)));
			}
		}
	}

	/** Any picture, painted again when the version changes. Used by the painter. */
	public static Identifier picture(String key, int[] argb, int w, int h, int version) {
		Entry e = entry(key + "#" + w, w, h);
		if (e.step != version) {
			e.step = version;
			NativeImage img = e.texture.getPixels();
			if (img != null) {
				for (int y = 0; y < h; y++) {
					for (int x = 0; x < w; x++) {
						img.setPixel(x, y, argb[y * w + x]);
					}
				}
				e.texture.upload();
			}
		}
		return e.id;
	}

	/** Called once per second: frees textures nobody looked at for a while. */
	static void clean() {
		long now = System.currentTimeMillis();
		for (Iterator<Entry> it = CACHE.values().iterator(); it.hasNext(); ) {
			Entry e = it.next();
			if (now - e.used > 20000) {
				Minecraft.getInstance().getTextureManager().release(e.id);
				it.remove();
			}
		}
	}

	/** Forgets the textures of one cosmetic, for example after it was changed in the creator. */
	public static void forget(String id) {
		CACHE.entrySet().removeIf(e -> {
			if (e.getKey().startsWith(id + "#")) {
				Minecraft.getInstance().getTextureManager().release(e.getValue().id);
				return true;
			}
			return false;
		});
	}

	public static int size() {
		return CACHE.size();
	}

	/** How detailed cosmetics are drawn. The automatic mode goes down when the game gets slow. */
	static final class Quality {
		private Quality() {
		}

		private static int level(String key) {
			int q = VoidConfig.i(key);
			if (VoidConfig.flag("cosmetics.fast")) {
				q = 0;
			} else if (VoidConfig.flag("cosmetics.auto")) {
				float a = de.voidvisuals.client.Perf.auto();
				q = a < 0.5f ? 0 : a < 0.8f ? Math.min(q, 1) : q;
			}
			return q;
		}

		/** 0 low, 1 medium, 2 high, 3 ultra. */
		static int animation() {
			return level("cosmetics.animation");
		}

		static int particles() {
			return level("cosmetics.particles");
		}

		static float amount() {
			return switch (particles()) {
				case 0 -> 0.35f;
				case 1 -> 0.7f;
				case 2 -> 1f;
				default -> 1.5f;
			};
		}
	}
}
