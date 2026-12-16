package dev.voidvisuals.hud;

import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.ColorSetting;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.feature.FloatSetting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * Basis fuer HUD-Elemente. Position als Anteil der Bildschirmgroesse (0..1), damit sie bei
 * jeder GUI-Skalierung am selben Platz bleibt. Der HUD-Editor verschiebt sie per Maus.
 */
public abstract class HudWidget extends Feature {
    public final FloatSetting posX;
    public final FloatSetting posY;
    protected final ColorSetting color;
    /** Letzte gezeichnete Groesse, damit der Editor eine Box darum legen kann. */
    protected int w = 60;
    protected int h = 12;
    private long lastNanos = System.nanoTime();

    /** Sekunden seit dem letzten Zeichnen dieses Elements (hoechstens 0,1), fuer weiche Animationen. */
    protected final float dt() {
        long now = System.nanoTime();
        float d = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
        lastNanos = now;
        return d;
    }

    /** true im HUD-Editor und in der Vorschau: dann zeigen leere Elemente Beispieldaten. */
    protected final boolean demo() {
        return net.minecraft.client.Minecraft.getInstance().screen instanceof HudEditorScreen
                || dev.voidvisuals.fx.PreviewRunner.isPreviewing(this);
    }

    protected HudWidget(String id, String name, String description, Category category, float x, float y) {
        super(id, name, description, category);
        posX = add(new FloatSetting("x", x, 0f, 1f));
        posY = add(new FloatSetting("y", y, 0f, 1f));
        color = add(new ColorSetting("Farbe", 0xFFFFFFFF));
    }

    public final int getWidth() {
        return w;
    }

    public final int getHeight() {
        return h;
    }

    public final int screenX(int screenW) {
        return Mth.clamp((int) (posX.get() * screenW), 0, Math.max(0, screenW - w));
    }

    public final int screenY(int screenH) {
        return Mth.clamp((int) (posY.get() * screenH), 0, Math.max(0, screenH - h));
    }

    protected abstract void draw(GuiGraphics g, int x, int y, float tickDelta);

    @Override
    protected final void onRender(GuiGraphics g, float tickDelta) {
        draw(g, screenX(g.guiWidth()), screenY(g.guiHeight()), tickDelta);
    }
}
