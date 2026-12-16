package dev.voidvisuals.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.voidvisuals.Keys;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.theme.Theme;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Tasten aendern: Knopf anklicken, dann die neue Taste druecken (Esc bricht ab, Entf loescht die Belegung).
 * Gespeichert wird in der normalen Minecraft-Tastenbelegung (options.txt), sie erscheint also auch unter
 * Optionen > Steuerung.
 */
public final class KeybindScreen extends Screen {
    private final Screen parent;
    private KeyMapping listening;
    private String message = "";

    public KeybindScreen(Screen parent) {
        super(Component.literal("Tasten"));
        this.parent = parent;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static KeyMapping[] all() {
        return new KeyMapping[]{Keys.openConfig, Keys.openMixer, Keys.openHudEditor, Keys.zoom,
                Keys.screenshotMode, Keys.nextProfile};
    }

    @Override
    protected void init() {
        int rowW = Math.min(340, width - 20);
        int left = width / 2 - rowW / 2;
        int y = 44;
        for (KeyMapping km : all()) {
            final KeyMapping mapping = km;
            boolean isListening = mapping == listening;
            String key = isListening ? "> Taste druecken <" : mapping.getTranslatedKeyMessage().getString();
            addRenderableWidget(VButton.toggle(left, y, rowW - 70, 16,
                    Component.translatable(mapping.getName()).getString() + ":  " + key, isListening, b -> {
                        listening = mapping;
                        message = "";
                        rebuildWidgets();
                    }));
            addRenderableWidget(VButton.normal(left + rowW - 66, y, 66, 16, "Standard", b -> {
                assign(mapping, mapping.getDefaultKey());
                rebuildWidgets();
            }));
            y += 20;
        }
        addRenderableWidget(VButton.normal(left, height - 30, rowW, 16, "Fertig", b -> onClose()));
    }

    private void assign(KeyMapping mapping, InputConstants.Key key) {
        mapping.setKey(key);
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
        message = "";
        if (!key.equals(InputConstants.UNKNOWN)) {
            for (KeyMapping other : Minecraft.getInstance().options.keyMappings) {
                if (other != mapping && other.same(mapping)) {
                    message = "Achtung: gleiche Taste wie \""
                            + Component.translatable(other.getName()).getString() + "\"";
                    break;
                }
            }
        }
        listening = null;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (listening != null) {
            int code = event.key();
            if (code == GLFW.GLFW_KEY_ESCAPE) {
                listening = null;
            } else if (code == GLFW.GLFW_KEY_DELETE || code == GLFW.GLFW_KEY_BACKSPACE) {
                assign(listening, InputConstants.UNKNOWN);
            } else {
                assign(listening, InputConstants.Type.KEYSYM.getOrCreate(code));
            }
            rebuildWidgets();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme t = Theme.get();
        g.fillGradient(0, 0, width, height, VButton.mix(0xFF0B0714, t.primary(), 0.10f), 0xFF07050C);
        Draw.text(g, "Tasten aendern", width / 2 - Draw.width("Tasten aendern") / 2, 10,
                VButton.mix(t.primary(), 0xFFFFFFFF, 0.55f));
        String hint = listening != null ? "Neue Taste druecken  (Esc = abbrechen, Entf = ohne Taste)"
                : "Knopf anklicken, dann Taste druecken";
        Draw.text(g, hint, width / 2 - Draw.width(hint) / 2, 26, t.textMuted());
        if (!message.isEmpty()) {
            Draw.text(g, message, width / 2 - Draw.width(message) / 2, height - 44, 0xFFFFAA55);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
