package dev.voidvisuals.gui;

import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.ColorSetting;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.feature.FloatSetting;
import dev.voidvisuals.feature.Setting;
import dev.voidvisuals.feature.StringSetting;
import dev.voidvisuals.fx.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Einstellungen eines einzelnen Moduls: Schalter, Regler, Auswahl, Farbe, Text. */
public final class FeatureSettingsScreen extends VScreen {
    private static final int[] PALETTE = {0xFFFFFFFF, 0xFFFF5555, 0xFFFFAA00, 0xFFFFFF55, 0xFF55FF55, 0xFF00E5FF,
            0xFF5599FF, 0xFF9D4EDD, 0xFFFF55FF, 0xFF000000};

    private record Swatch(int x, int y, int color) {
    }

    private final Screen parent;
    private final Feature feature;
    private final List<Swatch> swatches = new ArrayList<>();
    private int cardTop;
    private int cardBottom;

    public FeatureSettingsScreen(Screen parent, Feature feature) {
        super(Component.literal(feature.getName()));
        this.parent = parent;
        this.feature = feature;
    }

    @Override
    protected void init() {
        swatches.clear();
        int rowW = Math.min(340, width - 24);
        int left = width / 2 - rowW / 2;
        int y = 56;
        cardTop = 44;
        int idx = 0;

        addRenderableWidget(VButton.toggle(left, y, rowW, 16, "Modul aktiv", feature.isEnabled(), b -> {
            feature.setEnabled(!feature.isEnabled());
            Ui.toast(feature.getName() + (feature.isEnabled() ? " eingeschaltet" : " ausgeschaltet"),
                    feature.isEnabled() ? Ui.OK : Ui.MUTED);
            rebuildWidgets();
        }).intro(idx++));
        y += 22;

        for (Setting<?> s : feature.getSettings()) {
            if (y > height - 74) {
                break;
            }
            if (s instanceof BoolSetting b) {
                addRenderableWidget(VButton.toggle(left, y, rowW, 16, b.getName(), b.get(), btn -> {
                    b.set(!b.get());
                    rebuildWidgets();
                }).intro(idx++));
            } else if (s instanceof FloatSetting f) {
                addRenderableWidget(new VSlider(left, y, rowW, 16, f));
            } else if (s instanceof ChoiceSetting c) {
                addRenderableWidget(VButton.normal(left, y, rowW, 16, c.getName() + ": " + c.selected(), btn -> {
                    c.cycle();
                    rebuildWidgets();
                }).intro(idx++));
            } else if (s instanceof ColorSetting c) {
                addRenderableWidget(VButton.normal(left, y, rowW - 24, 16,
                        c.getName() + ": " + String.format("#%06X", c.get() & 0xFFFFFF), btn -> {
                    int next = 0;
                    for (int i = 0; i < PALETTE.length; i++) {
                        if (PALETTE[i] == c.get()) {
                            next = (i + 1) % PALETTE.length;
                        }
                    }
                    c.set(PALETTE[next]);
                    rebuildWidgets();
                }).intro(idx++));
                swatches.add(new Swatch(left + rowW - 18, y, c.get()));
            } else if (s instanceof StringSetting str) {
                EditBox box = new EditBox(font, left, y, rowW, 16, Component.literal(str.getName()));
                box.setMaxLength(120);
                box.setValue(str.get());
                box.setHint(Component.literal(str.getName()));
                box.setResponder(str::set);
                addRenderableWidget(box);
            }
            y += 20;
        }
        cardBottom = y + 4;

        boolean canPreview = dev.voidvisuals.fx.PreviewRunner.canPreview(feature);
        addRenderableWidget(VButton.normal(left, height - 48, rowW, 18,
                canPreview ? "Vorschau im Spiel" : "Keine Vorschau für dieses Modul", b -> {
            if (canPreview) {
                dev.voidvisuals.fx.PreviewRunner.start(feature, this);
            }
        }).intro(idx));
        addRenderableWidget(VButton.normal(left, height - 26, rowW / 2 - 2, 16, "Zurücksetzen", b -> {
            feature.resetSettings();
            Ui.toast("Einstellungen zurückgesetzt");
            rebuildWidgets();
        }));
        addRenderableWidget(VButton.primary(left + rowW / 2 + 2, height - 26, rowW / 2 - 2, 16, "Fertig", b -> onClose()));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        drawBackdrop(g);
        beginPop(g);
        int rowW = Math.min(340, width - 24);
        int left = width / 2 - rowW / 2;
        Ui.card(g, left - 8, cardTop, rowW + 16, cardBottom - cardTop);
        Draw.text(g, feature.getName(), left, 12, Ui.TEXT);
        Draw.text(g, clip(feature.getDescription(), rowW), left, 26, Ui.MUTED);
        Draw.text(g, feature.getCategory().getDisplayName(), left, 36 - 1, Ui.accentSoft());
        if (feature.hasFailed()) {
            Draw.text(g, clip("Fehler: " + feature.getFailureReason(), rowW - 90), left + 90, 35, Ui.BAD);
        }
        super.render(g, mouseX, mouseY, delta);
        for (Swatch s : swatches) {
            Ui.roundRect(g, s.x(), s.y(), 18, 16, 3, Ui.BORDER);
            Ui.roundRect(g, s.x() + 1, s.y() + 1, 16, 14, 2, s.color() | 0xFF000000);
        }
        endPop(g);
        finishFrame(g);
    }

    private static String clip(String s, int maxW) {
        while (s.length() > 1 && Draw.width(s) > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
