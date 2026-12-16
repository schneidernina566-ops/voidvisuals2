package dev.voidvisuals.gui;

import dev.voidvisuals.fx.Draw;
import net.minecraft.client.gui.GuiGraphics;

/** Animierte Menue-Hintergruende. Alles folgt rein aus der Zeit, es gibt keinen Zustand und keine Allokationen. */
final class Backdrop {
    private Backdrop() {
    }

    static void draw(GuiGraphics g, int w, int h) {
        g.fillGradient(0, 0, w, h, 0xFF0F0A1C, 0xFF06040B);
        boolean anim = Ui.animated();
        float t = anim ? Draw.seconds() : 0f;
        stars(g, w, h, t);
        switch (MenuSettings.backdropIndex()) {
            case 1 -> aurora(g, w, h, t);
            case 2 -> grid(g, w, h, t);
            case 3 -> embers(g, w, h, t);
            default -> nebula(g, w, h, t);
        }
        Draw.vignette(g, 0xFF000000, 0.4f, 70);
    }

    private static void stars(GuiGraphics g, int w, int h, float t) {
        for (int i = 0; i < 46; i++) {
            int x = (int) ((i * 7919 % 1000) / 1000f * w);
            int y = (int) ((i * 104729 % 1000) / 1000f * h);
            float tw = 0.5f + 0.5f * (float) Math.sin(t * (0.8f + (i % 5) * 0.3f) + i);
            g.fill(x, y, x + 1, y + 1, Ui.fade(0xFFFFFFFF, 0.18f + 0.35f * tw));
        }
    }

    private static void nebula(GuiGraphics g, int w, int h, float t) {
        int accent = Ui.accent();
        Ui.halo(g, w * 0.25f + (float) Math.sin(t * 0.17f) * 40f, h * 0.32f + (float) Math.cos(t * 0.13f) * 20f,
                h * 0.55f, accent, 0.22f);
        Ui.halo(g, w * 0.78f + (float) Math.cos(t * 0.15f) * 36f, h * 0.7f, h * 0.5f, 0xFF3A5BFF, 0.16f);
        Ui.halo(g, w * 0.55f, h * 0.45f + (float) Math.sin(t * 0.2f) * 18f, h * 0.32f, 0xFFE0409A, 0.10f);
    }

    private static void aurora(GuiGraphics g, int w, int h, float t) {
        int accent = Ui.accent();
        for (int x = 0; x < w; x += 4) {
            float top = h * 0.14f + (float) Math.sin(x * 0.012f + t * 0.45f) * h * 0.08f
                    + (float) Math.sin(x * 0.031f - t * 0.7f) * h * 0.03f;
            float len = h * 0.34f * (0.6f + 0.4f * (float) Math.sin(x * 0.02f + t * 0.3f));
            float mixT = 0.5f + 0.5f * (float) Math.sin(x * 0.008f + t * 0.2f);
            int col = Ui.mix(0xFF2EF2B0, accent, mixT);
            g.fillGradient(x, (int) top, x + 4, (int) (top + len), Ui.fade(col, 0.34f), Ui.fade(col, 0f));
        }
        Ui.halo(g, w * 0.5f, h * 1.05f, h * 0.5f, accent, 0.12f);
    }

    private static void grid(GuiGraphics g, int w, int h, float t) {
        int accent = Ui.accent();
        int horizon = (int) (h * 0.58f);
        Ui.halo(g, w / 2f, horizon, h * 0.4f, accent, 0.2f);
        float scroll = (t * 0.5f) % 1f;
        int rows = 14;
        for (int i = 1; i <= rows; i++) {
            float f = (i - scroll) / rows;
            if (f <= 0f) {
                continue;
            }
            int y = horizon + (int) ((h - horizon) * f * f);
            g.fill(0, y, w, y + 1, Ui.fade(accent, 0.1f + 0.4f * f));
        }
        for (int j = -8; j <= 8; j++) {
            float topX = w / 2f + j * w * 0.012f;
            float botX = w / 2f + j * w * 0.12f;
            for (int y = horizon; y < h; y += 4) {
                float f = (y - horizon) / (float) (h - horizon);
                int x = (int) (topX + (botX - topX) * f);
                g.fill(x, y, x + 1, y + 4, Ui.fade(accent, 0.08f + 0.3f * f));
            }
        }
        g.fill(0, horizon, w, horizon + 1, Ui.fade(Ui.accentSoft(), 0.6f));
    }

    private static void embers(GuiGraphics g, int w, int h, float t) {
        int accent = Ui.accent();
        g.fillGradient(0, (int) (h * 0.6f), w, h, 0x00000000, Ui.fade(accent, 0.2f));
        for (int i = 0; i < 64; i++) {
            float sx = (i * 7919 % 1000) / 1000f;
            float sy = (i * 104729 % 1000) / 1000f;
            float speed = 10f + (i % 7) * 6f;
            float yy = h - ((sy * h + t * speed) % h);
            float xx = sx * w + (float) Math.sin(t * 0.7f + i) * 14f;
            float life = 1f - yy / h;
            int size = i % 5 == 0 ? 2 : 1;
            int col = Ui.mix(0xFFFFA24A, Ui.accentSoft(), (i % 4) / 3f);
            g.fill((int) xx, (int) yy, (int) xx + size, (int) yy + size, Ui.fade(col, 0.25f + 0.65f * life));
        }
    }
}
