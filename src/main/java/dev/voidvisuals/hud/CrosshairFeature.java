package dev.voidvisuals.hud;

import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.ColorSetting;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.feature.FloatSetting;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.theme.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Feature 89: Crosshair-Editor (Form, Farbe, Groesse, Animation). Ersetzt das Vanilla-Fadenkreuz. */
public final class CrosshairFeature extends Feature {
    private final ChoiceSetting shape = add(new ChoiceSetting("Form", 0, "Plus", "Punkt", "Kreuz X", "Quadrat"));
    private final FloatSetting size = add(new FloatSetting("Groesse", 6f, 2f, 20f));
    private final FloatSetting gap = add(new FloatSetting("Luecke", 2f, 0f, 10f));
    private final FloatSetting thickness = add(new FloatSetting("Dicke", 1f, 1f, 4f));
    private final ColorSetting color = add(new ColorSetting("Farbe", 0xFFFFFFFF));
    private final ChoiceSetting animation = add(new ChoiceSetting("Animation", 0, "Keine", "Puls", "Regenbogen"));

    public CrosshairFeature() {
        super("crosshair", "Crosshair-Editor", "Eigenes Fadenkreuz mit Form, Farbe und Animation", Category.MENUS);
    }

    /** Blendet das Vanilla-Fadenkreuz aus, solange dieses Feature aktiv ist. */
    public void installVanillaHide() {
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (graphics, delta) -> {
            if (!isEnabled()) {
                original.render(graphics, delta);
            }
        });
    }

    @Override
    protected void onRender(GuiGraphics g, float tickDelta) {
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        int c = color.get();
        float t = Draw.seconds() * Theme.get().animationSpeed();
        if (animation.selected().equals("Regenbogen")) {
            c = Theme.rainbow(t * 0.5f, 0.9f);
        } else if (animation.selected().equals("Puls")) {
            c = Draw.alpha(c, 0.55f + 0.45f * Mth.sin(t * 4f));
        }
        int len = (int) size.get().floatValue();
        int gp = (int) gap.get().floatValue();
        int th = (int) thickness.get().floatValue();
        int off = th / 2;

        switch (shape.selected()) {
            case "Punkt" -> g.fill(cx - th, cy - th, cx + th, cy + th, c);
            case "Kreuz X" -> {
                for (int i = gp; i <= gp + len; i++) {
                    g.fill(cx + i, cy + i, cx + i + th, cy + i + th, c);
                    g.fill(cx - i - th, cy - i - th, cx - i, cy - i, c);
                    g.fill(cx + i, cy - i - th, cx + i + th, cy - i, c);
                    g.fill(cx - i - th, cy + i, cx - i, cy + i + th, c);
                }
            }
            case "Quadrat" -> Draw.outline(g, cx - gp - len, cy - gp - len, (gp + len) * 2, (gp + len) * 2, c);
            default -> {
                g.fill(cx - off, cy - gp - len, cx - off + th, cy - gp, c);
                g.fill(cx - off, cy + gp, cx - off + th, cy + gp + len, c);
                g.fill(cx - gp - len, cy - off, cx - gp, cy - off + th, c);
                g.fill(cx + gp, cy - off, cx + gp + len, cy - off + th, c);
            }
        }
    }

    @Override
    protected void onEnable() {
        VoidVisualsClient.LOGGER.debug("Crosshair-Editor aktiv: Vanilla-Fadenkreuz wird ausgeblendet");
    }
}
