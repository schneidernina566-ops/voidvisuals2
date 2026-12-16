package dev.voidvisuals.gui;

import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.hud.HudEditorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Befehlspalette (Ctrl+K): Seiten oeffnen, Aktionen starten oder Module schalten. Enter fuehrt den ersten Treffer aus. */
public final class PaletteScreen extends VScreen {
    private record Entry(String label, String hint, Runnable run) {
    }

    private static final int MAX_ROWS = 8;

    private final Screen parent;
    private EditBox box;
    private String query = "";
    private List<Entry> shown = List.of();

    public PaletteScreen(Screen parent) {
        super(Component.literal("Befehlspalette"));
        this.parent = parent;
    }

    private List<Entry> all() {
        Minecraft mc = Minecraft.getInstance();
        List<Entry> out = new ArrayList<>();
        for (Page p : Page.values()) {
            out.add(new Entry(p.label(), "Seite", () -> mc.setScreen(p.create())));
        }
        out.add(new Entry("Startseite", "Seite", () -> mc.setScreen(new HomeScreen())));
        out.add(new Entry("HUD-Editor öffnen", "Aktion", () -> mc.setScreen(new HudEditorScreen())));
        out.add(new Entry("Tasten ändern", "Aktion", () -> mc.setScreen(new KeybindScreen(parent))));
        out.add(new Entry("Hintergrund wechseln", "Aktion", () -> {
            MenuSettings.cycleBackdrop();
            Ui.toast("Hintergrund: " + MenuSettings.backdropName());
            mc.setScreen(parent);
        }));
        for (Feature f : VoidVisualsClient.registry().all()) {
            out.add(new Entry(f.getName(), f.getCategory().getDisplayName() + (f.isEnabled() ? "  an" : "  aus"), () -> {
                f.setEnabled(!f.isEnabled());
                Ui.toast(f.getName() + (f.isEnabled() ? " eingeschaltet" : " ausgeschaltet"),
                        f.isEnabled() ? Ui.OK : Ui.MUTED);
                mc.setScreen(parent);
            }));
        }
        return out;
    }

    private List<Entry> filter() {
        String q = query.toLowerCase(Locale.ROOT).trim();
        List<Entry> out = new ArrayList<>();
        for (Entry e : all()) {
            if (q.isEmpty() || e.label().toLowerCase(Locale.ROOT).contains(q)
                    || e.hint().toLowerCase(Locale.ROOT).contains(q)) {
                out.add(e);
                if (out.size() >= MAX_ROWS) {
                    break;
                }
            }
        }
        return out;
    }

    @Override
    protected void init() {
        int w = Math.min(380, width - 24);
        int left = width / 2 - w / 2;
        int top = height / 5;
        box = new EditBox(font, left, top, w, 18, Component.literal("Befehl"));
        box.setMaxLength(40);
        box.setValue(query);
        box.setHint(Component.literal("Seite, Aktion oder Modul suchen..."));
        box.setResponder(s -> {
            query = s;
            rebuildWidgets();
        });
        addRenderableWidget(box);
        setInitialFocus(box);

        shown = filter();
        for (int i = 0; i < shown.size(); i++) {
            Entry e = shown.get(i);
            addRenderableWidget(VButton.card(left, top + 24 + i * 20, w, 18, e.label(), e.hint(), b -> e.run().run()).intro(i));
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if ((event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) && !shown.isEmpty()) {
            shown.get(0).run().run();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        drawBackdrop(g);
        g.fill(0, 0, width, height, 0x66000000);
        beginPop(g);
        int w = Math.min(380, width - 24);
        int left = width / 2 - w / 2;
        int top = height / 5;
        Ui.card(g, left - 8, top - 8, w + 16, 24 + Math.max(1, shown.size()) * 20 + 16);
        if (shown.isEmpty()) {
            Draw.text(g, "Kein Treffer. Probiere einen anderen Begriff.", left + 4, top + 30, Ui.MUTED);
        }
        super.render(g, mouseX, mouseY, delta);
        Draw.text(g, "Enter wählt den ersten Treffer, Esc schließt", left, top + 30 + Math.max(1, shown.size()) * 20 + 4, Ui.MUTED);
        endPop(g);
        finishFrame(g);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
