package dev.voidvisuals.theme;

import com.google.gson.JsonObject;
import net.minecraft.util.Mth;

/**
 * Zentrales Theme: alle Farben, Rundungen und Animationsgeschwindigkeiten an einer Stelle.
 * Alle Features und Screens lesen ihre Optik von hier.
 */
public final class Theme {
    private static final Theme INSTANCE = new Theme();

    private int primary = 0xFF7C4DFF;
    private int accent = 0xFF00E5FF;
    private int background = 0xCC101018;
    private int panel = 0xAA1C1C28;
    private int text = 0xFFFFFFFF;
    private int textMuted = 0xFFB0B0C0;
    private float cornerRadius = 4.0f;
    private float animationSpeed = 1.0f;

    private Theme() {
    }

    public static Theme get() {
        return INSTANCE;
    }

    public int primary() {
        return primary;
    }

    public int accent() {
        return accent;
    }

    public int background() {
        return background;
    }

    public int panel() {
        return panel;
    }

    public int text() {
        return text;
    }

    public int textMuted() {
        return textMuted;
    }

    public float cornerRadius() {
        return cornerRadius;
    }

    public float animationSpeed() {
        return animationSpeed;
    }

    public void setPrimary(int argb) {
        this.primary = argb;
    }

    public void setAccent(int argb) {
        this.accent = argb;
    }

    public void setBackground(int argb) {
        this.background = argb;
    }

    public void setPanel(int argb) {
        this.panel = argb;
    }

    public void setText(int argb) {
        this.text = argb;
    }

    public void setCornerRadius(float radius) {
        this.cornerRadius = Mth.clamp(radius, 0.0f, 16.0f);
    }

    public void setAnimationSpeed(float speed) {
        this.animationSpeed = Mth.clamp(speed, 0.1f, 4.0f);
    }

    /** Animierter Regenbogen-Farbwert (ARGB, deckend). {@code phase} in Sekunden mal Tempo. */
    public static int rainbow(float phase, float saturation) {
        float hue = phase - (float) Math.floor(phase);
        return 0xFF000000 | Mth.hsvToRgb(hue, Mth.clamp(saturation, 0.0f, 1.0f), 1.0f);
    }

    // ---- Feature 30: HUD-Themes ----
    public static final String[] PRESET_NAMES = {"Violett", "Ozean", "Sonnenuntergang", "Mono", "Wald"};
    private static final int[][] PRESETS = {
            {0xFF7C4DFF, 0xFF00E5FF, 0xAA1C1C28},
            {0xFF1E88E5, 0xFF4DD0E1, 0xAA0D1B2A},
            {0xFFFF7043, 0xFFFFCA28, 0xAA2A1410},
            {0xFFBDBDBD, 0xFFFFFFFF, 0xAA181818},
            {0xFF43A047, 0xFFC0CA33, 0xAA10200F},
    };
    private int presetIndex;

    public int presetIndex() {
        return presetIndex;
    }

    public String cyclePreset() {
        presetIndex = (presetIndex + 1) % PRESETS.length;
        primary = PRESETS[presetIndex][0];
        accent = PRESETS[presetIndex][1];
        panel = PRESETS[presetIndex][2];
        return PRESET_NAMES[presetIndex];
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("primary", hex(primary));
        o.addProperty("accent", hex(accent));
        o.addProperty("background", hex(background));
        o.addProperty("panel", hex(panel));
        o.addProperty("text", hex(text));
        o.addProperty("textMuted", hex(textMuted));
        o.addProperty("cornerRadius", cornerRadius);
        o.addProperty("animationSpeed", animationSpeed);
        o.addProperty("preset", presetIndex);
        return o;
    }

    public void fromJson(JsonObject o) {
        if (o == null) {
            return;
        }
        primary = readColor(o, "primary", primary);
        accent = readColor(o, "accent", accent);
        background = readColor(o, "background", background);
        panel = readColor(o, "panel", panel);
        text = readColor(o, "text", text);
        textMuted = readColor(o, "textMuted", textMuted);
        if (o.has("cornerRadius") && o.get("cornerRadius").isJsonPrimitive()) {
            setCornerRadius(o.get("cornerRadius").getAsFloat());
        }
        if (o.has("animationSpeed") && o.get("animationSpeed").isJsonPrimitive()) {
            setAnimationSpeed(o.get("animationSpeed").getAsFloat());
        }
        if (o.has("preset") && o.get("preset").isJsonPrimitive()) {
            presetIndex = Mth.clamp(o.get("preset").getAsInt(), 0, PRESETS.length - 1);
        }
    }

    private static String hex(int argb) {
        return String.format("#%08X", argb);
    }

    private static int readColor(JsonObject o, String key, int fallback) {
        if (!o.has(key) || !o.get(key).isJsonPrimitive()) {
            return fallback;
        }
        String s = o.get(key).getAsString().trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        if (s.length() != 8) {
            return fallback;
        }
        try {
            return (int) Long.parseLong(s, 16);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
