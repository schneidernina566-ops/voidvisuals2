package de.voidvisuals.client.cosmetics;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import de.voidvisuals.VoidVisuals;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

/** All cosmetics that exist: the built in ones and everything the player made or imported. */
public final class Catalog {
	private static final String ROOT = "/assets/" + VoidVisuals.MOD_ID + "/cosmetics/";
	private static final Map<String, Cosmetic> ALL = new LinkedHashMap<>();

	private Catalog() {
	}

	public static void load() {
		ALL.clear();
		for (CapeArt.Design d : CapeArt.ALL) {
			Cosmetic c = new Cosmetic("cape/" + d.id(), Slot.CAPE, d.name(), d.animated(), false);
			c.cape = d;
			c.fresh = CapeDesigns.NEW.contains(d);
			ALL.put(c.id, c);
		}
		try (Reader in = open("index.json")) {
			for (JsonElement e : JsonParser.parseReader(in).getAsJsonArray()) {
				JsonObject o = e.getAsJsonObject();
				Slot slot = Slot.byId(o.get("slot").getAsString());
				String id = o.get("id").getAsString();
				if (slot == null) {
					continue;
				}
				if (id.equals("mini_ghost")) {
					add(new Cosmetic("pet/mini_enderman", Slot.PET, "Mini Enderman", true, false).model(Catalog::enderman));
				}
				Cosmetic c = new Cosmetic(slot.id + "/" + id, slot, o.get("name").getAsString(), o.get("animated").getAsBoolean(), false).model(() -> read(slot, id));
				c.fresh = o.has("new");
				add(c);
			}
		} catch (IOException | RuntimeException e) {
			VoidVisuals.LOGGER.error("The list of cosmetics could not be read", e);
		}
		for (Auras.Def d : Auras.TRAILS) {
			Cosmetic c = new Cosmetic("trail/" + d.id(), Slot.TRAIL, d.name(), true, false);
			c.fx = d;
			c.fresh = Auras.TRAILS.indexOf(d) >= 10;
			add(c);
		}
		for (Auras.Def d : Auras.AURAS) {
			Cosmetic c = new Cosmetic("aura/" + d.id(), Slot.AURA, d.name(), true, false);
			c.fx = d;
			c.fresh = Auras.AURAS.indexOf(d) >= 10;
			add(c);
		}
	}

	static void add(Cosmetic c) {
		ALL.put(c.id, c);
	}

	static void remove(String id) {
		ALL.remove(id);
	}

	private static Reader open(String path) throws IOException {
		InputStream in = Catalog.class.getResourceAsStream(ROOT + path);
		if (in == null) {
			throw new IOException("Missing file " + path);
		}
		return new InputStreamReader(in, StandardCharsets.UTF_8);
	}

	private static ModelData read(Slot slot, String id) throws Exception {
		try (Reader in = open(slot.id + "/" + id + ".json"); InputStream png = Catalog.class.getResourceAsStream(ROOT + slot.id + "/" + id + ".png")) {
			JsonObject json = JsonParser.parseReader(in).getAsJsonObject();
			if (png == null) {
				throw new IOException("Missing texture of " + id);
			}
			try (NativeImage img = NativeImage.read(png)) {
				return ModelData.parse(json, slot, img.getPixels(), img.getWidth(), img.getHeight());
			}
		}
	}

	public static Cosmetic get(String id) {
		return ALL.get(id);
	}

	public static List<Cosmetic> all() {
		return new ArrayList<>(ALL.values());
	}

	/** Own creations first, then the built in ones. */
	public static List<Cosmetic> of(Slot slot) {
		List<Cosmetic> out = new ArrayList<>();
		for (Cosmetic c : ALL.values()) {
			if (c.slot == slot && c.custom) {
				out.add(c);
			}
		}
		for (Cosmetic c : ALL.values()) {
			if (c.slot == slot && !c.custom) {
				out.add(c);
			}
		}
		return out;
	}

	/** Starts reading all models in the background, so that the cards appear without a delay. */
	public static void preload() {
		ALL.values().forEach(Cosmetic::model);
	}

	// ----- the enderman of the game as a small pet -----------------------------------------------------

	/** Takes the model and the texture from the game itself and gives the parts small animations. */
	private static ModelData enderman() {
		ModelPart root = Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.ENDERMAN);
		ModelData m = new ModelData();
		m.vanilla = Identifier.withDefaultNamespace("textures/entity/enderman/enderman.png");
		m.vanillaGlow = Identifier.withDefaultNamespace("textures/entity/enderman/enderman_eyes.png");
		m.texW = 64;
		m.texH = 32;
		float k = 0.2f;
		List<ModelData.Bone> bones = new ArrayList<>();
		ModelData.Bone base = new ModelData.Bone();
		base.y = -24 * k;
		base.drivers = new ModelData.Driver[] {new ModelData.Driver(ModelData.Drive.SIN, 2, 1.6f, 0.2f, 0, null, null)};
		bones.add(base);
		ModelData.Builder b = new ModelData.Builder();
		part(root.getChild("body"), 0, k, bones, b, 0);
		int head = part(root.getChild("head"), 0, k, bones, b, 1, new ModelData.Driver(ModelData.Drive.LOOK, 0, 26, 0.2f, 0, null, null), new ModelData.Driver(ModelData.Drive.TWITCH, 2, 7, 0.3f, 0, null, null));
		if (root.getChild("head").hasChild("hat")) {
			part(root.getChild("head").getChild("hat"), head, k, bones, b, 1);
		}
		part(root.getChild("right_arm"), 0, k, bones, b, 0, new ModelData.Driver(ModelData.Drive.SIN, 0, 9, 0.24f, 0, null, null));
		part(root.getChild("left_arm"), 0, k, bones, b, 0, new ModelData.Driver(ModelData.Drive.SIN, 0, 9, 0.24f, 0.5f, null, null));
		part(root.getChild("right_leg"), 0, k, bones, b, 0);
		part(root.getChild("left_leg"), 0, k, bones, b, 0);
		m.bones = bones.toArray(new ModelData.Bone[0]);
		m.effects = new ModelData.Effect[] {new ModelData.Effect("ember", new int[] {0xD946EF, 0x8B35FF}, 7, new float[] {-2, 0, -2, 2, 9, 2}, false, 0, new float[3], 0)};
		m.finish(b);
		return m;
	}

	private static int part(ModelPart part, int parent, float k, List<ModelData.Bone> bones, ModelData.Builder b, float glow, ModelData.Driver... drivers) {
		ModelData.Bone bone = new ModelData.Bone();
		bone.parent = parent;
		bone.x = part.x * k;
		bone.y = part.y * k;
		bone.z = part.z * k;
		bone.drivers = drivers;
		short index = (short) bones.size();
		bones.add(bone);
		// only the cubes of this part, not of its children
		part.visit(new com.mojang.blaze3d.vertex.PoseStack(), (pose, path, i, cube) -> {
			if (!path.isEmpty()) {
				return;
			}
			for (ModelPart.Polygon p : cube.polygons) {
				Vector3f[] c = new Vector3f[4];
				float[] u = new float[4];
				float[] v = new float[4];
				for (int q = 0; q < 4; q++) {
					ModelPart.Vertex x = p.vertices()[q];
					// the reader expects y up
					c[q] = new Vector3f(x.x() * k, -x.y() * k, x.z() * k);
					u[q] = x.u();
					v[q] = x.v();
				}
				b.add(c, new Vector3f(p.normal().x(), -p.normal().y(), p.normal().z()), u, v, new short[] {index, index, index, index}, 0);
			}
		});
		if (glow > 0) {
			for (int i = 0; i < b.owner.size(); i++) {
				if (b.owner.get(i)[0] == index) {
					b.glow.set(i, 0.001f);
				}
			}
		}
		return index;
	}
}
