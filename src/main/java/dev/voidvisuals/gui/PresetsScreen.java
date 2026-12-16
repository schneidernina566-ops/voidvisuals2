package dev.voidvisuals.gui;

import com.google.gson.JsonObject;
import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.config.ConfigManager;
import dev.voidvisuals.config.PresetIo;
import dev.voidvisuals.fx.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Seite "Presets": speichern, laden, loeschen, als JSON in die Zwischenablage exportieren oder von dort importieren. */
public final class PresetsScreen extends VScreen {
    private EditBox nameBox;
    private int cardBottom;

    public PresetsScreen() {
        super(Component.literal("Presets"));
    }

    @Override
    protected void init() {
        addTabBar(Page.PRESETS);
        int colW = Math.min(380, width - 24);
        int left = width / 2 - colW / 2;
        int y = TAB_BAR_H + 22;
        String active = VoidVisualsClient.config().getActiveProfile();

        List<String> names = VoidVisualsClient.profiles().list();
        int maxRows = Math.max(3, (height - y - 112) / 20);
        int idx = 0;
        for (String n : names) {
            if (idx >= maxRows) {
                break;
            }
            final String name = n;
            boolean isActive = n.equals(active);
            boolean canDelete = !n.equals(ConfigManager.DEFAULT_PROFILE);
            int cardW = canDelete ? colW - 76 : colW;
            addRenderableWidget(VButton.card(left, y, cardW, 18, n, isActive ? "aktiv" : "laden", isActive, b -> {
                if (VoidVisualsClient.profiles().load(name)) {
                    Ui.toast("Preset geladen: " + name, Ui.OK);
                } else {
                    Ui.toast("Preset konnte nicht geladen werden", Ui.BAD);
                }
                rebuildWidgets();
            }).intro(idx));
            if (canDelete) {
                addRenderableWidget(VButton.normal(left + colW - 72, y, 72, 18, "Löschen", b -> {
                    VoidVisualsClient.profiles().delete(name);
                    Ui.toast("Preset gelöscht: " + name, Ui.MUTED);
                    rebuildWidgets();
                }).intro(idx));
            }
            y += 20;
            idx++;
        }
        y += 8;

        nameBox = new EditBox(font, left, y, colW - 96, 16, Component.literal("Name"));
        nameBox.setMaxLength(32);
        nameBox.setHint(Component.literal("Name für ein neues Preset"));
        addRenderableWidget(nameBox);
        addRenderableWidget(VButton.primary(left + colW - 92, y, 92, 16, "Speichern", b -> {
            String raw = nameBox.getValue();
            if (raw.isBlank()) {
                Ui.toast("Gib dem Preset einen Namen", Ui.WARN);
                return;
            }
            VoidVisualsClient.profiles().save(raw);
            Ui.toast("Preset gespeichert: " + raw.trim(), Ui.OK);
            rebuildWidgets();
        }));
        y += 22;

        int half = colW / 2 - 2;
        addRenderableWidget(VButton.normal(left, y, half, 16, "Exportieren (Zwischenablage)", b -> {
            String json = PresetIo.export(VoidVisualsClient.registry().toJson());
            Minecraft.getInstance().keyboardHandler.setClipboard(json);
            Ui.toast("Preset in die Zwischenablage kopiert", Ui.OK);
        }));
        addRenderableWidget(VButton.normal(left + half + 4, y, half, 16, "Importieren (Zwischenablage)", b -> {
            String text = Minecraft.getInstance().keyboardHandler.getClipboard();
            JsonObject features = PresetIo.parse(text);
            if (features == null) {
                Ui.toast("Zwischenablage enthält kein gültiges Preset", Ui.BAD);
                return;
            }
            VoidVisualsClient.registry().fromJson(features);
            VoidVisualsClient.profiles().save(VoidVisualsClient.config().getActiveProfile());
            Ui.toast("Preset importiert", Ui.OK);
        }));
        y += 22;
        cardBottom = y;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        drawBackdrop(g);
        beginPop(g);
        int colW = Math.min(380, width - 24);
        int left = width / 2 - colW / 2;
        Ui.card(g, left - 8, TAB_BAR_H + 6, colW + 16, Math.max(40, cardBottom - TAB_BAR_H));
        Draw.text(g, "Gespeicherte Presets", left, TAB_BAR_H + 10, Ui.MUTED);
        Draw.text(g, "Aktiv: " + VoidVisualsClient.config().getActiveProfile(), left + colW
                - Draw.width("Aktiv: " + VoidVisualsClient.config().getActiveProfile()), TAB_BAR_H + 10, Ui.accentSoft());
        super.render(g, mouseX, mouseY, delta);
        endPop(g);
        finishFrame(g);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(new HomeScreen());
    }
}
