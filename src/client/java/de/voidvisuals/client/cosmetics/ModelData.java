package de.voidvisuals.client.cosmetics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A 3D model with bones, ready to draw. The files use a space with y up (see tools/cosmetics/kit.py), here
 * everything is already turned into the space of the player model: y down, unit = 1/16 block.
 */
public final class ModelData {
	public static final int MAX_CUBES = 1024;
	public static final int MAX_BONES = 128;
	public static final float MAX_COORD = 96;

	/** A file that can't be used. The text is shown to the player. */
	public static final class Invalid extends Exception {
		public final String[] args;

		public Invalid(String message, String... args) {
			super(message);
			this.args = args;
		}
	}

	enum Drive { SWING, SIN, SPIN, BOB, DRIFT, FLAP, LOOK, TWITCH, BLINK, BREATH, SQUASH, CHEW }

	record Driver(Drive kind, int axis, float a, float s, float p, float[] fold, float[] amp) {
	}

	static final class Bone {
		String name = "";
		int parent = -1;
		/** Position in the parent and rest rotation in radians, already in model space. */
		float x;
		float y;
		float z;
		float rx;
		float ry;
		float rz;
		Driver[] drivers = {};
		/** Direction from the joint to the middle of everything that hangs on it. */
		final Vector3f middle = new Vector3f();
		/** Number of swinging bones above this one, later parts of a chain follow later. */
		int depth;
	}

	/** One moving part of the texture. */
	record Region(int x, int y, int w, int h, String fx, int c1, int c2) {
	}

	/** Particles that belong to the model. */
	record Effect(String type, int[] colors, int n, float[] box, boolean both, float r, float[] at, float a) {
	}

	Bone[] bones;
	/** 4 corners with x, y, z, u, v. */
	float[] quads;
	/** Normal per quad. */
	float[] normals;
	/** Bone per corner, all four are the same except in skins between bones. */
	short[] owner;
	float[] glow;
	int count;
	Region[] regions = {};
	Effect[] effects = {};
	boolean mirror;
	/** True when the picture has half transparent pixels. */
	boolean translucent;
	int texW;
	int texH;
	/** Colors with alpha. */
	int[] pixels;
	/** Texture of the game itself, used instead of the own picture. */
	Identifier vanilla;
	Identifier vanillaGlow;
	/** Box around the model in rest: x0, y0, z0, x1, y1, z1. */
	final float[] bounds = {99, 99, 99, -99, -99, -99};

	private static final float[][][] FACES = {
		{{0, 1, 0}, {1, 1, 0}, {1, 0, 0}, {0, 0, 0}}, {{1, 1, 1}, {0, 1, 1}, {0, 0, 1}, {1, 0, 1}}, {{1, 1, 0}, {1, 1, 1}, {1, 0, 1}, {1, 0, 0}},
		{{0, 1, 1}, {0, 1, 0}, {0, 0, 0}, {0, 0, 1}}, {{0, 1, 1}, {1, 1, 1}, {1, 1, 0}, {0, 1, 0}}, {{0, 0, 0}, {1, 0, 0}, {1, 0, 1}, {0, 0, 1}}};
	private static final float[][] NORMALS = {{0, 0, -1}, {0, 0, 1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
	/** Names in block models, in the order of FACES. */
	private static final String[] FACE_NAMES = {"north", "south", "west", "east", "up", "down"};

	/** Collects the quads while a file is read. */
	static final class Builder {
		final List<float[]> quads = new ArrayList<>();
		final List<float[]> normals = new ArrayList<>();
		final List<short[]> owner = new ArrayList<>();
		final List<Float> glow = new ArrayList<>();

		/** p: four corners in file space (y up), n: outward normal in file space. */
		void add(Vector3f[] p, Vector3f n, float[] u, float[] v, short[] bone, float g) {
			float[] q = new float[20];
			Vector3f[] m = new Vector3f[4];
			for (int i = 0; i < 4; i++) {
				m[i] = new Vector3f(p[i].x, -p[i].y, p[i].z);
			}
			Vector3f out = new Vector3f(n.x, -n.y, n.z);
			Vector3f c = new Vector3f(m[1]).sub(m[0]).cross(new Vector3f(m[2]).sub(m[0]));
			boolean turn = c.dot(out) < 0;
			short[] own = new short[4];
			for (int i = 0; i < 4; i++) {
				int k = turn ? (4 - i) % 4 : i;
				q[i * 5] = m[k].x;
				q[i * 5 + 1] = m[k].y;
				q[i * 5 + 2] = m[k].z;
				q[i * 5 + 3] = u[k];
				q[i * 5 + 4] = v[k];
				own[i] = bone[k];
			}
			quads.add(q);
			normals.add(new float[] {out.x, out.y, out.z});
			owner.add(own);
			glow.add(g);
		}
	}

	// ----- reading ---------------------------------------------------------------------------------

	private static float num(JsonElement e) throws Invalid {
		if (e == null || !e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) {
			throw new Invalid("A number is missing in the model");
		}
		float f = e.getAsFloat();
		if (Float.isNaN(f) || Float.isInfinite(f)) {
			throw new Invalid("The model contains an invalid number");
		}
		return f;
	}

	private static float[] nums(JsonObject o, String key, int n, float def, float limit) throws Invalid {
		float[] r = new float[n];
		java.util.Arrays.fill(r, def);
		JsonElement e = o.get(key);
		if (e == null || e.isJsonNull()) {
			return r;
		}
		if (!e.isJsonArray() || e.getAsJsonArray().size() != n) {
			throw new Invalid("The entry %s has the wrong length", key);
		}
		for (int i = 0; i < n; i++) {
			r[i] = num(e.getAsJsonArray().get(i));
			if (Math.abs(r[i]) > limit) {
				throw new Invalid("The entry %s is too large", key);
			}
		}
		return r;
	}

	private static float opt(JsonObject o, String key, float def) throws Invalid {
		return o.has(key) ? num(o.get(key)) : def;
	}

	private static JsonArray array(JsonObject o, String key) throws Invalid {
		JsonElement e = o.get(key);
		if (e == null) {
			return new JsonArray();
		}
		if (!e.isJsonArray()) {
			throw new Invalid("The entry %s must be a list", key);
		}
		return e.getAsJsonArray();
	}

	private static JsonObject object(JsonElement e) throws Invalid {
		if (e == null || !e.isJsonObject()) {
			throw new Invalid("The structure of the model is wrong");
		}
		return e.getAsJsonObject();
	}

	private static int color(JsonElement e) throws Invalid {
		try {
			return Integer.parseInt(e.getAsString().replace("#", ""), 16) & 0xFFFFFF;
		} catch (RuntimeException x) {
			throw new Invalid("The model contains an invalid color");
		}
	}

	/** Reads both supported formats: the one of this mod and block or item models of the game. */
	public static ModelData parse(JsonObject json, Slot slot, int[] pixels, int w, int h) throws Invalid {
		ModelData m = new ModelData();
		m.pixels = pixels;
		m.texW = w;
		m.texH = h;
		Builder b = new Builder();
		if (json.has("elements")) {
			m.readBlockModel(json, slot, b);
		} else if (json.has("cubes") || json.has("webs")) {
			m.readOwn(json, slot, b);
		} else {
			throw new Invalid("This JSON file is not a model");
		}
		if (b.quads.isEmpty()) {
			throw new Invalid("The model has no visible faces");
		}
		m.finish(b);
		return m;
	}

	private void readOwn(JsonObject json, Slot slot, Builder b) throws Invalid {
		JsonArray list = array(json, "bones");
		if (list.size() > MAX_BONES) {
			throw new Invalid("Too many bones (%s, allowed are %s)", String.valueOf(list.size()), String.valueOf(MAX_BONES));
		}
		bones = new Bone[Math.max(1, list.size())];
		bones[0] = new Bone();
		for (int i = 0; i < list.size(); i++) {
			JsonObject o = object(list.get(i));
			Bone bone = new Bone();
			bone.name = o.has("n") ? o.get("n").getAsString() : "";
			bone.parent = (int) opt(o, "p", i == 0 ? -1 : 0);
			if (bone.parent >= i || i > 0 && bone.parent < 0) {
				throw new Invalid("The bones of the model are in the wrong order");
			}
			float[] at = nums(o, "o", 3, 0, MAX_COORD);
			float[] rot = nums(o, "r", 3, 0, 3600);
			bone.x = at[0];
			bone.y = -at[1];
			bone.z = at[2];
			bone.rx = (float) Math.toRadians(-rot[0]);
			bone.ry = (float) Math.toRadians(rot[1]);
			bone.rz = (float) Math.toRadians(-rot[2]);
			JsonArray a = array(o, "a");
			bone.drivers = new Driver[Math.min(8, a.size())];
			for (int k = 0; k < bone.drivers.length; k++) {
				bone.drivers[k] = driver(object(a.get(k)));
			}
			bones[i] = bone;
		}
		JsonArray cubes = array(json, "cubes");
		if (cubes.size() > MAX_CUBES) {
			throw new Invalid("Too many cubes (%s, allowed are %s)", String.valueOf(cubes.size()), String.valueOf(MAX_CUBES));
		}
		for (JsonElement e : cubes) {
			JsonObject o = object(e);
			float[] f = nums(o, "f", 3, 0, MAX_COORD);
			float[] s = nums(o, "s", 3, 0, MAX_COORD);
			float[] r = nums(o, "r", 3, 0, 3600);
			float[] p = nums(o, "o", 3, 0, MAX_COORD * 2);
			int bone = (int) opt(o, "b", 0);
			if (bone < 0 || bone >= bones.length) {
				throw new Invalid("A cube belongs to a bone that does not exist");
			}
			JsonArray uv = array(o, "uv");
			if (uv.size() != 6) {
				throw new Invalid("The entry %s has the wrong length", "uv");
			}
			float[][] faces = new float[6][];
			for (int i = 0; i < 6; i++) {
				if (!uv.get(i).isJsonNull()) {
					JsonArray q = uv.get(i).isJsonArray() ? uv.get(i).getAsJsonArray() : new JsonArray();
					if (q.size() != 4) {
						throw new Invalid("The entry %s has the wrong length", "uv");
					}
					faces[i] = new float[] {num(q.get(0)) / texW, num(q.get(1)) / texH, num(q.get(2)) / texW, num(q.get(3)) / texH};
				}
			}
			box(b, f, s, r, p, faces, (short) bone, Math.max(0, Math.min(1, opt(o, "g", 0))), null);
		}
		JsonArray webs = array(json, "webs");
		if (webs.size() > MAX_CUBES) {
			throw new Invalid("Too many cubes (%s, allowed are %s)", String.valueOf(webs.size()), String.valueOf(MAX_CUBES));
		}
		for (JsonElement e : webs) {
			JsonObject o = object(e);
			JsonArray v = array(o, "v");
			if (v.size() != 4) {
				throw new Invalid("The entry %s has the wrong length", "v");
			}
			Vector3f[] p = new Vector3f[4];
			float[] u = new float[4];
			float[] t = new float[4];
			short[] own = new short[4];
			for (int i = 0; i < 4; i++) {
				JsonArray q = v.get(i).isJsonArray() ? v.get(i).getAsJsonArray() : new JsonArray();
				if (q.size() != 6) {
					throw new Invalid("The entry %s has the wrong length", "v");
				}
				own[i] = (short) num(q.get(0));
				if (own[i] < 0 || own[i] >= bones.length) {
					throw new Invalid("A cube belongs to a bone that does not exist");
				}
				p[i] = new Vector3f(num(q.get(1)), num(q.get(2)), num(q.get(3)));
				if (p[i].length() > MAX_COORD * 2) {
					throw new Invalid("The entry %s is too large", "v");
				}
				u[i] = num(q.get(4)) / texW;
				t[i] = num(q.get(5)) / texH;
			}
			float g = Math.max(0, Math.min(1, opt(o, "g", 0)));
			// a skin is visible from both sides
			Vector3f n = new Vector3f(0, 0, 1);
			b.add(p, n, u, t, own, g);
			b.add(new Vector3f[] {p[3], p[2], p[1], p[0]}, new Vector3f(0, 0, -1), new float[] {u[3], u[2], u[1], u[0]}, new float[] {t[3], t[2], t[1], t[0]}, new short[] {own[3], own[2], own[1], own[0]}, g);
		}
		List<Region> regs = new ArrayList<>();
		for (JsonElement e : array(json, "regions")) {
			JsonObject o = object(e);
			float[] r = nums(o, "r", 4, 0, 4096);
			JsonArray c = array(o, "c");
			if (r[0] < 0 || r[1] < 0 || r[0] + r[2] > texW || r[1] + r[3] > texH || c.size() < 2 || !o.has("fx")) {
				throw new Invalid("An animated area lies outside of the texture");
			}
			regs.add(new Region((int) r[0], (int) r[1], (int) r[2], (int) r[3], o.get("fx").getAsString(), color(c.get(0)), color(c.get(1))));
		}
		regions = regs.toArray(new Region[0]);
		List<Effect> fx = new ArrayList<>();
		for (JsonElement e : array(json, "fx")) {
			JsonObject o = object(e);
			JsonArray c = array(o, "c");
			int[] colors = new int[Math.max(1, Math.min(8, c.size()))];
			colors[0] = 0xFFFFFF;
			for (int i = 0; i < Math.min(8, c.size()); i++) {
				colors[i] = color(c.get(i));
			}
			fx.add(new Effect(o.has("t") ? o.get("t").getAsString() : "sparkle", colors, Math.max(0, Math.min(40, (int) opt(o, "n", 4))), nums(o, "box", 6, 0, MAX_COORD), opt(o, "both", 0) > 0, Math.min(32, opt(o, "r", 6)), nums(o, "at", 3, 0, MAX_COORD),
				Math.max(0, Math.min(1, opt(o, "a", 0.4f)))));
			if (fx.size() >= 8) {
				break;
			}
		}
		effects = fx.toArray(new Effect[0]);
		mirror = slot == Slot.WINGS || opt(json, "mirror", 0) > 0;
	}

	private static Driver driver(JsonObject o) throws Invalid {
		String d = o.has("d") ? o.get("d").getAsString() : "";
		Drive kind;
		try {
			kind = Drive.valueOf(d.toUpperCase(java.util.Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new Invalid("Unknown animation: %s", d);
		}
		String axis = o.has("x") ? o.get("x").getAsString() : o.has("ax") ? o.get("ax").getAsString() : kind == Drive.BOB ? "y" : "x";
		return new Driver(kind, axis.equals("z") ? 2 : axis.equals("y") ? 1 : 0, opt(o, kind == Drive.SWING ? "k" : "a", 0.1f), opt(o, "s", 0.25f), opt(o, kind == Drive.FLAP ? "lag" : "p", 0), kind == Drive.FLAP ? nums(o, "fold", 3, 0, 360) : null, kind == Drive.FLAP ? nums(o, "amp", 3, 0, 360) : null);
	}

	/** Item and block models: coordinates 0 - 16, hats are placed like the game places an item on the head. */
	private void readBlockModel(JsonObject json, Slot slot, Builder b) throws Invalid {
		bones = new Bone[] {new Bone()};
		JsonArray list = array(json, "elements");
		if (list.size() > MAX_CUBES) {
			throw new Invalid("Too many cubes (%s, allowed are %s)", String.valueOf(list.size()), String.valueOf(MAX_CUBES));
		}
		mirror = slot == Slot.WINGS;
		float[] lo = {99, 99, 99};
		float[] hi = {-99, -99, -99};
		for (JsonElement e : list) {
			float[] from = nums(object(e), "from", 3, 0, 48);
			float[] to = nums(object(e), "to", 3, 0, 48);
			for (int i = 0; i < 3; i++) {
				lo[i] = Math.min(lo[i], Math.min(from[i], to[i]));
				hi[i] = Math.max(hi[i], Math.max(from[i], to[i]));
			}
		}
		// the x axis of these files points to the other side, so everything is mirrored at the middle
		Matrix4f place = new Matrix4f();
		if (slot.onHead()) {
			float[] move = {0, 0, 0};
			float[] turn = {0, 0, 0};
			float[] size = {1, 1, 1};
			if (json.has("display") && json.get("display").isJsonObject() && object(json.get("display")).has("head")) {
				JsonObject head = object(object(json.get("display")).get("head"));
				move = nums(head, "translation", 3, 0, 80);
				turn = nums(head, "rotation", 3, 0, 720);
				size = nums(head, "scale", 3, 1, 4);
			}
			place.translate(0, 4, 0).scale(0.625f).translate(-move[0], move[1], move[2]).rotateX((float) Math.toRadians(turn[0])).rotateY((float) Math.toRadians(-turn[1])).rotateZ((float) Math.toRadians(-turn[2]))
				.scale(size[0], size[1], size[2]).translate(-8, -8, -8);
		} else if (slot == Slot.PET) {
			float k = Math.min(1, 8 / Math.max(1, Math.max(hi[0] - lo[0], Math.max(hi[1] - lo[1], hi[2] - lo[2]))));
			place.scale(k).translate(-(16 - (lo[0] + hi[0]) / 2), -lo[1], -(lo[2] + hi[2]) / 2);
		} else {
			place.translate(slot == Slot.WINGS ? 0.5f : 0, slot == Slot.WINGS ? -4 : -6, 2.3f).translate(slot == Slot.WINGS ? -(16 - hi[0]) : -(16 - (lo[0] + hi[0]) / 2), -(lo[1] + hi[1]) / 2, -lo[2]);
		}
		for (JsonElement e : list) {
			JsonObject o = object(e);
			float[] from = nums(o, "from", 3, 0, 48);
			float[] to = nums(o, "to", 3, 0, 48);
			float[] f = {16 - Math.max(from[0], to[0]), Math.min(from[1], to[1]), Math.min(from[2], to[2])};
			float[] s = {Math.abs(to[0] - from[0]), Math.abs(to[1] - from[1]), Math.abs(to[2] - from[2])};
			float[] r = {0, 0, 0};
			float[] p = {8, 8, 8};
			if (o.has("rotation") && o.get("rotation").isJsonObject()) {
				JsonObject q = object(o.get("rotation"));
				p = nums(q, "origin", 3, 8, 96);
				p[0] = 16 - p[0];
				if (q.has("axis")) {
					String axis = q.get("axis").getAsString();
					float angle = opt(q, "angle", 0);
					r[axis.equals("x") ? 0 : axis.equals("y") ? 1 : 2] = axis.equals("x") ? angle : -angle;
				}
			}
			float[][] faces = new float[6][];
			JsonObject list2 = o.has("faces") ? object(o.get("faces")) : new JsonObject();
			for (int i = 0; i < 6; i++) {
				if (list2.has(FACE_NAMES[i])) {
					JsonObject face = object(list2.get(FACE_NAMES[i]));
					float[] uv = face.has("uv") ? nums(face, "uv", 4, 0, 64) : new float[] {0, 0, 16, 16};
					faces[i] = i < 4 ? new float[] {uv[0] / 16, uv[1] / 16, uv[2] / 16, uv[3] / 16} : new float[] {uv[2] / 16, uv[3] / 16, uv[0] / 16, uv[1] / 16};
				}
			}
			box(b, f, s, r, p, faces, (short) 0, o.has("light_emission") ? Math.max(0, Math.min(1, opt(o, "light_emission", 0) / 15f)) : 0, place);
		}
	}

	private static void box(Builder b, float[] f, float[] s, float[] r, float[] o, float[][] faces, short bone, float g, Matrix4f place) {
		Matrix4f turn = new Matrix4f().translate(o[0], o[1], o[2]).rotateZ((float) Math.toRadians(r[2])).rotateY((float) Math.toRadians(r[1])).rotateX((float) Math.toRadians(r[0])).translate(-o[0], -o[1], -o[2]);
		if (place != null) {
			turn = new Matrix4f(place).mul(turn);
		}
		for (int i = 0; i < 6; i++) {
			float[] uv = faces[i];
			if (uv == null) {
				continue;
			}
			Vector3f[] p = new Vector3f[4];
			for (int k = 0; k < 4; k++) {
				float[] c = FACES[i][k];
				p[k] = turn.transformPosition(new Vector3f(f[0] + s[0] * c[0], f[1] + s[1] * c[1], f[2] + s[2] * c[2]));
			}
			Vector3f n = turn.transformDirection(new Vector3f(NORMALS[i][0], NORMALS[i][1], NORMALS[i][2])).normalize();
			b.add(p, n, new float[] {uv[0], uv[2], uv[2], uv[0]}, new float[] {uv[1], uv[1], uv[3], uv[3]}, new short[] {bone, bone, bone, bone}, g);
		}
	}

	/** Calculates everything that is needed for drawing. */
	void finish(Builder b) {
		count = b.quads.size();
		quads = new float[count * 20];
		normals = new float[count * 3];
		owner = new short[count * 4];
		glow = new float[count];
		for (int i = 0; i < count; i++) {
			System.arraycopy(b.quads.get(i), 0, quads, i * 20, 20);
			System.arraycopy(b.normals.get(i), 0, normals, i * 3, 3);
			System.arraycopy(b.owner.get(i), 0, owner, i * 4, 4);
			glow[i] = b.glow.get(i);
		}
		if (pixels != null) {
			for (int c : pixels) {
				int a = c >>> 24;
				if (a > 25 && a < 230) {
					translucent = true;
					break;
				}
			}
		}
		// rest pose: bounds and the middle of every chain
		Matrix4f[] rest = new Matrix4f[bones.length];
		for (int i = 0; i < bones.length; i++) {
			Bone o = bones[i];
			Matrix4f m = new Matrix4f();
			if (o.parent >= 0) {
				m.set(rest[o.parent]);
				o.depth = bones[o.parent].depth;
				for (Driver d : o.drivers) {
					if (d.kind == Drive.SWING) {
						o.depth++;
						break;
					}
				}
			}
			rest[i] = m.translate(o.x, o.y, o.z).rotateZ(o.rz).rotateY(o.ry).rotateX(o.rx);
		}
		Vector3f[] sum = new Vector3f[bones.length];
		int[] n = new int[bones.length];
		for (int i = 0; i < sum.length; i++) {
			sum[i] = new Vector3f();
		}
		Vector3f v = new Vector3f();
		for (int i = 0; i < count * 4; i++) {
			int o = i * 5;
			int bone = owner[i];
			rest[bone].transformPosition(v.set(quads[o], quads[o + 1], quads[o + 2]));
			grow(v.x, v.y, v.z);
			if (mirror) {
				grow(-v.x, v.y, v.z);
			}
			for (int k = bone; k >= 0; k = bones[k].parent) {
				sum[k].add(v);
				n[k]++;
			}
		}
		for (int i = 0; i < bones.length; i++) {
			if (n[i] > 0) {
				new Matrix4f(rest[i]).invert().transformPosition(sum[i].div(n[i]));
				if (sum[i].length() > 0.05f) {
					bones[i].middle.set(sum[i]).normalize();
				}
			}
		}
	}

	private float[] spots;

	/** Where every pixel of the picture lies on the model: u from left to right, v from top to bottom, both 0 to 1. */
	synchronized float[] spots() {
		if (spots != null) {
			return spots;
		}
		float[] s = new float[texW * texH * 2];
		java.util.Arrays.fill(s, 0.5f);
		Matrix4f[] rest = new Matrix4f[bones.length];
		for (int i = 0; i < bones.length; i++) {
			Bone o = bones[i];
			rest[i] = (o.parent >= 0 ? new Matrix4f(rest[o.parent]) : new Matrix4f()).translate(o.x, o.y, o.z).rotateZ(o.rz).rotateY(o.ry).rotateX(o.rx);
		}
		// wings are mirrored, so the gradient starts at the body on both sides
		float x0 = mirror ? 0 : bounds[0];
		float w = Math.max(0.01f, bounds[3] - x0);
		float h = Math.max(0.01f, bounds[4] - bounds[1]);
		float[] px = new float[4];
		float[] py = new float[4];
		Vector3f v = new Vector3f();
		for (int q = 0; q < count; q++) {
			for (int i = 0; i < 4; i++) {
				int o = (q * 4 + i) * 5;
				rest[owner[q * 4 + i]].transformPosition(v.set(quads[o], quads[o + 1], quads[o + 2]));
				px[i] = (v.x - x0) / w;
				py[i] = (v.y - bounds[1]) / h;
			}
			int o = q * 20;
			float u0 = quads[o + 3] * texW;
			float v0 = quads[o + 4] * texH;
			float ax = quads[o + 8] * texW - u0;
			float ay = quads[o + 9] * texH - v0;
			float bx = quads[o + 18] * texW - u0;
			float by = quads[o + 19] * texH - v0;
			float det = ax * by - ay * bx;
			if (Math.abs(det) < 0.01f) {
				continue;
			}
			float u2 = quads[o + 13] * texW;
			float v2 = quads[o + 14] * texH;
			int xa = Math.max(0, (int) Math.floor(Math.min(u0, u2) + 0.01f));
			int xb = Math.min(texW, (int) Math.ceil(Math.max(u0, u2) - 0.01f));
			int ya = Math.max(0, (int) Math.floor(Math.min(v0, v2) + 0.01f));
			int yb = Math.min(texH, (int) Math.ceil(Math.max(v0, v2) - 0.01f));
			for (int y = ya; y < yb; y++) {
				for (int x = xa; x < xb; x++) {
					float du = x + 0.5f - u0;
					float dv = y + 0.5f - v0;
					float a = Math.max(0, Math.min(1, (du * by - dv * bx) / det));
					float b = Math.max(0, Math.min(1, (dv * ax - du * ay) / det));
					int at = (y * texW + x) * 2;
					s[at] = Math.max(0, Math.min(1, px[0] + (px[1] - px[0]) * a + (px[3] - px[0]) * b));
					s[at + 1] = Math.max(0, Math.min(1, py[0] + (py[1] - py[0]) * a + (py[3] - py[0]) * b));
				}
			}
		}
		spots = s;
		return s;
	}

	private void grow(float x, float y, float z) {
		bounds[0] = Math.min(bounds[0], x);
		bounds[1] = Math.min(bounds[1], y);
		bounds[2] = Math.min(bounds[2], z);
		bounds[3] = Math.max(bounds[3], x);
		bounds[4] = Math.max(bounds[4], y);
		bounds[5] = Math.max(bounds[5], z);
	}

	/** Are there parts that swing while moving? */
	boolean swings() {
		for (Bone b : bones) {
			for (Driver d : b.drivers) {
				if (d.kind == Drive.SWING || d.kind == Drive.DRIFT) {
					return true;
				}
			}
		}
		return false;
	}

	public int faces() {
		return count;
	}
}
