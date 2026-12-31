package de.voidvisuals.client.vfx;

import de.voidvisuals.client.Perf;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws every line of this mod in the world. One place decides about width, light, movement, range and the number of
 * lines, so all of them look the same and stay cheap.
 * <ul>
 * <li>The width follows the resolution, a line looks the same in Full HD and 4K.</li>
 * <li>A line that starts behind the camera is cut in front of it. Without that the game draws it to a wrong place and it flickers.</li>
 * <li>Broken or empty pieces and jumps (teleport) are never connected.</li>
 * </ul>
 */
public final class Lines {
	private static final double NEAR = 0.07;
	private static final int LIMIT = 6000;
	/** Pieces farther apart than this belong to different lines. */
	private static final double JUMP = 8;

	private static Vec3 camera = Vec3.ZERO;
	private static Vec3 forward = new Vec3(0, 0, 1);
	private static float scale = 1f;
	private static float width = 1f;
	private static float opacity = 1f;
	private static float glow;
	private static int anim;
	private static float time;
	private static double range = 64;
	private static int drawn;
	private static int last;

	private Lines() {
	}

	/** Reads the settings and the camera, once per frame. */
	public static void frame(Minecraft mc) {
		last = drawn;
		drawn = 0;
		var cam = mc.gameRenderer.getMainCamera();
		camera = cam.position();
		var f = cam.forwardVector();
		forward = new Vec3(f.x(), f.y(), f.z());
		scale = pixels(mc.getWindow().getHeight());
		width = VoidConfig.f("lines.width");
		opacity = VoidConfig.f("lines.opacity");
		boolean fast = VoidConfig.flag("lines.fast") || Perf.low();
		glow = fast ? 0f : VoidConfig.f("lines.glow");
		anim = fast ? 0 : VoidConfig.i("lines.anim");
		time = Fx.time() * VoidConfig.f("lines.speed");
		range = VoidConfig.num("lines.range");
	}

	/** Width of a line on a screen of this height, compared to Full HD. */
	public static float pixels(int height) {
		return Math.max(1f, height / 1080f);
	}

	/** Lines in the last finished frame. */
	public static int count() {
		return last;
	}

	/**
	 * Cuts a piece at the plane in front of the camera.
	 *
	 * @return {start, end} or null when nothing of it is in front of the camera
	 */
	public static Vec3[] clip(Vec3 a, Vec3 b, Vec3 camera, Vec3 forward) {
		double da = a.subtract(camera).dot(forward) - NEAR;
		double db = b.subtract(camera).dot(forward) - NEAR;
		if (!Double.isFinite(da) || !Double.isFinite(db) || da <= 0 && db <= 0) {
			return null;
		}
		if (da < 0) {
			a = a.lerp(b, da / (da - db));
		} else if (db < 0) {
			b = b.lerp(a, db / (db - da));
		}
		return new Vec3[] {a, b};
	}

	/** One straight line. along: distance from the start of the whole shape, so that movement runs over corners. */
	public static void seg(Vec3 a, Vec3 b, int rgb, float alpha, float w, double along) {
		double length = a.distanceTo(b);
		if (!(length > 1e-4) || alpha <= 0.01f || drawn > LIMIT) {
			return;
		}
		if (a.distanceToSqr(camera) > range * range && b.distanceToSqr(camera) > range * range) {
			return;
		}
		if (anim < 2) {
			float k = anim == 1 ? 0.62f + 0.38f * (float) Math.sin(time * 4) : 1f;
			piece(a, b, rgb, alpha * k, w);
			return;
		}
		// flow and dashes need short pieces
		double step = anim == 2 ? 0.22 : 0.3;
		int n = (int) Math.max(1, Math.min(48, Math.ceil(length / step)));
		if (anim == 3) {
			double unit = 0.5;
			double shift = time * 1.2;
			double from = Math.floor((along - shift) / unit) * unit + shift;
			for (double s = from; s < along + length; s += unit) {
				double s0 = Math.max(0, (s - along) / length);
				double s1 = Math.min(1, (s + unit * 0.6 - along) / length);
				if (s1 > s0) {
					piece(a.lerp(b, s0), a.lerp(b, s1), rgb, alpha, w);
				}
			}
			return;
		}
		for (int i = 0; i < n; i++) {
			double mid = along + length * (i + 0.5) / n;
			float k = 0.5f + 0.5f * (float) Math.sin(mid * 2.6 - time * 5);
			k *= k;
			piece(a.lerp(b, i / (double) n), a.lerp(b, (i + 1) / (double) n), Theme.mix(rgb, 0xFFFFFF, 0.45f * k), alpha * (0.45f + 0.55f * k), w * (0.8f + 0.4f * k));
		}
	}

	private static void piece(Vec3 a, Vec3 b, int rgb, float alpha, float w) {
		Vec3[] c = clip(a, b, camera, forward);
		if (c == null) {
			return;
		}
		double d = Math.sqrt(Math.min(c[0].distanceToSqr(camera), c[1].distanceToSqr(camera)));
		// far lines get thinner, otherwise they cover what they mark
		float far = (float) Math.max(0.4, Math.min(1.0, 18 / Math.max(1, d)));
		float px = Math.max(1f, w * width * scale * far);
		float al = alpha * opacity;
		if (glow > 0.03f) {
			line(c[0], c[1], rgb, 0.17f * glow * al, px * 5f);
			line(c[0], c[1], rgb, 0.34f * glow * al, px * 2.6f);
		}
		line(c[0], c[1], rgb, al, px);
	}

	private static void line(Vec3 a, Vec3 b, int rgb, float alpha, float px) {
		int argb = Theme.argb(rgb, alpha);
		if ((argb >>> 24) >= 3) {
			drawn++;
			Gizmos.line(a, b, argb, px);
		}
	}

	/** Straight light that is also visible through walls, only for the waypoints of the player. */
	public static void beam(Vec3 a, Vec3 b, int rgb, float alpha, float w) {
		Vec3[] c = clip(a, b, camera, forward);
		if (c != null) {
			float px = w * width * scale;
			if (glow > 0.03f) {
				Gizmos.line(c[0], c[1], Theme.argb(rgb, 0.22f * glow * alpha), px * 3f).setAlwaysOnTop();
			}
			drawn++;
			Gizmos.line(c[0], c[1], Theme.argb(rgb, alpha * opacity), px).setAlwaysOnTop();
		}
	}

	/** Edges of a box. */
	public static void box(AABB q, int rgb, float alpha, float w) {
		Vec3[] v = {new Vec3(q.minX, q.minY, q.minZ), new Vec3(q.maxX, q.minY, q.minZ), new Vec3(q.maxX, q.minY, q.maxZ), new Vec3(q.minX, q.minY, q.maxZ),
			new Vec3(q.minX, q.maxY, q.minZ), new Vec3(q.maxX, q.maxY, q.minZ), new Vec3(q.maxX, q.maxY, q.maxZ), new Vec3(q.minX, q.maxY, q.maxZ)};
		double along = 0;
		for (int i = 0; i < 4; i++) {
			int n = (i + 1) % 4;
			seg(v[i], v[n], rgb, alpha, w, along);
			seg(v[i + 4], v[n + 4], rgb, alpha, w, along);
			seg(v[i], v[i + 4], rgb, alpha, w, along);
			along += v[i].distanceTo(v[n]);
		}
	}

	/** Closed line around a point, flat on the ground. corners 0 = as round as it needs to be. */
	public static void circle(Vec3 at, double radius, double turn, int corners, java.util.function.Function<Float, Integer> color, float alpha, float w) {
		int n = corners > 0 ? corners : (int) Math.max(14, Math.min(48, radius * (glow > 0 ? 26 : 16)));
		Vec3 old = null;
		double along = 0;
		for (int i = 0; i <= n; i++) {
			double a = turn + Math.PI * 2 * i / n;
			Vec3 p = at.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
			if (old != null) {
				seg(old, p, color.apply(i / (float) n), alpha, w, along);
				along += old.distanceTo(p);
			}
			old = p;
		}
	}

	/** Line through many points. color and alpha get the number of the point. */
	public static void path(List<Vec3> points, IntUnaryOperator color, java.util.function.IntFunction<Float> alpha, float w) {
		double along = 0;
		for (int i = 1; i < points.size(); i++) {
			Vec3 a = points.get(i - 1);
			Vec3 b = points.get(i);
			double d = a.distanceTo(b);
			if (d > JUMP) {
				along = 0;
				continue;
			}
			seg(a, b, color.applyAsInt(i), alpha.apply(i), w, along);
			along += d;
		}
	}
}
