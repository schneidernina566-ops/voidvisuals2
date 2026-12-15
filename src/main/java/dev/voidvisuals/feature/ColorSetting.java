package dev.voidvisuals.feature;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Farbe als ARGB-Integer (0xAARRGGBB). Im JSON als Hex-String "#AARRGGBB". */
public final class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, int argb) {
        super(name, argb);
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(String.format("#%08X", get()));
    }

    @Override
    public void fromJson(JsonElement element) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return;
        }
        String text = element.getAsString().trim();
        if (text.startsWith("#")) {
            text = text.substring(1);
        }
        if (text.length() != 8) {
            return;
        }
        try {
            set((int) Long.parseLong(text, 16));
        } catch (NumberFormatException ignored) {
            // Ungueltiger Wert: alter Wert bleibt erhalten.
        }
    }
}
