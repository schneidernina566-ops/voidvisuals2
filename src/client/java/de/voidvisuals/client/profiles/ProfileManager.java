package de.voidvisuals.client.profiles;

import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.VoidConfig;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Named setting profiles. Each profile is one JSON file in config/voidvisuals/profiles/. You can
 * share a profile by sending the file and import one by putting it into that folder.
 */
public final class ProfileManager {
	private ProfileManager() {
	}

	public static Path dir() {
		return FabricLoader.getInstance().getConfigDir().resolve("voidvisuals").resolve("profiles");
	}

	/** Keeps only letters, digits, space, dash and underscore. Returns "" when nothing is left. */
	public static String clean(String name) {
		String cleaned = name == null ? "" : name.replaceAll("[^\\p{L}\\p{N} _-]", "").trim();
		return cleaned.length() > 32 ? cleaned.substring(0, 32).trim() : cleaned;
	}

	private static Path file(String name) {
		return dir().resolve(name + ".json");
	}

	public static List<String> list() {
		List<String> names = new ArrayList<>();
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
		return names;
	}

	public static boolean exists(String name) {
		return Files.exists(file(name));
	}

	/** Saves the current settings under the given name. */
	public static boolean save(String rawName) {
		String name = clean(rawName);
		if (name.isEmpty()) {
			return false;
		}
		try {
			Files.createDirectories(dir());
			VoidConfig cfg = VoidConfig.get();
			cfg.activeProfile = name;
			Files.writeString(file(name), cfg.toJson(), StandardCharsets.UTF_8);
			VoidConfig.save();
			return true;
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("Could not save profile {}", name, e);
			return false;
		}
	}

	/** Loads a profile and makes it the live configuration. Returns false when it is missing or broken. */
	public static boolean load(String name) {
		Path path = file(name);
		if (!Files.exists(path)) {
			return false;
		}
		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			VoidConfig loaded = VoidConfig.fromJson(reader);
			if (loaded == null) {
				return false;
			}
			loaded.activeProfile = name;
			VoidConfig.replace(loaded);
			return true;
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("Could not load profile {}", name, e);
			return false;
		}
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
}
