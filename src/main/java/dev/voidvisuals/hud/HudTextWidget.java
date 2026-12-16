package dev.voidvisuals.hud;

import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.hud.HudStyle.Icon;
import dev.voidvisuals.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.Function;
import java.util.function.ToIntFunction;

/** Ein HUD-Element mit einer Textzeile (FPS, Koordinaten, Uhrzeit usw.), optional mit Symbol und Statusfarbe. */
public final class HudTextWidget extends HudWidget {
    private final Function<Minecraft, String> text;
    private final Icon icon;
    private final ToIntFunction<Minecraft> tint;
    private final boolean signal;
    private final BoolSetting background = add(new BoolSetting("Hintergrund", true));
    private final BoolSetting showIcon = add(new BoolSetting("Symbol", true));

    public HudTextWidget(String id, String name, String description, float x, float y,
                         Function<Minecraft, String> text) {
        this(id, name, description, x, y, null, text, null);
    }

    /**
     * @param icon Symbol links vom Text (null = keins)
     * @param tint Statusfarbe fuer das Symbol, etwa gruen/gelb/rot; null = Themefarbe
     */
    public HudTextWidget(String id, String name, String description, float x, float y, Icon icon,
                         Function<Minecraft, String> text, ToIntFunction<Minecraft> tint) {
        super(id, name, description, Category.HUD, x, y);
        this.text = text;
        this.icon = icon;
        this.tint = tint;
        this.signal = icon == Icon.SIGNAL;
    }

    @Override
    protected void draw(GuiGraphics g, int x, int y, float tickDelta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        String s = text.apply(mc);
        boolean withIcon = icon != null && showIcon.get();
        int iconW = withIcon ? icon.width() + 5 : 0;
        w = Draw.width(s) + iconW + 12;
        h = 16;
        if (background.get()) {
            HudStyle.card(g, x, y, w, h);
        }
        int tx = x + 6;
        int status = tint != null ? tint.applyAsInt(mc) : Theme.get().primary();
        if (withIcon) {
            int iy = y + (h - icon.height()) / 2;
            if (signal && tint != null) {
                // Je schlechter der Ping, desto weniger Balken leuchten.
                int lit = status == 0xFF62E6A0 ? 8 : status == 0xFFFFC857 ? 5 : 2;
                HudStyle.iconPartial(g, icon, tx, iy, status, 0x55FFFFFF, lit);
            } else {
                HudStyle.icon(g, icon, tx, iy, status);
            }
            tx += iconW;
        }
        Draw.text(g, s, tx, y + 4, color.get());
    }
}
