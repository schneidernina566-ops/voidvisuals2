package dev.voidvisuals.cosmetics;

/**
 * Erzeugt Umhang-Texturen (64 x 32, ARGB). Nur der Bereich 22 x 17 oben links wird vom Umhang-Modell gelesen,
 * der Rest bleibt durchsichtig. Reine Rechenlogik, damit sie testbar ist.
 */
public final class CapeGenerator {
    private CapeGenerator() {
    }

    public static final int W = 64;
    public static final int H = 32;
    public static final int REGION_W = 22;
    public static final int REGION_H = 17;

    public static final String[] PATTERNS = {"Void", "Sonnenuntergang", "Ozean", "Regenbogen", "Karo", "Streifen"};

    public static int[] render(int pattern, int c1, int c2, long seed) {
        int[] px = new int[W * H];
        for (int y = 0; y < REGION_H; y++) {
            for (int x = 0; x < REGION_W; x++) {
                px[y * W + x] = 0xFF000000 | (pixel(pattern, x, y, c1, c2, seed) & 0xFFFFFF);
            }
        }
        return px;
    }

    private static int pixel(int pattern, int x, int y, int c1, int c2, long seed) {
        float v = y / (float) (REGION_H - 1);
        switch (pattern) {
            case 0: { // Void: Verlauf mit Sternen
                int base = mix(c1, c2, v);
                return hash(x, y, seed) % 19 == 0 ? mix(base, 0xFFFFFF, 0.85f) : base;
            }
            case 1: { // Sonnenuntergang: Verlauf mit hellem Streifen
                int base = mix(c1, c2, v);
                return (y % 5 == 2) ? mix(base, 0xFFFFFF, 0.18f) : base;
            }
            case 2: { // Ozean: Wellen
                float wave = (float) Math.sin(x * 0.6 + y * 0.45 + (seed % 7)) * 0.18f;
                return mix(c1, c2, clamp(v + wave));
            }
            case 3: // Regenbogen
                return hsv(clamp(v * 0.8f + x * 0.012f), 0.85f, 1f);
            case 4: // Karo
                return ((x / 2) + (y / 2)) % 2 == 0 ? c1 : c2;
            default: // Streifen
                return ((x + y) / 3) % 2 == 0 ? c1 : c2;
        }
    }

    private static int hash(int x, int y, long seed) {
        long h = x * 73856093L ^ y * 19349663L ^ seed * 83492791L;
        h ^= h >>> 13;
        h *= 0x5bd1e995L;
        h ^= h >>> 15;
        return (int) (h & 0x7fffffff);
    }

    private static float clamp(float v) {
        return v < 0f ? 0f : Math.min(1f, v);
    }

    /** Mischt zwei Farben (RGB, Alpha wird ignoriert). */
    public static int mix(int a, int b, float t) {
        float k = clamp(t);
        int r = Math.round(((a >> 16) & 0xFF) * (1 - k) + ((b >> 16) & 0xFF) * k);
        int g = Math.round(((a >> 8) & 0xFF) * (1 - k) + ((b >> 8) & 0xFF) * k);
        int bl = Math.round((a & 0xFF) * (1 - k) + (b & 0xFF) * k);
        return (r << 16) | (g << 8) | bl;
    }

    static int hsv(float h, float s, float v) {
        float hh = (h - (float) Math.floor(h)) * 6f;
        int i = (int) hh;
        float f = hh - i;
        float p = v * (1 - s);
        float q = v * (1 - s * f);
        float t = v * (1 - s * (1 - f));
        float r;
        float g;
        float b;
        switch (i) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }

    /** Sicherer Dateiname fuer eine PNG im Umhang-Ordner (kein Pfad, nur .png). */
    public static String safePngName(String input) {
        if (input == null) {
            return "";
        }
        String n = input.trim();
        int cut = Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\'));
        if (cut >= 0) {
            n = n.substring(cut + 1);
        }
        if (n.isEmpty() || n.startsWith(".") || !n.toLowerCase(java.util.Locale.ROOT).endsWith(".png")) {
            return "";
        }
        return n;
    }
}
