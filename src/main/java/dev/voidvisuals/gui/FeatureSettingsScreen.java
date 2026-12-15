package dev.voidvisuals.gui;

import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.ColorSetting;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.feature.FloatSetting;
import dev.voidvisuals.feature.Setting;
import dev.voidvisuals.feature.StringSetting;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Einstellungen eines einzelnen Features: Schalter, Regler, Auswahl, Farbpalette, Text. */
public final class FeatureSettingsScreen extends Screen {
    private static final int[] PALETTE = {0xFFFFFFFF, 0xFFFF5555, 0xFFFFAA00, 0xFFFFFF55, 0xFF55FF55, 0xFF00E5FF,
            0xFF5599FF, 0xFFAA55FF, 0xFFFF55FF, 0xFF000000};

    private final Screen parent;
    private final Feature feature;

    public FeatureSettingsScreen(Screen parent, Feature feature) {
        super(Component.literal(feature.getName()));
        this.parent = parent;
        this.feature = feature;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        int rowW = Math.min(300, width - 20);
        int left = width / 2 - rowW / 2;
        int y = 44;

        addRenderableWidget(Button.builder(Component.literal(feature.isEnabled() ? "Feature: AN" : "Feature: aus"), b -> {
            feature.setEnabled(!feature.isEnabled());
            rebuildWidgets();
        }).bounds(left, y, rowW, 14).build());
        y += 18;

        for (Setting<?> s : feature.getSettings()) {
            if (y > height - 50) {
                break;
            }
            if (s instanceof BoolSetting b) {
                addRenderableWidget(Button.builder(Component.literal(b.getName() + ": " + (b.get() ? "an" : "aus")), btn -> {
                    b.set(!b.get());
                    rebuildWidgets();
                }).bounds(left, y, rowW, 14).build());
            } else if (s instanceof FloatSetting f) {
                addRenderableWidget(new AbstractSliderButton(left, y, rowW, 14, Component.empty(),
                        (f.get() - f.getMin()) / (f.getMax() - f.getMin())) {
                    {
                        updateMessage();
                    }

                    @Override
                    protected void updateMessage() {
                        setMessage(Component.literal(f.getName() + ": "
                                + String.format("%.2f", f.getMin() + (f.getMax() - f.getMin()) * this.value)));
                    }

                    @Override
                    protected void applyValue() {
                        f.set(f.getMin() + (f.getMax() - f.getMin()) * (float) this.value);
                    }
                });
            } else if (s instanceof ChoiceSetting c) {
                addRenderableWidget(Button.builder(Component.literal(c.getName() + ": " + c.selected()), btn -> {
                    c.cycle();
                    rebuildWidgets();
                }).bounds(left, y, rowW, 14).build());
            } else if (s instanceof ColorSetting c) {
                addRenderableWidget(Button.builder(Component.literal(c.getName() + ": " + String.format("#%06X", c.get() & 0xFFFFFF)), btn -> {
                    int next = 0;
                    for (int i = 0; i < PALETTE.length; i++) {
                        if (PALETTE[i] == c.get()) {
                            next = (i + 1) % PALETTE.length;
                        }
                    }
                    c.set(PALETTE[next]);
                    rebuildWidgets();
                }).bounds(left, y, rowW - 18, 14).build());
            } else if (s instanceof StringSetting str) {
                EditBox box = new EditBox(font, left, y, rowW, 14, Component.literal(str.getName()));
                box.setMaxLength(120);
                box.setValue(str.get());
                box.setHint(Component.literal(str.getName()));
                box.setResponder(str::set);
                addRenderableWidget(box);
            }
            y += 16;
        }

        addRenderableWidget(Button.builder(Component.literal("Zuruecksetzen"), b -> {
            feature.resetSettings();
            rebuildWidgets();
        }).bounds(left, height - 26, rowW / 2 - 2, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Zurueck"), b -> onClose())
                .bounds(left + rowW / 2 + 2, height - 26, rowW / 2 - 2, 14).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xCC0B0B12);
        Draw.text(g, feature.getName(), width / 2 - Draw.width(feature.getName()) / 2, 8, Theme.get().text());
        Draw.text(g, feature.getDescription(), width / 2 - Math.min(Draw.width(feature.getDescription()), width - 20) / 2,
                22, Theme.get().textMuted());
        if (feature.hasFailed()) {
            Draw.text(g, "Fehler: " + feature.getFailureReason(), 10, 34, 0xFFFF5555);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
