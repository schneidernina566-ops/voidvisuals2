package de.voidvisuals.client.ui;

import de.voidvisuals.client.Perf;
import de.voidvisuals.client.VoidConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/** Animation engine of the menu: smooth values, ripples, light sweeps and particle bursts. */
public final class Fx {
	private record Ripple(float x, float y, float cx, float cy, float w, float h, long at) {
	}

	private static final class Spark {
		float x;
		float y;
		float vx;
		float vy;
		float size;
		float life;
		float max;
		int color;
		String shape;
	}

	private static final Map<String, Float> VALUES = new HashMap<>();
	private static final Map<String, Long> STARTED = new HashMap<>();
	private static final List<Ripple> RIPPLES = new ArrayList<>();
	private static final List<Spark> SPARKS = new ArrayList<>();
	private static final Random RANDOM = new Random();
	private static long last;
	public static float dt;

	private Fx() {
	}

	private static long menuAt;

	/** Call once at the start of every frame. */
	public static void frame() {
		menuAt = Util.getMillis();
		step(menuAt);
	}

	/** The same for the HUD. Without it nothing in the HUD would move as long as no menu is open. */
	public static void hudFrame() {
		long now = Util.getMillis();
		if (now - menuAt > 200) {
			step(now);
		}
	}

	private static void step(long now) {
		dt = Mth.clamp((now - last) / 1000f, 0f, 0.1f);
		last = now;
	}

	/** Starts value of a key, for things that come from somewhere. */
	public static void set(String key, float v) {
		VALUES.put(key, v);
	}

	/** Everything of the menu starts fresh. Values of the HUD stay, so it does not flicker. */
	public static void clear() {
		VALUES.keySet().removeIf(k -> !k.startsWith("H:"));
		STARTED.clear();
		RIPPLES.clear();
		SPARKS.clear();
	}

	public static float time() {
		return (Util.getMillis() % 10_000_000L) / 1000f;
	}

	/** Moves smoothly towards the target. speed 0 in the settings = no animation. */
	public static float to(String key, float target, String speedSetting, float rate) {
		float speed = VoidConfig.f(speedSetting);
		Float old = VALUES.get(key);
		if (old == null || speed <= 0f) {
			VALUES.put(key, target);
			return target;
		}
		float v = old + (target - old) * (1f - (float) Math.exp(-dt * rate * speed));
		if (Math.abs(target - v) < 0.0015f) {
			v = target;
		}
		VALUES.put(key, v);
		return v;
	}

	public static float hover(String key, boolean on) {
		// starts at 0 so new elements do not flash
		VALUES.putIfAbsent(key, 0f);
		float v = to(key, on ? 1f : 0f, "anim.hover", 14f);
		if (on && !STARTED.containsKey(key)) {
			STARTED.put(key, Util.getMillis());
		} else if (!on) {
			STARTED.remove(key);
		}
		return v;
	}

	public static float out(float t) {
		float u = 1f - Mth.clamp(t, 0f, 1f);
		return 1f - u * u * u;
	}

	/** Goes a little past the end and comes back. */
	public static float elastic(float t) {
		float k = Mth.clamp(t, 0f, 1f) - 1f;
		return 1f + 2.4f * k * k * k + 1.4f * k * k;
	}

	public static float bounce(float t) {
		t = Mth.clamp(t, 0f, 1f);
		return 1f - (float) (Math.abs(Math.cos(t * Math.PI * 2.5)) * Math.pow(1 - t, 2.2));
	}

	/** 0..1, slow breathing used for glow. */
	public static float pulse(float offset) {
		float s = VoidConfig.f("anim.pulse");
		return s <= 0 ? 0.7f : 0.7f + 0.3f * (float) Math.sin(time() * 2f * s + offset);
	}

	public static float floating(float offset) {
		float s = VoidConfig.f("anim.floating");
		return s <= 0 ? 0f : (float) Math.sin(time() * 1.4f * s + offset);
	}

	/** Light band that runs once over an element when the mouse enters it. */
	public static void sweep(GuiGraphics g, String key, float x, float y, float w, float h) {
		Long at = STARTED.get(key);
		float speed = VoidConfig.f("anim.sweep");
		if (at == null || speed <= 0f || Perf.low()) {
			return;
		}
		float t = (Util.getMillis() - at) / 650f * speed;
		if (t >= 1f) {
			return;
		}
		g.enableScissor(Math.round(x) + 1, Math.round(y) + 1, Math.round(x + w) - 1, Math.round(y + h) - 1);
		float band = Math.max(24f, w * 0.35f);
		Draw.tex(g, Draw.BAND, x - band + (w + band) * t, y, band, h, Draw.c(0xFFFFFF, 0.16f * (1f - t * 0.6f)));
		g.disableScissor();
	}

	public static void ripple(float x, float y, float w, float h, float cx, float cy) {
		if (VoidConfig.f("anim.ripple") > 0f) {
			RIPPLES.add(new Ripple(x, y, cx, cy, w, h, Util.getMillis()));
		}
	}

	/** Small burst of light. */
	public static void burst(float x, float y, int count, String shape) {
		float speed = VoidConfig.f("anim.burst");
		if (speed <= 0f) {
			return;
		}
		int n = Math.round(count * Math.min(1.3f, Perf.factor()));
		Theme.Palette p = Theme.p();
		for (int i = 0; i < n && SPARKS.size() < 160; i++) {
			Spark s = new Spark();
			double a = RANDOM.nextDouble() * Math.PI * 2;
			float v = 14f + RANDOM.nextFloat() * 46f;
			s.x = x;
			s.y = y;
			s.vx = (float) Math.cos(a) * v;
			s.vy = (float) Math.sin(a) * v - 10f;
			s.size = 4f + RANDOM.nextFloat() * 5f;
			s.max = (0.45f + RANDOM.nextFloat() * 0.4f) / speed;
			s.life = s.max;
			s.color = Theme.mix(p.accent(), p.accent2(), RANDOM.nextFloat());
			s.shape = shape;
			SPARKS.add(s);
		}
	}

	/** Draws running ripples and sparks on top of the menu. */
	public static void draw(GuiGraphics g, int clipTop, int clipBottom) {
		long now = Util.getMillis();
		float rs = Math.max(0.1f, VoidConfig.f("anim.ripple"));
		Iterator<Ripple> it = RIPPLES.iterator();
		while (it.hasNext()) {
			Ripple r = it.next();
			float t = (now - r.at) / 480f * rs;
			if (t >= 1f) {
				it.remove();
				continue;
			}
			float radius = Math.max(r.w, r.h) * Fx.out(t);
			g.enableScissor(Math.round(r.x) + 1, Math.round(r.y) + 1, Math.round(r.x + r.w) - 1, Math.round(r.y + r.h) - 1);
			Draw.tex(g, Draw.DISC, r.cx - radius, r.cy - radius, radius * 2, radius * 2, Draw.c(Theme.p().light(), 0.28f * (1f - t)));
			g.disableScissor();
		}
		Iterator<Spark> si = SPARKS.iterator();
		while (si.hasNext()) {
			Spark s = si.next();
			s.life -= dt;
			if (s.life <= 0f) {
				si.remove();
				continue;
			}
			float drag = (float) Math.exp(-dt * 3.2f);
			s.vx *= drag;
			s.vy = s.vy * drag + dt * 22f;
			s.x += s.vx * dt;
			s.y += s.vy * dt;
			float a = s.life / s.max;
			Draw.orb(g, s.x, s.y, s.size, Draw.c(s.color, 0.35f * a));
			Draw.shape(g, s.shape, s.x, s.y, s.size * (0.4f + 0.6f * a), s.life * 3f, Draw.c(Theme.mix(s.color, 0xFFFFFF, 0.4f), a));
		}
	}
}
