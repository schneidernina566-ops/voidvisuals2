package de.voidvisuals.client.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Moves the bones of a model and writes its faces, plus the cloth of the capes. */
final class ModelDraw {
	/** Where the faces go: the world collects them, the cards of the menu draw them directly. */
	interface Sink {
		void draw(PoseStack pose, RenderType type, Writer writer);
	}

	interface Writer {
		void write(PoseStack.Pose pose, VertexConsumer vc);
	}

	private static final float TAU = 6.2831855f;

	private ModelDraw() {
	}

	static RenderType type(Identifier texture, boolean translucent) {
		return translucent ? RenderTypes.itemEntityTranslucentCull(texture) : RenderTypes.entityCutout(texture);
	}

	/** gui: the light of the menu comes from another side than in the world. */
	static void model(PoseStack pose, Sink sink, Cosmetic c, ModelData m, Options o, Motion.Pose p, boolean onHead, int light, boolean gui) {
		Identifier texture = Textures.model(c, m, o, p.time);
		float opacity = o.f(Opt.OPACITY);
		sink.draw(pose, type(texture, m.translucent || opacity < 0.995f), (at, vc) -> emit(at, vc, m, o, p, onHead, light, gui, (int) (opacity * 255), -1));
		if (m.vanillaGlow != null) {
			sink.draw(pose, RenderTypes.eyes(m.vanillaGlow), (at, vc) -> emit(at, vc, m, o, p, onHead, LightTexture.FULL_BRIGHT, gui, (int) (opacity * 255), 0));
		}
	}

	/** only: -1 all bones, otherwise only the bones that are marked to glow (the head of the enderman). */
	private static void emit(PoseStack.Pose at, VertexConsumer vc, ModelData m, Options o, Motion.Pose p, boolean onHead, int light, boolean gui, int alpha, int only) {
		Matrix4f[] bones = bones(m, o, p, onHead);
		Matrix4f base = new Matrix4f(at.pose()).scale(1 / 16f);
		float glow = o.f(Opt.GLOW);
		int color = alpha << 24 | 0xFFFFFF;
		int sky = LightTexture.sky(light);
		int block = LightTexture.block(light);
		Vector3f v = new Vector3f();
		Vector3f n = new Vector3f();
		for (int side = 0; side < (m.mirror ? 2 : 1); side++) {
			boolean flip = side == 1;
			Matrix4f[] full = new Matrix4f[bones.length];
			Matrix3f[] turn = new Matrix3f[bones.length];
			for (int i = 0; i < bones.length; i++) {
				full[i] = new Matrix4f(base);
				if (flip) {
					full[i].scale(-1, 1, 1);
				}
				full[i].mul(bones[i]);
				turn[i] = full[i].normal(new Matrix3f());
			}
			for (int q = 0; q < m.count; q++) {
				if (only >= 0 && m.glow[q] <= 0) {
					continue;
				}
				float g = Math.min(1, m.glow[q] * Math.min(1, glow) + Math.max(0, glow - 1));
				int l = light;
				if (g > 0) {
					l = LightTexture.pack(Math.max(block, Math.round(15 * g)), Math.max(sky, Math.round(15 * g)));
				}
				turn[m.owner[q * 4]].transform(n.set(m.normals[q * 3], m.normals[q * 3 + 1], m.normals[q * 3 + 2])).normalize();
				if (g > 0.85f) {
					// full light from every side
					n.set(0, gui ? -0.93f : 1, gui ? 0.37f : 0);
				} else if (g > 0.05f) {
					n.lerp(new Vector3f(0, gui ? -0.93f : 1, gui ? 0.37f : 0), g * 0.8f).normalize();
				}
				for (int k = 0; k < 4; k++) {
					int i = q * 4 + (flip ? 3 - k : k);
					int d = i * 5;
					full[m.owner[i]].transformPosition(v.set(m.quads[d], m.quads[d + 1], m.quads[d + 2]));
					vc.addVertex(v.x, v.y, v.z, color, m.quads[d + 3], m.quads[d + 4], OverlayTexture.NO_OVERLAY, l, n.x, n.y, n.z);
				}
			}
		}
	}

	/** Position of every bone for this moment. */
	static Matrix4f[] bones(ModelData m, Options o, Motion.Pose p, boolean onHead) {
		Matrix4f[] out = new Matrix4f[m.bones.length];
		float t = p.time * o.f(Opt.SPEED);
		float sway = o.f(Opt.SWAY);
		float flap = o.f(Opt.FLAP);
		float spread = Math.min(1.35f, p.spread * o.f(Opt.SPREAD));
		Vector3f lag = new Vector3f();
		for (int i = 0; i < m.bones.length; i++) {
			ModelData.Bone b = m.bones[i];
			Matrix4f a = new Matrix4f();
			if (b.parent >= 0) {
				a.set(out[b.parent]);
			}
			// degrees and offsets like in the files, y up
			float rx = 0;
			float ry = 0;
			float rz = 0;
			float px = 0;
			float py = 0;
			float pz = 0;
			float sx = 1;
			float sy = 1;
			float swing = 0;
			for (ModelData.Driver d : b.drivers) {
				switch (d.kind()) {
					case SWING -> swing += d.a();
					case SIN -> {
						float w = d.a() * Paint.sin(TAU * (t * d.s() + d.p()));
						if (d.axis() == 0) {
							rx += w;
						} else if (d.axis() == 1) {
							ry += w;
						} else {
							rz += w;
						}
					}
					case SPIN -> {
						float w = 360 * Paint.fract(t * d.s() + d.p());
						if (d.axis() == 0) {
							rx += w;
						} else if (d.axis() == 1) {
							ry += w;
						} else {
							rz += w;
						}
					}
					case BOB -> {
						float w = d.a() * Paint.sin(TAU * (t * d.s() + d.p()));
						if (d.axis() == 0) {
							px += w;
						} else if (d.axis() == 1) {
							py += w;
						} else {
							pz += w;
						}
					}
					case DRIFT -> {
						px += d.a() * Paint.sin(TAU * t * d.s()) + p.body[3].x * 7 * sway;
						py -= p.body[3].y * 5 * sway;
						pz += d.a() * Paint.cos(TAU * t * d.s() * 1.3f) + p.body[3].z * 7 * sway;
					}
					case FLAP -> {
						float beat = p.beat * flap * Paint.sin(p.phase - d.p());
						rx += d.fold()[0] * (1 - spread) + d.amp()[0] * beat;
						ry += d.fold()[1] * (1 - spread) + d.amp()[1] * beat;
						rz += d.fold()[2] * (1 - spread) + d.amp()[2] * beat;
					}
					case LOOK -> {
						// looks at something for a while, then turns away
						float k = t * 0.45f + i;
						int n = (int) Math.floor(k);
						float f = Paint.step(0.72f, 0.96f, k - n);
						ry += d.a() * 2 * (Paint.hash(n * 7 + 3) - 0.5f + (Paint.hash(n * 7 + 10) - Paint.hash(n * 7 + 3)) * f);
						rx += d.a() * 0.7f * (Paint.hash(n * 5 + 2) - 0.5f + (Paint.hash(n * 5 + 7) - Paint.hash(n * 5 + 2)) * f);
					}
					case TWITCH -> {
						float k = Paint.fract(t * d.s() + 0.37f * i);
						if (k < 0.09f) {
							float w = d.a() * Math.abs(Paint.sin(k / 0.09f * TAU));
							if (d.axis() == 0) {
								rx += w;
							} else if (d.axis() == 1) {
								ry += w;
							} else {
								rz += w;
							}
						}
					}
					case BLINK -> {
						float k = Paint.fract(t * d.s());
						if (k < 0.035f || k > 0.05f && k < 0.075f && Paint.hash((int) (t * d.s())) > 0.6f) {
							sy *= 0.08f;
						}
					}
					case BREATH -> {
						float w = d.a() * Paint.sin(TAU * t * d.s());
						sy *= 1 + w;
						sx *= 1 - w * 0.4f;
					}
					case SQUASH -> {
						float w = d.a() * Paint.sin(TAU * t * d.s());
						sy *= 1 + w - Math.min(0.25f, p.body[1].y * 0.2f) * sway;
						sx *= 1 - w * 0.5f;
					}
					case CHEW -> py -= Paint.fract(t * 0.16f) < 0.6f ? d.a() * Math.abs(Paint.sin(TAU * t * d.s() * 0.5f)) : 0;
				}
			}
			a.translate(b.x + px, b.y - py, b.z + pz).rotateZ(b.rz).rotateY(b.ry).rotateX(b.rx);
			if (swing != 0 && sway > 0) {
				// parts at the end of a chain move a little later
				Vector3f now = (onHead ? p.head : p.body)[Math.min(6, b.depth)];
				if (now.lengthSquared() > 1e-5f) {
					a.invert(new Matrix4f()).transformDirection(lag.set(now));
					float l = now.length();
					if (lag.lengthSquared() > 1e-9f) {
						lag.normalize();
						Vector3f axis = new Vector3f(b.middle).cross(lag);
						float s = axis.length();
						if (s > 0.02f) {
							float angle = Math.min(1.1f, swing * l * s * sway * 1.1f);
							a.rotate(angle, axis.x / s, axis.y / s, axis.z / s);
						}
					}
				}
			}
			if (rx != 0 || ry != 0 || rz != 0) {
				a.rotateZ((float) Math.toRadians(-rz)).rotateY((float) Math.toRadians(ry)).rotateX((float) Math.toRadians(-rx));
			}
			if (sx != 1 || sy != 1) {
				a.scale(sx, sy, sx);
			}
			out[i] = a;
		}
		return out;
	}

	// ----- cape --------------------------------------------------------------------------------------

	static void cape(PoseStack pose, Sink sink, Cosmetic c, Options o, Motion.Pose p, int light, boolean gui) {
		if (p.cape == null) {
			return;
		}
		Identifier texture = Textures.cape(c, o, p.time);
		float opacity = o.f(Opt.OPACITY);
		float glow = Math.min(1, o.f(Opt.GLOW));
		int l = glow <= 0 ? light : LightTexture.pack(Math.max(LightTexture.block(light), Math.round(15 * glow)), Math.max(LightTexture.sky(light), Math.round(15 * glow)));
		boolean edges = o.i(Opt.SHAPE) == 0 && c.image == null;
		sink.draw(pose, type(texture, opacity < 0.995f), (at, vc) -> cloth(at, vc, p.cape, p.cols, p.rows, l, gui, glow, (int) (opacity * 255), edges));
	}

	private static void cloth(PoseStack.Pose at, VertexConsumer vc, float[] g, int cols, int rows, int light, boolean gui, float glow, int alpha, boolean edges) {
		Matrix4f m = new Matrix4f(at.pose()).scale(1 / 16f);
		Matrix3f turn = m.normal(new Matrix3f());
		int n = cols * rows;
		float[] normal = new float[n * 3];
		Vector3f a = new Vector3f();
		Vector3f b = new Vector3f();
		for (int j = 0; j < rows; j++) {
			for (int i = 0; i < cols; i++) {
				int l = (j * cols + Math.max(0, i - 1)) * 3;
				int r = (j * cols + Math.min(cols - 1, i + 1)) * 3;
				int u = (Math.max(0, j - 1) * cols + i) * 3;
				int d = (Math.min(rows - 1, j + 1) * cols + i) * 3;
				a.set(g[r] - g[l], g[r + 1] - g[l + 1], g[r + 2] - g[l + 2]);
				b.set(g[d] - g[u], g[d + 1] - g[u + 1], g[d + 2] - g[u + 2]);
				// columns run from +x to -x, rows downwards: this points away from the back
				b.cross(a, a);
				if (a.lengthSquared() < 1e-9f) {
					a.set(0, 0, 1);
				}
				a.normalize();
				int q = (j * cols + i) * 3;
				normal[q] = a.x;
				normal[q + 1] = a.y;
				normal[q + 2] = a.z;
			}
		}
		int color = alpha << 24 | 0xFFFFFF;
		float um = (float) CapeArt.W / Textures.CAPE_W;
		float thick = 0.42f;
		for (int j = 0; j + 1 < rows; j++) {
			for (int i = 0; i + 1 < cols; i++) {
				int p00 = j * cols + i;
				int p01 = p00 + 1;
				int p10 = p00 + cols;
				int p11 = p10 + 1;
				float u0 = (float) i / (cols - 1);
				float u1 = (float) (i + 1) / (cols - 1);
				float v0 = (float) j / (rows - 1);
				float v1 = (float) (j + 1) / (rows - 1);
				// outer side
				point(vc, m, turn, g, normal, p00, thick, u0 * um, v0, color, light, 1, glow, gui);
				point(vc, m, turn, g, normal, p10, thick, u0 * um, v1, color, light, 1, glow, gui);
				point(vc, m, turn, g, normal, p11, thick, u1 * um, v1, color, light, 1, glow, gui);
				point(vc, m, turn, g, normal, p01, thick, u1 * um, v0, color, light, 1, glow, gui);
				// lining, seen from the other side
				point(vc, m, turn, g, normal, p01, 0, (2 - u1) * um, v0, color, light, -1, 0, gui);
				point(vc, m, turn, g, normal, p11, 0, (2 - u1) * um, v1, color, light, -1, 0, gui);
				point(vc, m, turn, g, normal, p10, 0, (2 - u0) * um, v1, color, light, -1, 0, gui);
				point(vc, m, turn, g, normal, p00, 0, (2 - u0) * um, v0, color, light, -1, 0, gui);
			}
		}
		if (!edges) {
			return;
		}
		float e0 = (CapeArt.W * 2 + 0.5f) / Textures.CAPE_W;
		float e1 = (CapeArt.W * 2 + 3.5f) / Textures.CAPE_W;
		for (int j = 0; j + 1 < rows; j++) {
			float v0 = (float) j / (rows - 1);
			float v1 = (float) (j + 1) / (rows - 1);
			edge(vc, m, turn, g, normal, j * cols, (j + 1) * cols, thick, e0, e1, v0, v1, color, light, glow, gui);
			edge(vc, m, turn, g, normal, (j + 1) * cols + cols - 1, j * cols + cols - 1, thick, e0, e1, v1, v0, color, light, glow, gui);
		}
		for (int i = 0; i + 1 < cols; i++) {
			edge(vc, m, turn, g, normal, (rows - 1) * cols + i, (rows - 1) * cols + i + 1, thick, e0, e1, 0.9f, 0.95f, color, light, glow, gui);
			edge(vc, m, turn, g, normal, i + 1, i, thick, e0, e1, 0.02f, 0.04f, color, light, glow, gui);
		}
	}

	private static void point(VertexConsumer vc, Matrix4f m, Matrix3f turn, float[] g, float[] normal, int i, float out, float u, float v, int color, int light, float side, float glow, boolean gui) {
		int q = i * 3;
		Vector3f p = m.transformPosition(new Vector3f(g[q] + normal[q] * out, g[q + 1] + normal[q + 1] * out, g[q + 2] + normal[q + 2] * out));
		Vector3f n = turn.transform(new Vector3f(normal[q], normal[q + 1], normal[q + 2]).mul(side)).normalize();
		if (glow > 0.05f) {
			n.lerp(new Vector3f(0, gui ? -0.93f : 1, gui ? 0.37f : 0), glow * 0.8f).normalize();
		}
		vc.addVertex(p.x, p.y, p.z, color, u, v, OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
	}

	/** Small strip between both sides, from point a to point b. */
	private static void edge(VertexConsumer vc, Matrix4f m, Matrix3f turn, float[] g, float[] normal, int a, int b, float out, float u0, float u1, float v0, float v1, int color, int light, float glow, boolean gui) {
		point(vc, m, turn, g, normal, a, 0, u0, v0, color, light, 1, glow, gui);
		point(vc, m, turn, g, normal, b, 0, u0, v1, color, light, 1, glow, gui);
		point(vc, m, turn, g, normal, b, out, u1, v1, color, light, 1, glow, gui);
		point(vc, m, turn, g, normal, a, out, u1, v0, color, light, 1, glow, gui);
	}
}
