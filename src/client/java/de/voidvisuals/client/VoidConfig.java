package de.voidvisuals.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.badges.Badges;
import de.voidvisuals.client.hud.HudStyle;
import de.voidvisuals.client.profiles.Backups;
import de.voidvisuals.client.profiles.ProfileManager;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/** All settings of Void Visuals. Saved as config/voidvisuals.json. */
public final class VoidConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static VoidConfig instance = new VoidConfig();

	/** Module id -> enabled. Missing ids use the module default. */
	public Map<String, Boolean> modules = new LinkedHashMap<>();
	/** "module.key" -> number (sliders, switches, choices, colors). Only changed values are stored. */
	public Map<String, Double> values = new LinkedHashMap<>();
	/** "module.key" -> text. */
	public Map<String, String> texts = new LinkedHashMap<>();
	/** HUD element id -> {offsetX, offsetY, scale}. */
	public Map<String, float[]> hud = new LinkedHashMap<>();

	/** HUD element id -> own look. */
	public Map<String, HudStyle> hudStyles = new LinkedHashMap<>();
	/** Saved HUDs of the player. */
	public Map<String, HudPreset> hudPresets = new LinkedHashMap<>();

	/** Own badges, the one that is shown ("" = the best one, "none" = none) and badges for other players on this screen. */
	public List<Badges.Custom> badges = new ArrayList<>();
	public String badgeOwn = "";
	public Map<String, String> badgeFriends = new LinkedHashMap<>();

	public long playedSeconds;
	/** Version that wrote this file. */
	public String version = "";
	/** Options of the game before "Render optimization" changed them. */
	public Map<String, String> gameOptions = new LinkedHashMap<>();

	public String theme = "void_purple";
	public String language = "en";
	public String activeProfile = "";
	/** Last opened modules, newest first. */
	public List<String> recent = new ArrayList<>();
	/** Colors saved in the color picker. */
	public List<Integer> savedColors = new ArrayList<>();
	/** Own background presets: name -> values of the "backdrop" group. */
	public Map<String, Map<String, Double>> backgrounds = new LinkedHashMap<>();
	/** Item ids that must not be dropped. */
	public List<String> guarded = new ArrayList<>();
	public List<Waypoint> waypoints = new ArrayList<>();

	// Resourcepack mixer
	public List<String> mixOrder = new ArrayList<>();
	public Map<String, String> mixPrefs = new LinkedHashMap<>();
	public String mixName = "";
	/** Single file -> pack that wins, stronger than the category. */
	public Map<String, String> mixFiles = new LinkedHashMap<>();
	public Map<String, MixProfile> mixProfiles = new LinkedHashMap<>();

	/** A saved selection of the pack mixer. */
	public static final class MixProfile {
		public List<String> order = new ArrayList<>();
		public Map<String, String> prefs = new LinkedHashMap<>();
		public Map<String, String> files = new LinkedHashMap<>();
	}

	/** Places, looks and switches of all HUD modules. */
	public static final class HudPreset {
		public Map<String, float[]> places = new LinkedHashMap<>();
		public Map<String, HudStyle> styles = new LinkedHashMap<>();
		public Map<String, Boolean> modules = new LinkedHashMap<>();
	}

	public static final class Waypoint {
		public String name = "";
		public String world = "";
		public String dimension = "";
		public int x;
		public int y;
		public int z;
		public int color = 0xA855F7;
		public boolean visible = true;
	}

	public static VoidConfig get() {
		return instance;
	}

	// ----- access --------------------------------------------------------------------------------

	public boolean isOn(String id) {
		Boolean value = modules.get(id);
		return value != null ? value : Modules.defaultOn(id);
	}

	public void set(String id, boolean value) {
		modules.put(id, value);
	}

	public static double num(String id) {
		Double v = instance.values.get(id);
		Setting s = Modules.SETTINGS.get(id);
		if (s == null) {
			throw new IllegalArgumentException("Unknown setting " + id);
		}
		return v == null ? s.def : Math.max(s.min, Math.min(s.max, v));
	}

	public static float f(String id) {
		return (float) num(id);
	}

	public static int i(String id) {
		return (int) Math.round(num(id));
	}

	public static boolean flag(String id) {
		return num(id) > 0.5;
	}

	public static String text(String id) {
		String v = instance.texts.get(id);
		return v == null ? Modules.SETTINGS.get(id).defText : v;
	}

	public static void put(String id, double value) {
		Setting s = Modules.SETTINGS.get(id);
		double v = s.clean(value);
		if (v == s.def) {
			instance.values.remove(id);
		} else {
			instance.values.put(id, v);
		}
	}

	public static void put(String id, String value) {
		if (value.equals(Modules.SETTINGS.get(id).defText)) {
			instance.texts.remove(id);
		} else {
			instance.texts.put(id, value);
		}
	}

	public static void resetGroup(Module m) {
		for (Setting s : m.settings) {
			instance.values.remove(s.id);
			instance.texts.remove(s.id);
		}
	}

	public void touch(String moduleId) {
		recent.remove(moduleId);
		recent.add(0, moduleId);
		while (recent.size() > 6) {
			recent.remove(recent.size() - 1);
		}
	}

	/** {offsetX, offsetY, scale} of a HUD element, created on first use. */
	public float[] hudPos(String id) {
		float[] pos = hud.get(id);
		if (pos == null || pos.length < 3) {
			pos = new float[] {0f, 0f, 1f};
			hud.put(id, pos);
		}
		return pos;
	}

	public boolean german() {
		return "de".equals(language);
	}

	// ----- file ----------------------------------------------------------------------------------

	/** Makes sure nothing is null or out of range after loading old or hand-edited files. */
	private void normalize() {
		modules = modules == null ? new LinkedHashMap<>() : modules;
		values = values == null ? new LinkedHashMap<>() : values;
		texts = texts == null ? new LinkedHashMap<>() : texts;
		hud = hud == null ? new LinkedHashMap<>() : hud;
		recent = recent == null ? new ArrayList<>() : recent;
		savedColors = savedColors == null ? new ArrayList<>() : savedColors;
		backgrounds = backgrounds == null ? new LinkedHashMap<>() : backgrounds;
		guarded = guarded == null ? new ArrayList<>() : guarded;
		waypoints = waypoints == null ? new ArrayList<>() : waypoints;
		mixOrder = mixOrder == null ? new ArrayList<>() : mixOrder;
		mixPrefs = mixPrefs == null ? new LinkedHashMap<>() : mixPrefs;
		mixFiles = mixFiles == null ? new LinkedHashMap<>() : mixFiles;
		mixProfiles = mixProfiles == null ? new LinkedHashMap<>() : mixProfiles;
		hudStyles = hudStyles == null ? new LinkedHashMap<>() : hudStyles;
		hudPresets = hudPresets == null ? new LinkedHashMap<>() : hudPresets;
		badges = badges == null ? new ArrayList<>() : badges;
		badgeFriends = badgeFriends == null ? new LinkedHashMap<>() : badgeFriends;
		badgeOwn = badgeOwn == null ? "" : badgeOwn;
		version = version == null ? "" : version;
		gameOptions = gameOptions == null ? new LinkedHashMap<>() : gameOptions;
		playedSeconds = Math.max(0, playedSeconds);
		hud.values().removeIf(q -> q == null || q.length < 3 || !Float.isFinite(q[0]) || !Float.isFinite(q[1]) || !Float.isFinite(q[2]));
		hudStyles.values().removeIf(java.util.Objects::isNull);
		hudStyles.values().forEach(HudStyle::normalize);
		badges.removeIf(b -> b == null || !b.valid());
		badgeFriends.values().removeIf(java.util.Objects::isNull);
		mixProfiles.values().removeIf(m -> m == null || m.order == null || m.prefs == null || m.files == null);
		hudPresets.values().removeIf(q -> q == null || q.places == null || q.styles == null || q.modules == null);
		theme = theme == null ? "void_purple" : theme;
		language = language == null ? "en" : language;
		activeProfile = activeProfile == null ? "" : activeProfile;
		mixName = mixName == null ? "" : mixName;
		modules.values().removeIf(java.util.Objects::isNull);
		texts.values().removeIf(java.util.Objects::isNull);
		values.values().removeIf(v -> v == null || v.isNaN() || v.isInfinite());
		recent.removeIf(r -> Modules.get(r) == null);
		savedColors.removeIf(java.util.Objects::isNull);
		waypoints.removeIf(w -> w == null || w.name == null || w.world == null || w.dimension == null);
	}

	/** Takes over the settings of versions 1.0 - 1.4, which used other names. */
	private void migrate(JsonObject o) {
		String[][] map = {
			{"itemDropScale", "floor_items.scale"}, {"dropParticleDensity", "drop_effects.amount"}, {"dropParticleRange", "drop_effects.range"},
			{"bgBrightness", "backdrop.bright"}, {"starDensity", "backdrop.density"}, {"customTop", "backdrop.top"}, {"customBottom", "backdrop.bottom"},
			{"crossStyle", "custom_crosshair.style"}, {"crossSize", "custom_crosshair.size"}, {"crossThickness", "custom_crosshair.thick"}, {"crossGap", "custom_crosshair.gap"},
			{"crossOutline", "custom_crosshair.outline"}, {"crossDynamic", "custom_crosshair.dynamic"}, {"crossColor", "custom_crosshair.color"}, {"crossAlpha", "custom_crosshair.alpha"},
			{"handX", "hand_anim.x"}, {"handY", "hand_anim.y"}, {"handZ", "hand_anim.z"}, {"handScale", "hand_anim.scale"}, {"handFloat", "hand_anim.float"},
			{"handSwingSpeed", "hand_anim.swing"}, {"handNoEquip", "hand_anim.nodip"}, {"worldTime", "world_time.time"}, {"perfMode", "perf.mode"}};
		for (String[] m : map) {
			JsonElement e = o.get(m[0]);
			if (e != null && e.isJsonPrimitive()) {
				double v = e.getAsJsonPrimitive().isBoolean() ? (e.getAsBoolean() ? 1 : 0) : e.getAsDouble();
				Setting s = Modules.SETTINGS.get(m[1]);
				values.put(m[1], s.clean(v));
			}
		}
		if (o.has("worldTime")) {
			values.put("world_time.preset", 5.0);
		}
		if (o.has("bgPreset") && "custom".equals(o.get("bgPreset").getAsString())) {
			values.put("backdrop.bg", 1.0);
		}
	}

	public String toJson() {
		return GSON.toJson(this);
	}

	/** Names of fields that belong to the player and not to a preset. They are never shared or replaced. */
	private static final String[] PERSONAL = {"waypoints", "guarded", "language", "badges", "badgeOwn", "badgeFriends", "playedSeconds", "version", "gameOptions", "recent", "savedColors", "backgrounds",
		"hudPresets", "mixOrder", "mixPrefs", "mixName", "mixFiles", "mixProfiles", "activeProfile"};

	/** All settings without personal things like places, own badges or play time. */
	public JsonObject shareable() {
		JsonObject o = GSON.toJsonTree(this).getAsJsonObject();
		for (String p : PERSONAL) {
			o.remove(p);
		}
		return o;
	}

	/** Copies the personal things of another config into this one. */
	public void keepPersonal(VoidConfig old) {
		waypoints = old.waypoints;
		guarded = old.guarded;
		language = old.language;
		badges = old.badges;
		badgeOwn = old.badgeOwn;
		badgeFriends = old.badgeFriends;
		playedSeconds = old.playedSeconds;
		version = old.version;
		gameOptions = old.gameOptions;
		recent = old.recent;
		savedColors = old.savedColors;
		backgrounds = old.backgrounds;
		hudPresets = old.hudPresets;
		mixOrder = old.mixOrder;
		mixPrefs = old.mixPrefs;
		mixName = old.mixName;
		mixFiles = old.mixFiles;
		mixProfiles = old.mixProfiles;
	}

	/** Parses a config, returns null when the text is not a valid config. */
	public static VoidConfig fromJson(Reader reader) {
		try {
			JsonObject o = JsonParser.parseReader(reader).getAsJsonObject();
			VoidConfig loaded = GSON.fromJson(o, VoidConfig.class);
			loaded.normalize();
			if (!o.has("values")) {
				loaded.migrate(o);
			}
			return loaded;
		} catch (RuntimeException e) {
			return null;
		}
	}

	/** Replaces the live config (used when a profile is loaded) and saves it. */
	public static void replace(VoidConfig config) {
		config.normalize();
		instance = config;
		save();
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("voidvisuals.json");
	}

	/** Version that was used before this one, null when nothing changed. */
	public static String updatedFrom;

	public static void load() {
		Path path = path();
		if (Files.exists(path)) {
			VoidConfig loaded = null;
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				loaded = fromJson(reader);
			} catch (IOException e) {
				VoidVisuals.LOGGER.error("Could not read {}", path, e);
			}
			if (loaded != null) {
				instance = loaded;
				if (!loaded.version.equals(VoidVisuals.VERSION)) {
					// the first start of a new version: keep everything as it was before
					updatedFrom = loaded.version.isEmpty() ? "2.1" : loaded.version;
					Backups.create("before_" + VoidVisuals.VERSION);
				}
			} else {
				// keep the broken file so nothing is lost
				VoidVisuals.LOGGER.error("{} is not valid, using defaults. The old file is kept as .broken", path);
				try {
					Files.move(path, path.resolveSibling("voidvisuals.json.broken"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
				} catch (IOException e) {
					VoidVisuals.LOGGER.error("Could not keep the broken file", e);
				}
			}
		}
		save();
	}

	public static void save() {
		Path path = path();
		instance.version = VoidVisuals.VERSION;
		ProfileManager.changed();
		try {
			Files.createDirectories(path.getParent());
			// first a second file, so that a crash while writing never damages the old one
			Path part = path.resolveSibling("voidvisuals.json.part");
			try (Writer writer = Files.newBufferedWriter(part, StandardCharsets.UTF_8)) {
				GSON.toJson(instance, writer);
			}
			Files.move(part, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("Could not save {}", path, e);
		}
	}

	/** Back to defaults. Personal things like waypoints, badges, language and the guard list stay. */
	public static void reset() {
		Backups.create("before_reset");
		VoidConfig fresh = new VoidConfig();
		fresh.keepPersonal(instance);
		instance = fresh;
		save();
	}
}
