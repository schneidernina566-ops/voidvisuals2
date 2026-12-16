package dev.voidvisuals.gui;

import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Design-System der Mod: Farben, Abstaende, Rundungen, Easing und kleine Zeichenhelfer.
 * Alle Screens lesen ihre Optik von hier. Texte haben mindestens 4,5:1 Kontrast auf SURFACE.
 */
public final class Ui {
    private Ui() {
    }

    // ---- Farben (Void-Theme). Akzent kommt aus dem Theme, Standard #9D4EDD. ----
    public static final int BG = 0xFF0A0710;
    public static final int SURFACE = 0xFF150F22;
    public static final int SURFACE_HI = 0xFF1F1733;
    public static final int BORDER = 0xFF332750;
    public static final int TEXT = 0xFFF5EFFF;
    public static final int MUTED = 0xFFB9ADD1;
    public static final int OK = 0xFF62E6A0;
    public static final int WARN = 0xFFFFCB57;
    public static final int BAD = 0xFFFF6E6E;

    // ---- Abstaende (4er-Raster) ----
    public static final int S1 = 4;
    public static final int S2 = 8;
    public static final int S3 = 12;
    public static final int S4 = 16;
    public static final int S5 = 24;

    /** Startzeit des gerade gezeichneten Screens, vom VScreen gesetzt. */
    static long openStart = System.nanoTime() / 1_000_000L;

    public static int accent() {
        return Theme.get().primary();
    }

    public static int accentSoft() {
        return mix(accent(), 0xFFFFFFFF, 0.45f);
    }

    public static long now() {
        return System.nanoTime() / 1_000_000L;
    }

    /** Alle Menue-Animationen koennen im Menue-Look abgeschaltet werden. */
    public static boolean animated() {
        return MenuSettings.animations();
    }

    // ---- Easing ----
    public static float outCubic(float t) {
        float u = 1f - Mth.clamp(t, 0f, 1f);
        return 1f - u * u * u;
    }

    public static float outBack(float t) {
        float c1 = 1.5f;
        float c3 = c1 + 1f;
        float u = Mth.clamp(t, 0f, 1f) - 1f;
        return 1f + c3 * u * u * u + c1 * u * u;
    }

    /** Fortschritt 0..1 einer Animation, die nach delayMs startet und durMs dauert. Ohne Animationen sofort 1. */
    public static float progress(long startMs, float delayMs, float durMs) {
        if (!animated()) {
            return 1f;
        }
        return Mth.clamp((now() - startMs - delayMs) / durMs, 0f, 1f);
    }

    public static int mix(int a, int b, float t) {
        return VButton.mix(a, b, Mth.clamp(t, 0f, 1f));
    }

    public static int fade(int argb, float f) {
        return Draw.alpha(argb, f);
    }

    // ---- Formen ----
    /** Abgerundetes Rechteck (Radius 1 bis 4) aus Zeilen; sieht bei kleinen Radien sauber aus. */
    public static void roundRect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) {
            return;
        }
        int rr = Math.min(r, Math.min(w, h) / 2);
        if (rr <= 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        for (int i = 0; i < rr; i++) {
            double dy = rr - i - 0.5;
            int inset = (int) Math.ceil(rr - Math.sqrt(rr * rr - dy * dy));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
        g.fill(x, y + rr, x + w, y + h - rr, color);
    }

    /** Flaeche mit 1-px-Rand. */
    public static void box(GuiGraphics g, int x, int y, int w, int h, int fill, int border) {
        roundRect(g, x, y, w, h, 3, border);
        roundRect(g, x + 1, y + 1, w - 2, h - 2, 2, fill);
    }

    /** Weicher Schatten unter einer Flaeche. */
    public static void shadow(GuiGraphics g, int x, int y, int w, int h) {
        for (int i = 4; i >= 1; i--) {
            roundRect(g, x - i, y - i + 2, w + 2 * i, h + 2 * i, 3 + i, (6 + (4 - i) * 3) << 24);
        }
    }

    /** Karte: Schatten, Flaeche, Rand. */
    public static void card(GuiGraphics g, int x, int y, int w, int h) {
        shadow(g, x, y, w, h);
        box(g, x, y, w, h, SURFACE, BORDER);
    }

    /** Weicher runder Schein (Kreis aus Zeilen, mehrere Lagen). */
    public static void halo(GuiGraphics g, float cx, float cy, float radius, int color, float strength) {
        int layers = 4;
        for (int k = 0; k < layers; k++) {
            float r = radius * (1f - k / (float) layers);
            int c = fade(color, strength / layers);
            int step = Math.max(3, (int) (radius / 36f));
            for (float dy = -r; dy < r; dy += step) {
                float half = (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
                g.fill((int) (cx - half), (int) (cy + dy), (int) (cx + half), (int) (cy + dy + step), c);
            }
        }
    }

    // ---- Toasts (kurze Rueckmeldung unten) ----
    private record Toast(String text, int color, long born) {
    }

    private static final List<Toast> TOASTS = new ArrayList<>();

    public static void toast(String text) {
        toast(text, accentSoft());
    }

    public static void toast(String text, int color) {
        TOASTS.add(new Toast(text, color, now()));
        while (TOASTS.size() > 3) {
            TOASTS.remove(0);
        }
    }

    static void drawToasts(GuiGraphics g) {
        long now = now();
        TOASTS.removeIf(t -> now - t.born() > 2600);
        int y = g.guiHeight() - 34;
        for (int i = TOASTS.size() - 1; i >= 0; i--) {
            Toast t = TOASTS.get(i);
            long age = now - t.born();
            float in = outBack(age / 260f);
            float out = age > 2200 ? 1f - (age - 2200) / 400f : 1f;
            int w = Draw.width(t.text()) + 26;
            int x = g.guiWidth() / 2 - w / 2;
            int yy = y + (int) ((1f - in) * 14);
            roundRect(g, x, yy, w, 18, 4, fade(SURFACE_HI, out * 0.95f));
            roundRect(g, x + 1, yy + 4, 2, 10, 1, fade(t.color(), out));
            Draw.text(g, t.text(), x + 10, yy + 5, fade(TEXT, out));
            y -= 22;
        }
    }
}
