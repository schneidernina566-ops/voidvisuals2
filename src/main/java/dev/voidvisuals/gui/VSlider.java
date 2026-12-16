package dev.voidvisuals.gui;

import dev.voidvisuals.feature.FloatSetting;
import dev.voidvisuals.fx.Draw;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

/** Regler im Void-Look: Name links, Wert rechts, gefuellte Bahn mit Knopf. */
final class VSlider extends AbstractSliderButton {
    private final FloatSetting setting;

    VSlider(int x, int y, int w, int h, FloatSetting setting) {
        super(x, y, w, h, Component.empty(),
                (setting.get() - setting.getMin()) / (setting.getMax() - setting.getMin()));
        this.setting = setting;
        updateMessage();
    }

    private String valueText() {
        float v = setting.getMin() + (setting.getMax() - setting.getMin()) * (float) this.value;
        return Math.abs(v) >= 100f ? String.format("%.0f", v) : String.format("%.2f", v);
    }

    @Override
    protected void updateMessage() {
        setMessage(Component.literal(setting.getName() + ": " + valueText()));
    }

    @Override
    protected void applyValue() {
        setting.set(setting.getMin() + (setting.getMax() - setting.getMin()) * (float) this.value);
    }

    @Override
    public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        boolean hot = isHoveredOrFocused();
        Ui.roundRect(g, x, y, w, h, 3, Ui.mix(Ui.BORDER, Ui.accentSoft(), hot ? 1f : 0f));
        Ui.roundRect(g, x + 1, y + 1, w - 2, h - 2, 2, Ui.SURFACE);
        int fillW = Math.max(2, Math.round((w - 2) * (float) this.value));
        Ui.roundRect(g, x + 1, y + 1, fillW, h - 2, 2, Ui.fade(Ui.accent(), hot ? 0.75f : 0.55f));
        int kx = x + 1 + Math.round((w - 6) * (float) this.value);
        Ui.roundRect(g, kx, y + 1, 4, h - 2, 2, 0xFFFFFFFF);
        int ty = y + (h - 8) / 2;
        Draw.text(g, setting.getName(), x + 8, ty, Ui.TEXT);
        String v = valueText();
        Draw.text(g, v, x + w - 8 - Draw.width(v), ty, Ui.TEXT);
    }
}
