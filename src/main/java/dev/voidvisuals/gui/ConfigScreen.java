package dev.voidvisuals.gui;

import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.hud.HudEditorScreen;
import dev.voidvisuals.mixer.MixerScreen;
import dev.voidvisuals.theme.Theme;
import dev.voidvisuals.update.UpdateChecker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Feature 87: Config-Screen mit Suche. Oeffnet per Taste (Standard: Rechts-Shift). */
public final class ConfigScreen extends Screen {
    private static String lastQuery = "";
    private static int lastPage;

    private EditBox search;
    private int page;
    private String message = "";
    private String shownUpdateLabel = "";

    public ConfigScreen() {
        super(Component.literal("VoidVisuals"));
        this.page = lastPage;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private List<Feature> filtered() {
        String q = lastQuery.toLowerCase(Locale.ROOT).trim();
        List<Feature> list = new ArrayList<>();
        for (Feature f : VoidVisualsClient.registry().all()) {
            if (q.isEmpty() || f.getName().toLowerCase(Locale.ROOT).contains(q)
                    || f.getCategory().getDisplayName().toLowerCase(Locale.ROOT).contains(q)
                    || f.getId().contains(q)) {
                list.add(f);
            }
        }
        return list;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int rowW = Math.min(360, width - 20);
        int left = cx - rowW / 2;

        search = new EditBox(font, left, 20, rowW, 14, Component.literal("Suche"));
        search.setMaxLength(40);
        search.setValue(lastQuery);
        search.setHint(Component.literal("Feature oder Kategorie suchen..."));
        search.setResponder(s -> {
            lastQuery = s;
            page = 0;
            lastPage = 0;
            rebuildWidgets();
            // Fokus zurueck ins Suchfeld, damit man weitertippen kann.
        });
        addRenderableWidget(search);
        setInitialFocus(search);

        shownUpdateLabel = updateLabel();
        addRenderableWidget(Button.builder(Component.literal(shownUpdateLabel), b -> {
            if (UpdateChecker.isReady()) {
                message = "Update ist geladen: Minecraft neu starten";
            } else if (UpdateChecker.updateAvailable()) {
                UpdateChecker.install();
            } else {
                UpdateChecker.check();
            }
        }).bounds(left + rowW - 150, 3, 150, 14).build());
        if (!UpdateChecker.hasChecked() && !UpdateChecker.isBusy()) {
            UpdateChecker.check();
        }

        List<Feature> list = filtered();
        int perPage = Math.max(4, (height - 110) / 16);
        int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < perPage; i++) {
            int idx = page * perPage + i;
            if (idx >= list.size()) {
                break;
            }
            Feature f = list.get(idx);
            int y = 40 + i * 16;
            String state = f.hasFailed() ? "[FEHLER] " : f.isEnabled() ? "[AN] " : "[aus] ";
            addRenderableWidget(Button.builder(Component.literal(state + f.getName()), b -> {
                f.setEnabled(!f.isEnabled());
                rebuildWidgets();
            }).bounds(left, y, rowW - 66, 14).build());
            addRenderableWidget(Button.builder(Component.literal("Optionen"), b ->
                    Minecraft.getInstance().setScreen(new FeatureSettingsScreen(this, f)))
                    .bounds(left + rowW - 64, y, 64, 14).build());
        }

        int by = height - 62;
        int bw = (rowW - 8) / 3;
        addRenderableWidget(Button.builder(Component.literal("< Seite"), b -> {
            page = Math.max(0, page - 1);
            lastPage = page;
            rebuildWidgets();
        }).bounds(left, by, bw, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Seite >"), b -> {
            page = Math.min(pages - 1, page + 1);
            lastPage = page;
            rebuildWidgets();
        }).bounds(left + bw + 4, by, bw, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Theme: " + Theme.PRESET_NAMES[Theme.get().presetIndex()]), b -> {
            Theme.get().cyclePreset();
            rebuildWidgets();
        }).bounds(left + 2 * (bw + 4), by, bw, 14).build());

        int by2 = height - 44;
        addRenderableWidget(Button.builder(Component.literal("HUD-Editor"), b ->
                Minecraft.getInstance().setScreen(new HudEditorScreen())).bounds(left, by2, bw, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Texture-Mixer"), b ->
                Minecraft.getInstance().setScreen(new MixerScreen())).bounds(left + bw + 4, by2, bw, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Profil: " + VoidVisualsClient.config().getActiveProfile()), b -> {
            String next = VoidVisualsClient.profiles().cycleNext();
            message = next == null ? "Kein weiteres Profil vorhanden" : "Profil geladen: " + next;
            rebuildWidgets();
        }).bounds(left + 2 * (bw + 4), by2, bw, 14).build());

        int by3 = height - 26;
        addRenderableWidget(Button.builder(Component.literal("Neues Profil speichern"), b -> {
            String name = "profil" + (VoidVisualsClient.profiles().list().size() + 1);
            VoidVisualsClient.profiles().save(name);
            message = "Gespeichert als " + name;
            rebuildWidgets();
        }).bounds(left, by3, bw * 2 + 4, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Schliessen"), b -> onClose())
                .bounds(left + 2 * (bw + 4), by3, bw, 14).build());
    }

    private static String updateLabel() {
        if (UpdateChecker.isBusy()) {
            return "Update: bitte warten...";
        }
        if (UpdateChecker.isReady()) {
            return "Update geladen: Neustart";
        }
        if (UpdateChecker.updateAvailable()) {
            return "Update " + UpdateChecker.latestVersion() + " installieren";
        }
        return "Nach Update suchen (" + UpdateChecker.currentVersion() + ")";
    }

    @Override
    public void tick() {
        // Beschriftung des Update-Knopfs aktuell halten, wenn sich der Zustand im Hintergrund aendert.
        if (!updateLabel().equals(shownUpdateLabel)) {
            rebuildWidgets();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xCC0B0B12);
        Draw.rainbowText(g, "VoidVisuals", width / 2 - 28, 6, Draw.seconds() * 0.4f, 0.08f, 0.8f);
        List<Feature> list = filtered();
        String upd = UpdateChecker.status();
        Draw.text(g, list.size() + " Features" + (message.isEmpty() ? "" : "  |  " + message),
                width / 2 - Math.min(180, (width - 20) / 2), height - 78, Theme.get().textMuted());
        if (!upd.isEmpty()) {
            Draw.text(g, upd, width / 2 - Math.min(180, (width - 20) / 2), height - 90, Theme.get().accent());
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        VoidVisualsClient.profiles().save(VoidVisualsClient.config().getActiveProfile());
        Minecraft.getInstance().setScreen(null);
    }
}
