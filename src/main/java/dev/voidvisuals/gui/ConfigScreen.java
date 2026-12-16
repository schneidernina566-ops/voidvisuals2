package dev.voidvisuals.gui;

import dev.voidvisuals.Keys;
import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.hud.HudEditorScreen;
import dev.voidvisuals.mixer.MixerScreen;
import dev.voidvisuals.theme.Theme;
import dev.voidvisuals.update.UpdateChecker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Feature 87: Config-Screen mit lila Kategorie-Leiste und Suche. Oeffnet per Taste (Standard: Rechts-Shift). */
public final class ConfigScreen extends Screen {
    private static final int SIDEBAR_W = 112;
    private static final int GAP = 6;

    private static String lastQuery = "";
    private static int lastPage;
    /** Gewaehlte Kategorie, null = alle. */
    private static Category lastCategory;

    private EditBox search;
    private int page;
    private String message = "";
    private String shownUpdateLabel = "";

    /** Oeffnet das Menue mit vorgegebenem Suchtext (alle Kategorien). */
    public static ConfigScreen withQuery(String query) {
        lastQuery = query == null ? "" : query;
        lastCategory = null;
        lastPage = 0;
        return new ConfigScreen();
    }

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
            if (lastCategory != null && f.getCategory() != lastCategory) {
                continue;
            }
            if (q.isEmpty() || f.getName().toLowerCase(Locale.ROOT).contains(q)
                    || f.getCategory().getDisplayName().toLowerCase(Locale.ROOT).contains(q)
                    || f.getId().contains(q)) {
                list.add(f);
            }
        }
        return list;
    }

    private int countIn(Category c) {
        int n = 0;
        for (Feature f : VoidVisualsClient.registry().all()) {
            if (c == null || f.getCategory() == c) {
                n++;
            }
        }
        return n;
    }

    private void selectCategory(Category c) {
        lastCategory = c;
        page = 0;
        lastPage = 0;
        rebuildWidgets();
    }

    @Override
    protected void init() {
        int totalW = Math.min(520, width - 12);
        int left = width / 2 - totalW / 2;
        int cLeft = left + SIDEBAR_W + GAP;
        int cW = totalW - SIDEBAR_W - GAP;

        // ---- Kategorie-Leiste (links) ----
        int ty = 24;
        addRenderableWidget(VButton.tab(left, ty, SIDEBAR_W, 18,
                "Alle (" + countIn(null) + ")", lastCategory == null, b -> selectCategory(null)));
        ty += 20;
        for (Category c : Category.values()) {
            final Category cat = c;
            addRenderableWidget(VButton.tab(left, ty, SIDEBAR_W, 18,
                    c.getDisplayName() + " (" + countIn(c) + ")", lastCategory == c, b -> selectCategory(cat)));
            ty += 20;
        }

        // ---- Suche und Update (rechts oben) ----
        search = new EditBox(font, cLeft, 24, cW, 14, Component.literal("Suche"));
        search.setMaxLength(40);
        search.setValue(lastQuery);
        search.setHint(Component.literal("Feature suchen..."));
        search.setResponder(s -> {
            lastQuery = s;
            page = 0;
            lastPage = 0;
            rebuildWidgets();
        });
        addRenderableWidget(search);
        setInitialFocus(search);

        shownUpdateLabel = updateLabel();
        addRenderableWidget(VButton.normal(left + totalW - 170, 4, 170, 14, shownUpdateLabel, b -> {
            if (UpdateChecker.isReady()) {
                message = "Update ist geladen: Minecraft neu starten";
            } else if (UpdateChecker.updateAvailable()) {
                UpdateChecker.install();
            } else {
                UpdateChecker.check();
            }
        }));
        if (!UpdateChecker.hasChecked() && !UpdateChecker.isBusy()) {
            UpdateChecker.check();
        }

        // ---- Feature-Liste ----
        List<Feature> list = filtered();
        int perPage = Math.max(4, (height - 124) / 17);
        int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < perPage; i++) {
            int idx = page * perPage + i;
            if (idx >= list.size()) {
                break;
            }
            Feature f = list.get(idx);
            int y = 44 + i * 17;
            String name = f.hasFailed() ? "[FEHLER] " + f.getName() : f.getName();
            addRenderableWidget(VButton.toggle(cLeft, y, cW - 66, 15, name, f.isEnabled() && !f.hasFailed(), b -> {
                f.setEnabled(!f.isEnabled());
                rebuildWidgets();
            }));
            addRenderableWidget(VButton.normal(cLeft + cW - 64, y, 64, 15, "Optionen", b ->
                    Minecraft.getInstance().setScreen(new FeatureSettingsScreen(this, f))));
        }

        // ---- Untere Knopfreihen (ueber die ganze Breite) ----
        int bw = (totalW - 8) / 3;
        int by = height - 62;
        addRenderableWidget(VButton.normal(left, by, bw, 14, "< Seite " + (page + 1) + "/" + pages, b -> {
            page = Math.max(0, page - 1);
            lastPage = page;
            rebuildWidgets();
        }));
        addRenderableWidget(VButton.normal(left + bw + 4, by, bw, 14, "Seite >", b -> {
            page = Math.min(pages - 1, page + 1);
            lastPage = page;
            rebuildWidgets();
        }));
        addRenderableWidget(VButton.normal(left + 2 * (bw + 4), by, bw, 14,
                "Theme: " + Theme.PRESET_NAMES[Theme.get().presetIndex()], b -> {
            Theme.get().cyclePreset();
            rebuildWidgets();
        }));

        int by2 = height - 44;
        addRenderableWidget(VButton.normal(left, by2, bw, 14, "HUD-Editor", b ->
                Minecraft.getInstance().setScreen(new HudEditorScreen())));
        addRenderableWidget(VButton.normal(left + bw + 4, by2, bw, 14, "Texture-Mixer", b ->
                Minecraft.getInstance().setScreen(new MixerScreen())));
        addRenderableWidget(VButton.normal(left + 2 * (bw + 4), by2, bw, 14,
                "Profil: " + VoidVisualsClient.config().getActiveProfile(), b -> {
            String next = VoidVisualsClient.profiles().cycleNext();
            message = next == null ? "Kein weiteres Profil vorhanden" : "Profil geladen: " + next;
            rebuildWidgets();
        }));

        int by3 = height - 26;
        addRenderableWidget(VButton.normal(left, by3, bw, 14, "Neues Profil speichern", b -> {
            String name = "profil" + (VoidVisualsClient.profiles().list().size() + 1);
            VoidVisualsClient.profiles().save(name);
            message = "Gespeichert als " + name;
            rebuildWidgets();
        }));
        addRenderableWidget(VButton.normal(left + bw + 4, by3, bw, 14,
                "Tasten: " + Keys.openConfig.getTranslatedKeyMessage().getString(), b ->
                Minecraft.getInstance().setScreen(new KeybindScreen(this))));
        addRenderableWidget(VButton.normal(left + 2 * (bw + 4), by3, bw, 14, "Zurueck", b -> Minecraft.getInstance().setScreen(new HomeScreen())));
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
        Theme t = Theme.get();
        int totalW = Math.min(520, width - 12);
        int left = width / 2 - totalW / 2;

        // Dunkel-violetter Verlauf, Sidebar-Flaeche und Kopfzeile in Lila.
        g.fillGradient(0, 0, width, height, VButton.mix(0xFF0B0714, t.primary(), 0.10f), 0xFF07050C);
        g.fill(left - 4, 20, left + SIDEBAR_W + 2, 24 + 20 * (Category.values().length + 1) + 2,
                VButton.mix(0xFF0B0714, t.primary(), 0.18f));
        Draw.outline(g, left - 4, 20, SIDEBAR_W + 6, 20 * (Category.values().length + 1) + 6,
                VButton.mix(0xFF0B0714, t.primary(), 0.5f));
        g.fillGradient(0, 0, width, 2, t.primary(), VButton.mix(t.primary(), 0xFFFFFFFF, 0.4f));
        Draw.text(g, "VoidVisuals", left, 6, VButton.mix(t.primary(), 0xFFFFFFFF, 0.55f));

        List<Feature> list = filtered();
        String scope = lastCategory == null ? "Alle Kategorien" : lastCategory.getDisplayName();
        Draw.text(g, scope + ": " + list.size() + " Features" + (message.isEmpty() ? "" : "  |  " + message),
                left, height - 78, t.textMuted());
        String upd = UpdateChecker.status();
        if (!upd.isEmpty()) {
            Draw.text(g, upd, left, height - 90, VButton.mix(t.primary(), 0xFFFFFFFF, 0.5f));
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        VoidVisualsClient.profiles().save(VoidVisualsClient.config().getActiveProfile());
        Minecraft.getInstance().setScreen(null);
    }
}
