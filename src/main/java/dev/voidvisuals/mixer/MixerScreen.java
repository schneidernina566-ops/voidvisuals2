package dev.voidvisuals.mixer;

import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * Feature 1: Mixer-GUI. Ebenenliste links, Regler der gewaehlten Ebene in der Mitte,
 * Vorschau und Asset-Wahl rechts, Aktionen unten. Packs koennen per Drag&Drop ins Fenster gezogen werden.
 */
public final class MixerScreen extends Screen {
    private final TextureMixer mixer = TextureMixer.I;
    private int selected = -1;
    private int listScroll;
    private int packPick;
    private int presetPick;
    private boolean previewDirty = true;
    private BufferedImage preview;
    private String previewAsset = "assets/minecraft/textures/block/stone.png";
    private EditBox assetBox;
    private EditBox nameBox;
    private long lastSnapshot;

    public MixerScreen() {
        super(Component.literal("Texture-Mixer"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void markDirty() {
        previewDirty = true;
    }

    private void snapshotThrottled() {
        long now = System.currentTimeMillis();
        if (now - lastSnapshot > 700) {
            mixer.snapshot();
        }
        lastSnapshot = now;
    }

    @Override
    protected void init() {
        int col = (width - 24) / 3;
        int x1 = 8;
        int x2 = x1 + col + 4;
        int x3 = x2 + col + 4;
        int top = 24;

        // ---- Spalte 1: Ebenen ----
        List<TextureMixer.Layer> layers = mixer.layers;
        int visible = Math.max(3, (height - 120) / 16);
        for (int i = 0; i < visible; i++) {
            int idx = listScroll + i;
            if (idx >= layers.size()) {
                break;
            }
            TextureMixer.Layer l = layers.get(idx);
            String label = (idx == selected ? "> " : "") + (l.enabled ? "" : "[aus] ") + l.pack;
            int fi = idx;
            addRenderableWidget(Button.builder(Component.literal(clip(label, col)), b -> {
                selected = fi;
                rebuildWidgets();
            }).bounds(x1, top + i * 16, col, 14).build());
        }
        addRenderableWidget(Button.builder(Component.literal("^"), b -> {
            listScroll = Math.max(0, listScroll - 1);
            rebuildWidgets();
        }).bounds(x1, top + visible * 16, col / 2 - 1, 14).build());
        addRenderableWidget(Button.builder(Component.literal("v"), b -> {
            listScroll = Math.min(Math.max(0, layers.size() - visible), listScroll + 1);
            rebuildWidgets();
        }).bounds(x1 + col / 2 + 1, top + visible * 16, col / 2 - 1, 14).build());

        List<String> packs = TextureMixer.listPacks();
        String packName = packs.isEmpty() ? "(keine Packs)" : packs.get(packPick % packs.size());
        addRenderableWidget(Button.builder(Component.literal("Pack: " + clip(packName, col - 40)), b -> {
            packPick++;
            rebuildWidgets();
        }).bounds(x1, top + visible * 16 + 16, col, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Ebene hinzufuegen"), b -> {
            if (!packs.isEmpty()) {
                mixer.addLayer(packs.get(packPick % packs.size()));
                selected = mixer.layers.size() - 1;
                markDirty();
                rebuildWidgets();
            }
        }).bounds(x1, top + visible * 16 + 32, col, 14).build());

        // ---- Spalte 2: Regler der gewaehlten Ebene ----
        if (selected >= 0 && selected < layers.size()) {
            TextureMixer.Layer l = layers.get(selected);
            int y = top;
            addRenderableWidget(slider(x2, y, col, "Deckkraft", 0f, 1f, l.opacity, v -> l.opacity = v));
            y += 16;
            addRenderableWidget(slider(x2, y, col, "Hue", -180f, 180f, l.hue, v -> l.hue = v));
            y += 16;
            addRenderableWidget(slider(x2, y, col, "Saettigung", 0f, 2f, l.saturation, v -> l.saturation = v));
            y += 16;
            addRenderableWidget(slider(x2, y, col, "Helligkeit", -0.5f, 0.5f, l.brightness, v -> l.brightness = v));
            y += 16;
            addRenderableWidget(slider(x2, y, col, "Kontrast", 0.5f, 2f, l.contrast, v -> l.contrast = v));
            y += 16;
            addRenderableWidget(Button.builder(Component.literal("Modus: " + l.blend), b -> {
                mixer.snapshot();
                l.blend = TextureMixer.Blend.values()[(l.blend.ordinal() + 1) % TextureMixer.Blend.values().length];
                markDirty();
                rebuildWidgets();
            }).bounds(x2, y, col, 14).build());
            y += 16;
            addRenderableWidget(Button.builder(Component.literal("Maske: " + l.mask), b -> {
                mixer.snapshot();
                l.mask = TextureMixer.Mask.values()[(l.mask.ordinal() + 1) % TextureMixer.Mask.values().length];
                markDirty();
                rebuildWidgets();
            }).bounds(x2, y, col, 14).build());
            y += 16;
            addRenderableWidget(Button.builder(Component.literal(l.enabled ? "Ebene: an" : "Ebene: aus"), b -> {
                mixer.snapshot();
                l.enabled = !l.enabled;
                markDirty();
                rebuildWidgets();
            }).bounds(x2, y, col, 14).build());
            y += 16;
            int third = col / 3 - 1;
            addRenderableWidget(Button.builder(Component.literal("hoch"), b -> {
                mixer.moveLayer(selected, 1);
                selected = Math.min(mixer.layers.size() - 1, selected + 1);
                markDirty();
                rebuildWidgets();
            }).bounds(x2, y, third, 14).build());
            addRenderableWidget(Button.builder(Component.literal("runter"), b -> {
                mixer.moveLayer(selected, -1);
                selected = Math.max(0, selected - 1);
                markDirty();
                rebuildWidgets();
            }).bounds(x2 + third + 1, y, third, 14).build());
            addRenderableWidget(Button.builder(Component.literal("Loeschen"), b -> {
                mixer.removeLayer(selected);
                selected = Math.min(selected, mixer.layers.size() - 1);
                markDirty();
                rebuildWidgets();
            }).bounds(x2 + 2 * (third + 1), y, third, 14).build());
        }

        // ---- Spalte 3: Vorschau und Asset ----
        assetBox = new EditBox(font, x3, top, col, 14, Component.literal("Asset"));
        assetBox.setMaxLength(200);
        assetBox.setValue(previewAsset);
        assetBox.setResponder(s -> {
            previewAsset = s;
            markDirty();
        });
        addRenderableWidget(assetBox);
        int py = top + 16 + 136;
        addRenderableWidget(Button.builder(Component.literal("Override: Ebene fuer dieses Asset"), b -> {
            if (selected >= 0 && selected < mixer.layers.size()) {
                mixer.snapshot();
                mixer.overrides.put(previewAsset, mixer.layers.get(selected).pack);
                markDirty();
            }
        }).bounds(x3, py, col, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Override entfernen"), b -> {
            mixer.snapshot();
            mixer.overrides.remove(previewAsset);
            markDirty();
        }).bounds(x3, py + 16, col, 14).build());

        // ---- Unten: Aktionen ----
        int by = height - 40;
        int bw = (width - 16 - 5 * 4) / 6;
        addRenderableWidget(Button.builder(Component.literal("Undo"), b -> {
            mixer.undo();
            markDirty();
            rebuildWidgets();
        }).bounds(8, by, bw, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Redo"), b -> {
            mixer.redo();
            markDirty();
            rebuildWidgets();
        }).bounds(8 + (bw + 4), by, bw, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Zufalls-Mix"), b -> {
            mixer.randomize(System.nanoTime());
            markDirty();
            rebuildWidgets();
        }).bounds(8 + 2 * (bw + 4), by, bw, 14).build());

        List<String> presets = mixer.listPresets();
        String presetName = presets.isEmpty() ? "(keine)" : presets.get(presetPick % presets.size());
        addRenderableWidget(Button.builder(Component.literal("Preset: " + clip(presetName, bw - 40)), b -> {
            presetPick++;
            rebuildWidgets();
        }).bounds(8 + 3 * (bw + 4), by, bw, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Laden"), b -> {
            if (!presets.isEmpty()) {
                try {
                    mixer.loadPreset(presets.get(presetPick % presets.size()));
                } catch (IOException e) {
                    // Fehlerstatus kommt ueber das Log, das GUI bleibt benutzbar.
                }
                selected = -1;
                markDirty();
                rebuildWidgets();
            }
        }).bounds(8 + 4 * (bw + 4), by, bw / 2 - 1, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Del"), b -> {
            if (!presets.isEmpty()) {
                try {
                    mixer.deletePreset(presets.get(presetPick % presets.size()));
                } catch (IOException e) {
                    // siehe oben
                }
                rebuildWidgets();
            }
        }).bounds(8 + 4 * (bw + 4) + bw / 2 + 1, by, bw / 2 - 1, 14).build());

        nameBox = new EditBox(font, 8 + 5 * (bw + 4), by, bw, 14, Component.literal("Name"));
        nameBox.setMaxLength(32);
        nameBox.setValue("mein-mix");
        addRenderableWidget(nameBox);

        int by2 = height - 22;
        addRenderableWidget(Button.builder(Component.literal("Preset speichern"), b -> {
            try {
                mixer.savePreset(nameBox.getValue());
            } catch (IOException e) {
                // siehe oben
            }
            rebuildWidgets();
        }).bounds(8, by2, bw * 2, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Als Pack exportieren"), b ->
                mixer.exportAsync(nameBox.getValue())).bounds(8 + 2 * (bw + 4) + bw, by2, bw * 2 - 4, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Anwenden (live)"), b ->
                mixer.applyAsync()).bounds(8 + 4 * (bw + 4), by2, bw * 2 - 4, 14).build());
    }

    private AbstractSliderButton slider(int x, int y, int w, String label, float min, float max, float value,
                                        Consumer<Float> setter) {
        return new AbstractSliderButton(x, y, w, 14, Component.empty(), (value - min) / (max - min)) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                setMessage(Component.literal(label + ": " + String.format("%.2f", min + (max - min) * this.value)));
            }

            @Override
            protected void applyValue() {
                snapshotThrottled();
                setter.accept(min + (max - min) * (float) this.value);
                markDirty();
            }
        };
    }

    private String clip(String s, int maxPx) {
        if (font.width(s) <= maxPx) {
            return s;
        }
        String t = s;
        while (t.length() > 3 && font.width(t + "..") > maxPx) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "..";
    }

    /** Feature 12: Drag&Drop von Pack-ZIPs oder -Ordnern ins Fenster. */
    public void onFilesDrop(List<Path> files) {
        int n = mixer.importPacks(files);
        if (n > 0) {
            selected = mixer.layers.size() - 1;
            markDirty();
            rebuildWidgets();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xCC0B0B12);
        Draw.text(g, "Texture-Mixer  |  Packs ins Fenster ziehen zum Importieren", 8, 8, Theme.get().text());

        int col = (width - 24) / 3;
        int x3 = 8 + 2 * (col + 4);
        int top = 24;
        if (previewDirty) {
            previewDirty = false;
            try {
                preview = mixer.compose(previewAsset);
            } catch (RuntimeException e) {
                preview = null;
            }
        }
        int size = 128;
        int px = x3 + (col - size) / 2;
        int py = top + 18;
        for (int cy = 0; cy < 8; cy++) {
            for (int cx = 0; cx < 8; cx++) {
                g.fill(px + cx * 16, py + cy * 16, px + cx * 16 + 16, py + cy * 16 + 16,
                        ((cx + cy) & 1) == 0 ? 0xFF2A2A34 : 0xFF3A3A46);
            }
        }
        if (preview != null) {
            int cells = Math.min(32, Math.max(preview.getWidth(), preview.getHeight()));
            int cell = Math.max(1, size / cells);
            for (int cy = 0; cy < cells; cy++) {
                for (int cx = 0; cx < cells; cx++) {
                    int argb = preview.getRGB(cx * preview.getWidth() / cells, cy * preview.getHeight() / cells);
                    if ((argb >>> 24) > 8) {
                        g.fill(px + cx * cell, py + cy * cell, px + (cx + 1) * cell, py + (cy + 1) * cell, argb | 0xFF000000);
                    }
                }
            }
        } else {
            Draw.text(g, "Asset in keiner Ebene", px + 8, py + 56, Theme.get().textMuted());
        }
        Draw.outline(g, px - 1, py - 1, size + 2, size + 2, Theme.get().primary());

        String status = mixer.getStatus();
        if (!status.isEmpty()) {
            Draw.text(g, status, 8, height - 52, Theme.get().accent());
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }
}
