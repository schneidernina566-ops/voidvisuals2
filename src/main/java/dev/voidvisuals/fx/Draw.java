package dev.voidvisuals.fx;

import dev.voidvisuals.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Kleine Zeichen-Helfer auf Basis von GuiGraphics (fill, fillGradient, drawString). */
public final class Draw {
    private Draw() {
    }

    public static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public static int alpha(int argb, float factor) {
        int a = (int) (((argb >>> 24) & 0xFF) * Mth.clamp(factor, 0f, 1f));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    public static int width(String s) {
        return mc().font.width(s);
    }

    public static void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(mc().font, s, x, y, color, true);
    }

    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        Theme t = Theme.get();
        g.fill(x, y, x + w, y + h, t.panel());
        g.fill(x, y, x + w, y + 1, t.primary());
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float fraction, int from, int to) {
        g.fill(x, y, x + w, y + h, 0x88000000);
        int filled = (int) (w * Mth.clamp(fraction, 0f, 1f));
        if (filled > 0) {
            g.fillGradient(x, y, x + filled, y + h, from, to);
        }
    }

    public static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    /** Text mit Regenbogen pro Buchstabe. {@code phase} wandert mit der Zeit, {@code wave} ist der Versatz je Zeichen. */
    public static void rainbowText(GuiGraphics g, String s, int x, int y, float phase, float wave, float saturation) {
        int cx = x;
        for (int i = 0; i < s.length(); i++) {
            String c = String.valueOf(s.charAt(i));
            g.drawString(mc().font, c, cx, y, Theme.rainbow(phase + i * wave, saturation), true);
            cx += mc().font.width(c);
        }
    }

    /** Dunkelt die Bildschirmraender ab: oben/unten per Gradient, links/rechts per Streifen. */
    public static void vignette(GuiGraphics g, int color, float strength, int edge) {
        int w = g.guiWidth();
        int h = g.guiHeight();
        int strong = alpha(color, strength);
        g.fillGradient(0, 0, w, edge, strong, alpha(color, 0f));
        g.fillGradient(0, h - edge, w, h, alpha(color, 0f), strong);
        int step = 3;
        for (int i = 0; i < edge; i += step) {
            int c = alpha(color, strength * (1f - (float) i / edge));
            g.fill(i, edge, i + step, h - edge, c);
            g.fill(w - i - step, edge, w - i, h - edge, c);
        }
    }

    public static float seconds() {
        return (System.nanoTime() / 1_000_000L) / 1000f;
    }
}
