package dev.voidvisuals.gui;

import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.hud.HudEditorScreen;
import dev.voidvisuals.theme.Theme;
import dev.voidvisuals.update.UpdateChecker;
import dev.voidvisuals.fx.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Seite "Einstellungen": Menue-Look, Farbschema, Tasten, HUD-Editor und Updates. */
public final class SettingsScreen extends VScreen {
    private int cardBottom;

    public SettingsScreen() {
        super(Component.literal("Einstellungen"));
    }

    @Override
    protected void init() {
        addTabBar(Page.SETTINGS);
        int colW = Math.min(380, width - 24);
        int left = width / 2 - colW / 2;
        int y = TAB_BAR_H + 24;
        int i = 0;

        addRenderableWidget(VButton.normal(left, y, colW, 18, "Hintergrund: " + MenuSettings.backdropName(), b -> {
            MenuSettings.cycleBackdrop();
            Ui.toast("Hintergrund: " + MenuSettings.backdropName());
            rebuildWidgets();
        }).intro(i++));
        y += 22;
        addRenderableWidget(VButton.toggle(left, y, colW, 18, "Animationen im Menü", MenuSettings.animations(), b -> {
            MenuSettings.toggleAnimations();
            rebuildWidgets();
        }).intro(i++));
        y += 22;
        addRenderableWidget(VButton.normal(left, y, colW, 18, "Farbschema: " + Theme.PRESET_NAMES[Theme.get().presetIndex()], b -> {
            Theme.get().cyclePreset();
            rebuildWidgets();
        }).intro(i++));
        y += 22;
        addRenderableWidget(VButton.normal(left, y, colW, 18, "Tasten ändern", b ->
                Minecraft.getInstance().setScreen(new KeybindScreen(this))).intro(i++));
        y += 22;
        addRenderableWidget(VButton.normal(left, y, colW, 18, "HUD-Editor öffnen", b ->
                Minecraft.getInstance().setScreen(new HudEditorScreen())).intro(i++));
        y += 22;
        addRenderableWidget(VButton.normal(left, y, colW, 18, "Nach Updates suchen (Version "
                + UpdateChecker.currentVersion() + ")", b -> {
            UpdateChecker.check();
            Ui.toast("Suche nach Updates...");
        }).intro(i++));
        y += 26;
        cardBottom = y;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        drawBackdrop(g);
        beginPop(g);
        int colW = Math.min(380, width - 24);
        int left = width / 2 - colW / 2;
        Ui.card(g, left - 8, TAB_BAR_H + 6, colW + 16, cardBottom - TAB_BAR_H - 2);
        Draw.text(g, "Menü und System", left, TAB_BAR_H + 12, Ui.MUTED);
        String note = "Die Größe des Menüs folgt der GUI-Skalierung von Minecraft (Optionen, Videoeinstellungen).";
        Draw.text(g, note.length() * 6 > colW + 40 ? "GUI-Größe: Minecraft-Optionen, Videoeinstellungen." : note,
                left - 8, cardBottom + 10, Ui.MUTED);
        String upd = UpdateChecker.status();
        if (!upd.isEmpty()) {
            Draw.text(g, upd, left - 8, cardBottom + 24, Ui.accentSoft());
        }
        super.render(g, mouseX, mouseY, delta);
        endPop(g);
        finishFrame(g);
    }

    @Override
    public void onClose() {
        VoidVisualsClient.profiles().save(VoidVisualsClient.config().getActiveProfile());
        Minecraft.getInstance().setScreen(new HomeScreen());
    }
}
