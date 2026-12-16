package dev.voidvisuals.gui;

import dev.voidvisuals.fx.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Knopf im Void-Look. Hover und Schalter laufen weich, gedrueckt wird sichtbar, Tastaturfokus
 * bekommt einen hellen Ring. Stile: normal, primaer, Reiter, Schalter, Karte.
 * Der Zustand eines Schalters steht zusaetzlich als Text (AN/AUS), nicht nur als Farbe.
 */
public final class VButton extends Button {
    public enum Style { NORMAL, PRIMARY, TAB, TOGGLE, CARD }

    private final Style style;
    private final boolean selected;
    private final boolean leftAligned;
    private String subtitle = "";
    private int introIndex = -1;

    private float hoverT;
    private float onT;
    private long lastMs = Ui.now();

    private VButton(int x, int y, int w, int h, Component label, OnPress onPress, Style style, boolean selected,
                    boolean leftAligned) {
        super(x, y, w, h, label, onPress, DEFAULT_NARRATION);
        this.style = style;
        this.selected = selected;
        this.leftAligned = leftAligned;
        this.onT = selected ? 1f : 0f;
    }

    public static VButton normal(int x, int y, int w, int h, String label, OnPress p) {
        return new VButton(x, y, w, h, Component.literal(label), p, Style.NORMAL, false, false);
    }

    /** Hervorgehobene Hauptaktion. */
    public static VButton primary(int x, int y, int w, int h, String label, OnPress p) {
        return new VButton(x, y, w, h, Component.literal(label), p, Style.PRIMARY, false, false);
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

    /** Laesst den Knopf beim Oeffnen des Screens gestaffelt einblenden (Index = Reihenfolge). */
    public VButton intro(int index) {
        this.introIndex = index;
        return this;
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
        long now = Ui.now();
        float dt = Mth.clamp((now - lastMs) / 1000f, 0f, 0.05f);
        lastMs = now;
        boolean hover = isHovered() && active;
        boolean focus = isFocused() && active;
        float targetHover = hover || focus ? 1f : 0f;
        hoverT += (targetHover - hoverT) * Math.min(1f, dt * (Ui.animated() ? 14f : 1000f));
        onT += ((selected ? 1f : 0f) - onT) * Math.min(1f, dt * (Ui.animated() ? 16f : 1000f));
        boolean pressed = hover && Minecraft.getInstance().mouseHandler.isLeftPressed();

        float vis = 1f;
        int dy = 0;
        if (introIndex >= 0) {
            vis = Ui.outCubic(Ui.progress(Ui.openStart, 70 + introIndex * 26, 260));
            dy = Math.round((1f - vis) * 8f);
        }
        if (vis <= 0.02f) {
            return;
        }

        int x = getX();
        int y = getY() + dy + (pressed ? 1 : 0);
        int w = getWidth();
        int h = getHeight();
        int accent = Ui.accent();
        float hv = hoverT;

        int fill;
        int border;
        int textColor = Ui.TEXT;
        switch (style) {
            case PRIMARY -> {
                fill = Ui.mix(Ui.mix(accent, 0xFF000000, 0.35f), accent, 0.45f + 0.4f * hv);
                border = Ui.mix(accent, 0xFFFFFFFF, 0.25f + 0.3f * hv);
            }
            case TAB -> {
                fill = Ui.mix(Ui.mix(Ui.SURFACE, accent, 0.1f + 0.2f * hv), Ui.mix(Ui.SURFACE, accent, 0.7f), onT);
                border = Ui.mix(Ui.BORDER, Ui.accentSoft(), Math.max(onT, hv * 0.6f));
            }
            case CARD -> {
                fill = Ui.mix(Ui.mix(Ui.SURFACE, accent, 0.12f), Ui.mix(Ui.SURFACE, accent, 0.4f), Math.max(hv, onT));
                border = Ui.mix(Ui.BORDER, Ui.accentSoft(), Math.max(hv, onT));
            }
            case TOGGLE -> {
                fill = Ui.mix(Ui.SURFACE, Ui.SURFACE_HI, hv);
                border = Ui.mix(Ui.BORDER, accent, hv * 0.8f + onT * 0.3f);
            }
            default -> {
                fill = Ui.mix(Ui.SURFACE_HI, Ui.mix(Ui.SURFACE_HI, accent, 0.5f), hv);
                border = Ui.mix(Ui.BORDER, Ui.accentSoft(), hv);
            }
        }
        if (pressed) {
            fill = Ui.mix(fill, 0xFF000000, 0.25f);
        }
        if (!active) {
            fill = Ui.mix(fill, 0xFF000000, 0.5f);
            border = Ui.BORDER;
            textColor = 0xFF8A809F;
        }

        if (hv > 0.05f && active && style != Style.TAB) {
            Ui.roundRect(g, x - 1, y - 1, w + 2, h + 2, 4, Ui.fade(accent, 0.16f * hv * vis));
        }
        if (focus) {
            Ui.roundRect(g, x - 2, y - 2, w + 4, h + 4, 4, Ui.fade(0xFFFFFFFF, 0.9f * vis));
        }
        Ui.roundRect(g, x, y, w, h, 3, Ui.fade(border, vis));
        Ui.roundRect(g, x + 1, y + 1, w - 2, h - 2, 2, Ui.fade(fill, vis));
        // Heller Lichtstreifen oben gibt Tiefe.
        g.fill(x + 3, y + 1, x + w - 3, y + 2, Ui.fade(0xFFFFFFFF, 0.06f * vis));

        if ((style == Style.CARD || style == Style.PRIMARY) && hv > 0.05f && active) {
            g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
            float sx = x + ((now % 1100L) / 1100f) * (w + 40) - 20;
            int a = Math.round(40 * hv * vis);
            g.fill((int) sx, y, (int) sx + 4, y + h, (a / 2) << 24 | 0xFFFFFF);
            g.fill((int) sx + 4, y, (int) sx + 10, y + h, a << 24 | 0xFFFFFF);
            g.fill((int) sx + 10, y, (int) sx + 14, y + h, (a / 2) << 24 | 0xFFFFFF);
            g.disableScissor();
        }
        if (style == Style.TAB && onT > 0.02f) {
            int bar = Math.round((w - 12) * onT);
            g.fill(x + (w - bar) / 2, y + h - 2, x + (w + bar) / 2, y + h - 1, Ui.fade(Ui.accentSoft(), vis));
        }

        String label = getMessage().getString();
        int textY = y + (h - 8) / 2;
        int tc = Ui.fade(style == Style.TOGGLE && !selected && active ? Ui.MUTED : textColor, vis);

        if (style == Style.CARD) {
            Draw.text(g, label, x + 30, textY, tc);
            Draw.text(g, subtitle, x + w - 6 - Draw.width(subtitle), textY, Ui.fade(Ui.MUTED, vis));
            return;
        }
        if (style == Style.TOGGLE) {
            // Schalter rechts: Pille mit gleitendem Knopf, daneben AN/AUS als Text.
            int sw = 22;
            int sh = 10;
            int sxp = x + w - sw - 6;
            int syp = y + (h - sh) / 2;
            int track = Ui.mix(0xFF2A2140, accent, onT);
            Ui.roundRect(g, sxp, syp, sw, sh, 4, Ui.fade(track, vis));
            int knobX = sxp + 2 + Math.round((sw - 8) * onT);
            Ui.roundRect(g, knobX, syp + 2, 6, 6, 3, Ui.fade(0xFFFFFFFF, vis));
            String st = selected ? "AN" : "AUS";
            Draw.text(g, st, sxp - 6 - Draw.width(st), textY, Ui.fade(selected ? Ui.OK : Ui.MUTED, vis));
            int maxW = w - sw - 14 - Draw.width("AUS") - 14;
            label = clip(label, maxW);
            Draw.text(g, label, x + 8, textY, tc);
            return;
        }
        label = clip(label, w - 12);
        int tx = leftAligned ? x + 8 : x + (w - Draw.width(label)) / 2;
        Draw.text(g, label, tx, textY, tc);
    }

    private static String clip(String s, int maxW) {
        while (s.length() > 1 && Draw.width(s) > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }
}
