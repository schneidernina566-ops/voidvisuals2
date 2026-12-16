package dev.voidvisuals.gui;

import dev.voidvisuals.fx.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Basis aller Menue-Seiten: animierter Hintergrund, Oeffnen-Effekt (Einblenden, sanftes Heranzoomen,
 * Lichtstreifen oben), Seitenleiste mit den fuenf Seiten, Toasts und Ctrl+K fuer die Befehlspalette.
 */
public abstract class VScreen extends Screen {
    public enum Page {
        MODULES("Module"), COSMETICS("Cosmetics"), TEXTURES("Texturen"), PRESETS("Presets"), SETTINGS("Einstellungen");

        private final String label;

        Page(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        public Screen create() {
            return switch (this) {
                case MODULES -> new ConfigScreen();
                case COSMETICS -> new CosmeticsScreen();
                case TEXTURES -> new TexturesScreen();
                case PRESETS -> new PresetsScreen();
                case SETTINGS -> new SettingsScreen();
            };
        }
    }

    /** Hoehe der Seitenleiste oben; Inhalt beginnt darunter. */
    protected static final int TAB_BAR_H = 28;

    private final long openedAt = Ui.now();

    protected VScreen(Component title) {
        super(title);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Hintergrund zeichnen: als Erstes im render() aufrufen. */
    protected final void drawBackdrop(GuiGraphics g) {
        Ui.openStart = openedAt;
        Backdrop.draw(g, width, height);
    }

    /** 0..1: wie weit das Oeffnen fortgeschritten ist. */
    protected final float openT() {
        return Ui.outCubic(Ui.progress(openedAt, 0, 340));
    }

    /** Inhalt leicht von unten heranzoomen. Mit endPop() schliessen. */
    protected final void beginPop(GuiGraphics g) {
        float p = openT();
        float s = 0.965f + 0.035f * p;
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, height / 2f + (1f - p) * 12f);
        g.pose().scale(s, s);
        g.pose().translate(-width / 2f, -height / 2f);
    }

    protected final void endPop(GuiGraphics g) {
        g.pose().popMatrix();
    }

    /** Als Letztes im render(): Einblend-Schleier, Lichtstreifen oben, Toasts. */
    protected final void finishFrame(GuiGraphics g) {
        float p = openT();
        int accent = Ui.accent();
        g.fillGradient(0, 0, width, 2, accent, Ui.accentSoft());
        if (p < 1f) {
            g.fill(0, 0, width, height, Ui.fade(Ui.BG, 1f - p));
            float sweep = Ui.outCubic(Ui.progress(openedAt, 40, 700));
            int sx = (int) ((width + 240) * sweep) - 240;
            g.fillGradient(sx, 0, sx + 120, 3, 0x00FFFFFF, 0xFFFFFFFF);
            g.fillGradient(sx + 120, 0, sx + 240, 3, 0xFFFFFFFF, 0x00FFFFFF);
        }
        Ui.drawToasts(g);
    }

    /** Seitenleiste oben mit den fuenf Seiten. */
    protected final void addTabBar(Page active) {
        Page[] pages = Page.values();
        int tabW = Math.min(104, (width - 20) / pages.length);
        int total = tabW * pages.length + (pages.length - 1) * 3;
        int x = width / 2 - total / 2;
        for (int i = 0; i < pages.length; i++) {
            final Page page = pages[i];
            VButton b = VButton.tab(x + i * (tabW + 3), 6, tabW, 18, page.label(), page == active, btn -> {
                if (page != active) {
                    Minecraft.getInstance().setScreen(page.create());
                }
            });
            addRenderableWidget(b.intro(i));
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_K && (event.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0
                && !(this instanceof PaletteScreen)) {
            Minecraft.getInstance().setScreen(new PaletteScreen(this));
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // Eigener Hintergrund in drawBackdrop(): kein Standard-Weichzeichner.
    }

    protected static void title(GuiGraphics g, String text, int x, int y) {
        Draw.text(g, text, x, y, Ui.TEXT);
    }
}
