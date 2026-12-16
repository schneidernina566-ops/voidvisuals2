package dev.voidvisuals.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/** Export und Import von Presets als JSON-Text (fuer die Zwischenablage). Reine Logik, ohne Minecraft-Klassen. */
public final class PresetIo {
    public static final int VERSION = 1;
    public static final int MAX_CHARS = 1_000_000;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private PresetIo() {
    }

    /** Verpackt die Einstellungen aller Module mit Versionsnummer. */
    public static String export(JsonObject features) {
        JsonObject root = new JsonObject();
        root.addProperty("mod", "voidvisuals");
        root.addProperty("version", VERSION);
        root.add("features", features);
        return GSON.toJson(root);
    }

    /** Liest einen Export. Gibt null zurueck, wenn der Text kein gueltiges Preset ist. */
    public static JsonObject parse(String text) {
        if (text == null || text.isBlank() || text.length() > MAX_CHARS) {
            return null;
        }
        try {
            JsonElement el = JsonParser.parseString(text);
            if (!el.isJsonObject()) {
                return null;
            }
            JsonObject root = el.getAsJsonObject();
            if (!root.has("mod") || !"voidvisuals".equals(root.get("mod").getAsString())) {
                return null;
            }
            if (!root.has("version") || root.get("version").getAsInt() > VERSION) {
                return null; // Preset stammt aus einer neueren Version der Mod.
            }
            JsonElement f = root.get("features");
            return f != null && f.isJsonObject() ? f.getAsJsonObject() : null;
        } catch (JsonParseException | IllegalStateException | NumberFormatException | UnsupportedOperationException e) {
            return null;
        }
    }
}
