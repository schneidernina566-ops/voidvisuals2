package de.voidvisuals.client.cosmetics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.cosmetics.ModelData.Invalid;
import de.voidvisuals.client.profiles.ProfileManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Own cosmetics on the disk: one folder each with info.json, texture.png and, for models, model.json. */
public final class Creations {
	public static final int MAX_FILE = 4 * 1024 * 1024;
	public static final int MAX_WIDTH = 1024;
	public static final int MAX_PIXELS = 1024 * 4096;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** A picture as plain numbers. */
	public record Picture(int[] px, int w, int h) {
	}

	private Creations() {
	}

	public static Path folder() {
		return Wardrobe.folder().resolve("cosmetics");
	}

	/** Reads all own cosmetics. Broken ones are skipped, they never stop the game. */
	public static void load() {
		Path dir = folder();
		if (!Files.isDirectory(dir)) {
			return;
		}
		List<Path> list;
		try (Stream<Path> s = Files.list(dir)) {
			list = s.filter(Files::isDirectory).sorted().limit(500).toList();
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("Own cosmetics could not be listed", e);
			return;
		}
		for (Path p : list) {
			try {
				Catalog.add(read(p));
			} catch (Invalid | IOException | RuntimeException e) {
				VoidVisuals.LOGGER.warn("Own cosmetic {} is skipped: {}", p.getFileName(), e.getMessage());
			}
		}
	}

	static JsonObject json(Path file) throws IOException, Invalid {
		if (Files.size(file) > MAX_FILE) {
			throw new Invalid("The file is too large (at most %s MB)", "4");
		}
		try {
			JsonElement e = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
			if (!e.isJsonObject()) {
				throw new Invalid("The structure of the model is wrong");
			}
			return e.getAsJsonObject();
		} catch (com.google.gson.JsonParseException | java.nio.charset.MalformedInputException | StackOverflowError e) {
			throw new Invalid("This file is not valid JSON");
		}
	}

	/** Reads a PNG. The size is checked before the picture is unpacked. */
	static Picture picture(Path file) throws IOException, Invalid {
		long size = Files.size(file);
		if (size > MAX_FILE) {
			throw new Invalid("The file is too large (at most %s MB)", "4");
		}
		return picture(Files.readAllBytes(file));
	}

	static Picture picture(byte[] raw) throws Invalid {
		byte[] head = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
		if (raw.length < 33) {
			throw new Invalid("This file is not a PNG picture");
		}
		for (int i = 0; i < 8; i++) {
			if (raw[i] != head[i]) {
				throw new Invalid("This file is not a PNG picture");
			}
		}
		int w = (raw[16] & 255) << 24 | (raw[17] & 255) << 16 | (raw[18] & 255) << 8 | raw[19] & 255;
		int h = (raw[20] & 255) << 24 | (raw[21] & 255) << 16 | (raw[22] & 255) << 8 | raw[23] & 255;
		if (w <= 0 || h <= 0 || w > MAX_WIDTH || (long) w * h > MAX_PIXELS) {
			throw new Invalid("The picture is too large (%s x %s, at most %s wide)", String.valueOf(w), String.valueOf(h), String.valueOf(MAX_WIDTH));
		}
		try (NativeImage img = NativeImage.read(raw)) {
			return new Picture(img.getPixels(), img.getWidth(), img.getHeight());
		} catch (IOException | RuntimeException e) {
			throw new Invalid("The picture is damaged and can't be read");
		}
	}

	static void write(Path file, Picture p) throws IOException {
		try (NativeImage img = new NativeImage(p.w, p.h, false)) {
			for (int y = 0; y < p.h; y++) {
				for (int x = 0; x < p.w; x++) {
					img.setPixel(x, y, p.px[y * p.w + x]);
				}
			}
			img.writeToFile(file);
		}
	}

	static String text(JsonObject o, String key, String def) {
		return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : def;
	}

	private static double number(JsonObject o, String key, double def) {
		try {
			return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsDouble() : def;
		} catch (NumberFormatException e) {
			return def;
		}
	}

	/** Pictures of a cape and how they move. */
	static CapeImage cape(JsonObject info, Picture p) throws Invalid {
		int frames = Math.max(1, Math.min(64, (int) number(info, "frames", 1)));
		if (p.h % frames != 0) {
			throw new Invalid("The picture has the wrong shape for a cape (%s x %s)", String.valueOf(p.w), String.valueOf(p.h));
		}
		int fh = p.h / frames;
		int[][] f = new int[frames][];
		for (int i = 0; i < frames; i++) {
			f[i] = java.util.Arrays.copyOfRange(p.px, i * fh * p.w, (i + 1) * fh * p.w);
		}
		return new CapeImage(f, p.w, fh, (float) Math.max(0.02, number(info, "frameTime", 0.1)), overlay(text(info, "overlay", "")), (int) number(info, "c1", 0x8B35FF) & 0xFFFFFF, (int) number(info, "c2", 0xE879F9) & 0xFFFFFF);
	}

	/** Everything of one own cosmetic in a single file, so that it can be given to a friend. */
	public static Path export(Cosmetic c) throws IOException, Invalid {
		if (!c.custom || c.file == null) {
			throw new IOException("not an own cosmetic");
		}
		JsonObject o = new JsonObject();
		o.addProperty("voidvisuals", "design");
		o.addProperty("format", 1);
		o.add("info", json(c.file.resolve("info.json")));
		o.addProperty("texture", java.util.Base64.getEncoder().encodeToString(Files.readAllBytes(c.file.resolve("texture.png"))));
		if (Files.exists(c.file.resolve("model.json"))) {
			o.add("model", json(c.file.resolve("model.json")));
		}
		Path dir = Wardrobe.folder().resolve("designs");
		Files.createDirectories(dir);
		String name = ProfileManager.clean(c.name);
		Path file = dir.resolve((name.isEmpty() ? c.slot.id : name) + ".json");
		Files.writeString(file, o.toString(), StandardCharsets.UTF_8);
		return file;
	}

	static boolean isDesign(JsonObject o) {
		return text(o, "voidvisuals", "").equals("design");
	}

	private static Cosmetic read(Path dir) throws IOException, Invalid {
		JsonObject info = json(dir.resolve("info.json"));
		Slot slot = Slot.byId(text(info, "slot", ""));
		if (slot == null || slot == Slot.AURA || slot == Slot.TRAIL) {
			throw new Invalid("The structure of the model is wrong");
		}
		String name = text(info, "name", dir.getFileName().toString());
		String id = "custom/" + dir.getFileName();
		Picture p = picture(dir.resolve("texture.png"));
		Cosmetic c;
		if (slot == Slot.CAPE) {
			CapeImage image = cape(info, p);
			c = new Cosmetic(id, slot, name, image.moving(), true);
			c.image = image;
		} else {
			JsonObject json = json(dir.resolve("model.json"));
			ModelData m = ModelData.parse(json, slot, p.px, p.w, p.h);
			boolean moves = m.regions.length > 0;
			for (ModelData.Bone b : m.bones) {
				moves |= b.drivers.length > 0;
			}
			c = new Cosmetic(id, slot, name, moves, true).model(() -> m);
			c.model();
		}
		c.file = dir;
		c.recipe = info.has("recipe") && info.get("recipe").isJsonObject() ? info.getAsJsonObject("recipe") : null;
		return c;
	}

	static String overlay(String s) {
		return List.of("galaxy", "energy", "flame", "rainbow", "aurora", "neon").contains(s) ? s : "";
	}

	/** An unfinished cape for the preview. */
	public static Cosmetic draft(CapeImage image) {
		Cosmetic c = new Cosmetic("custom/draft_cape", Slot.CAPE, "Design", image.moving(), true);
		c.image = image;
		Textures.forget(c.id);
		return c;
	}

	/** An unfinished hat for the preview. */
	public static Cosmetic draft(HatBuilder hat) throws Invalid {
		Cosmetic c = new Cosmetic("custom/draft_hat", Slot.HAT, "Design", true, true).ready(ModelData.parse(hat.json, Slot.HAT, hat.px, hat.picture().w(), hat.picture().h()));
		Textures.forget(c.id);
		return c;
	}

	/** Name of a folder that does not exist yet. */
	private static Path place(Slot slot, String name) {
		String slug = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
		if (slug.isEmpty()) {
			slug = "design";
		}
		slug = slot.id + "_" + slug.substring(0, Math.min(32, slug.length()));
		Path p = folder().resolve(slug);
		for (int i = 2; Files.exists(p); i++) {
			p = folder().resolve(slug + "_" + i);
		}
		return p;
	}

	/**
	 * Saves a cape. frames are stored below each other. old: the cosmetic that is replaced, or null for a new one.
	 */
	public static Cosmetic saveCape(Cosmetic old, String name, CapeImage image, JsonObject recipe) throws IOException, Invalid {
		JsonObject info = new JsonObject();
		info.addProperty("frames", image.frames.length);
		info.addProperty("frameTime", image.frameTime);
		info.addProperty("overlay", image.overlay);
		info.addProperty("c1", image.c1);
		info.addProperty("c2", image.c2);
		int[] all = new int[image.w * image.h * image.frames.length];
		for (int i = 0; i < image.frames.length; i++) {
			System.arraycopy(image.frames[i], 0, all, i * image.w * image.h, image.w * image.h);
		}
		return save(old, Slot.CAPE, name, info, recipe, null, new Picture(all, image.w, image.h * image.frames.length));
	}

	public static Cosmetic saveModel(Cosmetic old, Slot slot, String name, JsonObject model, Picture texture, JsonObject recipe) throws IOException, Invalid {
		// must be readable before anything is written
		ModelData.parse(model, slot, texture.px, texture.w, texture.h);
		return save(old, slot, name, new JsonObject(), recipe, model, texture);
	}

	private static Cosmetic save(Cosmetic old, Slot slot, String name, JsonObject info, JsonObject recipe, JsonObject model, Picture texture) throws IOException, Invalid {
		String clean = name.strip();
		clean = clean.isEmpty() ? "Design" : clean.substring(0, Math.min(28, clean.length()));
		info.addProperty("format", 1);
		info.addProperty("slot", slot.id);
		info.addProperty("name", clean);
		if (recipe != null) {
			info.add("recipe", recipe);
		}
		boolean replace = old != null && old.file != null && old.slot == slot;
		Path dir = replace ? old.file : place(slot, clean);
		Files.createDirectories(dir);
		write(dir.resolve("texture.png"), texture);
		if (model != null) {
			Files.writeString(dir.resolve("model.json"), model.toString(), StandardCharsets.UTF_8);
		}
		Files.writeString(dir.resolve("info.json"), GSON.toJson(info), StandardCharsets.UTF_8);
		Cosmetic c = read(dir);
		Catalog.add(c);
		if (replace) {
			Textures.forget(c.id);
			Wardrobe.replaced(c);
		}
		return c;
	}

	/** Deletes an own cosmetic from the disk and from all outfits. */
	public static void delete(Cosmetic c) {
		if (!c.custom || c.file == null || !c.file.getParent().equals(folder())) {
			return;
		}
		try (Stream<Path> s = Files.list(c.file)) {
			for (Path p : new ArrayList<>(s.toList())) {
				Files.deleteIfExists(p);
			}
			Files.deleteIfExists(c.file);
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("Own cosmetic {} could not be deleted", c.id, e);
		}
		Catalog.remove(c.id);
		Textures.forget(c.id);
		Wardrobe.removed(c);
	}

	public static void rename(Cosmetic c, String name) {
		if (c.file == null || name.isBlank()) {
			return;
		}
		c.name = name.strip().substring(0, Math.min(28, name.strip().length()));
		try {
			JsonObject info = json(c.file.resolve("info.json"));
			info.addProperty("name", c.name);
			Files.writeString(c.file.resolve("info.json"), GSON.toJson(info), StandardCharsets.UTF_8);
		} catch (IOException | Invalid e) {
			VoidVisuals.LOGGER.error("Own cosmetic {} could not be renamed", c.id, e);
		}
	}
}
