package dev.voidvisuals.gui;

import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Lila Knopf im Look der Mod. Stile: normal, aktiver Tab, Schalter an/aus. */
public final class VButton extends Button {
    public enum Style { NORMAL, TAB, TOGGLE, CARD }

    private final Style style;
    private final boolean selected;
    private final boolean leftAligned;
    private String subtitle = "";

    private VButton(int x, int y, int w, int h, Component label, OnPress onPress, Style style, boolean selected,
                    boolean leftAligned) {
        super(x, y, w, h, label, onPress, DEFAULT_NARRATION);
        this.style = style;
        this.selected = selected;
        this.leftAligned = leftAligned;
    }

    public static VButton normal(int x, int y, int w, int h, String label, OnPress p) {
        return new VButton(x, y, w, h, Component.literal(label), p, Style.NORMAL, false, false);
    }

    public static VButton tab(int x, int y, int w, int h, String label, boolean selected, OnPress p) {
        return new VButton(x, y, w, h, Component.literal(label), p, Style.TAB, selected, true);
    }

    /** Karte mit Platz fuer ein Symbol links (28 px), Titel und grauem Untertitel rechts. */
    public static VButton card(int x, int y, int w, int h, String title, String subtitle, OnPress p) {
        return card(x, y, w, h, title, subtitle, false, p);
    }

    public static VButton card(int x, int y, int w, int h, String title, String subtitle, boolean selected, OnPress p) {
        VButton b = new VButton(x, y, w, h, Component.literal(title), p, Style.CARD, selected, true);
        b.subtitle = subtitle;
        return b;
    }

    public static VButton toggle(int x, int y, int w, int h, String label, boolean on, OnPress p) {
        return new VButton(x, y, w, h, Component.literal(label), p, Style.TOGGLE, on, true);
    }

    /** Mischt zwei ARGB-Farben (t = 0 ergibt a, t = 1 ergibt b). */
    public static int mix(int a, int b, float t) {
        int r = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int ca = (a >>> shift) & 0xFF;
            int cb = (b >>> shift) & 0xFF;
            r |= (Math.round(ca + (cb - ca) * t) & 0xFF) << shift;
        }
        return r;
    }

    @Override
    protected void renderContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme t = Theme.get();
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        boolean hover = isHoveredOrFocused() && active;
        int primary = t.primary();
        int dark = mix(0xFF120A1E, primary, 0.12f);

        int top;
        int bottom;
        int border;
        int textColor = t.text();
        switch (style) {
            case TAB -> {
                top = selected ? mix(dark, primary, 0.75f) : mix(dark, primary, hover ? 0.35f : 0.12f);
                bottom = selected ? mix(dark, primary, 0.5f) : mix(dark, primary, hover ? 0.2f : 0.05f);
                border = selected ? mix(primary, 0xFFFFFFFF, 0.35f) : mix(dark, primary, 0.45f);
            }
            case TOGGLE -> {
                top = selected ? mix(dark, primary, hover ? 0.55f : 0.4f) : mix(dark, primary, hover ? 0.2f : 0.08f);
                bottom = selected ? mix(dark, primary, 0.28f) : mix(dark, primary, 0.04f);
                border = selected ? primary : mix(dark, primary, 0.3f);
                if (!selected) {
                    textColor = t.textMuted();
                }
            }
            case CARD -> {
                top = selected ? mix(dark, primary, 0.7f) : mix(dark, primary, hover ? 0.38f : 0.16f);
                bottom = selected ? mix(dark, primary, 0.45f) : mix(dark, primary, hover ? 0.26f : 0.08f);
                border = selected ? mix(primary, 0xFFFFFFFF, 0.4f) : mix(dark, primary, hover ? 0.9f : 0.4f);
            }
            default -> {
                top = mix(dark, primary, hover ? 0.6f : 0.35f);
                bottom = mix(dark, primary, hover ? 0.4f : 0.2f);
                border = mix(dark, primary, hover ? 1.0f : 0.6f);
            }
        }
        if (!active) {
            top = mix(top, 0xFF000000, 0.5f);
            bottom = mix(bottom, 0xFF000000, 0.5f);
            textColor = 0xFF777777;
        }
        g.fillGradient(x, y, x + w, y + h, top, bottom);
        Draw.outline(g, x, y, w, h, border);

        if (style == Style.TAB && selected) {
            g.fill(x, y, x + 2, y + h, mix(primary, 0xFFFFFFFF, 0.6f));
        }
        if (style == Style.TOGGLE) {
            // Kleiner Schalter links: gefuellter Punkt wenn an.
            int cy = y + h / 2;
            int dot = selected ? mix(primary, 0xFFFFFFFF, 0.55f) : mix(dark, primary, 0.35f);
            g.fill(x + 4, cy - 3, x + 10, cy + 3, dot);
        }

        String label = getMessage().getString();
        int textY = y + (h - 8) / 2;
        if (style == Style.CARD) {
            Draw.text(g, label, x + 30, textY, textColor);
            Draw.text(g, subtitle, x + w - 6 - Draw.width(subtitle), textY, t.textMuted());
            return;
        }
        int maxW = w - (style == Style.TOGGLE ? 20 : 10);
        while (label.length() > 1 && Draw.width(label) > maxW) {
            label = label.substring(0, label.length() - 1);
        }
        if (leftAligned) {
            Draw.text(g, label, x + (style == Style.TOGGLE ? 14 : 6), textY, textColor);
        } else {
            Draw.text(g, label, x + (w - Draw.width(label)) / 2, textY, textColor);
        }
    }
}
