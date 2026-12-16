package dev.voidvisuals.hud;

import dev.voidvisuals.gui.Ui;
import dev.voidvisuals.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * Gemeinsame Optik aller HUD-Elemente ("Void-Glas"): abgerundete Karten mit weichem Schatten,
 * Glanzkante und Akzentlinie, Leisten mit Nachzieh-Anzeige, kleine Pixel-Symbole.
 * Alle Farben kommen aus dem {@link Theme}, damit Presets das HUD mit umfaerben.
 */
public final class HudStyle {
    private HudStyle() {
    }

    // ------------------------------------------------------------------ Karten
    public static int radius() {
        return Mth.clamp(Math.round(Theme.get().cornerRadius()), 1, 4);
    }

    public static void card(GuiGraphics g, int x, int y, int w, int h) {
        card(g, x, y, w, h, Theme.get().primary(), 1f);
    }

    /** Karte mit eigener Akzentfarbe (z. B. rot fuer Warnungen) und Gesamt-Deckkraft. */
    public static void card(GuiGraphics g, int x, int y, int w, int h, int tint, float alpha) {
        if (w <= 2 || h <= 2 || alpha <= 0.01f) {
            return;
        }
        int r = radius();
        // Weicher Schatten: zwei Lagen reichen bei kleinen Karten.
        Ui.roundRect(g, x - 2, y - 1, w + 4, h + 4, r + 2, Ui.fade(0xFF000000, 0.10f * alpha));
        Ui.roundRect(g, x - 1, y, w + 2, h + 2, r + 1, Ui.fade(0xFF000000, 0.16f * alpha));
        // Rand in dunkler Akzentfarbe, Koerper aus dem Theme-Panel.
        Ui.roundRect(g, x, y, w, h, r, Ui.fade(Ui.mix(tint, 0xFF000000, 0.55f), 0.95f * alpha));
        Ui.roundRect(g, x + 1, y + 1, w - 2, h - 2, Math.max(1, r - 1), Ui.fade(Theme.get().panel() | 0xFF000000,
                Math.max(0.55f, ((Theme.get().panel() >>> 24) / 255f)) * alpha));
        // Glanz: oben hell, nach unten ausblendend.
        int gh = Math.min(h / 2, 10);
        g.fillGradient(x + 2, y + 1, x + w - 2, y + 1 + gh, Ui.fade(0xFFFFFFFF, 0.09f * alpha), 0x00FFFFFF);
        // Akzentlinie oben, zu den Enden schwaecher.
        int lw = w - 2 * (r + 1);
        if (lw > 6) {
            int lx = x + r + 1;
            int c = Ui.fade(tint, 0.95f * alpha);
            int e = Ui.fade(tint, 0.35f * alpha);
            int q = Math.max(2, lw / 4);
            g.fill(lx, y, lx + q, y + 1, e);
            g.fill(lx + q, y, lx + lw - q, y + 1, c);
            g.fill(lx + lw - q, y, lx + lw, y + 1, e);
        }
    }

    // ------------------------------------------------------------------ Leisten
    /**
     * Abgerundete Leiste. {@code trail} (>= frac) ist die blasse Nachzieh-Anzeige nach Schaden,
     * {@code from} die obere und {@code to} die untere Farbe des Fuellstands.
     */
    public static void meter(GuiGraphics g, int x, int y, int w, int h, float frac, float trail,
                             int from, int to, float alpha) {
        if (w < 4 || h < 2) {
            return;
        }
        int r = Math.min(2, h / 2);
        Ui.roundRect(g, x - 1, y - 1, w + 2, h + 2, r + 1, Ui.fade(0xFF000000, 0.55f * alpha));
        Ui.roundRect(g, x, y, w, h, r, Ui.fade(0xFF0B0812, 0.85f * alpha));
        int tw = (int) (w * Mth.clamp(trail, 0f, 1f));
        int fw = (int) (w * Mth.clamp(frac, 0f, 1f));
        if (tw > fw) {
            Ui.roundRect(g, x, y, tw, h, r, Ui.fade(0xFFFFFFFF, 0.55f * alpha));
        }
        if (fw > 0) {
            Ui.roundRect(g, x, y, Math.max(fw, 2), h, r, Ui.fade(to, alpha));
            int top = Math.max(1, h / 2);
            if (fw > 3) {
                g.fillGradient(x + 1, y, x + fw - 1, y + top, Ui.fade(from, alpha), Ui.fade(Ui.mix(from, to, 0.5f), alpha));
                g.fill(x + 1, y + 1, x + fw - 1, y + 2, Ui.fade(0xFFFFFFFF, 0.28f * alpha));
            }
        }
    }

    public static void meter(GuiGraphics g, int x, int y, int w, int h, float frac, int from, int to) {
        meter(g, x, y, w, h, frac, frac, from, to, 1f);
    }

    /** Farbverlauf fuer Vorraete und Haltbarkeit: gruen, gelb, rot. */
    public static int ramp(float f) {
        f = Mth.clamp(f, 0f, 1f);
        int red = 0xFFFF5A5A;
        int amber = 0xFFFFC857;
        int green = 0xFF62E6A0;
        return f < 0.5f ? Ui.mix(red, amber, f / 0.5f) : Ui.mix(amber, green, (f - 0.5f) / 0.5f);
    }

    public static float pulse(float speed) {
        return 0.55f + 0.45f * Mth.sin(dev.voidvisuals.fx.Draw.seconds() * speed);
    }

    /** Weicht {@code cur} frameratenunabhaengig auf {@code target} zu. */
    public static float approach(float cur, float target, float rate, float dt) {
        return cur + (target - cur) * (1f - (float) Math.exp(-rate * dt));
    }

    // ------------------------------------------------------------------ Symbole
    public enum Icon {
        HEART(".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."),
        FOOD("...#...", "..#.##.", ".#####.", "#######", "#######", ".#####.", "..###.."),
        SHIELD("#######", "#######", "#######", "#######", ".#####.", "..###..", "...#..."),
        BOLT("...##", "..##.", ".##..", "####.", "..##.", ".##..", "##..."),
        STAR("...#...", "..###..", "#######", ".#####.", "..###..", ".##.##.", ".#...#."),
        SKULL(".#####.", "#######", "#.###.#", "#######", ".#####.", ".#.#.#.", ".#####."),
        SWORD(".....##", "....###", "...###.", "#.###..", ".###...", ".##....", "#.#...."),
        CLOCK("..###..", ".#...#.", "#..#..#", "#..##.#", "#.....#", ".#...#.", "..###.."),
        SIGNAL("........#", "......#.#", "....#.#.#", "..#.#.#.#", "#.#.#.#.#"),
        PIN(".###.", "#####", "##.##", "#####", ".###.", "..#..", "..#.."),
        LEAF("....###", "..#####", ".######", "######.", "#####..", "#......"),
        ARROW("...#...", "....#..", "#######", "....#..", "...#..."),
        WARN("...#...", "..###..", "..#.#..", ".#####.", ".##.##.", "#######");

        private final String[] rows;

        Icon(String... rows) {
            this.rows = rows;
        }

        public int width() {
            return rows[0].length();
        }

        public int height() {
            return rows.length;
        }
    }

    public static void icon(GuiGraphics g, Icon icon, int x, int y, int color) {
        // Dunkler Schlagschatten, damit Symbole auf hellem Untergrund lesbar bleiben.
        draw(g, icon, x + 1, y + 1, Ui.fade(0xFF000000, 0.45f * ((color >>> 24) / 255f)));
        draw(g, icon, x, y, color);
    }

    /** Zeichnet nur die ersten {@code columns} Spalten (fuer die Signalstaerke beim Ping). */
    public static void iconPartial(GuiGraphics g, Icon icon, int x, int y, int color, int dimColor, int litColumns) {
        for (int ry = 0; ry < icon.rows.length; ry++) {
            String row = icon.rows[ry];
            for (int cx = 0; cx < row.length(); cx++) {
                if (row.charAt(cx) == '#') {
                    g.fill(x + cx, y + ry, x + cx + 1, y + ry + 1, cx <= litColumns ? color : dimColor);
                }
            }
        }
    }

    private static void draw(GuiGraphics g, Icon icon, int x, int y, int color) {
        for (int ry = 0; ry < icon.rows.length; ry++) {
            String row = icon.rows[ry];
            int start = -1;
            for (int cx = 0; cx <= row.length(); cx++) {
                boolean on = cx < row.length() && row.charAt(cx) == '#';
                if (on && start < 0) {
                    start = cx;
                } else if (!on && start >= 0) {
                    g.fill(x + start, y + ry, x + cx, y + ry + 1, color);
                    start = -1;
                }
            }
        }
    }
}
