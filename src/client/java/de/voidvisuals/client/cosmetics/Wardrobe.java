package de.voidvisuals.client.cosmetics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.VoidConfig;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.fabricmc.loader.api.FabricLoader;

/** What the player wears, the saved outfits, favorites and who else gets an outfit. */
public final class Wardrobe {
	public static final int OUTFITS = 10;
	private static final String CODE = "VVOUTFIT1:";
	private static final int MAX_CODE = 200_000;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** The current look. Its options are the same objects as in {@link #options}. */
	private static Outfit now = new Outfit("");
	private static final Map<String, Options> OPTIONS = new HashMap<>();
	private static final Outfit[] SAVED = new Outfit[OUTFITS];
	private static final Set<String> FAVORITES = new LinkedHashSet<>();
	/** Player name in lower case -> number of the outfit, -1 = the current look. */
	private static final Map<String, Integer> PLAYERS = new TreeMap<>();
	private static final Map<String, String> PLAYER_NAMES = new LinkedHashMap<>();
	/** Outfit that was loaded last, -1 none. */
	private static int active = -1;

	private Wardrobe() {
	}

	public static Path folder() {
		return FabricLoader.getInstance().getConfigDir().resolve("voidvisuals");
	}

	private static Path file() {
		return folder().resolve("cosmetics.json");
	}

	// ----- wearing -----------------------------------------------------------------------------------

	public static Outfit now() {
		return now;
	}

	public static Options options(Cosmetic c) {
		return OPTIONS.computeIfAbsent(c.id, id -> new Options(c));
	}

	public static boolean wears(Cosmetic c) {
		Outfit.Item i = now.get(c.slot);
		return i != null && i.c().id.equals(c.id);
	}

	/** Puts a cosmetic on, or takes it off when it is already worn. */
	public static boolean toggle(Cosmetic c) {
		if (wears(c)) {
			now.items.remove(c.slot);
			save();
			return false;
		}
		wear(c);
		return true;
	}

	public static void wear(Cosmetic c) {
		now.items.put(c.slot, new Outfit.Item(c, options(c)));
		save();
	}

	public static void takeOff(Slot slot) {
		now.items.remove(slot);
		save();
	}

	public static void clear() {
		now.items.clear();
		save();
	}

	public static boolean favorite(Cosmetic c) {
		return FAVORITES.contains(c.id);
	}

	public static void favorite(Cosmetic c, boolean on) {
		if (on) {
			FAVORITES.add(c.id);
		} else {
			FAVORITES.remove(c.id);
		}
		save();
	}

	/** Forgets everything about a deleted own cosmetic. */
	static void removed(Cosmetic c) {
		now.items.values().removeIf(i -> i.c().id.equals(c.id));
		for (Outfit o : SAVED) {
			if (o != null) {
				o.items.values().removeIf(i -> i.c().id.equals(c.id));
			}
		}
		FAVORITES.remove(c.id);
		OPTIONS.remove(c.id);
		save();
	}

	/** An own cosmetic was changed: everything that wears it gets the new version. */
	static void replaced(Cosmetic c) {
		Options old = OPTIONS.remove(c.id);
		if (old != null) {
			options(c).load(old.save());
		}
		Outfit.Item i = now.get(c.slot);
		if (i != null && i.c().id.equals(c.id)) {
			now.items.put(c.slot, new Outfit.Item(c, options(c)));
		}
		for (Outfit o : SAVED) {
			Outfit.Item s = o == null ? null : o.get(c.slot);
			if (s != null && s.c().id.equals(c.id)) {
				o.items.put(c.slot, new Outfit.Item(c, new Options(c).load(s.o().save())));
			}
		}
	}

	// ----- outfits -----------------------------------------------------------------------------------

	public static Outfit outfit(int i) {
		return SAVED[i];
	}

	public static int active() {
		return active;
	}

	/** Saves the current look into a place. An existing name is kept. */
	public static void store(int i) {
		SAVED[i] = now.copy(SAVED[i] != null ? SAVED[i].name : "Outfit " + (i + 1));
		active = i;
		save();
	}

	public static void apply(int i) {
		if (SAVED[i] != null) {
			apply(SAVED[i]);
			active = i;
			save();
		}
	}

	private static void apply(Outfit o) {
		now.items.clear();
		o.items.forEach((slot, item) -> {
			OPTIONS.put(item.c().id, item.o().copy());
			now.items.put(slot, new Outfit.Item(item.c(), OPTIONS.get(item.c().id)));
		});
	}

	public static void rename(int i, String name) {
		if (SAVED[i] != null && !name.isBlank()) {
			SAVED[i].name = name.strip().substring(0, Math.min(24, name.strip().length()));
			save();
		}
	}

	/** Copies an outfit into the next empty place. Returns the place, or -1 when all are full. */
	public static int duplicate(int i) {
		for (int k = 0; k < OUTFITS; k++) {
			if (SAVED[k] == null && SAVED[i] != null) {
				String name = SAVED[i].name + " 2";
				SAVED[k] = SAVED[i].copy(name.substring(0, Math.min(24, name.length())));
				save();
				return k;
			}
		}
		return -1;
	}

	public static void delete(int i) {
		SAVED[i] = null;
		if (active == i) {
			active = -1;
		}
		PLAYERS.values().removeIf(v -> v == i);
		PLAYER_NAMES.keySet().retainAll(PLAYERS.keySet());
		save();
	}

	/** Short text that contains the whole outfit. */
	public static String code(Outfit o) {
		try {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			try (DeflaterOutputStream z = new DeflaterOutputStream(out)) {
				z.write(o.save().toString().getBytes(StandardCharsets.UTF_8));
			}
			return CODE + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Reads a code or the content of an exported file. Returns null when it is not an outfit. */
	public static Outfit read(String text) {
		if (text == null || text.length() > MAX_CODE) {
			return null;
		}
		try {
			String t = text.strip();
			if (t.startsWith(CODE)) {
				byte[] raw = Base64.getUrlDecoder().decode(t.substring(CODE.length()));
				try (InflaterInputStream z = new InflaterInputStream(new ByteArrayInputStream(raw))) {
					byte[] all = z.readNBytes(MAX_CODE);
					if (all.length >= MAX_CODE) {
						return null;
					}
					t = new String(all, StandardCharsets.UTF_8);
				}
			}
			JsonElement e = JsonParser.parseString(t);
			if (!e.isJsonObject() || !e.getAsJsonObject().has("items")) {
				return null;
			}
			Outfit o = Outfit.load(e.getAsJsonObject(), "Outfit");
			return o.empty() && o.missing == 0 ? null : o;
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	/** Writes one outfit as a file and returns its path. */
	public static Path export(int i) throws IOException {
		Outfit o = SAVED[i];
		Path dir = folder().resolve("outfits");
		Files.createDirectories(dir);
		String name = de.voidvisuals.client.profiles.ProfileManager.clean(o.name);
		Path file = dir.resolve((name.isEmpty() ? "outfit_" + (i + 1) : name) + ".json");
		Files.writeString(file, GSON.toJson(o.save()), StandardCharsets.UTF_8);
		return file;
	}

	/** Puts an outfit into the next empty place, or into the given one. Returns the place or -1. */
	public static int add(Outfit o, int into) {
		int place = into;
		for (int k = 0; k < OUTFITS && place < 0; k++) {
			if (SAVED[k] == null) {
				place = k;
			}
		}
		if (place >= 0) {
			SAVED[place] = o;
			save();
		}
		return place;
	}

	// ----- other players -------------------------------------------------------------------------------

	public static Map<String, String> playerNames() {
		return PLAYER_NAMES;
	}

	public static int playerOutfit(String name) {
		return PLAYERS.getOrDefault(name.toLowerCase(Locale.ROOT), -2);
	}

	/** outfit: -1 current look, 0-9 saved outfit, -2 remove. */
	public static void assign(String name, int outfit) {
		String key = name.strip().toLowerCase(Locale.ROOT);
		if (key.isEmpty() || key.length() > 32) {
			return;
		}
		if (outfit < -1) {
			PLAYERS.remove(key);
			PLAYER_NAMES.remove(key);
		} else {
			PLAYERS.put(key, outfit);
			PLAYER_NAMES.putIfAbsent(key, name.strip());
		}
		save();
	}

	/** The outfit somebody gets on this screen, null for none. */
	static Outfit of(String player, boolean self) {
		if (!VoidConfig.flag("cosmetics.on")) {
			return null;
		}
		if (self) {
			return VoidConfig.flag("cosmetics.hide_own") ? null : now;
		}
		return switch (VoidConfig.i("cosmetics.others")) {
			case 1 -> now;
			case 2 -> {
				Integer i = PLAYERS.get(player.toLowerCase(Locale.ROOT));
				yield i == null ? null : i < 0 ? now : SAVED[i];
			}
			default -> null;
		};
	}

	// ----- file ----------------------------------------------------------------------------------------

	public static void load() {
		now = new Outfit("");
		OPTIONS.clear();
		FAVORITES.clear();
		PLAYERS.clear();
		PLAYER_NAMES.clear();
		java.util.Arrays.fill(SAVED, null);
		active = -1;
		Path file = file();
		if (!Files.exists(file)) {
			return;
		}
		try {
			JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			if (json.has("options")) {
				for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("options").entrySet()) {
					Cosmetic c = Catalog.get(e.getKey());
					if (c != null) {
						options(c).load(e.getValue().getAsJsonObject());
					}
				}
			}
			if (json.has("now")) {
				for (Outfit.Item i : Outfit.load(json.getAsJsonObject("now"), "").items.values()) {
					now.items.put(i.c().slot, new Outfit.Item(i.c(), options(i.c())));
				}
			}
			if (json.has("outfits")) {
				JsonArray list = json.getAsJsonArray("outfits");
				for (int i = 0; i < Math.min(OUTFITS, list.size()); i++) {
					if (list.get(i).isJsonObject()) {
						SAVED[i] = Outfit.load(list.get(i).getAsJsonObject(), "Outfit " + (i + 1));
					}
				}
			}
			if (json.has("favorites")) {
				json.getAsJsonArray("favorites").forEach(e -> FAVORITES.add(e.getAsString()));
			}
			if (json.has("players")) {
				for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("players").entrySet()) {
					int i = e.getValue().getAsInt();
					if (i >= -1 && i < OUTFITS) {
						PLAYERS.put(e.getKey().toLowerCase(Locale.ROOT), i);
						PLAYER_NAMES.put(e.getKey().toLowerCase(Locale.ROOT), e.getKey());
					}
				}
			}
			active = json.has("active") ? Math.max(-1, Math.min(OUTFITS - 1, json.get("active").getAsInt())) : -1;
		} catch (IOException | RuntimeException e) {
			VoidVisuals.LOGGER.error("The saved cosmetics could not be read, the old file is kept as .broken", e);
			try {
				Files.move(file, file.resolveSibling("cosmetics.json.broken"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException x) {
				VoidVisuals.LOGGER.error("Could not keep the broken file", x);
			}
		}
	}

	public static void save() {
		JsonObject json = new JsonObject();
		json.add("now", now.save());
		JsonObject options = new JsonObject();
		OPTIONS.forEach((id, o) -> {
			if (o.changed()) {
				options.add(id, o.save());
			}
		});
		json.add("options", options);
		JsonArray outfits = new JsonArray();
		for (Outfit o : SAVED) {
			outfits.add(o == null ? com.google.gson.JsonNull.INSTANCE : o.save());
		}
		json.add("outfits", outfits);
		JsonArray favorites = new JsonArray();
		FAVORITES.forEach(favorites::add);
		json.add("favorites", favorites);
		JsonObject players = new JsonObject();
		PLAYERS.forEach((key, i) -> players.addProperty(PLAYER_NAMES.getOrDefault(key, key), i));
		json.add("players", players);
		json.addProperty("active", active);
		try {
			Files.createDirectories(folder());
			// first a second file, so that a crash while writing never damages the old one
			Path part = folder().resolve("cosmetics.json.part");
			Files.writeString(part, GSON.toJson(json), StandardCharsets.UTF_8);
			Files.move(part, file(), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("The cosmetics could not be saved", e);
		}
	}
}
