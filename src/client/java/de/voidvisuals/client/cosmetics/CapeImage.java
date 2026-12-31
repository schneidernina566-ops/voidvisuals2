package de.voidvisuals.client.cosmetics;

import java.util.Arrays;

/** A cape made of one or more pictures: imported files and designs of the creator. */
public final class CapeImage {
	/** Pictures of W x H pixels with alpha. */
	public final int[][] frames;
	/** Seconds per picture. */
	public final float frameTime;
	/** Moving light on top: "" or the name of a surface. */
	public final String overlay;
	public final int c1;
	public final int c2;
	public final int w;
	public final int h;

	public CapeImage(int[][] frames, int w, int h, float frameTime, String overlay, int c1, int c2) {
		this.frames = frames;
		this.w = w;
		this.h = h;
		this.frameTime = frameTime;
		this.overlay = overlay;
		this.c1 = c1;
		this.c2 = c2;
	}

	public boolean moving() {
		return frames.length > 1 || !overlay.isEmpty();
	}

	/** Color with alpha at a point of the cape, u and v from 0 to 1. */
	int at(float u, float v, float t) {
		int[] f = frames[(int) (t / Math.max(0.02f, frameTime)) % frames.length];
		int x = Math.max(0, Math.min(w - 1, (int) (u * w)));
		int y = Math.max(0, Math.min(h - 1, (int) (v * h)));
		int c = f[y * w + x];
		if (!overlay.isEmpty() && c >>> 24 > 0) {
			int s = Paint.surface(overlay, (int) (u * CapeArt.W), (int) (v * CapeArt.H), CapeArt.W, CapeArt.H, t, c1, c2);
			c = c & 0xFF000000 | Paint.mix(c & 0xFFFFFF, s, 0.30f + 0.55f * Paint.luma(s) * Paint.luma(c & 0xFFFFFF));
		}
		return c;
	}

	/** Finds the cape in a picture: usual cape files (64 x 32 and multiples), plain pictures and strips of pictures. */
	public static CapeImage of(int[] px, int w, int h, float frameTime) throws ModelData.Invalid {
		if (w % 64 == 0 && h % (w / 2) == 0 && h >= w / 2 && !looksPlain(px, w, h)) {
			// layout of the game: outer side at 1,1 with 10 x 16 pixels
			int k = w / 64;
			int n = h / (w / 2);
			int[][] f = new int[Math.min(64, n)][];
			for (int i = 0; i < f.length; i++) {
				f[i] = cut(px, w, k, i * w / 2 + k, 10 * k, 16 * k);
			}
			return new CapeImage(f, 10 * k, 16 * k, frameTime, "", 0, 0);
		}
		if (w >= 46 && w * 22 == h * 46) {
			// the same layout without the empty edge
			int k = w / 46;
			return new CapeImage(new int[][] {cut(px, w, k, k, 10 * k, 16 * k)}, 10 * k, 16 * k, frameTime, "", 0, 0);
		}
		double ratio = (double) h / w;
		int n = (int) Math.round(ratio / 1.6);
		if (n >= 2 && h % n == 0 && Math.abs(ratio / n - 1.6) < 0.05) {
			int fh = h / n;
			int[][] f = new int[Math.min(64, n)][];
			for (int i = 0; i < f.length; i++) {
				f[i] = cut(px, w, 0, i * fh, w, fh);
			}
			return new CapeImage(f, w, fh, frameTime, "", 0, 0);
		}
		if (ratio < 0.25 || ratio > 4) {
			throw new ModelData.Invalid("The picture has the wrong shape for a cape (%s x %s)", String.valueOf(w), String.valueOf(h));
		}
		// any other picture: the middle part with the right shape
		int cw = ratio >= 1.6 ? w : Math.max(1, (int) Math.round(h / 1.6));
		int ch = ratio >= 1.6 ? Math.max(1, (int) Math.round(w * 1.6)) : h;
		return new CapeImage(new int[][] {cut(px, w, (w - cw) / 2, (h - ch) / 2, cw, ch)}, cw, ch, frameTime, "", 0, 0);
	}

	/** A picture with the size of a cape file, but filled completely, is a normal picture. */
	private static boolean looksPlain(int[] px, int w, int h) {
		int k = w / 64;
		int filled = 0;
		int all = 0;
		for (int y = 18 * k; y < 32 * k && y < h; y++) {
			for (int x = 0; x < w; x += k) {
				all++;
				if (px[y * w + x] >>> 24 > 20) {
					filled++;
				}
			}
		}
		int right = 0;
		for (int y = 0; y < 32 * k && y < h; y += k) {
			for (int x = 48 * k; x < w; x += k) {
				if (px[y * w + x] >>> 24 > 20) {
					right++;
				}
			}
		}
		return all > 0 && filled > all * 0.9 && right > 32 * 16 * 0.9;
	}

	private static int[] cut(int[] px, int w, int x0, int y0, int cw, int ch) {
		int[] out = new int[cw * ch];
		for (int y = 0; y < ch; y++) {
			System.arraycopy(px, (y0 + y) * w + x0, out, y * cw, cw);
		}
		return out;
	}

	public boolean empty() {
		return Arrays.stream(frames).allMatch(f -> Arrays.stream(f).allMatch(c -> c >>> 24 < 20));
	}
}
