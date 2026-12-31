package de.voidvisuals.client.cosmetics;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.voidvisuals.VoidVisuals;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Draws glowing pictures that always face the camera, plus flat circles and beams. Unit: model pixels. */
final class Sprites {
	static final Identifier SHEET = Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, "textures/cosmetic/fx.png");
	static final int GLOW = 0;
	static final int SPARKLE = 1;
	static final int EMBER = 2;
	static final int PETAL = 3;
	static final int SNOW = 4;
	static final int NOTE = 5;
	static final int SMOKE = 6;
	static final int FEATHER = 7;
	static final int STEAM = 8;
	static final int STAR = 9;
	static final int BUBBLE = 10;
	static final int HEART = 11;
	static final int BOLT = 12;
	static final int SHARD = 13;
	static final int FLAME = 14;
	static final int RING = 15;
	static final int RUNE = 16;
	static final int BEAM = 22;
	static final int LEAF = 26;
	static final int DOT = 27;
	static final int SQUARE = 28;
	static final int MOON = 30;
	static final int COMET = 31;

	private final VertexConsumer vc;
	private final Matrix4f pose;
	private final Vector3f right = new Vector3f(1, 0, 0);
	private final Vector3f up = new Vector3f(0, 1, 0);
	private final Vector3f v = new Vector3f();
	/** Multiplies the alpha of everything. */
	float alpha = 1;

	Sprites(PoseStack.Pose at, VertexConsumer vc) {
		this.vc = vc;
		pose = new Matrix4f(at.pose()).scale(1 / 16f);
		// the camera sits in the pose (menu) or in the model view matrix (world)
		Matrix3f turn = new Matrix3f(new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose)).invert();
		turn.transform(right).normalize();
		turn.transform(up).normalize();
	}

	static int cell(String name) {
		return switch (name) {
			case "glow" -> GLOW;
			case "ember" -> EMBER;
			case "petal" -> PETAL;
			case "snow" -> SNOW;
			case "note" -> NOTE;
			case "smoke" -> SMOKE;
			case "feather" -> FEATHER;
			case "steam" -> STEAM;
			case "star" -> STAR;
			case "bubble" -> BUBBLE;
			case "heart" -> HEART;
			case "bolt" -> BOLT;
			case "shard" -> SHARD;
			case "flame" -> FLAME;
			case "square" -> SQUARE;
			case "leaf" -> LEAF;
			case "dot" -> DOT;
			case "moon" -> MOON;
			default -> SPARKLE;
		};
	}

	private void vertex(float x, float y, float z, float u, float w, int argb) {
		pose.transformPosition(v.set(x, y, z));
		vc.addVertex(v.x, v.y, v.z, argb, u, w, OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, 0, 1, 0);
	}

	private int color(int rgb, float a) {
		int k = (int) (Math.max(0, Math.min(1, a * alpha)) * 255);
		return k << 24 | rgb & 0xFFFFFF;
	}

	/** Picture facing the camera. size = half width. */
	void add(float x, float y, float z, float size, float turn, int cell, int rgb, float a) {
		int c = color(rgb, a);
		if (c >>> 24 < 4 || size <= 0.01f) {
			return;
		}
		float s = (float) Math.sin(turn) * size;
		float k = (float) Math.cos(turn) * size;
		float ax = right.x * k + up.x * s;
		float ay = right.y * k + up.y * s;
		float az = right.z * k + up.z * s;
		float bx = up.x * k - right.x * s;
		float by = up.y * k - right.y * s;
		float bz = up.z * k - right.z * s;
		float u = cell % 8 * 32 / 512f;
		float w = cell / 8 * 32 / 256f;
		float du = 32 / 512f;
		float dw = 32 / 256f;
		quad(x - ax + bx, y - ay + by, z - az + bz, x - ax - bx, y - ay - by, z - az - bz, x + ax - bx, y + ay - by, z + az - bz, x + ax + bx, y + ay + by, z + az + bz, u, w, u + du, w + dw, c, c);
	}

	/** Both sides, so the direction of the corners does not matter. First two corners = upper color. */
	private void quad(float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float u0, float v0, float u1, float v1, int c0, int c1) {
		vertex(x0, y0, z0, u0, v0, c0);
		vertex(x1, y1, z1, u0, v1, c1);
		vertex(x2, y2, z2, u1, v1, c1);
		vertex(x3, y3, z3, u1, v0, c0);
		vertex(x3, y3, z3, u1, v0, c0);
		vertex(x2, y2, z2, u1, v1, c1);
		vertex(x1, y1, z1, u0, v1, c1);
		vertex(x0, y0, z0, u0, v0, c0);
	}

	/** Beam or lightning from one point to another, its width faces the camera. */
	void line(float x0, float y0, float z0, float x1, float y1, float z1, float width, int cell, int rgb, float a) {
		int c = color(rgb, a);
		if (c >>> 24 < 4) {
			return;
		}
		Vector3f d = new Vector3f(x1 - x0, y1 - y0, z1 - z0);
		Vector3f view = new Vector3f(right).cross(up);
		Vector3f side = d.cross(view);
		if (side.lengthSquared() < 1e-6f) {
			return;
		}
		side.normalize(width);
		float u = cell % 8 * 32 / 512f;
		float w = cell / 8 * 32 / 256f;
		quad(x0 - side.x, y0 - side.y, z0 - side.z, x1 - side.x, y1 - side.y, z1 - side.z, x1 + side.x, y1 + side.y, z1 + side.z, x0 + side.x, y0 + side.y, z0 + side.z, u, w, u + 32 / 512f, w + 32 / 256f, c, c);
	}

	/** Flat picture on the ground. which: 0 runes, 1 swirl, 2 frost, 3 star, -1 soft light, -2 ring. */
	void flat(float x, float y, float z, float radius, float turn, int which, int rgb, float a) {
		int c = color(rgb, a);
		if (c >>> 24 < 4) {
			return;
		}
		float u0;
		float v0;
		float du;
		float dv;
		if (which < 0) {
			int cell = which == -1 ? GLOW : RING;
			u0 = cell % 8 * 32 / 512f;
			v0 = cell / 8 * 32 / 256f;
			du = 32 / 512f;
			dv = 32 / 256f;
		} else {
			u0 = 0.5f + (which & 1) * 0.25f;
			v0 = (which >> 1) * 0.5f;
			du = 0.25f;
			dv = 0.5f;
		}
		float s = Paint.sin(turn) * radius;
		float k = Paint.cos(turn) * radius;
		quad(x - k + s, y, z - s - k, x - k - s, y, z - s + k, x + k - s, y, z + s + k, x + k + s, y, z + s - k, u0, v0, u0 + du, v0 + dv, c, c);
	}

	/** Upright wall of light, used for rings around the body. Fades out to the top. */
	void wall(float x0, float z0, float x1, float z1, float bottom, float top, int rgb, float a) {
		int c = color(rgb, a);
		if (c >>> 24 < 4) {
			return;
		}
		// middle of the soft band
		float u = (23 % 8 * 32 + 15.5f) / 512f;
		float w = (23 / 8 * 32 + 16f) / 256f;
		quad(x0, top, z0, x0, bottom, z0, x1, bottom, z1, x1, top, z1, u, w, u + 0.001f, w + 0.001f, rgb & 0xFFFFFF, c);
	}
}
