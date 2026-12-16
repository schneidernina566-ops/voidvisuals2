package dev.voidvisuals.gui;

import dev.voidvisuals.cosmetics.CosmeticCatalog;
import dev.voidvisuals.cosmetics.CosmeticCatalog.Def;
import dev.voidvisuals.cosmetics.CosmeticCatalog.Slot;
import dev.voidvisuals.cosmetics.CosmeticsFeature;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Objects;

/** Cosmetics waehlen: links die Figur mit Live-Vorschau, rechts je Platz eine Reihe zum Anklicken. */
public final class CosmeticsScreen extends Screen {
    public CosmeticsScreen() {
        super(Component.literal("Cosmetics"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int previewW() {
        return Math.min(170, width / 3);
    }

    @Override
    protected void init() {
        CosmeticsFeature f = CosmeticsFeature.instance;
        if (f == null) {
            return;
        }
        int left = 8 + previewW() + 10;
        int right = width - 8;
        int cols = Math.max(2, Math.min(4, (right - left) / 110));
        int cw = (right - left - (cols - 1) * 4) / cols;
        int y = 34;

        addRenderableWidget(VButton.toggle(left, 8, 150, 15, f.isEnabled() ? "Cosmetics: AN" : "Cosmetics: aus", f.isEnabled(), b -> {
            f.setEnabled(!f.isEnabled());
            rebuildWidgets();
        }));

        for (Slot slot : Slot.values()) {
            y += 12; // Platz fuer die Ueberschrift
            List<Def> defs = CosmeticCatalog.of(slot);
            String current = f.selectedId(slot);
            // Erste Zelle: "Keine"
            int total = defs.size() + 1;
            for (int i = 0; i < total; i++) {
                int cx = left + (i % cols) * (cw + 4);
                int cy = y + (i / cols) * 17;
                final Def def = i == 0 ? null : defs.get(i - 1);
                boolean on = def == null ? current == null : Objects.equals(current, def.id());
                addRenderableWidget(VButton.toggle(cx, cy, cw, 15, def == null ? "Keine" : def.name(), on, b -> {
                    f.select(slot, def == null ? null : def.id());
                    if (def != null && !f.isEnabled()) {
                        f.setEnabled(true);
                    }
                    rebuildWidgets();
                }));
            }
            y += ((total + cols - 1) / cols) * 17 + 4;
        }

        addRenderableWidget(VButton.normal(8, height - 22, previewW(), 15, "Zurueck", b ->
                Minecraft.getInstance().setScreen(new HomeScreen())));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme t = Theme.get();
        int accent = VButton.mix(t.primary(), 0xFFFFFFFF, 0.55f);
        g.fillGradient(0, 0, width, height, VButton.mix(0xFF1A1030, t.primary(), 0.22f), 0xFF07050C);
        g.fillGradient(0, 0, width, 2, t.primary(), accent);

        int pw = previewW();
        int panel = VButton.mix(0xFF0B0714, t.primary(), 0.16f);
        g.fill(8, 28, 8 + pw, height - 28, panel);
        Draw.outline(g, 8, 28, pw, height - 56, VButton.mix(0xFF0B0714, t.primary(), 0.5f));

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, 8, 32, 8 + pw, height - 32,
                    Math.max(40, height / 5), 0.0625f, mouseX, mouseY, mc.player);
        } else {
            Draw.text(g, "Vorschau in einer Welt", 14, height / 2, t.textMuted());
        }

        // Ueberschriften der Plaetze (Positionen wie in init())
        int left = 8 + pw + 10;
        int right = width - 8;
        int cols = Math.max(2, Math.min(4, (right - left) / 110));
        int y = 34;
        for (Slot slot : Slot.values()) {
            Draw.text(g, slot.label().toUpperCase(), left, y + 2, VButton.mix(t.primary(), 0xFFFFFFFF, 0.3f));
            y += 12;
            int total = CosmeticCatalog.of(slot).size() + 1;
            y += ((total + cols - 1) / cols) * 17 + 4;
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(new HomeScreen());
    }
}
