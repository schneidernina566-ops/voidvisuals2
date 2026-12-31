package de.voidvisuals.client.vfx;

import de.voidvisuals.client.Perf;
import de.voidvisuals.client.VoidConfig;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** Effects of VFX Studio 2.0: five auras, floating particles, rings, circles, lightning and portals. */
public final class Effects {
	private record Trace(Vec3 at, long time) {
	}

	private record Bolt(List<Vec3> points, String id, long born, int life) {
	}

	private record Wave(Vec3 at, String id, long born, int life, double from, double to) {
	}

	private record Gate(Vec3 at, long born) {
	}

	private static final ArrayDeque<Trace> TRAIL = new ArrayDeque<>();
	private static final java.util.Map<Integer, ArrayDeque<Trace>> SHOTS = new java.util.HashMap<>();
	private static final List<Bolt> BOLTS = new ArrayList<>();
	private static final List<Wave> WAVES = new ArrayList<>();
	private static final List<Gate> GATES = new ArrayList<>();
	private static final int GATE_LIFE = 2600;
	private static int ticks;
	private static Vec3 lastPos;
	private static Object lastLevel;
	private static Vec3 lastBolt;
	private static boolean sneaking;

	private Effects() {
	}

	private static boolean on(String id) {
		return VoidConfig.get().isOn(id);
	}

	/** Nothing in front of the eyes while you look through them. */
	private static double top(Minecraft mc, LocalPlayer p) {
		return mc.options.getCameraType().isFirstPerson() ? p.getBbHeight() * 0.55 : p.getBbHeight();
	}

	/** Circle around a target when it is hit. */
	public static void hit(Entity target) {
		if (on("hit_rings") && WAVES.size() < 24) {
			int style = VoidConfig.i("hit_rings.type");
			Vec3 at = target.position();
			double r = target.getBbWidth() * 0.5;
			long now = Util.getMillis();
			if (style != 1) {
				WAVES.add(new Wave(at.add(0, target.getBbHeight() * 0.5, 0), "hit_rings", now, 420, r, r + 1.1));
			}
			if (style != 0) {
				WAVES.add(new Wave(at.add(0, 0.06, 0), "hit_rings", now, 560, r * 0.6, r + 1.7));
			}
			if (style == 2) {
				WAVES.add(new Wave(at.add(0, target.getBbHeight() * 0.95, 0), "hit_rings", now + 60, 420, r, r + 0.8));
			}
		}
	}

	public static void clear() {
		TRAIL.clear();
		SHOTS.clear();
		BOLTS.clear();
		WAVES.clear();
		GATES.clear();
		lastPos = null;
		lastBolt = null;
	}

	// ----- per tick --------------------------------------------------------------------------------

	public static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (mc.level == null || p == null) {
			clear();
			lastLevel = null;
			return;
		}
		if (mc.isPaused()) {
			return;
		}
		ticks++;
		RandomSource r = mc.level.random;
		Vec3 at = p.position();
		boolean newWorld = lastLevel != mc.level;
		boolean jumped = lastPos != null && lastPos.distanceToSqr(at) > 64;
		if (newWorld || jumped) {
			TRAIL.clear();
			lastBolt = null;
			if (on("portal_fx") && VoidConfig.i("portal_fx.trigger") != 1 && lastLevel != null) {
				if (jumped && !newWorld) {
					gate(lastPos);
				}
				gate(at);
			}
			if (newWorld) {
				SHOTS.clear();
				BOLTS.clear();
				WAVES.clear();
			}
		}
		lastLevel = mc.level;
		Vec3 old = lastPos == null || jumped || newWorld ? at : lastPos;
		lastPos = at;
		if (p.isSpectator() || p.isInvisible()) {
			return;
		}
		double top = top(mc, p);
		if (on("aura_purple")) {
			purple(new Vfx.Look("aura_purple"), at, top, r);
		}
		if (on("aura_energy")) {
			energy(new Vfx.Look("aura_energy"), at, top, r);
		}
		if (on("aura_lightning")) {
			lightning(new Vfx.Look("aura_lightning"), at, top, r);
		}
		if (on("aura_shadow")) {
			shadow(new Vfx.Look("aura_shadow"), at, top, r);
		}
		if (on("aura_rainbow")) {
			rainbow(new Vfx.Look("aura_rainbow"), at, top, r);
		}
		if (on("float_particles")) {
			floating(new Vfx.Look("float_particles"), at, r);
		}
		if (on("lightning_trail")) {
			lightningTrail(new Vfx.Look("lightning_trail"), old, at, p, r);
		}
		if (on("line_trail")) {
			lineTrail(mc, p, at);
		} else {
			TRAIL.clear();
			SHOTS.clear();
		}
		if (on("portal_fx")) {
			boolean sneak = p.isShiftKeyDown();
			if (sneak && !sneaking && VoidConfig.i("portal_fx.trigger") != 0) {
				gate(at);
			}
			sneaking = sneak;
			portals(new Vfx.Look("portal_fx"), r);
		} else {
			GATES.clear();
		}
	}

	private static void gate(Vec3 at) {
		if (GATES.size() < 4) {
			GATES.add(new Gate(at, Util.getMillis()));
		}
	}

	/** Two strands that wind up slowly, with soft lights between them. */
	private static void purple(Vfx.Look l, Vec3 at, double top, RandomSource r) {
		double t = ticks * 0.13 * l.speed;
		for (int i = 0; i < 2; i++) {
			double u = (t * 0.16 + i * 0.5) % 1.0;
			double a = u * Math.PI * 3.4 + t * 0.4 + i * Math.PI;
			for (int k = l.count(1.6, r); k > 0; k--) {
				double q = Math.max(0, u - r.nextDouble() * 0.05);
				Vfx.spawn(l, at.x + Math.cos(a) * 0.82, at.y + q * top, at.z + Math.sin(a) * 0.82, 0, 0.008, 0, 24, 0f, 0.95f);
			}
		}
		Vfx.Look soft = new Vfx.Look(l, "orb", 0.7f);
		for (int k = l.count(0.9, r); k > 0; k--) {
			double a = r.nextDouble() * Math.PI * 2;
			double d = 0.55 + r.nextDouble() * 0.45;
			Vfx.spawn(soft, at.x + Math.cos(a) * d, at.y + r.nextDouble() * top * 0.7, at.z + Math.sin(a) * d, 0, 0.022, 0, 28, 0f, 0.98f);
		}
	}

	/** Fast streams that shoot upwards and a wave on the ground every second and a half. */
	private static void energy(Vfx.Look l, Vec3 at, double top, RandomSource r) {
		double t = ticks * 0.42 * l.speed;
		int arms = 4;
		for (int i = 0; i < arms; i++) {
			double a = t + Math.PI * 2 * i / arms;
			for (int k = l.count(0.9, r); k > 0; k--) {
				double h = 0.5 + 0.42 * Math.sin(t * 0.7 + i * 1.7);
				Vfx.spawn(l, at.x + Math.cos(a) * 0.9, at.y + h * top, at.z + Math.sin(a) * 0.9, -Math.sin(a) * 0.05, 0.03, Math.cos(a) * 0.05, 10, 0f, 0.86f);
			}
		}
		for (int k = l.count(0.7, r); k > 0; k--) {
			double a = r.nextDouble() * Math.PI * 2;
			Vfx.spawn(new Vfx.Look(l, "orb", 0.8f), at.x + Math.cos(a) * 0.75, at.y + 0.05, at.z + Math.sin(a) * 0.75, 0, 0.16 + r.nextDouble() * 0.08, 0, (int) (4 + top * 3), 0f, 0.96f);
		}
		if (ticks % Math.max(8, Math.round(30 / l.speed)) == 0 && WAVES.size() < 24) {
			WAVES.add(new Wave(at.add(0, 0.07, 0), "aura_energy", Util.getMillis(), 700, 0.4, 2.1));
		}
	}

	/** Zigzag line between two points. */
	static List<Vec3> zigzag(Vec3 a, Vec3 b, double rough, RandomSource r) {
		int n = Math.max(3, (int) Math.min(14, a.distanceTo(b) * 5));
		List<Vec3> pts = new ArrayList<>();
		for (int i = 0; i <= n; i++) {
			Vec3 q = a.lerp(b, i / (double) n);
			double k = i == 0 || i == n ? 0 : rough;
			pts.add(q.add((r.nextDouble() - 0.5) * k, (r.nextDouble() - 0.5) * k, (r.nextDouble() - 0.5) * k));
		}
		return pts;
	}

	private static void bolt(List<Vec3> pts, String id, int life) {
		if (BOLTS.size() < 40) {
			BOLTS.add(new Bolt(pts, id, Util.getMillis(), life));
		}
	}

	private static void lightning(Vfx.Look l, Vec3 at, double top, RandomSource r) {
		for (int k = l.count(0.34 * l.speed, r); k > 0; k--) {
			double a = r.nextDouble() * Math.PI * 2;
			double b = a + (r.nextBoolean() ? 1 : -1) * (0.7 + r.nextDouble() * 1.3);
			double y0 = r.nextDouble() * top;
			double y1 = Mth.clamp(y0 + (r.nextDouble() - 0.5) * 1.3, 0.02, top);
			double d = 0.72 + r.nextDouble() * 0.3;
			Vec3 from = at.add(Math.cos(a) * d, y0, Math.sin(a) * d);
			Vec3 mid = at.add(Math.cos((a + b) / 2) * d * 1.15, (y0 + y1) / 2, Math.sin((a + b) / 2) * d * 1.15);
			Vec3 to = at.add(Math.cos(b) * d, y1, Math.sin(b) * d);
			List<Vec3> pts = zigzag(from, mid, 0.22, r);
			pts.addAll(zigzag(mid, to, 0.22, r));
			bolt(pts, "aura_lightning", 170);
			Vfx.burst(l, to, 1.6, 0.08, 0.02);
		}
		for (int k = l.count(0.6, r); k > 0; k--) {
			double a = r.nextDouble() * Math.PI * 2;
			Vfx.spawn(new Vfx.Look(l, "sparkle", 0.7f), at.x + Math.cos(a) * 0.85, at.y + r.nextDouble() * top, at.z + Math.sin(a) * 0.85, 0, 0.01, 0, 9, 0f, 0.9f);
		}
	}

	/** Dark smoke at the feet and thin wisps that rise from it. */
	private static void shadow(Vfx.Look l, Vec3 at, double top, RandomSource r) {
		Vfx.Look smoke = new Vfx.Look("smoke", 2, Vfx.Look.color(l.mode, l.c1, l.c2, l.c3, 0), 0x05030A, l.amount, l.speed, l.size * 2.6f, 0f, l.opacity * 0.6f, l.quality);
		for (int k = smoke.count(l.fast ? 1 : 2.2, r); k > 0; k--) {
			double a = r.nextDouble() * Math.PI * 2;
			double d = 0.25 + r.nextDouble() * 0.7;
			Vfx.spawn(smoke, at.x + Math.cos(a) * d, at.y + 0.05 + r.nextDouble() * 0.25, at.z + Math.sin(a) * d, Math.cos(a) * 0.012, 0.012, Math.sin(a) * 0.012, 26, 0f, 0.95f);
		}
		for (int i = 0; i < 3; i++) {
			double a = ticks * 0.07 * l.speed + i * 2.094;
			double u = (ticks * 0.02 * l.speed + i / 3.0) % 1.0;
			for (int k = l.count(0.8, r); k > 0; k--) {
				Vfx.spawn(l, at.x + Math.cos(a + u * 3) * (0.85 - 0.3 * u), at.y + u * top, at.z + Math.sin(a + u * 3) * (0.85 - 0.3 * u), 0, 0.01, 0, 18, 0f, 0.95f);
			}
		}
	}

	/** Three rings in all colors that slide past each other. */
	private static void rainbow(Vfx.Look l, Vec3 at, double top, RandomSource r) {
		double t = ticks * 0.2 * l.speed;
		for (int ring = 0; ring < 3; ring++) {
			double h = (0.5 + 0.45 * Math.sin(t * 0.35 + ring * 2.1)) * top;
			int n = l.count(2.4, r);
			for (int i = 0; i < n; i++) {
				double a = t * (ring == 1 ? -1 : 1) + Math.PI * 2 * i / Math.max(1, n);
				Vfx.spawn(l, at.x + Math.cos(a) * 0.88, at.y + h, at.z + Math.sin(a) * 0.88, 0, 0, 0, 13, 0f, 0.9f);
			}
		}
	}

	/** Slow lights that hang in the air close to you. */
	private static void floating(Vfx.Look l, Vec3 at, RandomSource r) {
		for (int k = l.count(0.9, r); k > 0; k--) {
			double a = r.nextDouble() * Math.PI * 2;
			double d = 1.3 + r.nextDouble() * 3.4;
			Vfx.spawn(l, at.x + Math.cos(a) * d, at.y + 0.2 + r.nextDouble() * 2.6, at.z + Math.sin(a) * d, (r.nextDouble() - 0.5) * 0.02, 0.006 + r.nextDouble() * 0.012, (r.nextDouble() - 0.5) * 0.02, 80, 0f, 0.995f);
		}
	}

	private static void lightningTrail(Vfx.Look l, Vec3 old, Vec3 at, LocalPlayer p, RandomSource r) {
		if (old.distanceToSqr(at) < 0.0009) {
			lastBolt = null;
			return;
		}
		Vec3 now = at.add(0, 0.12 + 0.35 * r.nextDouble(), 0);
		if (lastBolt == null) {
			lastBolt = old.add(0, 0.15, 0);
		}
		if (lastBolt.distanceTo(now) > 0.45) {
			bolt(zigzag(lastBolt, now, 0.26, r), "lightning_trail", Math.round(520 / Math.max(0.3f, l.speed)));
			if (l.count(0.5, r) > 0) {
				Vec3 side = now.add((r.nextDouble() - 0.5) * 1.1, r.nextDouble() * 0.7, (r.nextDouble() - 0.5) * 1.1);
				bolt(zigzag(now, side, 0.18, r), "lightning_trail", 260);
			}
			Vfx.burst(l, now, 1.2, 0.06, 0.05);
			lastBolt = now;
		}
	}

	private static void lineTrail(Minecraft mc, LocalPlayer p, Vec3 at) {
		long now = Util.getMillis();
		long life = (long) (VoidConfig.f("line_trail.length") * 1000);
		int who = VoidConfig.i("line_trail.who");
		if (who != 1) {
			Trace last = TRAIL.peekLast();
			if (last == null || last.at.distanceToSqr(at) > 0.0025) {
				TRAIL.addLast(new Trace(at, now));
			}
		} else {
			TRAIL.clear();
		}
		TRAIL.removeIf(t -> now - t.time > life);
		if (who != 0) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof Projectile q && q.getOwner() == p) {
					ArrayDeque<Trace> d = SHOTS.computeIfAbsent(e.getId(), k -> new ArrayDeque<>());
					Trace last = d.peekLast();
					if (last == null || last.at.distanceToSqr(e.position()) > 0.01) {
						d.addLast(new Trace(e.position(), now));
					}
				}
			}
		} else {
			SHOTS.clear();
		}
		SHOTS.values().forEach(d -> d.removeIf(t -> now - t.time > life));
		SHOTS.values().removeIf(ArrayDeque::isEmpty);
	}

	/** Particles that are pulled into an open portal. */
	private static void portals(Vfx.Look l, RandomSource r) {
		long now = Util.getMillis();
		GATES.removeIf(g -> now - g.born > GATE_LIFE);
		for (Gate g : GATES) {
			float open = open(g, now);
			for (int k = l.count(5 * open, r); k > 0; k--) {
				double a = r.nextDouble() * Math.PI * 2;
				double d = 1.0 + r.nextDouble() * 0.5;
				double y = r.nextDouble() * 1.9;
				Vfx.spawn(l, g.at.x + Math.cos(a) * d, g.at.y + 0.1 + y, g.at.z + Math.sin(a) * d, -Math.cos(a) * 0.07 - Math.sin(a) * 0.06, 0.01, -Math.sin(a) * 0.07 + Math.cos(a) * 0.06, 14, 0f, 0.95f);
			}
		}
	}

	/** 0..1..0 while a portal opens and closes. */
	private static float open(Gate g, long now) {
		float u = (now - g.born) / (float) GATE_LIFE;
		return Math.max(0f, Math.min(1f, Math.min(u * 6f, (1f - u) * 3f)));
	}

	// ----- per frame: everything made of lines -------------------------------------------------------

	public static void frame(Minecraft mc, float partial) {
		LocalPlayer p = mc.player;
		if (p == null) {
			return;
		}
		long now = Util.getMillis();
		Vec3 at = p.getPosition(partial);
		boolean visible = !p.isSpectator() && !p.isInvisible();
		if (visible && on("energy_rings")) {
			Vfx.Look l = new Vfx.Look("energy_rings");
			double top = top(mc, p);
			int n = Math.max(1, Math.round(3 * l.amount * (l.fast ? 0.5f : 1f)));
			float t = (now % 1_000_000) / 1000f * l.speed;
			for (int i = 0; i < Math.min(9, n); i++) {
				double u = (t * 0.45 + i / (double) n) % 1.0;
				float a = l.opacity * (float) Math.min(1, Math.min(u * 6, (1 - u) * 6));
				double wide = (0.62 + 0.16 * Math.sin(u * Math.PI)) * l.size * pulse(l, t + i);
				int shift = i;
				Lines.circle(at.add(0, 0.05 + u * top, 0), wide, t + i, 0, q -> l.color(l.mode == 3 ? q : (float) Math.abs(Math.sin(q * Math.PI + shift))), a, 2.6f);
			}
		}
		if (visible && on("anim_circles") && (p.onGround() || !VoidConfig.flag("anim_circles.ground"))) {
			circles(new Vfx.Look("anim_circles"), at.add(0, 0.03, 0), now);
		}
		WAVES.removeIf(w -> now - w.born > w.life);
		for (Wave w : WAVES) {
			if (now < w.born) {
				continue;
			}
			Vfx.Look l = new Vfx.Look(w.id);
			float u = (now - w.born) / (float) w.life;
			float out = 1 - (1 - u) * (1 - u) * (1 - u);
			Lines.circle(w.at, (w.from + (w.to - w.from) * out) * l.size, u, 0, q -> l.color(l.mode == 3 ? q : u), (1 - u) * l.opacity, 4.5f * (1 - 0.6f * u));
		}
		Iterator<Bolt> it = BOLTS.iterator();
		while (it.hasNext()) {
			Bolt b = it.next();
			float u = (now - b.born) / (float) b.life;
			if (u >= 1) {
				it.remove();
				continue;
			}
			Vfx.Look l = new Vfx.Look(b.id);
			float flicker = Perf.motion() < 1 ? 1f : 0.7f + 0.3f * (float) Math.sin(now * 0.07 + b.points.size());
			int outer = l.color(u);
			Lines.path(b.points, i -> outer, i -> (1 - u) * flicker * l.opacity, 4.2f * l.size);
			Lines.path(b.points, i -> de.voidvisuals.client.ui.Theme.mix(outer, 0xFFFFFF, 0.75f), i -> (1 - u) * l.opacity, 1.5f * l.size);
		}
		if (on("line_trail")) {
			Vfx.Look l = new Vfx.Look("line_trail");
			long life = (long) (VoidConfig.f("line_trail.length") * 1000);
			double h = VoidConfig.f("line_trail.height");
			trace(TRAIL, l, now, life, h, TRAIL.isEmpty() ? null : at);
			SHOTS.values().forEach(d -> trace(d, l, now, life, 0.1, null));
		}
		for (Gate g : GATES) {
			portal(new Vfx.Look("portal_fx"), g, now);
		}
	}

	private static double pulse(Vfx.Look l, float t) {
		return l.anim == 1 ? 1 + 0.12 * Math.sin(t * 5) : 1;
	}

	private static void trace(ArrayDeque<Trace> d, Vfx.Look l, long now, long life, double height, Vec3 end) {
		if (d.size() < 2) {
			return;
		}
		List<Vec3> pts = new ArrayList<>();
		List<Float> age = new ArrayList<>();
		for (Trace t : d) {
			pts.add(t.at.add(0, height, 0));
			age.add(1f - (now - t.time) / (float) life);
		}
		if (end != null) {
			// up to the place where the player is drawn in this frame
			pts.set(pts.size() - 1, end.add(0, height, 0));
		}
		Lines.path(pts, i -> l.color(l.mode == 3 ? i * 0.02f + now % 100_000 / 4000f : 1 - age.get(i)), i -> Math.max(0f, age.get(i)) * l.opacity, 3.6f * l.size);
	}

	/** Rotating magic circle at the feet. */
	private static void circles(Vfx.Look l, Vec3 at, long now) {
		float t = (now % 1_000_000) / 1000f * l.speed;
		double r = 1.15 * l.size * pulse(l, t);
		java.util.function.Function<Float, Integer> c = q -> l.color(l.mode == 3 ? q + t * 0.1f : (float) Math.abs(Math.sin(q * Math.PI * 2 + t)));
		int style = VoidConfig.i("anim_circles.type");
		float a = l.opacity;
		Lines.circle(at, r, t * 0.4, 0, c, a, 3f);
		if (style == 0 || style == 2) {
			Lines.circle(at, r * 0.86, -t * 0.4, 0, c, a * 0.7f, 1.6f);
			// two triangles that turn against each other
			Lines.circle(at, r * 0.86, t * 0.55, 3, c, a * 0.9f, 2f);
			Lines.circle(at, r * 0.86, -t * 0.55 + Math.PI / 3, 3, c, a * 0.9f, 2f);
		}
		if (style >= 1) {
			int n = Math.max(2, Math.round(3 * l.amount));
			for (int i = 0; i < Math.min(6, n); i++) {
				double u = (t * 0.35 + i / (double) n) % 1.0;
				Lines.circle(at, r * (0.2 + 0.8 * u), 0, 0, c, a * (float) (1 - u) * 0.8f, 2f);
			}
		}
		if (style == 2) {
			for (int i = 0; i < 8; i++) {
				double b = t * 0.4 + i * Math.PI / 4;
				Lines.seg(at.add(Math.cos(b) * r, 0, Math.sin(b) * r), at.add(Math.cos(b) * r * 1.16, 0, Math.sin(b) * r * 1.16), c.apply(i / 8f), a, 2.4f, 0);
			}
		}
	}

	private static void portal(Vfx.Look l, Gate g, long now) {
		float open = open(g, now);
		float t = (now - g.born) / 1000f * l.speed;
		for (int i = 0; i < 4; i++) {
			double u = (t * 0.5 + i / 4.0) % 1.0;
			Lines.circle(g.at.add(0, 0.05 + 0.02 * i, 0), (1.35 - 1.1 * u) * l.size * open, -t * 2 - i, 0, q -> l.color(l.mode == 3 ? q : (float) u), open * l.opacity * (float) Math.min(1, u * 4), 3f);
		}
		// arms that run into the middle
		for (int arm = 0; arm < 5; arm++) {
			List<Vec3> pts = new ArrayList<>();
			for (int k = 0; k <= 10; k++) {
				double d = 1.35 * (1 - k / 11.0) * l.size * open;
				double a = arm * 1.2566 + k * 0.26 - t * 2.4;
				pts.add(g.at.add(Math.cos(a) * d, 0.05, Math.sin(a) * d));
			}
			Lines.path(pts, k -> l.color(k / 10f), k -> open * l.opacity * (1 - k / 12f) * 0.85f, 2.4f);
		}
		double rise = (t * 0.9) % 1.0;
		Lines.circle(g.at.add(0, rise * 2.2, 0), 0.8 * l.size * open, t, 0, q -> l.color(q), open * l.opacity * (float) (1 - rise), 2.4f);
	}
}
