package de.voidvisuals.client.cosmetics;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Cape physics: a grid of points in the world that is held at the shoulders. Gravity, air resistance and
 * wind move it, the threads keep their length and the body pushes it away. Because the points live in the
 * world, running, jumping, turning and flying move the cloth by themselves.
 */
public final class Cloth {
	/** Everything the cloth needs to know about the body in this frame. */
	static final class Body {
		/** From the model space (blocks, y down) to the world, relative to the position of the entity. */
		final Matrix4f model = new Matrix4f();
		/** The upper body inside of the model, for example bent while sneaking. */
		final Matrix4f chest = new Matrix4f();
		double x;
		double y;
		double z;
		/** Extra air movement in the world, used by the preview for running on the spot. */
		float airX;
		float airY;
		float airZ;
		boolean water;
		/** Angle of the legs in radians, positive = to the back. */
		float right;
		float left;
		/** The legs stand further back while sneaking. */
		float legs;
		/** Distance of the cloth from the skin, larger with a chest plate. */
		float gap;
	}

	final int cols;
	final int rows;
	private final double[] p;
	private final double[] old;
	private final double[] held;
	/** Points relative to the player model in pixels, the result for drawing. */
	final float[] local;
	private boolean fresh = true;
	private double lastX;
	private double lastY;
	private double lastZ;
	private float clock;
	private final Matrix4f toChest = new Matrix4f();
	private final Matrix4f chestWorld = new Matrix4f();
	private final Matrix4f toModel = new Matrix4f();
	private final Vector3f v = new Vector3f();
	private final Quaternionf turn = new Quaternionf();

	public Cloth(int cols, int rows) {
		this.cols = cols;
		this.rows = rows;
		p = new double[cols * rows * 3];
		old = new double[cols * rows * 3];
		held = new double[cols * 3];
		local = new float[cols * rows * 3];
	}

	/** One frame. width and length in model pixels, soft 0..1, wind 0..2. */
	void step(Body b, float dt, float width, float length, float soft, float wind) {
		chestWorld.set(b.model).mul(b.chest);
		chestWorld.invert(toChest);
		b.model.invert(toModel);
		double jump = Math.abs(b.x - lastX) + Math.abs(b.y - lastY) + Math.abs(b.z - lastZ);
		if (jump > 8 || dt > 0.6f) {
			fresh = true;
		}
		float cell = width / (cols - 1);
		float line = length / (rows - 1);
		if (fresh) {
			// hang down in rest
			for (int j = 0; j < rows; j++) {
				for (int i = 0; i < cols; i++) {
					anchor(b, i, cell, width, j * line, 0.25f + 0.05f * j);
					set(p, i, j, b.x + v.x, b.y + v.y, b.z + v.z);
					set(old, i, j, b.x + v.x, b.y + v.y, b.z + v.z);
				}
			}
			for (int i = 0; i < cols * 3; i++) {
				held[i] = p[i];
			}
		}
		double fromX = fresh ? b.x : lastX;
		double fromY = fresh ? b.y : lastY;
		double fromZ = fresh ? b.z : lastZ;
		carry(b, fromX, fromY, fromZ);
		lastX = b.x;
		lastY = b.y;
		lastZ = b.z;
		dt = Math.min(dt, 0.12f);
		int n = Math.max(1, Math.min(10, Math.round(dt * 110)));
		float h = Math.max(0.0005f, dt / n);
		float scale = chestWorld.getScale(v).y / 16f;
		double lc = cell * scale;
		double lr = line * scale;
		double[] target = new double[cols * 3];
		for (int i = 0; i < cols; i++) {
			anchor(b, i, cell, width, 0, 0);
			target[i * 3] = b.x + v.x;
			target[i * 3 + 1] = b.y + v.y;
			target[i * 3 + 2] = b.z + v.z;
		}
		double g = b.water ? 3.2 : 30;
		double k = b.water ? 3.4 : 0.86;
		float bend = 0.62f - 0.56f * soft;
		// direction away from the back, used by the wind
		Vector3f back = chestWorld.transformDirection(new Vector3f(0, 0, 1)).normalize();
		Vector3f side = chestWorld.transformDirection(new Vector3f(1, 0, 0)).normalize();
		for (int s = 1; s <= n; s++) {
			clock += h;
			double f = (double) s / n;
			// where the body is in this small step
			double cx = fromX + (b.x - fromX) * f;
			double cy = fromY + (b.y - fromY) * f;
			double cz = fromZ + (b.z - fromZ) * f;
			for (int j = 1; j < rows; j++) {
				double row = (double) j / (rows - 1);
				for (int i = 0; i < cols; i++) {
					int q = (j * cols + i) * 3;
					double vx = (p[q] - old[q]) / h;
					double vy = (p[q + 1] - old[q + 1]) / h;
					double vz = (p[q + 2] - old[q + 2]) / h;
					double rx = vx - b.airX;
					double ry = vy - b.airY;
					double rz = vz - b.airZ;
					double speed = Math.sqrt(rx * rx + ry * ry + rz * rz);
					double keep = 1 / (1 + (k * speed + 2.1) * h);
					// a hard push never becomes faster than this
					if (speed * keep > 26) {
						keep = 26 / speed;
					}
					vx = b.airX + rx * keep;
					// falling through the air lifts the cloth less than running does
					vy = b.airY + ry * Math.min(26 / Math.max(1, speed), 1 / (1 + (k * 0.24 * speed + 3.0) * h)) - g * h;
					vz = b.airZ + rz * keep;
					// waves run down the cloth, stronger with more speed
					double power = wind * (1.3 + Math.min(9, speed) * 1.6) * (0.25 + row);
					double wave = Math.sin(clock * 5.2 - row * 5.5 + i * 0.55) * 0.75 + Math.sin(clock * 2.3 + i * 0.9 - row * 2.6) * 0.65 + 0.22;
					double sway = Math.sin(clock * 1.7 + row * 2.0) * 0.35;
					vx += (back.x * wave + side.x * sway) * power * h;
					vy += (back.y * wave + side.y * sway) * power * h;
					vz += (back.z * wave + side.z * sway) * power * h;
					old[q] = p[q];
					old[q + 1] = p[q + 1];
					old[q + 2] = p[q + 2];
					p[q] += vx * h;
					p[q + 1] += vy * h;
					p[q + 2] += vz * h;
				}
			}
			for (int i = 0; i < cols * 3; i++) {
				p[i] = held[i] + (target[i] - held[i]) * f;
				old[i] = p[i];
			}
			for (int it = 0; it < 3; it++) {
				for (int j = 0; j < rows; j++) {
					for (int i = 0; i < cols; i++) {
						int a = j * cols + i;
						if (i + 1 < cols) {
							link(a, a + 1, lc, 1f, j == 0, j == 0);
						}
						if (j + 1 < rows) {
							link(a, a + cols, lr, 1f, j == 0, false);
							if (i + 1 < cols) {
								double d = Math.sqrt(lc * lc + lr * lr);
								link(a, a + cols + 1, d, 0.55f, j == 0, false);
								link(a + 1, a + cols, d, 0.55f, j == 0, false);
							}
						}
						if (j + 2 < rows) {
							link(a, a + cols * 2, lr * 2, bend * 0.5f, j == 0, false);
						}
						if (i + 2 < cols) {
							link(a, a + 2, lc * 2, bend, j == 0, j == 0);
						}
					}
				}
				collide(b, cx, cy, cz);
			}
			// the last word have the threads from top to bottom, so the cape never gets longer
			for (int j = 1; j < rows; j++) {
				for (int i = 0; i < cols; i++) {
					int a = (j * cols + i) * 3;
					int u = a - cols * 3;
					double dx = p[a] - p[u];
					double dy = p[a + 1] - p[u + 1];
					double dz = p[a + 2] - p[u + 2];
					double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
					if (d > lr * 1.03) {
						double m = lr * 1.03 / d;
						p[a] = p[u] + dx * m;
						p[a + 1] = p[u + 1] + dy * m;
						p[a + 2] = p[u + 2] + dz * m;
					}
				}
			}
		}
		System.arraycopy(target, 0, held, 0, cols * 3);
		fresh = false;
		for (int i = 0; i < cols * rows; i++) {
			toModel.transformPosition(v.set((float) (p[i * 3] - b.x), (float) (p[i * 3 + 1] - b.y), (float) (p[i * 3 + 2] - b.z)));
			local[i * 3] = v.x * 16;
			local[i * 3 + 1] = v.y * 16;
			local[i * 3 + 2] = v.z * 16;
		}
	}

	/**
	 * When the player turns, the air and the shoulders take the cloth along. Without this a quick turn would
	 * leave the cape in front of the body and throw it into the air.
	 */
	private void carry(Body b, double fx, double fy, double fz) {
		Quaternionf now = chestWorld.getNormalizedRotation(new Quaternionf());
		if (!fresh) {
			Quaternionf change = new Quaternionf(now).mul(new Quaternionf(turn).conjugate());
			if (change.w < 0) {
				change.set(-change.x, -change.y, -change.z, -change.w);
			}
			float angle = change.angle();
			if (angle > 0.01f) {
				float share = 0.35f + 0.55f * Math.min(1, angle / 0.8f);
				Quaternionf part = new Quaternionf().slerp(change, share);
				Vector3f d = new Vector3f();
				for (int i = 0; i < cols * rows; i++) {
					part.transform(d.set((float) (p[i * 3] - fx), (float) (p[i * 3 + 1] - fy), (float) (p[i * 3 + 2] - fz)));
					double nx = fx + d.x;
					double ny = fy + d.y;
					double nz = fz + d.z;
					old[i * 3] += nx - p[i * 3];
					old[i * 3 + 1] += ny - p[i * 3 + 1];
					old[i * 3 + 2] += nz - p[i * 3 + 2];
					p[i * 3] = nx;
					p[i * 3 + 1] = ny;
					p[i * 3 + 2] = nz;
				}
				for (int i = 0; i < cols; i++) {
					part.transform(d.set((float) (held[i * 3] - fx), (float) (held[i * 3 + 1] - fy), (float) (held[i * 3 + 2] - fz)));
					held[i * 3] = fx + d.x;
					held[i * 3 + 1] = fy + d.y;
					held[i * 3 + 2] = fz + d.z;
				}
			}
		}
		turn.set(now);
	}

	/** World offset of a point on the upper edge, slightly curved around the neck. */
	private void anchor(Body b, int i, float cell, float width, float down, float out) {
		float x = width / 2 - i * cell;
		float curve = Math.abs(x) / 5f;
		chestWorld.transformPosition(v.set(x / 16f, (0.1f + down) / 16f, (2.15f + b.gap + out - 0.35f * curve * curve) / 16f));
	}

	private static void set(double[] a, double x, double y, double z, int q) {
		a[q] = x;
		a[q + 1] = y;
		a[q + 2] = z;
	}

	private void set(double[] a, int i, int j, double x, double y, double z) {
		set(a, x, y, z, (j * cols + i) * 3);
	}

	/** Moves two points to their distance. Points on the upper edge don't move. */
	private void link(int a, int b, double rest, float k, boolean fixA, boolean fixB) {
		if (fixA && fixB) {
			return;
		}
		int i = a * 3;
		int j = b * 3;
		double dx = p[j] - p[i];
		double dy = p[j + 1] - p[i + 1];
		double dz = p[j + 2] - p[i + 2];
		double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (d < 1e-9) {
			return;
		}
		double m = (d - rest) / d * k;
		double wa = fixA ? 0 : fixB ? 1 : 0.5;
		double wb = 1 - wa;
		p[i] += dx * m * wa;
		p[i + 1] += dy * m * wa;
		p[i + 2] += dz * m * wa;
		p[j] -= dx * m * wb;
		p[j + 1] -= dy * m * wb;
		p[j + 2] -= dz * m * wb;
	}

	/** Keeps the cloth outside of the back, the head and the moving legs. */
	private void collide(Body b, double cx, double cy, double cz) {
		float skin = 2.15f + b.gap;
		for (int a = cols; a < cols * rows; a++) {
			int q = a * 3;
			toChest.transformPosition(v.set((float) (p[q] - cx), (float) (p[q + 1] - cy), (float) (p[q + 2] - cz)));
			float x = v.x * 16;
			float y = v.y * 16;
			float z = v.z * 16;
			boolean hit = false;
			if (y > -0.5f && y < 12.2f && Math.abs(x) < 8.6f && z < skin && z > -5) {
				z = skin;
				hit = true;
			} else if (y <= -0.5f && y > -9 && Math.abs(x) < 4.8f && z < 4.7f && z > -5) {
				z = 4.7f;
				hit = true;
			}
			if (hit) {
				chestWorld.transformPosition(v.set(x / 16, y / 16, z / 16));
				rub(q, cx + v.x, cy + v.y, cz + v.z);
				continue;
			}
			toModel.transformPosition(v.set((float) (p[q] - cx), (float) (p[q + 1] - cy), (float) (p[q + 2] - cz)));
			x = v.x * 16;
			y = v.y * 16;
			z = v.z * 16;
			if (y > 11.5f && y < 25 && Math.abs(x) < 5) {
				float side = Math.max(0, Math.min(1, 0.5f + x / 4));
				float angle = Math.max(b.right * (1 - side), b.left * side);
				float leg = b.legs + 2.25f + b.gap * 0.6f + (float) Math.sin(Math.max(0, angle)) * Math.min(12, y - 11.5f);
				if (z < leg && z > -6) {
					b.model.transformPosition(v.set(x / 16, y / 16, leg / 16));
					rub(q, cx + v.x, cy + v.y, cz + v.z);
				}
			}
		}
	}

	/** Puts a point on the surface without giving it a push. */
	private void rub(int q, double x, double y, double z) {
		old[q] += (x - p[q]) * 0.97;
		old[q + 1] += (y - p[q + 1]) * 0.97;
		old[q + 2] += (z - p[q + 2]) * 0.97;
		p[q] = x;
		p[q + 1] = y;
		p[q + 2] = z;
	}

	void restart() {
		fresh = true;
	}
}
