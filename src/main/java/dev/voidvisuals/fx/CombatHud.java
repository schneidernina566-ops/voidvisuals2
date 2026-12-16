package dev.voidvisuals.fx;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.feature.FloatSetting;
import dev.voidvisuals.hud.HudWidget;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Kampf-HUDs und Warnungen: PvP-HUD, Totem-Warnung, Ruestungs-Alarm, Totem-Pop-Zaehler,
 * Gegner-HUD und Kill-Tracker. Alles zeigt nur Dinge, die du ohnehin siehst oder besitzt.
 */
public final class CombatHud {
    private CombatHud() {
    }

    // ------------------------------------------------------------------ Hilfen
    /** Farbe fuer einen Vorrat: 0 rot, 1 gelb, sonst weiss. */
    public static int colorFor(int count) {
        if (count <= 0) {
            return 0xFFFF4545;
        }
        return count == 1 ? 0xFFFFD740 : 0xFFFFFFFF;
    }

    static int count(LocalPlayer p, Item... items) {
        int n = 0;
        var inv = p.getInventory();
        for (int slot = 0; slot < inv.getContainerSize(); slot++) {
            ItemStack st = inv.getItem(slot);
            for (Item it : items) {
                if (st.is(it)) {
                    n += st.getCount();
                    break;
                }
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ PvP-HUD
    public static final class PvpHud extends HudWidget {
        private static final Item[][] GROUPS = {
                {Items.TOTEM_OF_UNDYING}, {Items.END_CRYSTAL},
                {Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE}, {Items.ENDER_PEARL}};
        private final ItemStack[] icons = new ItemStack[GROUPS.length];
        private final ChoiceSetting layout = add(new ChoiceSetting("Anordnung", 0, "Senkrecht", "Waagerecht"));

        public PvpHud() {
            super("pvp_hud", "PvP-HUD", "Totems, Kristalle, Goldäpfel und Perlen. Gelb bei 1, rot bei 0",
                    Category.HUD, 0.9f, 0.5f);
            for (int i = 0; i < GROUPS.length; i++) {
                icons[i] = new ItemStack(GROUPS[i][0]);
            }
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            boolean vertical = layout.get() == 0;
            w = vertical ? 40 : GROUPS.length * 38 + 4;
            h = vertical ? GROUPS.length * 18 + 4 : 24;
            Draw.panel(g, x, y, w, h);
            for (int i = 0; i < GROUPS.length; i++) {
                int n = count(p, GROUPS[i]);
                int ix = vertical ? x + 4 : x + 4 + i * 38;
                int iy = vertical ? y + 2 + i * 18 : y + 4;
                g.renderItem(icons[i], ix, iy);
                Draw.text(g, String.valueOf(n), ix + 20, iy + 4, colorFor(n));
            }
        }
    }

    // ------------------------------------------------------------------ Totem-Warnung
    public static final class TotemWarning extends Feature {
        private final ChoiceSetting mode = add(new ChoiceSetting("Prüfen", 0, "Zweithand", "Ganzes Inventar"));
        private final BoolSetting beep = add(new BoolSetting("Zwei Pieptöne", true));
        private final FloatSetting volume = add(new FloatSetting("Lautstärke", 0.6f, 0.1f, 1f));
        private boolean missing;
        private int beepsLeft;
        private int beepDelay;

        public TotemWarning() {
            super("totem_warning", "Totem-Warnung", "Zeigt NO TOTEM und piept zweimal, wenn du keins hast",
                    Category.HUD);
        }

        @Override
        protected void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null) {
                missing = false;
                return;
            }
            boolean now = mode.get() == 0 ? !p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
                    : count(p, Items.TOTEM_OF_UNDYING) == 0;
            // Im Creative- und Zuschauermodus ist die Warnung sinnlos.
            if (p.isCreative() || p.isSpectator()) {
                now = false;
            }
            if (PreviewRunner.isPreviewing(this)) {
                now = true;
            }
            if (now && !missing && beep.get()) {
                beepsLeft = 2;
                beepDelay = 0;
            }
            missing = now;
            if (beepsLeft > 0 && --beepDelay <= 0) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 1.6f, volume.get()));
                beepsLeft--;
                beepDelay = 5;
            }
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            if (!missing) {
                return;
            }
            float blink = 0.55f + 0.45f * (float) Math.sin(Draw.seconds() * 7.0);
            String s = "NO TOTEM";
            float scale = 2f;
            g.pose().pushMatrix();
            g.pose().translate(g.guiWidth() / 2f - Draw.width(s) * scale / 2f, g.guiHeight() * 0.62f);
            g.pose().scale(scale, scale);
            Draw.text(g, s, 0, 0, Draw.alpha(0xFFFF4545, blink));
            g.pose().popMatrix();
        }
    }

    // ------------------------------------------------------------------ Ruestungs-Alarm
    public static final class ArmorBreakAlert extends Feature {
        private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        private static final String[] NAMES = {"Helm", "Brustplatte", "Hose", "Schuhe"};
        private final FloatSetting threshold = add(new FloatSetting("Schwelle (%)", 10f, 3f, 40f));
        private final BoolSetting sound = add(new BoolSetting("Ton", true));
        private final boolean[] warned = new boolean[SLOTS.length];
        private String text = "";
        private long born;

        public ArmorBreakAlert() {
            super("armor_alert", "Rüstungs-Alarm", "Warnt, wenn ein Rüstungsteil unter die Haltbarkeits-Schwelle fällt",
                    Category.HUD);
        }

        /** Zeigt die Warnung einmal zur Vorschau. */
        public void demo() {
            text = "Helm fast kaputt: 8 %";
            born = System.currentTimeMillis();
            if (sound.get()) {
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.ITEM_BREAK.value(), 0.8f, 0.7f));
            }
        }

        @Override
        protected void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null) {
                return;
            }
            for (int i = 0; i < SLOTS.length; i++) {
                ItemStack st = p.getItemBySlot(SLOTS[i]);
                if (st.isEmpty() || !st.isDamageableItem() || st.getMaxDamage() <= 0) {
                    warned[i] = false;
                    continue;
                }
                float left = 100f * (st.getMaxDamage() - st.getDamageValue()) / st.getMaxDamage();
                if (left < threshold.get()) {
                    if (!warned[i]) {
                        warned[i] = true;
                        text = NAMES[i] + " fast kaputt: " + Math.round(left) + " %";
                        born = System.currentTimeMillis();
                        if (sound.get()) {
                            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ITEM_BREAK.value(), 0.8f, 0.7f));
                        }
                    }
                } else if (left > threshold.get() + 5f) {
                    warned[i] = false;
                }
            }
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            float age = (System.currentTimeMillis() - born) / 1000f;
            if (text.isEmpty() || age > 3.5f) {
                return;
            }
            float a = age > 2.8f ? 1f - (age - 2.8f) / 0.7f : 1f;
            int w = Draw.width(text);
            int x = g.guiWidth() / 2 - w / 2;
            int y = (int) (g.guiHeight() * 0.55f);
            Draw.panel(g, x - 6, y - 4, w + 12, 16);
            Draw.text(g, text, x, y, Draw.alpha(0xFFFFB74D, a));
        }
    }

    // ------------------------------------------------------------------ Totem-Pop-Zaehler
    /** Merkt sich, wie oft welcher Spieler ein Totem aufgebraucht hat. Wird vom Netzwerk-Mixin gefuettert. */
    public static final class TotemPops {
        private TotemPops() {
        }

        static final Map<UUID, Integer> COUNTS = new HashMap<>();
        static final Map<UUID, String> NAMES = new LinkedHashMap<>();
        static int total;
        static volatile TotemPopCounter feature;

        /** Aufruf vom Mixin (Hauptthread). Wirkt nur, wenn das Feature an ist. */
        public static void onPop(Entity e) {
            TotemPopCounter f = feature;
            if (f == null || !f.isEnabled() || !(e instanceof Player pl)) {
                return;
            }
            int n = COUNTS.merge(pl.getUUID(), 1, Integer::sum);
            NAMES.put(pl.getUUID(), pl.getName().getString());
            total++;
            f.announce(pl, n);
        }

        static void clear() {
            COUNTS.clear();
            NAMES.clear();
            total = 0;
        }
    }

    public static final class TotemPopCounter extends HudWidget {
        private final BoolSetting chat = add(new BoolSetting("Chat-Zeile", true));
        private final BoolSetting onlySelf = add(new BoolSetting("Nur eigene Totems", false));
        private Object lastLevel;

        public TotemPopCounter() {
            super("totem_pops", "Totem-Pop-Zähler", "Zählt verbrauchte Totems pro Spieler (mit Chat-Zeile)",
                    Category.HUD, 0.01f, 0.5f);
        }

        @Override
        protected void onEnable() {
            TotemPops.feature = this;
        }

        @Override
        protected void onDisable() {
            if (TotemPops.feature == this) {
                TotemPops.feature = null;
            }
            TotemPops.clear();
        }

        @Override
        protected void onTick(Minecraft mc) {
            TotemPops.feature = this;
            if (mc.level != lastLevel) {
                lastLevel = mc.level;
                TotemPops.clear();
            }
        }

        void announce(Player pl, int n) {
            Minecraft mc = Minecraft.getInstance();
            boolean self = mc.player != null && pl.getUUID().equals(mc.player.getUUID());
            if (onlySelf.get() && !self) {
                return;
            }
            if (chat.get()) {
                String who = self ? "Du" : pl.getName().getString();
                mc.gui.getChat().addMessage(Component.literal("§d[Void] §f" + who + " §7hat §e" + n
                        + (n == 1 ? " §7Totem verbraucht" : " §7Totems verbraucht")));
            }
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            int rows = 0;
            int width = Draw.width("Totem-Pops: " + TotemPops.total) + 8;
            for (var en : TotemPops.COUNTS.entrySet()) {
                if (onlySelf.get() && !en.getKey().equals(mc.player.getUUID())) {
                    continue;
                }
                width = Math.max(width, Draw.width(TotemPops.NAMES.getOrDefault(en.getKey(), "?") + ": " + en.getValue()) + 8);
                rows++;
            }
            rows = Math.min(rows, 5);
            w = width;
            h = 14 + rows * 11;
            Draw.panel(g, x, y, w, h);
            Draw.text(g, "Totem-Pops: " + TotemPops.total, x + 4, y + 3, color.get());
            int shown = 0;
            for (var en : TotemPops.COUNTS.entrySet()) {
                if (shown >= rows) {
                    break;
                }
                if (onlySelf.get() && !en.getKey().equals(mc.player.getUUID())) {
                    continue;
                }
                String line = TotemPops.NAMES.getOrDefault(en.getKey(), "?") + ": " + en.getValue();
                Draw.text(g, line, x + 4, y + 14 + shown * 11, 0xFFB9ADD1);
                shown++;
            }
        }
    }

    // ------------------------------------------------------------------ Gegner-HUD
    public static final class EnemyHud extends HudWidget {
        private LivingEntity last;
        private long seen;

        public EnemyHud() {
            super("enemy_hud", "Gegner-HUD", "Name und Leben des Ziels, das du anschaust", Category.HUD, 0.38f, 0.08f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LivingEntity t = PlayerState.I.target;
            long now = System.currentTimeMillis();
            if (t != null && t.isAlive()) {
                last = t;
                seen = now;
            }
            boolean editing = Minecraft.getInstance().screen instanceof dev.voidvisuals.hud.HudEditorScreen
                    || PreviewRunner.isPreviewing(this);
            if (!editing && (last == null || now - seen > 2500 || !last.isAlive())) {
                // Platz behalten, damit der HUD-Editor das Element greifen kann.
                w = 110;
                h = 30;
                return;
            }
            String name = editing && last == null ? "Gegner" : last.getName().getString();
            float hp = editing && last == null ? 14f : Math.max(0f, last.getHealth());
            float max = editing && last == null ? 20f : Math.max(1f, last.getMaxHealth());
            String hpText = String.format("%.1f / %.0f", hp, max);
            w = Math.max(110, Draw.width(name) + 12);
            h = 30;
            Draw.panel(g, x, y, w, h);
            Draw.text(g, name, x + 5, y + 4, color.get());
            Draw.text(g, hpText, x + w - Draw.width(hpText) - 5, y + 4, 0xFFB9ADD1);
            float f = Math.min(1f, hp / max);
            int from = f > 0.5f ? 0xFF66BB6A : f > 0.25f ? 0xFFFFCA28 : 0xFFEF5350;
            Draw.bar(g, x + 5, y + 18, w - 10, 6, f, from, from);
        }
    }

    // ------------------------------------------------------------------ Kill-Tracker
    public static final class KillTracker extends HudWidget {
        private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("voidvisuals").resolve("stats.json");
        private static KillStats stats;
        private final ChoiceSetting scope = add(new ChoiceSetting("Anzeige", 0, "Sitzung", "Gesamt"));
        private float prevHealth = -1f;
        private int ticksSinceSave;
        private boolean dirty;

        public KillTracker() {
            super("kill_tracker", "Kill-Tracker", "K/D, Kills, Tode und beste Serie (Sitzung und gespeichert)",
                    Category.HUD, 0.01f, 0.55f);
        }

        private static KillStats stats() {
            if (stats == null) {
                stats = load();
            }
            return stats;
        }

        private static KillStats load() {
            try {
                if (Files.isRegularFile(FILE) && Files.size(FILE) < 100_000) {
                    JsonObject o = JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject();
                    return KillStats.fromJson(o);
                }
            } catch (IOException | RuntimeException e) {
                VoidVisualsClient.LOGGER.warn("Kill-Statistik konnte nicht gelesen werden, starte neu: {}", e.toString());
            }
            return new KillStats();
        }

        private void save() {
            try {
                Files.createDirectories(FILE.getParent());
                Path tmp = FILE.resolveSibling("stats.json.tmp");
                Files.writeString(tmp, stats().toJson().toString(), StandardCharsets.UTF_8);
                Files.move(tmp, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                dirty = false;
            } catch (IOException e) {
                VoidVisualsClient.LOGGER.warn("Kill-Statistik konnte nicht gespeichert werden: {}", e.toString());
            }
        }

        @Override
        protected void onDisable() {
            if (dirty) {
                save();
            }
        }

        @Override
        protected void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null) {
                prevHealth = -1f;
                return;
            }
            PlayerState s = PlayerState.I;
            if (s.killThisTick && !s.simulated) {
                stats().onKill(s.kills.streak());
                dirty = true;
            }
            float hp = p.getHealth();
            if (prevHealth > 0f && hp <= 0f) {
                stats().onDeath();
                dirty = true;
            }
            prevHealth = hp;
            if (dirty && ++ticksSinceSave > 100) {
                ticksSinceSave = 0;
                save();
            }
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            KillStats s = stats();
            boolean session = scope.get() == 0;
            long k = session ? s.sessionKills() : s.totalKills();
            long d = session ? s.sessionDeaths() : s.totalDeaths();
            int best = session ? s.sessionBest() : s.totalBest();
            String[] lines = {
                    String.format("K/D %.2f", KillStats.ratio(k, d)),
                    "Kills " + k + "  Tode " + d,
                    "Beste Serie " + best + (session ? "" : "  (gesamt)")};
            int width = 0;
            for (String l : lines) {
                width = Math.max(width, Draw.width(l));
            }
            w = width + 10;
            h = lines.length * 11 + 6;
            Draw.panel(g, x, y, w, h);
            for (int i = 0; i < lines.length; i++) {
                Draw.text(g, lines[i], x + 5, y + 4 + i * 11, i == 0 ? color.get() : 0xFFB9ADD1);
            }
        }
    }
}
