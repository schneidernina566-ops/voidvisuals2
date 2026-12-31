package de.voidvisuals.client.profiles;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.VoidConfig;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.text.Normalizer;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Named presets with all settings. Each one is a JSON file in config/voidvisuals/profiles. Presets can be shared as
 * a file or as a short text. Personal things (waypoints, own badges, play time ...) are never part of a preset.
 */
public final class ProfileManager {
	public static final String[] CATEGORIES = {"PvP", "Performance", "Minimal", "Cinematic", "Purple", "Competitive", "Custom"};
	private static final String CODE = "VVPRESET1:";
	private static final int MAX = 1_000_000;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	/** Category of every known file, read again when the list is read. */
	private static final Map<String, Integer> KINDS = new HashMap<>();
	private static boolean dirty;
	private static boolean writing;
	private static int ticks;

	private ProfileManager() {
	}

	public static Path dir() {
		return FabricLoader.getInstance().getConfigDir().resolve("voidvisuals").resolve("profiles");
	}

	/** Exported presets land here. */
	public static Path exports() {
		return FabricLoader.getInstance().getConfigDir().resolve("voidvisuals").resolve("export");
	}

	/** Keeps only letters, digits, space, dash and underscore, so that it can be a file name. Returns "" when nothing is left. */
	public static String clean(String name) {
		String cleaned = name == null ? "" : name.replaceAll("[^\\p{L}\\p{N} _-]", "").trim();
		cleaned = cleaned.length() > 32 ? cleaned.substring(0, 32).trim() : cleaned;
		// Windows does not allow files with these names
		if (cleaned.matches("(?i)con|prn|aux|nul|com\\d|lpt\\d")) {
			cleaned = "_" + cleaned;
		}
		try {
			Path.of(cleaned);
		} catch (InvalidPathException e) {
			// some systems only know plain letters
			cleaned = Normalizer.normalize(cleaned, Normalizer.Form.NFD).replaceAll("[^A-Za-z0-9 _-]", "").trim();
		}
		return cleaned;
	}

	private static Path file(String name) {
		return dir().resolve(name + ".json");
	}

	public static List<String> list() {
		List<String> names = new ArrayList<>();
		KINDS.clear();
		if (!Files.isDirectory(dir())) {
			return names;
		}
		try (Stream<Path> stream = Files.list(dir())) {
			stream.map(p -> p.getFileName().toString())
				.filter(n -> n.toLowerCase(Locale.ROOT).endsWith(".json"))
				.map(n -> n.substring(0, n.length() - 5))
				.sorted(String.CASE_INSENSITIVE_ORDER)
				.forEach(names::add);
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("Could not list profiles", e);
		}
		for (String n : names) {
			KINDS.put(n, readKind(n));
		}
		return names;
	}

	public static boolean exists(String name) {
		return Files.exists(file(name));
	}

	/** Index in CATEGORIES. Files of older versions count as Custom. */
	public static int category(String name) {
		return KINDS.getOrDefault(name, CATEGORIES.length - 1);
	}

	private static int readKind(String name) {
		try {
			JsonObject o = read(name);
			return o == null ? CATEGORIES.length - 1 : kind(o);
		} catch (IOException | RuntimeException e) {
			return CATEGORIES.length - 1;
		}
	}

	private static int kind(JsonObject o) {
		if (o.has("_preset") && o.get("_preset").isJsonObject() && o.getAsJsonObject("_preset").has("category")) {
			String c = o.getAsJsonObject("_preset").get("category").getAsString();
			for (int i = 0; i < CATEGORIES.length; i++) {
				if (CATEGORIES[i].equals(c)) {
					return i;
				}
			}
		}
		return CATEGORIES.length - 1;
	}

	private static JsonObject read(String name) throws IOException {
		Path p = file(name);
		if (!Files.exists(p) || Files.size(p) > MAX) {
			return null;
		}
		JsonElement e = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8));
		return e.isJsonObject() ? e.getAsJsonObject() : null;
	}

	private static void write(String name, JsonObject o) throws IOException {
		Files.createDirectories(dir());
		Path part = dir().resolve(name + ".part");
		Files.writeString(part, GSON.toJson(o), StandardCharsets.UTF_8);
		Files.move(part, file(name), StandardCopyOption.REPLACE_EXISTING);
	}

	private static JsonObject current(int category) {
		JsonObject o = VoidConfig.get().shareable();
		JsonObject meta = new JsonObject();
		meta.addProperty("category", CATEGORIES[Math.max(0, Math.min(CATEGORIES.length - 1, category))]);
		meta.addProperty("version", VoidVisuals.VERSION);
		o.add("_preset", meta);
		return o;
	}

	/** Saves the current settings under the given name. An existing preset keeps its category. */
	public static boolean save(String rawName) {
		String n = clean(rawName);
		return save(rawName, exists(n) ? readKind(n) : CATEGORIES.length - 1);
	}

	public static boolean save(String rawName, int category) {
		String name = clean(rawName);
		if (name.isEmpty()) {
			return false;
		}
		try {
			write(name, current(category));
			KINDS.put(name, category);
			VoidConfig.get().activeProfile = name;
			writing = true;
			VoidConfig.save();
			writing = false;
			dirty = false;
			return true;
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("Could not save profile {}", name, e);
			return false;
		}
	}

	/** Loads a profile and makes it the live configuration. Returns false when it is missing or broken. */
	public static boolean load(String name) {
		try {
			JsonObject o = read(name);
			VoidConfig loaded = o == null ? null : VoidConfig.fromJson(new StringReader(o.toString()));
			if (loaded == null) {
				return false;
			}
			flush();
			use(loaded, name);
			return true;
		} catch (IOException | RuntimeException e) {
			VoidVisuals.LOGGER.error("Could not load profile {}", name, e);
			return false;
		}
	}

	/** Puts other settings in place, everything personal stays. */
	public static void use(VoidConfig loaded, String name) {
		if (VoidConfig.get().activeProfile.isEmpty()) {
			// these settings are in no preset, so they would be gone
			Backups.create("before_preset");
		}
		loaded.keepPersonal(VoidConfig.get());
		loaded.activeProfile = name;
		writing = true;
		VoidConfig.replace(loaded);
		writing = false;
		dirty = false;
	}

	public static boolean delete(String name) {
		try {
			boolean removed = Files.deleteIfExists(file(name));
			if (removed && name.equals(VoidConfig.get().activeProfile)) {
				VoidConfig.get().activeProfile = "";
				VoidConfig.save();
			}
			return removed;
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("Could not delete profile {}", name, e);
			return false;
		}
	}

	/** Returns the new name, or null when it is empty, taken or the file can not be moved. */
	public static String rename(String old, String rawName) {
		String name = clean(rawName);
		if (name.isEmpty() || !exists(old) || !name.equalsIgnoreCase(old) && exists(name)) {
			return null;
		}
		try {
			Files.move(file(old), file(name), StandardCopyOption.REPLACE_EXISTING);
			if (old.equals(VoidConfig.get().activeProfile)) {
				VoidConfig.get().activeProfile = name;
				VoidConfig.save();
			}
			return name;
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("Could not rename profile {}", old, e);
			return null;
		}
	}

	/** A free name that starts like the given one. */
	private static String free(String name) {
		String base = clean(name).isEmpty() ? "Preset" : clean(name);
		String n = base;
		for (int i = 2; exists(n); i++) {
			String end = " " + i;
			n = base.substring(0, Math.min(base.length(), 32 - end.length())) + end;
		}
		return n;
	}

	/** Returns the name of the copy or null. */
	public static String duplicate(String name) {
		try {
			JsonObject o = read(name);
			if (o == null) {
				return null;
			}
			String n = free(name);
			write(n, o);
			return n;
		} catch (IOException | RuntimeException e) {
			VoidVisuals.LOGGER.error("Could not copy profile {}", name, e);
			return null;
		}
	}

	public static boolean setCategory(String name, int category) {
		try {
			JsonObject o = read(name);
			if (o == null) {
				return false;
			}
			JsonObject meta = new JsonObject();
			meta.addProperty("category", CATEGORIES[category]);
			meta.addProperty("version", VoidVisuals.VERSION);
			o.add("_preset", meta);
			write(name, o);
			KINDS.put(name, category);
			return true;
		} catch (IOException | RuntimeException e) {
			VoidVisuals.LOGGER.error("Could not change profile {}", name, e);
			return false;
		}
	}

	// ----- sharing ---------------------------------------------------------------------------------

	/** Preset without anything personal, also when the file is from an older version. */
	private static JsonObject clean(String name, JsonObject o) {
		VoidConfig c = VoidConfig.fromJson(new StringReader(o.toString()));
		if (c == null) {
			return null;
		}
		JsonObject r = c.shareable();
		JsonObject meta = new JsonObject();
		meta.addProperty("name", name);
		meta.addProperty("category", CATEGORIES[kind(o)]);
		meta.addProperty("version", VoidVisuals.VERSION);
		r.add("_preset", meta);
		return r;
	}

	/** Writes the preset into the export folder. Returns the file or null. */
	public static Path export(String name) {
		try {
			JsonObject o = read(name);
			JsonObject r = o == null ? null : clean(name, o);
			if (r == null) {
				return null;
			}
			Files.createDirectories(exports());
			Path out = exports().resolve(name + ".vvpreset.json");
			Files.writeString(out, GSON.toJson(r), StandardCharsets.UTF_8);
			return out;
		} catch (IOException | RuntimeException e) {
			VoidVisuals.LOGGER.error("Could not export profile {}", name, e);
			return null;
		}
	}

	/** Text with the whole preset, for a chat or Discord. Null when the preset can not be read. */
	public static String code(String name) {
		try {
			JsonObject o = read(name);
			JsonObject r = o == null ? null : clean(name, o);
			if (r == null) {
				return null;
			}
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			try (DeflaterOutputStream z = new DeflaterOutputStream(out)) {
				z.write(r.toString().getBytes(StandardCharsets.UTF_8));
			}
			return CODE + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	/** Takes over a shared text or the content of a file as a new preset. Returns its name or null. */
	public static String receive(String text, String fallback) {
		if (text == null || text.length() > MAX) {
			return null;
		}
		try {
			String t = text.strip();
			if (t.startsWith(CODE)) {
				try (InflaterInputStream z = new InflaterInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(t.substring(CODE.length()))))) {
					byte[] all = z.readNBytes(MAX);
					if (all.length >= MAX) {
						return null;
					}
					t = new String(all, StandardCharsets.UTF_8);
				}
			}
			JsonElement e = JsonParser.parseString(t);
			// an outfit or any other JSON file is not a preset
			if (!e.isJsonObject() || !e.getAsJsonObject().has("modules") || !e.getAsJsonObject().get("modules").isJsonObject()) {
				return null;
			}
			JsonObject o = e.getAsJsonObject();
			String name = fallback;
			if (o.has("_preset") && o.get("_preset").isJsonObject() && o.getAsJsonObject("_preset").has("name")) {
				name = o.getAsJsonObject("_preset").get("name").getAsString();
			}
			JsonObject r = clean(name, o);
			if (r == null) {
				return null;
			}
			String n = free(name);
			write(n, r);
			KINDS.put(n, kind(r));
			return n;
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	// ----- automatic saving ------------------------------------------------------------------------

	/** Called whenever the settings are written. */
	public static void changed() {
		if (!writing) {
			dirty = true;
		}
	}

	public static void tick() {
		if (++ticks % 40 == 0) {
			flush();
		}
	}

	/** Writes changes into the active preset, when that is switched on. */
	public static void flush() {
		if (!dirty) {
			return;
		}
		dirty = false;
		String name = VoidConfig.get().activeProfile;
		if (name.isEmpty() || !VoidConfig.flag("presets.auto") || !exists(name)) {
			return;
		}
		try {
			write(name, current(category(name)));
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("Could not save profile {}", name, e);
		}
	}
}
