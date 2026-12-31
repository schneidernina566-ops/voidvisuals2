package de.voidvisuals.client.cosmetics;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.cosmetics.ModelData.Invalid;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

/** Turns PNG and JSON files into cosmetics. Every file is checked first, errors become a readable text. */
public final class Importer {
	/** Result of the check of one file. error is null when the file can be used. */
	public static final class Entry {
		public final Path file;
		public String name;
		public final boolean model;
		public String error;
		public String[] args = {};
		/** Short description, for example "64 x 32" or "24 cubes". */
		public String info = "";
		public Slot slot;
		/** Ready to be tried on before it is imported. */
		public Cosmetic preview;
		/** Exported by this mod: one file with everything, the place on the body is fixed. */
		public boolean design;
		private JsonObject recipe;
		private Slot built;
		private CapeImage cape;
		private JsonObject json;
		private Creations.Picture texture;

		Entry(Path file) {
			this.file = file;
			String n = file.getFileName().toString();
			model = n.toLowerCase(Locale.ROOT).endsWith(".json");
			name = n.substring(0, n.lastIndexOf('.'));
			slot = model ? guess(name) : Slot.CAPE;
		}
	}

	private Importer() {
	}

	public static Path folder() {
		return Wardrobe.folder().resolve("import");
	}

	private static Slot guess(String name) {
		String n = name.toLowerCase(Locale.ROOT);
		if (n.contains("wing") || n.contains("fl\u00fcgel")) {
			return Slot.WINGS;
		}
		if (n.contains("mask")) {
			return Slot.MASK;
		}
		if (n.contains("back") || n.contains("sword") || n.contains("r\u00fcck")) {
			return Slot.BACK;
		}
		return n.contains("pet") ? Slot.PET : Slot.HAT;
	}

	/** Checks all files of the import folder. */
	public static List<Entry> scan() {
		List<Entry> out = new ArrayList<>();
		try {
			Files.createDirectories(folder());
			List<Path> files;
			try (Stream<Path> s = Files.list(folder())) {
				files = s.filter(Files::isRegularFile).sorted().limit(400).toList();
			}
			// a picture that belongs to a model is not a cape
			Set<Path> used = new HashSet<>();
			for (Path p : files) {
				if (p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json")) {
					Entry e = check(new Entry(p));
					out.add(e);
					Path t = texture(p, e.json);
					if (t != null) {
						used.add(t.toAbsolutePath().normalize());
					}
				}
			}
			for (Path p : files) {
				if (p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png") && !used.contains(p.toAbsolutePath().normalize())) {
					out.add(check(new Entry(p)));
				}
			}
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("The import folder could not be read", e);
		}
		// usable files first
		out.sort(java.util.Comparator.comparing((Entry e) -> e.error != null).thenComparing(e -> e.name, String.CASE_INSENSITIVE_ORDER));
		return out;
	}

	/** Copies dropped files into the import folder. Returns how many could be used. */
	public static int drop(List<Path> files) {
		int n = 0;
		for (Path p : files) {
			String name = p.getFileName() == null ? "" : p.getFileName().toString();
			String low = name.toLowerCase(Locale.ROOT);
			try {
				if (!Files.isRegularFile(p) || !(low.endsWith(".png") || low.endsWith(".json") || low.endsWith(".mcmeta")) || Files.size(p) > Creations.MAX_FILE) {
					continue;
				}
				Files.createDirectories(folder());
				Files.copy(p, folder().resolve(name.replaceAll("[\\\\/:*?\"<>|]", "_")), StandardCopyOption.REPLACE_EXISTING);
				n++;
			} catch (IOException e) {
				VoidVisuals.LOGGER.warn("Dropped file {} could not be copied: {}", name, e.toString());
			}
		}
		return n;
	}

	/** Checks a file completely, nothing that happens here can crash the game. */
	public static Entry check(Entry e) {
		e.error = null;
		e.preview = null;
		try {
			if (e.model) {
				e.json = Creations.json(e.file);
				if (Creations.isDesign(e.json)) {
					design(e);
					e.built = e.slot;
					return e;
				}
				Path t = texture(e.file, e.json);
				if (t == null) {
					throw new Invalid("The texture is missing: put %s next to the model", e.name + ".png");
				}
				e.texture = Creations.picture(t);
				ModelData m = ModelData.parse(e.json, e.slot, e.texture.px(), e.texture.w(), e.texture.h());
				float[] b = m.bounds;
				if (b[3] - b[0] > 160 || b[4] - b[1] > 160 || b[5] - b[2] > 160) {
					throw new Invalid("The model is too large");
				}
				e.info = m.count / 6 + " / " + ModelData.MAX_CUBES;
				e.preview = new Cosmetic("custom/import_" + e.name.hashCode() + "_" + e.slot.id, e.slot, e.name, false, true).model(() -> m);
				e.preview.model();
			} else {
				Creations.Picture p = Creations.picture(e.file);
				e.texture = p;
				e.cape = CapeImage.of(p.px(), p.w(), p.h(), frameTime(e.file));
				if (e.cape.empty()) {
					throw new Invalid("The picture is completely transparent");
				}
				e.info = p.w() + " x " + p.h() + (e.cape.frames.length > 1 ? ", " + e.cape.frames.length + " x" : "");
				e.preview = new Cosmetic("custom/import_" + e.name.hashCode(), Slot.CAPE, e.name, e.cape.moving(), true);
				e.preview.image = e.cape;
				Textures.forget(e.preview.id);
			}
			e.built = e.slot;
		} catch (Invalid x) {
			e.error = x.getMessage();
			e.args = x.args;
		} catch (IOException | RuntimeException | OutOfMemoryError x) {
			VoidVisuals.LOGGER.warn("Import of {} failed: {}", e.file, x.toString());
			e.error = "The file could not be read";
			e.args = new String[0];
		}
		return e;
	}

	/** Reads a file that was exported by this mod. */
	private static void design(Entry e) throws Invalid {
		JsonObject info = part(e.json, "info");
		Slot slot = Slot.byId(Creations.text(info, "slot", ""));
		if (slot == null || slot == Slot.AURA || slot == Slot.TRAIL) {
			throw new Invalid("The structure of the model is wrong");
		}
		byte[] png;
		try {
			png = java.util.Base64.getDecoder().decode(Creations.text(e.json, "texture", ""));
		} catch (IllegalArgumentException x) {
			throw new Invalid("The picture is damaged and can't be read");
		}
		e.design = true;
		e.slot = slot;
		e.name = Creations.text(info, "name", e.name).strip();
		e.texture = Creations.picture(png);
		e.recipe = info.has("recipe") && info.get("recipe").isJsonObject() ? info.getAsJsonObject("recipe") : null;
		if (slot == Slot.CAPE) {
			e.cape = Creations.cape(info, e.texture);
			e.info = e.texture.w() + " x " + e.texture.h();
			e.preview = new Cosmetic("custom/import_" + e.name.hashCode(), slot, e.name, e.cape.moving(), true);
			e.preview.image = e.cape;
			Textures.forget(e.preview.id);
			return;
		}
		ModelData m = ModelData.parse(part(e.json, "model"), slot, e.texture.px(), e.texture.w(), e.texture.h());
		e.info = m.count / 6 + " / " + ModelData.MAX_CUBES;
		e.preview = new Cosmetic("custom/import_" + e.name.hashCode() + "_" + slot.id, slot, e.name, false, true).model(() -> m);
		e.preview.model();
	}

	private static JsonObject part(JsonObject o, String key) throws Invalid {
		if (!o.has(key) || !o.get(key).isJsonObject()) {
			throw new Invalid("The structure of the model is wrong");
		}
		return o.getAsJsonObject(key);
	}

	/** Seconds per picture from an optional .mcmeta file. */
	private static float frameTime(Path png) {
		Path meta = png.resolveSibling(png.getFileName() + ".mcmeta");
		try {
			if (Files.isRegularFile(meta)) {
				JsonObject o = Creations.json(meta);
				if (o.has("animation") && o.getAsJsonObject("animation").has("frametime")) {
					return Math.max(1, Math.min(200, o.getAsJsonObject("animation").get("frametime").getAsInt())) / 20f;
				}
			}
		} catch (IOException | Invalid | RuntimeException e) {
			VoidVisuals.LOGGER.warn("{} is ignored: {}", meta.getFileName(), e.toString());
		}
		return 0.1f;
	}

	/** Finds the picture of a model: same name, or a name from the model. Only files of the same folder are used. */
	private static Path texture(Path model, JsonObject json) {
		String n = model.getFileName().toString();
		List<String> names = new ArrayList<>(List.of(n.substring(0, n.lastIndexOf('.'))));
		if (json != null && json.has("texture") && json.get("texture").isJsonPrimitive()) {
			names.add(json.get("texture").getAsString());
		}
		if (json != null && json.has("textures") && json.get("textures").isJsonObject()) {
			for (JsonElement e : json.getAsJsonObject("textures").asMap().values()) {
				if (e.isJsonPrimitive()) {
					names.add(e.getAsString());
				}
			}
		}
		for (String s : names) {
			String base = s.substring(Math.max(s.lastIndexOf('/'), Math.max(s.lastIndexOf('\\'), s.lastIndexOf(':'))) + 1);
			if (base.endsWith(".png")) {
				base = base.substring(0, base.length() - 4);
			}
			// only plain names: some characters are not allowed in file names and would cause an error
			if (!base.matches("[\\p{L}\\p{N} _.()+-]{1,120}") || base.startsWith(".")) {
				continue;
			}
			try {
				Path p = model.resolveSibling(base + ".png");
				if (Files.isRegularFile(p)) {
					return p;
				}
			} catch (java.nio.file.InvalidPathException x) {
				// this system has no such letters in file names
				VoidVisuals.LOGGER.debug("Skipped texture name: {}", x.getMessage());
			}
		}
		return null;
	}

	/** Changes the place of a model and checks it again. */
	public static void slot(Entry e, Slot slot) {
		if (e.model && !e.design && slot.model() && slot != e.slot) {
			e.slot = slot;
			check(e);
		}
	}

	/** Makes a finished cosmetic. */
	public static Cosmetic take(Entry e) throws IOException, Invalid {
		if (e.error != null || e.built != e.slot) {
			throw new Invalid("The file could not be read");
		}
		if (e.design) {
			return e.slot == Slot.CAPE ? Creations.saveCape(null, e.name, e.cape, e.recipe) : Creations.saveModel(null, e.slot, e.name, part(e.json, "model"), e.texture, e.recipe);
		}
		String name = e.name.replace('_', ' ').replace('-', ' ').strip();
		name = name.isEmpty() ? "Import" : Character.toUpperCase(name.charAt(0)) + name.substring(1);
		return e.model ? Creations.saveModel(null, e.slot, name, e.json, e.texture, null) : Creations.saveCape(null, name, e.cape, null);
	}
}
