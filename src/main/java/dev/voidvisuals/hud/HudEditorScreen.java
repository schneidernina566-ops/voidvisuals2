package dev.voidvisuals.hud;

import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Feature 29: HUD-Editor. Elemente werden mit der linken Maustaste gezogen.
 * Die Maus wird ueber GLFW abgefragt, damit der Code nicht von den Input-Event-Signaturen der
 * jeweiligen Minecraft-Version abhaengt.
 */
public final class HudEditorScreen extends Screen {
    private HudWidget dragging;
    private int grabDx;
    private int grabDy;
    private boolean wasDown;

    public HudEditorScreen() {
        super(Component.literal("HUD-Editor"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private List<HudWidget> widgets() {
        List<HudWidget> list = new ArrayList<>();
        for (Feature f : VoidVisualsClient.registry().all()) {
            if (f instanceof HudWidget w && f.isEnabled()) {
                list.add(w);
            }
        }
        return list;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x66000000);
        Draw.text(g, "HUD-Editor: Elemente mit der Maus ziehen, ESC zum Beenden", 8, 8, Theme.get().text());

        long window = GLFW.glfwGetCurrentContext();
        boolean down = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        List<HudWidget> list = widgets();

        if (down && !wasDown) {
            for (int i = list.size() - 1; i >= 0; i--) {
                HudWidget w = list.get(i);
                int x = w.screenX(width);
                int y = w.screenY(height);
                if (mouseX >= x && mouseX <= x + w.getWidth() && mouseY >= y && mouseY <= y + w.getHeight()) {
                    dragging = w;
                    grabDx = mouseX - x;
                    grabDy = mouseY - y;
                    break;
                }
            }
        }
        if (!down) {
            dragging = null;
        }
        if (dragging != null) {
            dragging.posX.set(Mth.clamp((mouseX - grabDx) / (float) width, 0f, 1f));
            dragging.posY.set(Mth.clamp((mouseY - grabDy) / (float) height, 0f, 1f));
        }
        wasDown = down;

        for (HudWidget w : list) {
            int x = w.screenX(width);
            int y = w.screenY(height);
            int boxW = Math.max(16, w.getWidth());
            int boxH = Math.max(10, w.getHeight());
            Draw.outline(g, x - 1, y - 1, boxW + 2, boxH + 2,
                    w == dragging ? Theme.get().accent() : Theme.get().primary());
            Draw.text(g, w.getName(), x, y - 10, Theme.get().textMuted());
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        VoidVisualsClient.profiles().save(VoidVisualsClient.config().getActiveProfile());
        Minecraft.getInstance().setScreen(null);
    }
}
