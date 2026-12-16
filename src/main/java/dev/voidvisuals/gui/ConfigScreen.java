package dev.voidvisuals.gui;

import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.update.UpdateChecker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Seite "Module": links Kategorien mit Zaehler, rechts Suche und die Liste der Module mit Schalter. */
public final class ConfigScreen extends VScreen {
    private static final int SIDEBAR_W = 124;
    private static final int GAP = 8;
    private static final int ROW_H = 16;
    private static final int ROW_STEP = 18;

    private static String lastQuery = "";
    private static int lastPage;
    /** Gewaehlte Kategorie, null = alle. */
    private static Category lastCategory;

    private EditBox search;
    private int page;
    private String shownUpdateLabel = "";
    private List<Feature> shown = List.of();
    private int listTop;
    private int listLeft;
    private int listW;

    /** Oeffnet die Seite mit vorgegebenem Suchtext (alle Kategorien). */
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

    private List<Feature> filtered() {
        String q = lastQuery.toLowerCase(Locale.ROOT).trim();
        List<Feature> list = new ArrayList<>();
        for (Feature f : VoidVisualsClient.registry().all()) {
            if (lastCategory != null && f.getCategory() != lastCategory) {
                continue;
            }
            if (q.isEmpty() || f.getName().toLowerCase(Locale.ROOT).contains(q)
                    || f.getCategory().getDisplayName().toLowerCase(Locale.ROOT).contains(q)
                    || f.getDescription().toLowerCase(Locale.ROOT).contains(q)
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
        addTabBar(Page.MODULES);
        int totalW = Math.min(580, width - 16);
        int left = width / 2 - totalW / 2;
        listLeft = left + SIDEBAR_W + GAP;
        listW = totalW - SIDEBAR_W - GAP;
        int top = TAB_BAR_H + 10;

        // ---- Kategorien links ----
        int ty = top;
        addRenderableWidget(VButton.tab(left, ty, SIDEBAR_W, 18,
                "Alle (" + countIn(null) + ")", lastCategory == null, b -> selectCategory(null)).intro(5));
        ty += 20;
        int idx = 6;
        for (Category c : Category.values()) {
            final Category cat = c;
            addRenderableWidget(VButton.tab(left, ty, SIDEBAR_W, 18,
                    c.getDisplayName() + " (" + countIn(c) + ")", lastCategory == c, b -> selectCategory(cat)).intro(idx++));
            ty += 20;
        }

        // ---- Suche und Update ----
        int updW = 150;
        search = new EditBox(font, listLeft, top, listW - updW - 4, 16, Component.literal("Suche"));
        search.setMaxLength(40);
        search.setValue(lastQuery);
        search.setHint(Component.literal("Modul suchen..."));
        search.setResponder(s -> {
            lastQuery = s;
            page = 0;
            lastPage = 0;
            rebuildWidgets();
        });
        addRenderableWidget(search);
        setInitialFocus(search);

        shownUpdateLabel = updateLabel();
        addRenderableWidget(VButton.normal(listLeft + listW - updW, top, updW, 16, shownUpdateLabel, b -> {
            if (UpdateChecker.isReady()) {
                Ui.toast("Update ist geladen. Starte Minecraft neu.", Ui.OK);
            } else if (UpdateChecker.updateAvailable()) {
                UpdateChecker.install();
                Ui.toast("Update wird geladen...");
            } else {
                UpdateChecker.check();
                Ui.toast("Suche nach Updates...");
            }
        }));
        if (!UpdateChecker.hasChecked() && !UpdateChecker.isBusy()) {
            UpdateChecker.check();
        }

        // ---- Modulliste ----
        listTop = top + 24;
        shown = filtered();
        int perPage = Math.max(4, (height - listTop - 40) / ROW_STEP);
        int pages = Math.max(1, (shown.size() + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < perPage; i++) {
            int fi = page * perPage + i;
            if (fi >= shown.size()) {
                break;
            }
            Feature f = shown.get(fi);
            int y = listTop + i * ROW_STEP;
            String name = f.hasFailed() ? "Fehler: " + f.getName() : f.getName();
            addRenderableWidget(VButton.toggle(listLeft, y, listW - 108, ROW_H, name, f.isEnabled() && !f.hasFailed(), b -> {
                f.setEnabled(!f.isEnabled());
                Ui.toast(f.getName() + (f.isEnabled() ? " eingeschaltet" : " ausgeschaltet"), f.isEnabled() ? Ui.OK : Ui.MUTED);
                rebuildWidgets();
            }).intro(i + 8));
            if (dev.voidvisuals.fx.PreviewRunner.canPreview(f)) {
                addRenderableWidget(VButton.normal(listLeft + listW - 104, y, 32, ROW_H, "Test", b ->
                        dev.voidvisuals.fx.PreviewRunner.start(f, this)).intro(i + 8));
            }
            addRenderableWidget(VButton.normal(listLeft + listW - 70, y, 70, ROW_H, "Optionen", b ->
                    Minecraft.getInstance().setScreen(new FeatureSettingsScreen(this, f))).intro(i + 8));
        }

        // ---- Unten: Blaettern und Zurueck ----
        int by = height - 24;
        addRenderableWidget(VButton.normal(left, by, SIDEBAR_W, 16, "Zur Startseite", b ->
                Minecraft.getInstance().setScreen(new HomeScreen())));
        int pw = 90;
        addRenderableWidget(VButton.normal(listLeft + listW - 2 * pw - 4, by, pw, 16, "Vorherige", b -> {
            page = Math.max(0, page - 1);
            lastPage = page;
            rebuildWidgets();
        }));
        addRenderableWidget(VButton.normal(listLeft + listW - pw, by, pw, 16, "Nächste", b -> {
            page = Math.min(pages - 1, page + 1);
            lastPage = page;
            rebuildWidgets();
        }));
        lastPageCount = pages;
    }

    private int lastPageCount = 1;

    private static String updateLabel() {
        if (UpdateChecker.isBusy()) {
            return "Update: bitte warten...";
        }
        if (UpdateChecker.isReady()) {
            return "Update geladen: neu starten";
        }
        if (UpdateChecker.updateAvailable()) {
            return "Update " + UpdateChecker.latestVersion() + " installieren";
        }
        return "Nach Update suchen (" + UpdateChecker.currentVersion() + ")";
    }

    @Override
    public void tick() {
        if (!updateLabel().equals(shownUpdateLabel)) {
            rebuildWidgets();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        drawBackdrop(g);
        beginPop(g);
        int totalW = Math.min(580, width - 16);
        int left = width / 2 - totalW / 2;
        int top = TAB_BAR_H + 10;

        Ui.card(g, left - 6, top - 6, SIDEBAR_W + 12, 20 * (Category.values().length + 1) + 10);
        Ui.card(g, listLeft - 6, listTop - 6, listW + 12, height - listTop - 30);

        // Beschreibung des Moduls unter dem Mauszeiger, sonst Zaehler.
        String status = shown.size() + " Module" + (lastCategory == null ? "" : " in " + lastCategory.getDisplayName());
        int perPage = Math.max(4, (height - listTop - 40) / ROW_STEP);
        if (mouseX >= listLeft && mouseX < listLeft + listW - 74 && mouseY >= listTop) {
            int row = (mouseY - listTop) / ROW_STEP;
            int fi = page * perPage + row;
            if (row < perPage && fi < shown.size() && mouseY < listTop + row * ROW_STEP + ROW_H) {
                status = shown.get(fi).getDescription();
            }
        }
        Draw.text(g, clipText(status, listW - 110), listLeft + 2, height - 20, Ui.MUTED);
        String pageText = (page + 1) + "/" + lastPageCount;
        Draw.text(g, pageText, listLeft + listW - 190 - Draw.width(pageText), height - 20, Ui.MUTED);

        if (shown.isEmpty()) {
            String a = "Nichts gefunden.";
            String b = "Probiere einen anderen Suchbegriff oder wähle \"Alle\".";
            Draw.text(g, a, listLeft + listW / 2 - Draw.width(a) / 2, listTop + 40, Ui.TEXT);
            Draw.text(g, b, listLeft + listW / 2 - Draw.width(b) / 2, listTop + 54, Ui.MUTED);
        }
        super.render(g, mouseX, mouseY, delta);
        endPop(g);
        finishFrame(g);
    }

    private static String clipText(String s, int maxW) {
        while (s.length() > 1 && Draw.width(s) > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    @Override
    public void onClose() {
        VoidVisualsClient.profiles().save(VoidVisualsClient.config().getActiveProfile());
        Minecraft.getInstance().setScreen(null);
    }
}
