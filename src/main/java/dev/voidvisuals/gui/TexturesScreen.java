package dev.voidvisuals.gui;

import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.mixer.MixerScreen;
import dev.voidvisuals.mixer.TextureCategory;
import dev.voidvisuals.mixer.TextureMixer;
import dev.voidvisuals.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Texturen-Ansicht: links Kategorien mit Zaehler, in der Mitte die Vorschau und ein Raster mit allen Packs,
 * die das gewaehlte Asset enthalten. Klick waehlt, "Anwenden" schreibt die Auswahl als Override ins Mix-Pack
 * und laedt die Ressourcen neu.
 */
public final class TexturesScreen extends Screen {
    private static final int N = 32;
    private static final int CARD_H = 98;
    private static final int[] NONE = new int[0];

    private static final Map<TextureCategory, ItemStack> ICONS = new EnumMap<>(TextureCategory.class);

    static {
        ICONS.put(TextureCategory.SWORDS, new ItemStack(Items.DIAMOND_SWORD));
        ICONS.put(TextureCategory.RANGED, new ItemStack(Items.BOW));
        ICONS.put(TextureCategory.ARMOR_ITEMS, new ItemStack(Items.DIAMOND_CHESTPLATE));
        ICONS.put(TextureCategory.ARMOR_WORN, new ItemStack(Items.IRON_HELMET));
        ICONS.put(TextureCategory.FIRE_LIGHT, new ItemStack(Items.TORCH));
        ICONS.put(TextureCategory.ORES, new ItemStack(Items.DIAMOND_ORE));
        ICONS.put(TextureCategory.WOOD_PLANTS, new ItemStack(Items.OAK_LOG));
        ICONS.put(TextureCategory.STONE_EARTH, new ItemStack(Items.STONE));
        ICONS.put(TextureCategory.BLOCKS_OTHER, new ItemStack(Items.CRAFTING_TABLE));
        ICONS.put(TextureCategory.SKY_WEATHER, new ItemStack(Items.CLOCK));
        ICONS.put(TextureCategory.PARTICLES, new ItemStack(Items.FIREWORK_STAR));
        ICONS.put(TextureCategory.MOBS, new ItemStack(Items.ZOMBIE_HEAD));
        ICONS.put(TextureCategory.PLAYER, new ItemStack(Items.PLAYER_HEAD));
        ICONS.put(TextureCategory.CHESTS, new ItemStack(Items.CHEST));
        ICONS.put(TextureCategory.HUD, new ItemStack(Items.ITEM_FRAME));
        ICONS.put(TextureCategory.EFFECTS, new ItemStack(Items.POTION));
        ICONS.put(TextureCategory.GLINT, new ItemStack(Items.ENCHANTED_BOOK));
        ICONS.put(TextureCategory.FONT, new ItemStack(Items.WRITABLE_BOOK));
        ICONS.put(TextureCategory.PAINTINGS, new ItemStack(Items.PAINTING));
        ICONS.put(TextureCategory.TOOLS, new ItemStack(Items.DIAMOND_PICKAXE));
        ICONS.put(TextureCategory.FOOD, new ItemStack(Items.GOLDEN_APPLE));
        ICONS.put(TextureCategory.ITEMS_OTHER, new ItemStack(Items.ENDER_PEARL));
        ICONS.put(TextureCategory.MISC, new ItemStack(Items.AMETHYST_SHARD));
    }

    /** Alle Assets aller Packs: nach Kategorie sortiert und je Asset die Packs, die es enthalten. */
    private record Index(Map<TextureCategory, List<String>> byCat, Map<String, List<String>> packsFor,
                         List<String> packs) {
    }

    // Auswahl bleibt erhalten, wenn man den Bildschirm verlaesst.
    private static TextureCategory selCat;
    private static int assetPos;
    private static final Map<String, String> PENDING = new LinkedHashMap<>();

    private static final Map<String, int[]> THUMBS = new ConcurrentHashMap<>();

    private final TextureMixer mixer = TextureMixer.I;
    private CompletableFuture<Index> indexFuture;
    private Index index;
    private EditBox packSearch;
    private String query = "";
    private String previewPack;
    private int cardRow;
    private int catScroll;
    private final List<int[]> sectionY = new ArrayList<>();
    private final List<String> sectionText = new ArrayList<>();
    private String shownStatus = "";
    private boolean shownBusy;

    public TexturesScreen() {
        super(Component.literal("Texturen"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ Daten

    private CompletableFuture<Index> loadIndex() {
        return CompletableFuture.supplyAsync(() -> {
            List<String> packs = TextureMixer.listPacks();
            Map<String, List<String>> packsFor = new HashMap<>();
            Map<TextureCategory, TreeSet<String>> cats = new EnumMap<>(TextureCategory.class);
            for (String pack : packs) {
                for (String asset : mixer.entries(pack)) {
                    packsFor.computeIfAbsent(asset, k -> new ArrayList<>()).add(pack);
                    cats.computeIfAbsent(TextureCategory.of(asset), k -> new TreeSet<>()).add(asset);
                }
            }
            Map<TextureCategory, List<String>> byCat = new EnumMap<>(TextureCategory.class);
            cats.forEach((k, v) -> byCat.put(k, new ArrayList<>(v)));
            return new Index(byCat, packsFor, packs);
        });
    }

    private String currentAsset() {
        if (index == null || selCat == null) {
            return null;
        }
        List<String> list = index.byCat().get(selCat);
        if (list == null || list.isEmpty()) {
            return null;
        }
        assetPos = Math.floorMod(assetPos, list.size());
        return list.get(assetPos);
    }

    private String effective(String asset) {
        return PENDING.containsKey(asset) ? PENDING.get(asset) : mixer.overrides.get(asset);
    }

    private int changedIn(TextureCategory cat) {
        int n = 0;
        Map<String, String> merged = new HashMap<>(mixer.overrides);
        merged.putAll(PENDING);
        for (Map.Entry<String, String> e : merged.entrySet()) {
            if (!TextureMixer.VANILLA.equals(e.getValue()) && (cat == null || TextureCategory.of(e.getKey()) == cat)) {
                n++;
            }
        }
        return n;
    }

    private int totalAssets() {
        int n = 0;
        if (index != null) {
            for (List<String> l : index.byCat().values()) {
                n += l.size();
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ Vorschaubilder

    private static int[] sample(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        if (h > w && w > 0 && h % w == 0) {
            h = w; // Animationsstreifen: erstes Bild
        }
        int[] out = new int[N * N];
        int nw = w >= h ? N : Math.max(1, N * w / h);
        int nh = h >= w ? N : Math.max(1, N * h / w);
        int ox = (N - nw) / 2;
        int oy = (N - nh) / 2;
        for (int y = 0; y < nh; y++) {
            for (int x = 0; x < nw; x++) {
                int sx = Math.min(w - 1, x * w / nw);
                int sy = Math.min(h - 1, y * h / nh);
                int argb = img.getRGB(sx, sy);
                out[(oy + y) * N + ox + x] = ((argb >>> 24) & 0xFF) < 16 ? 0 : argb;
            }
        }
        return out;
    }

    private static BufferedImage loadVanilla(String asset) {
        try {
            String[] parts = asset.split("/", 3);
            if (parts.length < 3 || !parts[0].equals("assets")) {
                return null;
            }
            Identifier id = Identifier.fromNamespaceAndPath(parts[1], parts[2]);
            var supplier = Minecraft.getInstance().getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES, id);
            if (supplier == null) {
                return null;
            }
            try (InputStream in = supplier.get()) {
                return javax.imageio.ImageIO.read(in);
            }
        } catch (Exception e) {
            return null;
        }
    }

    /** Liefert die Pixel (32x32, 0 = leer) oder null, solange das Bild noch laedt oder fehlt. */
    private static int[] thumb(String pack, String asset) {
        String key = (pack == null ? "@vanilla" : pack) + "|" + asset;
        int[] v = THUMBS.get(key);
        if (v == null) {
            THUMBS.put(key, NONE);
            CompletableFuture.runAsync(() -> {
                BufferedImage img = pack == null ? loadVanilla(asset) : TextureMixer.loadImage(pack, asset);
                THUMBS.put(key, img == null ? new int[]{-1} : sample(img));
            });
            return null;
        }
        return v.length == N * N ? v : null;
    }

    private static void drawThumb(GuiGraphics g, int[] px, int x, int y, int cell) {
        for (int row = 0; row < N; row++) {
            int col = 0;
            while (col < N) {
                int c = px[row * N + col];
                if (c == 0) {
                    col++;
                    continue;
                }
                int end = col + 1;
                while (end < N && px[row * N + end] == c) {
                    end++;
                }
                g.fill(x + col * cell, y + row * cell, x + end * cell, y + (row + 1) * cell, c | 0xFF000000);
                col = end;
            }
        }
    }

    // ------------------------------------------------------------------ Widgets

    private final class PackCard extends Button {
        private final String pack; // null = Original von Minecraft
        private final String asset;

        PackCard(int x, int y, int w, int h, String pack, String asset, OnPress onPress) {
            super(x, y, w, h, Component.literal(pack == null ? "Vanilla" : pack), onPress, DEFAULT_NARRATION);
            this.pack = pack;
            this.asset = asset;
        }

        @Override
        protected void renderContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
            Theme t = Theme.get();
            int x = getX();
            int y = getY();
            int w = getWidth();
            int h = getHeight();
            boolean hover = isHoveredOrFocused();
            boolean preview = java.util.Objects.equals(pack, shownPack(asset));
            int dark = VButton.mix(0xFF120A1E, t.primary(), 0.10f);
            g.fillGradient(x, y, x + w, y + h, VButton.mix(dark, t.primary(), hover ? 0.22f : 0.12f),
                    VButton.mix(dark, t.primary(), hover ? 0.12f : 0.05f));
            Draw.outline(g, x, y, w, h, preview ? VButton.mix(t.primary(), 0xFFFFFFFF, 0.6f)
                    : VButton.mix(dark, t.primary(), hover ? 0.8f : 0.35f));

            int[] px = thumb(pack, asset);
            int cell = Math.max(1, Math.min((w - 8) / N, 2));
            int size = cell * N;
            int tx = x + (w - size) / 2;
            int ty = y + 6;
            if (px != null) {
                drawThumb(g, px, tx, ty, cell);
            } else {
                String s = THUMBS.containsKey((pack == null ? "@vanilla" : pack) + "|" + asset) ? "laedt..." : "";
                Draw.text(g, s, x + (w - Draw.width(s)) / 2, ty + size / 2 - 4, t.textMuted());
            }

            String name = pack == null ? "Vanilla" : stripZip(pack);
            Draw.text(g, clip(name, w - 10), x + 5, y + h - 28, t.text());

            String committed = mixer.overrides.get(asset);
            boolean isCommitted = pack == null
                    ? committed == null || TextureMixer.VANILLA.equals(committed)
                    : pack.equals(committed);
            String pend = PENDING.get(asset);
            boolean isPending = pend != null && (pack == null ? TextureMixer.VANILLA.equals(pend) : pack.equals(pend));
            String status;
            int color = t.textMuted();
            if (isPending && !isCommitted) {
                status = "Gewaehlt, nicht angewendet";
                color = 0xFFFFCC66;
            } else if (isCommitted && (pend == null || isPending)) {
                status = "Aktiv";
                color = VButton.mix(t.primary(), 0xFFFFFFFF, 0.6f);
            } else {
                status = "Klicken zum Waehlen";
            }
            Draw.text(g, clip(status, w - 10), x + 5, y + h - 16, color);
        }
    }

    private String clip(String s, int maxW) {
        if (Draw.width(s) <= maxW) {
            return s;
        }
        String r = s;
        while (r.length() > 1 && Draw.width(r + "...") > maxW) {
            r = r.substring(0, r.length() - 1);
        }
        return r + "...";
    }

    private static String stripZip(String name) {
        return name.toLowerCase(Locale.ROOT).endsWith(".zip") ? name.substring(0, name.length() - 4) : name;
    }

    private int leftW() {
        return Math.min(196, width / 4 + 20);
    }

    @Override
    protected void init() {
        if (indexFuture == null) {
            indexFuture = loadIndex();
        }
        if (index == null && indexFuture.isDone()) {
            index = indexFuture.join();
            if (selCat == null || !index.byCat().containsKey(selCat)) {
                selCat = index.byCat().keySet().stream().findFirst().orElse(null);
                assetPos = 0;
            }
        }
        sectionY.clear();
        sectionText.clear();

        int lw = leftW();
        int cx0 = 8 + lw + 8;
        int right = width - 8;

        // ---- Reiter ----
        int tabW = 80;
        int tx = width / 2 - tabW * 3 / 2;
        addRenderableWidget(VButton.tab(tx, 6, tabW, 16, "START", false, b ->
                Minecraft.getInstance().setScreen(new HomeScreen())));
        addRenderableWidget(VButton.tab(tx + tabW, 6, tabW, 16, "TEXTUREN", true, b -> { }));
        addRenderableWidget(VButton.tab(tx + 2 * tabW, 6, tabW, 16, "EXTRAS", false, b ->
                Minecraft.getInstance().setScreen(new ConfigScreen())));

        // ---- Linke Kategorieliste ----
        int listTop = 30 + 46;
        int listBottom = height - 30;
        if (index != null) {
            int y = listTop - catScroll;
            String lastSection = "";
            for (TextureCategory c : TextureCategory.values()) {
                List<String> assets = index.byCat().get(c);
                if (assets == null || assets.isEmpty()) {
                    continue;
                }
                if (!c.section().equals(lastSection)) {
                    lastSection = c.section();
                    if (y >= listTop - 2 && y + 10 <= listBottom) {
                        sectionY.add(new int[]{y});
                        sectionText.add(c.section());
                    }
                    y += 12;
                }
                if (y >= listTop && y + 18 <= listBottom) {
                    final TextureCategory cat = c;
                    int changed = changedIn(c);
                    addRenderableWidget(VButton.card(12, y, lw - 12, 18, c.label(),
                            changed + "/" + assets.size(), c == selCat, b -> {
                                selCat = cat;
                                assetPos = 0;
                                previewPack = null;
                                cardRow = 0;
                                rebuildWidgets();
                            }));
                    ItemStack icon = ICONS.get(c);
                    int iy = y + 1;
                    spots.add(new int[]{16, iy});
                    spotStacks.add(icon);
                }
                y += 20;
            }
            contentHeight = y + catScroll - listTop;
        }

        // ---- Kopfzeile Mitte ----
        String asset = currentAsset();
        addRenderableWidget(VButton.normal(cx0, 32, 16, 16, "<", b -> stepAsset(-1)));
        addRenderableWidget(VButton.normal(cx0 + 18, 32, 16, 16, ">", b -> stepAsset(1)));

        int sw = Math.min(130, (right - cx0) / 3);
        packSearch = new EditBox(font, right - sw, 32, sw, 14, Component.literal("Packs suchen"));
        packSearch.setMaxLength(30);
        packSearch.setValue(query);
        packSearch.setHint(Component.literal("Packs suchen..."));
        packSearch.setResponder(s -> {
            query = s;
            cardRow = 0;
            rebuildWidgets();
        });
        addRenderableWidget(packSearch);
        addRenderableWidget(VButton.normal(right - 130, 50, 62, 15, "Verwerfen", b -> {
            PENDING.clear();
            previewPack = null;
            rebuildWidgets();
        }));
        addRenderableWidget(VButton.normal(right - 64, 50, 64, 15, "Zurueck", b ->
                Minecraft.getInstance().setScreen(new HomeScreen())));

        // ---- Vorschaufeld und Raster ----
        int gridTop = 72;
        int gridBottom = height - 30;
        int pw = Math.min(150, (right - cx0) / 4);
        int gx = cx0 + pw + 6;
        int gw = right - gx - 10;
        int cols = Math.max(1, Math.min(5, gw / 100));
        int cardW = (gw - (cols - 1) * 4) / cols;
        int rowsVisible = Math.max(1, (gridBottom - gridTop + 4) / (CARD_H + 4));
        if (asset != null) {
            List<String> cards = new ArrayList<>();
            cards.add(null);
            for (String p : index.packsFor().getOrDefault(asset, List.of())) {
                if (query.isBlank() || p.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT).trim())) {
                    cards.add(p);
                }
            }
            visibleCards = cards.size() - 1;
            int totalRows = (cards.size() + cols - 1) / cols;
            cardRow = Math.max(0, Math.min(cardRow, Math.max(0, totalRows - rowsVisible)));
            for (int r = 0; r < rowsVisible; r++) {
                for (int c = 0; c < cols; c++) {
                    int i = (cardRow + r) * cols + c;
                    if (i >= cards.size()) {
                        break;
                    }
                    final String pack = cards.get(i);
                    addRenderableWidget(new PackCard(gx + c * (cardW + 4), gridTop + r * (CARD_H + 4), cardW, CARD_H,
                            pack, asset, b -> {
                        previewPack = pack;
                        PENDING.put(asset, pack == null ? TextureMixer.VANILLA : pack);
                        rebuildWidgets();
                    }));
                }
            }
            gridMaxRow = Math.max(0, totalRows - rowsVisible);
        }

        // ---- Unten ----
        int by = height - 22;
        addRenderableWidget(VButton.normal(8, by, lw, 15, "Ebenen (erweitert)", b ->
                Minecraft.getInstance().setScreen(new MixerScreen())));
        Button apply = VButton.normal(right - 190, by, 120, 15,
                mixer.isBusy() ? "Wird angewendet..." : "Anwenden (" + PENDING.size() + ")", b -> applyPending());
        apply.active = !mixer.isBusy() && !PENDING.isEmpty();
        addRenderableWidget(apply);
        addRenderableWidget(VButton.normal(right - 66, by, 66, 15, "Schliessen", b -> onClose()));
    }

    private final List<int[]> spots = new ArrayList<>();
    private final List<ItemStack> spotStacks = new ArrayList<>();
    private int contentHeight;
    private int visibleCards;
    private int gridMaxRow;

    private void stepAsset(int d) {
        assetPos += d;
        previewPack = null;
        cardRow = 0;
        rebuildWidgets();
    }

    private void applyPending() {
        if (mixer.isBusy() || PENDING.isEmpty()) {
            return;
        }
        mixer.snapshot();
        for (Map.Entry<String, String> e : PENDING.entrySet()) {
            mixer.overrides.put(e.getKey(), e.getValue());
        }
        PENDING.clear();
        previewPack = null;
        mixer.applyAsync();
        rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        spots.clear();
        spotStacks.clear();
        super.rebuildWidgets();
    }

    @Override
    public void tick() {
        if (index == null && indexFuture != null && indexFuture.isDone()) {
            rebuildWidgets();
            return;
        }
        String st = mixer.getStatus();
        if (!st.equals(shownStatus) || mixer.isBusy() != shownBusy) {
            shownStatus = st;
            shownBusy = mixer.isBusy();
            rebuildWidgets();
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int dir = sy > 0 ? -1 : 1;
        if (mx < 8 + leftW()) {
            int max = Math.max(0, contentHeight - (height - 30 - 76));
            catScroll = Math.max(0, Math.min(max, catScroll + dir * 20));
        } else {
            cardRow = Math.max(0, Math.min(gridMaxRow, cardRow + dir));
        }
        rebuildWidgets();
        return true;
    }

    // ------------------------------------------------------------------ Zeichnen

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme t = Theme.get();
        int accent = VButton.mix(t.primary(), 0xFFFFFFFF, 0.55f);
        int panel = VButton.mix(0xFF0B0714, t.primary(), 0.16f);
        int panelLine = VButton.mix(0xFF0B0714, t.primary(), 0.5f);
        g.fillGradient(0, 0, width, height, VButton.mix(0xFF1A1030, t.primary(), 0.22f), 0xFF07050C);
        g.fillGradient(0, 0, width, 2, t.primary(), accent);

        // Pille oben links
        String pill = changedIn(null) + " geaendert";
        int pillW = Draw.width(pill) + 18;
        g.fill(8, 6, 8 + pillW, 22, panel);
        Draw.outline(g, 8, 6, pillW, 16, panelLine);
        g.fill(13, 12, 17, 16, accent);
        Draw.text(g, pill, 22, 10, t.text());

        // Linkes Feld
        int lw = leftW();
        g.fill(8, 30, 8 + lw, height - 26, panel);
        Draw.outline(g, 8, 30, lw, height - 56, panelLine);
        Draw.text(g, "Dein Setup", 14, 36, accent);
        int total = Math.max(1, totalAssets());
        int changed = changedIn(null);
        Draw.text(g, changed + " / " + total + " geaendert", 14, 48, t.textMuted());
        g.fill(14, 62, 8 + lw - 6, 64, VButton.mix(0xFF0B0714, t.primary(), 0.3f));
        int fill = (int) ((lw - 20) * Math.min(1f, changed / (float) total));
        g.fill(14, 62, 14 + Math.max(changed > 0 ? 2 : 0, fill), 64, accent);
        for (int i = 0; i < sectionY.size(); i++) {
            Draw.text(g, sectionText.get(i), 14, sectionY.get(i)[0] + 1, VButton.mix(t.primary(), 0xFFFFFFFF, 0.3f));
        }
        if (index == null) {
            Draw.text(g, "Lade Packs...", 14, 84, t.textMuted());
        }

        // Kopfzeile
        String asset = currentAsset();
        int cx0 = 8 + lw + 8;
        int right = width - 8;
        if (asset != null) {
            ItemStack icon = ICONS.get(selCat);
            g.renderItem(icon, cx0 + 38, 31);
            Draw.text(g, TextureCategory.displayName(asset), cx0 + 58, 33, t.text());
            List<String> list = index.byCat().get(selCat);
            Draw.text(g, "Stil waehlen  -  " + (assetPos + 1) + "/" + list.size() + "  -  " + selCat.label(),
                    cx0 + 58, 45, t.textMuted());
        } else if (index != null) {
            Draw.text(g, "Keine Texturen gefunden", cx0, 36, t.textMuted());
            Draw.text(g, "Lege Resource Packs (.zip oder Ordner) in den Ordner 'resourcepacks'.", cx0, 48, t.textMuted());
        }

        // Vorschaufeld
        int pw = Math.min(150, (right - cx0) / 4);
        int py = 72;
        int ph = height - 30 - py;
        g.fill(cx0, py, cx0 + pw, py + ph, panel);
        Draw.outline(g, cx0, py, pw, ph, panelLine);
        Draw.text(g, "Vorschau", cx0 + (pw - Draw.width("Vorschau")) / 2, py + 5, accent);
        if (asset != null) {
            String pk = shownPack(asset);
            int[] px = thumb(pk, asset);
            int cell = Math.max(1, (pw - 16) / N);
            int size = cell * N;
            if (px != null) {
                drawThumb(g, px, cx0 + (pw - size) / 2, py + 24, cell);
            }
            Draw.text(g, clip(pk == null ? "Vanilla" : stripZip(pk), pw - 10), cx0 + 5, py + ph - 26, t.text());
            String hint = PENDING.containsKey(asset) ? "Anwenden zum Nutzen" : "Aktuell in Benutzung";
            Draw.text(g, clip(hint, pw - 10), cx0 + 5, py + ph - 14, t.textMuted());
        }

        super.render(g, mouseX, mouseY, delta);

        // Symbole der Kategorien
        for (int i = 0; i < spots.size(); i++) {
            g.renderItem(spotStacks.get(i), spots.get(i)[0], spots.get(i)[1]);
        }

        // Fusszeile
        String st = mixer.getStatus();
        String foot = index == null ? "" : index.packs().size() + " Packs  -  " + visibleCards + " mit diesem Asset";
        Draw.text(g, foot, right - Draw.width(foot) - 2, height - 36, t.textMuted());
        if (!st.isEmpty()) {
            Draw.text(g, clip(st, width / 2), 8 + lw + 8, height - 36, accent);
        }
    }

    /** Pack, der fuer das Asset gerade gezeigt wird: Auswahl, sonst Override; null = Vanilla/Mix. */
    private String shownPack(String asset) {
        if (PENDING.containsKey(asset)) {
            String v = PENDING.get(asset);
            return TextureMixer.VANILLA.equals(v) ? null : v;
        }
        return currentPack(asset);
    }

    /** Pack, der aktuell fuer das Asset gilt (Override), sonst null = Vanilla/Mix. */
    private String currentPack(String asset) {
        String o = mixer.overrides.get(asset);
        return o == null || TextureMixer.VANILLA.equals(o) ? null : o;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(new HomeScreen());
    }
}
