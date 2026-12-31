package de.voidvisuals.client.cosmetics;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Everything that moves on one player: wings, swinging parts and the cape. Lives as long as the player is visible. */
public final class Motion {
	/** What the player is doing, read from the entity or set by the preview. */
	static final class Input {
		final Cloth.Body body = new Cloth.Body();
		/** From the head to the world, relative to the entity. */
		final Matrix4f head = new Matrix4f();
		boolean ground = true;
		boolean gliding;
		boolean swimming;
		boolean sneaking;
		boolean sitting;
		/** Extra speed in blocks per second, used by the preview because it stands still. */
		float forward;
		float up;
	}

	private static final int HISTORY = 24;
	private static final float STEP = 1 / 60f;

	/** A weight on a spring that is pulled along. */
	private static final class Follow {
		private double px;
		private double py;
		private double pz;
		private boolean fresh = true;
		private final Vector3f lag = new Vector3f();
		private final Vector3f speed = new Vector3f();
		private final Vector3f old = new Vector3f();
		final float[] past = new float[HISTORY * 3];
		private float left;
		int at;

		void step(double x, double y, double z, Vector3f air, float dt) {
			if (fresh || Math.abs(x - px) + Math.abs(y - py) + Math.abs(z - pz) > 8) {
				px = x;
				py = y;
				pz = z;
				lag.zero();
				speed.zero();
				old.zero();
				fresh = false;
				return;
			}
			Vector3f v = new Vector3f((float) ((x - px) / dt), (float) ((y - py) / dt), (float) ((z - pz) / dt));
			px = x;
			py = y;
			pz = z;
			left += Math.min(dt, 0.25f);
			while (left >= STEP) {
				left -= STEP;
				// smooth speed of the anchor and its change
				Vector3f now = new Vector3f(old).lerp(v, 0.35f);
				float ax = (now.x - old.x) / STEP;
				float ay = (now.y - old.y) / STEP;
				float az = (now.z - old.z) / STEP;
				old.set(now);
				float wx = now.x - air.x;
				float wy = now.y - air.y;
				float wz = now.z - air.z;
				speed.x += (-lag.x * 95 - speed.x * 9.5f - ax * 1.1f - wx * 9f) * STEP;
				speed.y += (-lag.y * 95 - speed.y * 9.5f - ay * 0.7f - wy * 6f) * STEP;
				speed.z += (-lag.z * 95 - speed.z * 9.5f - az * 1.1f - wz * 9f) * STEP;
				lag.fma(STEP, speed);
				if (lag.length() > 1.35f) {
					lag.normalize(1.35f);
				}
				at = (at + 1) % HISTORY;
				past[at * 3] = lag.x;
				past[at * 3 + 1] = lag.y;
				past[at * 3 + 2] = lag.z;
			}
		}
	}

	/** Values for drawing one frame, does not change afterwards. */
	static final class Pose {
		float time;
		float spread;
		float beat;
		float phase;
		/** Lag of the head and the body for seven points in time, already turned into the space of the part. */
		final Vector3f[] head = new Vector3f[7];
		final Vector3f[] body = new Vector3f[7];
		/** Speed over the ground in blocks per second. */
		float speed;
		float[] cape;
		int cols;
		int rows;
	}

	private final Follow head = new Follow();
	private final Follow body = new Follow();
	private float time;
	private float spread = 0.4f;
	private float spreadSpeed;
	private float beat = 0.1f;
	private float rate = 0.3f;
	private float phase;
	private float air;
	private float landing;
	private double lx;
	private double ly;
	private double lz;
	private boolean fresh = true;
	private float speed;
	private float climb;
	Cloth cloth;
	/** Game time of the last step in seconds. */
	double clock = -1;
	long frame;
	Pose pose;

	/** Name of the current wing animation, for the tests. */
	String wing = "idle";

	void update(Input in, float dt) {
		time += dt;
		Cloth.Body b = in.body;
		if (fresh || Math.abs(b.x - lx) + Math.abs(b.y - ly) + Math.abs(b.z - lz) > 8) {
			lx = b.x;
			ly = b.y;
			lz = b.z;
			fresh = false;
		}
		float k = Math.min(1, dt * 12);
		speed += ((float) Math.hypot(b.x - lx, b.z - lz) / dt + in.forward - speed) * k;
		climb += ((float) (b.y - ly) / dt + in.up - climb) * k;
		lx = b.x;
		ly = b.y;
		lz = b.z;
		wings(in, dt);
		Vector3f wind = new Vector3f(b.airX, b.airY, b.airZ);
		Vector3f a = in.head.transformPosition(new Vector3f(0, -0.7f, 0.12f));
		head.step(b.x + a.x, b.y + a.y, b.z + a.z, wind, dt);
		new Matrix4f(b.model).mul(b.chest).transformPosition(a.set(0, 0.35f, 0.3f));
		body.step(b.x + a.x, b.y + a.y, b.z + a.z, wind, dt);
	}

	private void wings(Input in, float dt) {
		dt = Math.min(dt, 0.25f);
		boolean flying = !in.ground && !in.swimming && !in.sitting;
		if (flying) {
			air += dt;
		} else {
			if (air > 0.35f && in.ground) {
				landing = 1;
			}
			air = 0;
		}
		landing = Math.max(0, landing - dt * 1.9f);
		float s;
		float b;
		float r;
		if (in.gliding) {
			wing = "gliding";
			s = 1.08f;
			b = climb > 0 ? 0.55f : 0.16f;
			r = climb > 0 ? 1.1f : 0.45f;
		} else if (air > 0.08f) {
			wing = "flying";
			if (climb > 1.5f) {
				s = 1.05f;
				b = 1.05f;
				r = 2.3f;
			} else if (climb > -2.5f) {
				s = 1;
				b = 0.85f;
				r = 1.35f + Math.min(1, speed * 0.05f);
			} else {
				s = 1.12f;
				b = 0.30f;
				r = 1.7f;
			}
		} else if (landing > 0) {
			wing = "landing";
			s = 0.55f + 0.6f * landing;
			b = 0.55f * landing;
			r = 1.9f;
		} else if (in.swimming) {
			wing = "swimming";
			s = 0.08f;
			b = 0.18f;
			r = 0.7f;
		} else if (in.sneaking || in.sitting) {
			wing = "sneaking";
			s = 0.12f;
			b = 0.05f;
			r = 0.25f;
		} else if (speed > 5) {
			wing = "running";
			s = 0.42f;
			b = 0.24f;
			r = 1.5f;
		} else if (speed > 0.7f) {
			wing = "walking";
			s = 0.55f;
			b = 0.15f;
			r = 0.9f;
		} else {
			wing = "idle";
			s = 0.66f;
			b = 0.13f;
			r = 0.27f;
		}
		// the wings swing softly into their new position
		float h = Math.min(dt, 0.05f);
		spreadSpeed += ((s - spread) * 70 - spreadSpeed * 10) * h;
		spread += spreadSpeed * h;
		beat += (b - beat) * Math.min(1, dt * 7);
		rate += (r - rate) * Math.min(1, dt * 6);
		phase = (phase + dt * rate * 6.2831855f) % 6.2831855f;
	}

	/** Freezes the current state for drawing. */
	Pose snapshot(Input in) {
		Pose p = new Pose();
		p.time = time;
		p.spread = spread;
		p.beat = beat;
		p.phase = phase;
		p.speed = speed;
		Matrix4f toHead = new Matrix4f(in.head).invert();
		Matrix4f toBody = new Matrix4f(in.body.model).mul(in.body.chest).invert();
		for (int i = 0; i < 7; i++) {
			p.head[i] = past(head, i * 3, toHead);
			p.body[i] = past(body, i * 3, toBody);
		}
		if (cloth != null) {
			p.cape = cloth.local.clone();
			p.cols = cloth.cols;
			p.rows = cloth.rows;
		}
		return p;
	}

	private static Vector3f past(Follow f, int ago, Matrix4f turn) {
		int i = Math.floorMod(f.at - ago, HISTORY) * 3;
		Vector3f v = new Vector3f(f.past[i], f.past[i + 1], f.past[i + 2]);
		float l = v.length();
		if (l < 1e-4f) {
			return v.zero();
		}
		return turn.transformDirection(v).normalize(l);
	}
}
