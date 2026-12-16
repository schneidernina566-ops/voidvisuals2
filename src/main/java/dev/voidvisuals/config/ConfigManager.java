package dev.voidvisuals.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.feature.FeatureRegistry;
import dev.voidvisuals.theme.Theme;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Liest und schreibt die JSON-Dateien:
 * <pre>
 * config/voidvisuals/config.json           aktives Profil + Theme
 * config/voidvisuals/profiles/NAME.json    Feature-Einstellungen eines Profils
 * </pre>
 */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final String DEFAULT_PROFILE = "default";
    /** Version des Dateiformats. Wird bei jedem Speichern mitgeschrieben, damit spaetere Versionen migrieren koennen. */
    public static final int CONFIG_VERSION = 1;

    private final Path root = FabricLoader.getInstance().getConfigDir().resolve("voidvisuals");
    private final Path mainFile = root.resolve("config.json");
    private final Path profileDir = root.resolve("profiles");

    private String activeProfile = DEFAULT_PROFILE;

    public Path getProfileDir() {
        return profileDir;
    }

    public String getActiveProfile() {
        return activeProfile;
    }

    public void setActiveProfile(String name) {
        this.activeProfile = ProfileManager.sanitizeName(name);
    }

    /** Laedt config.json (aktives Profil, Theme). Fehlt die Datei, bleiben die Standardwerte. */
    public void loadMain() {
        try {
            Files.createDirectories(profileDir);
        } catch (IOException e) {
            VoidVisualsClient.LOGGER.error("Konfig-Ordner konnte nicht erstellt werden: {}", profileDir, e);
            return;
        }
        JsonObject json = readObject(mainFile);
        if (json == null) {
            return;
        }
        if (json.has("configVersion") && json.get("configVersion").isJsonPrimitive()
                && json.get("configVersion").getAsInt() > CONFIG_VERSION) {
            VoidVisualsClient.LOGGER.warn("config.json stammt aus einer neueren Version (v{}), unbekannte Felder werden ignoriert",
                    json.get("configVersion").getAsInt());
        }
        if (json.has("activeProfile") && json.get("activeProfile").isJsonPrimitive()) {
            activeProfile = ProfileManager.sanitizeName(json.get("activeProfile").getAsString());
        }
        if (json.has("theme") && json.get("theme").isJsonObject()) {
            Theme.get().fromJson(json.getAsJsonObject("theme"));
        }
        if (json.has("mixer") && json.get("mixer").isJsonPrimitive()) {
            try {
                dev.voidvisuals.mixer.TextureMixer.I.fromJsonString(json.get("mixer").getAsString());
            } catch (RuntimeException e) {
                VoidVisualsClient.LOGGER.warn("Mixer-Zustand konnte nicht geladen werden: {}", e.toString());
            }
        }
    }

    public void saveMain() {
        JsonObject json = new JsonObject();
        json.addProperty("configVersion", CONFIG_VERSION);
        json.addProperty("activeProfile", activeProfile);
        json.add("theme", Theme.get().toJson());
        json.addProperty("mixer", dev.voidvisuals.mixer.TextureMixer.I.toJsonString());
        writeObject(mainFile, json);
    }

    public Path profileFile(String name) {
        return profileDir.resolve(ProfileManager.sanitizeName(name) + ".json");
    }

    public void saveProfile(String name, FeatureRegistry registry) {
        JsonObject out = registry.toJson();
        out.addProperty("configVersion", CONFIG_VERSION);
        writeObject(profileFile(name), out);
    }

    /** @return true, wenn die Datei existierte und gelesen werden konnte. */
    public boolean loadProfile(String name, FeatureRegistry registry) {
        JsonObject json = readObject(profileFile(name));
        if (json == null) {
            return false;
        }
        registry.fromJson(json);
        return true;
    }

    // ---- Datei-Helfer ----

    private static JsonObject readObject(Path file) {
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            var element = JsonParser.parseReader(reader);
            return element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (IOException | RuntimeException e) {
            VoidVisualsClient.LOGGER.error("Konnte {} nicht lesen (wird ignoriert)", file, e);
            return null;
        }
    }

    /** Schreibt atomar: erst in eine Temp-Datei, dann umbenennen, damit nichts halb geschrieben wird. */
    private static void writeObject(Path file, JsonObject json) {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(json, writer);
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            VoidVisualsClient.LOGGER.error("Konnte {} nicht schreiben", file, e);
        }
    }
}
