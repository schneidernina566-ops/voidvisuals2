package dev.voidvisuals.hud;

import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.fx.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.Function;

/** Ein HUD-Element mit einer Textzeile (FPS, Koordinaten, Uhrzeit usw.). */
public final class HudTextWidget extends HudWidget {
    private final Function<Minecraft, String> text;
    private final BoolSetting background = add(new BoolSetting("Hintergrund", true));

    public HudTextWidget(String id, String name, String description, float x, float y,
                         Function<Minecraft, String> text) {
        super(id, name, description, Category.HUD, x, y);
        this.text = text;
    }

    @Override
    protected void draw(GuiGraphics g, int x, int y, float tickDelta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        String s = text.apply(mc);
        w = Draw.width(s) + 8;
        h = 14;
        if (background.get()) {
            Draw.panel(g, x, y, w, h);
        }
        Draw.text(g, s, x + 4, y + 3, color.get());
    }
}
