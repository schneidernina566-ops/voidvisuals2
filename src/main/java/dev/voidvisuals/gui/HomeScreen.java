package dev.voidvisuals.gui;

import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.hud.HudEditorScreen;
import dev.voidvisuals.mixer.MixerScreen;
import dev.voidvisuals.mixer.TextureMixer;
import dev.voidvisuals.theme.Theme;
import dev.voidvisuals.update.UpdateChecker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/**
 * Startseite: Spielervorschau links, Titel mit Hauptknoepfen in der Mitte, Kartenliste rechts,
 * Reiter oben, Suche oben rechts und Schneefall im Hintergrund.
 */
public final class HomeScreen extends VScreen {
    private static final ItemStack[] ICONS = {
            new ItemStack(Items.NETHER_STAR), new ItemStack(Items.PAINTING), new ItemStack(Items.COMPARATOR),
            new ItemStack(Items.ELYTRA), new ItemStack(Items.AMETHYST_SHARD), new ItemStack(Items.BOOK), new ItemStack(Items.KNOWLEDGE_BOOK)
    };

    private EditBox search;
    private boolean showHelp;
    private String shownUpdateLabel = "";

    public HomeScreen() {
        super(Component.literal("VoidVisuals"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static int enabledCount() {
        int n = 0;
        for (Feature f : VoidVisualsClient.registry().all()) {
            if (f.isEnabled() && !f.hasFailed()) {
                n++;
            }
        }
        return n;
    }

    private static String version() {
        return UpdateChecker.currentVersion();
    }

    @Override
    protected void init() {
        int cx = width / 2;

        // ---- Seitenleiste oben (die Startseite ist keine der fuenf Seiten) ----
        addTabBar(null);

        // ---- Suche oben rechts (Enter oeffnet die Feature-Liste mit dem Suchtext) ----
        int sw = Math.min(170, width / 4);
        search = new EditBox(font, width - sw - 8, TAB_BAR_H + 4, sw, 14, Component.literal("Suche"));
        search.setMaxLength(40);
        search.setHint(Component.literal("Alles suchen... (Enter)"));
        addRenderableWidget(search);

        // ---- Hauptknoepfe in der Mitte ----
        int bw = Math.min(200, width / 3);
        int by = height / 2 - 20;
        addRenderableWidget(VButton.primary(cx - bw / 2, by, bw, 22, "Weiter", b -> onClose()).intro(2));
        addRenderableWidget(VButton.normal(cx - bw / 2, by + 28, bw, 22, "Texturen", b ->
                Minecraft.getInstance().setScreen(new TexturesScreen())).intro(3));
        addRenderableWidget(VButton.normal(cx - bw / 2, by + 56, bw, 22, "HUD-Editor", b ->
                Minecraft.getInstance().setScreen(new HudEditorScreen())).intro(4));

        // ---- Kartenliste rechts ----
        int cw = Math.min(180, width / 4 + 20);
        int cl = width - cw - 14;
        int cy = height / 2 - ICONS.length * 29 / 2;
        int ch = 26;
        Theme t = Theme.get();
        String[][] cards = {
                {"Features", enabledCount() + " an"},
                {"Texturen", TextureMixer.I.layers.size() + " Ebenen"},
                {"Tasten", "Belegung"},
                {"Cosmetics", dev.voidvisuals.cosmetics.CosmeticsFeature.instance != null
                        && dev.voidvisuals.cosmetics.CosmeticsFeature.instance.isEnabled() ? "an" : "aus"},
                {"Look", Theme.PRESET_NAMES[t.presetIndex()]},
                {"Update", UpdateChecker.updateAvailable() ? "NEU " + UpdateChecker.latestVersion() : version()},
                {"Hilfe", "So geht's"},
        };
        for (int i = 0; i < cards.length; i++) {
            final int idx = i;
            addRenderableWidget(VButton.card(cl, cy + i * (ch + 3), cw, ch, cards[i][0], cards[i][1], b -> onCard(idx)).intro(5 + i));
        }

        shownUpdateLabel = UpdateChecker.status();
        if (!UpdateChecker.hasChecked() && !UpdateChecker.isBusy()) {
            UpdateChecker.check();
        }

        // ---- Unten: Schliessen ----
        addRenderableWidget(VButton.normal(width - 78, height - 22, 70, 15, "Schliessen", b -> onClose()));
    }

    private void onCard(int idx) {
        Minecraft mc = Minecraft.getInstance();
        switch (idx) {
            case 0 -> mc.setScreen(new ConfigScreen());
            case 1 -> mc.setScreen(new TexturesScreen());
            case 2 -> mc.setScreen(new KeybindScreen(this));
            case 3 -> mc.setScreen(new CosmeticsScreen());
            case 4 -> {
                Theme.get().cyclePreset();
                rebuildWidgets();
            }
            case 5 -> {
                if (UpdateChecker.isReady()) {
                    showHelp = false;
                } else if (UpdateChecker.updateAvailable()) {
                    UpdateChecker.install();
                } else {
                    UpdateChecker.check();
                }
            }
            default -> showHelp = !showHelp;
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (search != null && search.isFocused()
                && (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)) {
            Minecraft.getInstance().setScreen(ConfigScreen.withQuery(search.getValue()));
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void tick() {
        // Karten-Untertitel aktuell halten, wenn sich der Update-Zustand im Hintergrund aendert.
        if (!UpdateChecker.status().equals(shownUpdateLabel)) {
            rebuildWidgets();
        }
    }

    /** Schneefall ohne Zustand: Position folgt rein aus Zeit und Index. */
    private void snow(GuiGraphics g) {
        float time = Draw.seconds();
        for (int i = 0; i < 70; i++) {
            float seedX = (i * 7919 % 1000) / 1000f;
            float seedY = (i * 104729 % 1000) / 1000f;
            float speed = 14f + (i % 5) * 7f;
            float x = (seedX * width + (float) Math.sin(time * 0.6f + i) * 14f) % width;
            float y = (seedY * height + time * speed) % height;
            if (x < 0) {
                x += width;
            }
            int size = i % 4 == 0 ? 2 : 1;
            int alpha = 70 + (i % 6) * 22;
            g.fill((int) x, (int) y, (int) x + size, (int) y + size, (alpha << 24) | 0xFFFFFF);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme t = Theme.get();
        drawBackdrop(g);
        beginPop(g);

        // Pille oben links: aktive Module
        String pill = enabledCount() + " Module aktiv";
        int pw = Draw.width(pill) + 18;
        g.fill(8, 8, 8 + pw, 24, VButton.mix(0xFF120A1E, t.primary(), 0.25f));
        Draw.outline(g, 8, 8, pw, 16, VButton.mix(0xFF120A1E, t.primary(), 0.6f));
        g.fill(13, 14, 17, 18, VButton.mix(t.primary(), 0xFFFFFFFF, 0.5f));
        Draw.text(g, pill, 22, 12, t.text());

        // Titel in der Mitte
        int cx = width / 2;
        String title = "VoidVisuals";
        float scale = 2f;
        int titleY = height / 2 - 52;
        g.pose().pushMatrix();
        g.pose().translate(cx - Draw.width(title) * scale / 2f, titleY);
        g.pose().scale(scale, scale);
        shimmer(g, title);
        g.pose().popMatrix();
        String sub = "Visuals, HUD und Texturen mischen";
        Draw.text(g, sub, cx - Draw.width(sub) / 2, titleY + 22, t.textMuted());

        // Spielervorschau links
        Minecraft mc = Minecraft.getInstance();
        int pvW = Math.min(150, width / 4);
        if (mc.player != null) {
            int px = Math.max(10, width / 8 - pvW / 2);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, px, height / 2 - 90, px + pvW, height / 2 + 90,
                    Math.max(40, height / 6), 0.0625f, mouseX, mouseY, mc.player);
            String name = mc.player.getName().getString();
            Draw.text(g, name, px + pvW / 2 - Draw.width(name) / 2, height / 2 + 96, t.text());
        } else {
            String hint = "Spielervorschau erscheint in einer Welt";
            Draw.text(g, hint, 14, height / 2, t.textMuted());
        }

        super.render(g, mouseX, mouseY, delta);

        // Symbole auf den Karten (nach den Knoepfen zeichnen)
        int cw = Math.min(180, width / 4 + 20);
        int cl = width - cw - 14;
        int cy = height / 2 - ICONS.length * 29 / 2;
        if (openT() > 0.92f) {
            for (int i = 0; i < ICONS.length; i++) {
                g.renderItem(ICONS[i], cl + 6, cy + i * 29 + 5);
            }
        }

        if (showHelp) {
            String[] help = {
                    "Rechts-Shift: dieses Menue (Taste unter 'Tasten' aenderbar)",
                    "M: Texture-Mixer   C: Zoom   EXTRAS: alle Features",
                    "Update: Knopf rechts, dann Minecraft neu starten",
            };
            int by = height / 2 + 66;
            for (int i = 0; i < help.length; i++) {
                Draw.text(g, help[i], cx - Draw.width(help[i]) / 2, by + i * 11, t.textMuted());
            }
        }

        // Fusszeile
        String upd = UpdateChecker.status();
        Draw.text(g, "v" + version() + (upd.isEmpty() ? "" : "  |  " + upd), 10, height - 14, t.textMuted());
        endPop(g);
        finishFrame(g);
    }

    /** Titel: jeder Buchstabe blendet gestaffelt ein, danach wandert ein heller Schimmer ueber das Wort. */
    private static void shimmer(GuiGraphics g, String title) {
        float time = Draw.seconds();
        int x = 0;
        for (int i = 0; i < title.length(); i++) {
            String ch = String.valueOf(title.charAt(i));
            float in = Ui.outCubic(Ui.progress(Ui.openStart, 120 + i * 40, 320));
            float wave = Ui.animated() ? 0.5f + 0.5f * (float) Math.sin(time * 2.2f - i * 0.55f) : 0.5f;
            int col = Ui.mix(Ui.accent(), 0xFFFFFFFF, 0.35f + 0.5f * wave);
            Draw.text(g, ch, x, (int) ((1f - in) * 6f), Ui.fade(col, in));
            x += Draw.width(ch);
        }
    }

    @Override
    public void onClose() {
        VoidVisualsClient.profiles().save(VoidVisualsClient.config().getActiveProfile());
        Minecraft.getInstance().setScreen(null);
    }
}
