package dev.voidvisuals.hud;

import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.fx.PlayerState;
import dev.voidvisuals.gui.Ui;
import dev.voidvisuals.hud.HudStyle.Icon;
import dev.voidvisuals.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Die groesseren HUD-Elemente. Kleine Textzeilen laufen ueber {@link HudTextWidget}. */
public final class HudWidgets {
    private HudWidgets() {
    }

    private static final int MUTED = 0xFFB9ADD1;

    // ---- 16: Hotbar-Hervorhebung ----
    public static final class HotbarHighlight extends HudWidget {
        private float slotPos = -1f;

        public HotbarHighlight() {
            super("hotbar_highlight", "Hotbar-Hervorhebung",
                    "Gleitender Rahmen mit Leuchten um den gewaehlten Hotbar-Slot", Category.HUD, 0f, 0f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            int slot = p.getInventory().getSelectedSlot();
            if (slotPos < 0f) {
                slotPos = slot;
            }
            slotPos = HudStyle.approach(slotPos, slot, 22f, dt());
            int bx = g.guiWidth() / 2 - 91 + Math.round(slotPos * 20f) - 1;
            int by = g.guiHeight() - 23;
            float pulse = HudStyle.pulse(3f * Theme.get().animationSpeed());
            int c = Theme.get().primary();
            int soft = Ui.mix(c, 0xFFFFFFFF, 0.35f);
            // Weicher Schein, Eckklammern und ein Strich ueber dem Slot.
            Ui.roundRect(g, bx - 2, by - 2, 28, 28, 5, Ui.fade(c, 0.10f + 0.08f * pulse));
            Draw.outline(g, bx, by, 24, 24, Ui.fade(c, 0.35f + 0.25f * pulse));
            int a = Ui.fade(soft, 0.65f + 0.35f * pulse);
            for (int i = 0; i < 4; i++) {
                int cx = (i & 1) == 0 ? bx : bx + 24;
                int cy = (i & 2) == 0 ? by : by + 24;
                int dx = (i & 1) == 0 ? 1 : -1;
                int dy = (i & 2) == 0 ? 1 : -1;
                int hx0 = dx > 0 ? cx : cx - 5;
                int vy0 = dy > 0 ? cy : cy - 5;
                g.fill(hx0, dy > 0 ? cy : cy - 1, hx0 + 5, dy > 0 ? cy + 1 : cy, a);
                g.fill(dx > 0 ? cx : cx - 1, vy0, dx > 0 ? cx + 1 : cx, vy0 + 5, a);
            }
            Ui.roundRect(g, bx + 7, by - 5, 10, 2, 1, Ui.fade(c, 0.9f));
        }
    }

    // ---- 17: Animierte Health/Hunger-Leisten ----
    public static final class Vitals extends HudWidget {
        private float shownHealth = -1f;
        private float trailHealth;
        private float shownFood = -1f;
        private float trailFood;

        public Vitals() {
            super("vitals", "Leben & Hunger", "Animierte Leisten fuer Leben und Hunger mit Nachzieh-Anzeige",
                    Category.HUD, 0.01f, 0.85f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            float dt = dt();
            float max = Math.max(1f, p.getMaxHealth());
            float hp = Mth.clamp(p.getHealth(), 0f, max);
            float food = p.getFoodData().getFoodLevel();
            if (shownHealth < 0f) {
                shownHealth = hp;
                trailHealth = hp;
                shownFood = food;
                trailFood = food;
            }
            // Fuellstand folgt schnell, die blasse Nachzieh-Anzeige langsam: so sieht man, wie viel man verloren hat.
            shownHealth = HudStyle.approach(shownHealth, hp, shownHealth > hp ? 16f : 7f, dt);
            trailHealth = shownHealth > trailHealth ? shownHealth : HudStyle.approach(trailHealth, shownHealth, 1.8f, dt);
            shownFood = HudStyle.approach(shownFood, food, shownFood > food ? 16f : 7f, dt);
            trailFood = shownFood > trailFood ? shownFood : HudStyle.approach(trailFood, shownFood, 1.8f, dt);

            w = 120;
            h = 34;
            HudStyle.card(g, x, y, w, h);

            boolean low = hp / max < 0.3f;
            float beat = low ? HudStyle.pulse(9f) : 1f;
            int barX = x + 17;
            int barW = w - 17 - 30;

            // Leben
            HudStyle.icon(g, Icon.HEART, x + 5, y + 6, Ui.fade(0xFFFF6B7A, beat));
            HudStyle.meter(g, barX, y + 6, barW, 6, shownHealth / max, trailHealth / max,
                    0xFFFF8A8A, 0xFFC62840, low ? 0.75f + 0.25f * beat : 1f);
            float absorb = p.getAbsorptionAmount();
            if (absorb > 0f) {
                g.fill(barX, y + 13, barX + (int) (barW * Mth.clamp(absorb / max, 0f, 1f)), y + 14, 0xFFFFD54F);
            }
            String hpText = String.valueOf((int) Math.ceil(hp));
            Draw.text(g, hpText, x + w - 6 - Draw.width(hpText), y + 5, low ? 0xFFFF8A8A : 0xFFFFFFFF);

            // Hunger
            boolean hungry = food <= 6f;
            HudStyle.icon(g, Icon.FOOD, x + 5, y + 20, hungry ? Ui.fade(0xFFFFA040, HudStyle.pulse(7f)) : 0xFFFFC857);
            HudStyle.meter(g, barX, y + 21, barW, 6, shownFood / 20f, trailFood / 20f,
                    0xFFFFD98A, 0xFFC27A1E, 1f);
            float sat = p.getFoodData().getSaturationLevel();
            if (sat > 0f) {
                g.fill(barX, y + 28, barX + (int) (barW * Mth.clamp(sat / 20f, 0f, 1f)), y + 29, 0xFFFFF3C4);
            }
            String foodText = String.valueOf((int) food);
            Draw.text(g, foodText, x + w - 6 - Draw.width(foodText), y + 20, hungry ? 0xFFFFA040 : 0xFFFFFFFF);
        }
    }

    // ---- 18: Ruestungsanzeige mit Haltbarkeit ----
    public static final class Armor extends HudWidget {
        private static final EquipmentSlot[] SLOTS = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        private final float[] shown = {-1f, -1f, -1f, -1f};

        public Armor() {
            super("armor_status", "Ruestungsanzeige", "Ruestung mit Haltbarkeitsbalken und Prozent", Category.HUD, 0.01f, 0.4f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            float dt = dt();
            w = 88;
            h = SLOTS.length * 19 + 6;
            HudStyle.card(g, x, y, w, h);
            for (int i = 0; i < SLOTS.length; i++) {
                ItemStack stack = p.getItemBySlot(SLOTS[i]);
                int ry = y + 4 + i * 19;
                if (stack.isEmpty()) {
                    // Leerer Slot bleibt als schwacher Rahmen sichtbar, damit nichts springt.
                    Draw.outline(g, x + 4, ry, 16, 16, Ui.fade(0xFFFFFFFF, 0.12f));
                    shown[i] = -1f;
                    continue;
                }
                g.renderItem(stack, x + 4, ry);
                if (stack.isDamageableItem() && stack.getMaxDamage() > 0) {
                    float left = (stack.getMaxDamage() - stack.getDamageValue()) / (float) stack.getMaxDamage();
                    shown[i] = shown[i] < 0f ? left : HudStyle.approach(shown[i], left, 8f, dt);
                    int col = HudStyle.ramp(left);
                    boolean crit = left < 0.15f;
                    HudStyle.meter(g, x + 25, ry + 6, 36, 4, shown[i], shown[i], Ui.mix(col, 0xFFFFFFFF, 0.25f), col,
                            crit ? 0.6f + 0.4f * HudStyle.pulse(8f) : 1f);
                    String pct = Math.round(left * 100) + "%";
                    Draw.text(g, pct, x + w - 5 - Draw.width(pct), ry + 4, col);
                } else {
                    Draw.text(g, "-", x + 25, ry + 4, MUTED);
                }
            }
        }
    }

    // ---- 21: Effekt-Panel mit Timern ----
    public static final class Effects extends HudWidget {
        private record Row(String name, int color, int ticks, float frac, boolean inf) {
        }

        private static final String[] ROMAN = {"", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};
        private final Map<Object, Integer> maxSeen = new HashMap<>();

        public Effects() {
            super("effects_panel", "Effekt-Panel", "Aktive Traenke mit Restzeit und Fortschrittslinie", Category.HUD, 0.8f, 0.05f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            List<Row> rows = new ArrayList<>();
            var active = p.getActiveEffects();
            maxSeen.keySet().removeIf(k -> active.stream().noneMatch(e -> e.getEffect().equals(k)));
            for (MobEffectInstance e : active) {
                int max = Math.max(maxSeen.getOrDefault(e.getEffect(), 0), e.getDuration());
                maxSeen.put(e.getEffect(), max);
                String name = e.getEffect().value().getDisplayName().getString()
                        + ROMAN[Math.min(e.getAmplifier(), ROMAN.length - 1)];
                int col = 0xFF000000 | e.getEffect().value().getColor();
                rows.add(new Row(name, col, e.getDuration(), e.isInfiniteDuration() ? 1f : e.getDuration() / (float) max,
                        e.isInfiniteDuration()));
            }
            if (rows.isEmpty() && demo()) {
                rows.add(new Row("Geschwindigkeit II", 0xFF7CAFC6, 3600, 0.8f, false));
                rows.add(new Row("Staerke", 0xFFFFC857, 900, 0.3f, false));
                rows.add(new Row("Regeneration", 0xFFFF6B9D, 200, 0.1f, false));
            }
            w = 124;
            h = Math.max(16, rows.size() * 15 + 6);
            if (rows.isEmpty()) {
                return;
            }
            HudStyle.card(g, x, y, w, h);
            for (int i = 0; i < rows.size(); i++) {
                Row r = rows.get(i);
                int ry = y + 4 + i * 15;
                boolean urgent = !r.inf() && r.ticks() < 200;
                Ui.roundRect(g, x + 5, ry + 2, 5, 5, 2, r.color());
                String time = r.inf() ? "inf" : String.format("%d:%02d", r.ticks() / 1200, (r.ticks() / 20) % 60);
                int tc = urgent ? Ui.fade(0xFFFF6E6E, HudStyle.pulse(9f)) : MUTED;
                Draw.text(g, time, x + w - 5 - Draw.width(time), ry, tc);
                String name = r.name();
                int avail = w - 20 - Draw.width(time) - 4;
                while (name.length() > 3 && Draw.width(name) > avail) {
                    name = name.substring(0, name.length() - 1);
                }
                Draw.text(g, name, x + 14, ry, color.get());
                // Fortschrittslinie unter der Zeile
                g.fill(x + 5, ry + 10, x + w - 5, ry + 11, Ui.fade(0xFFFFFFFF, 0.08f));
                g.fill(x + 5, ry + 10, x + 5 + (int) ((w - 10) * Mth.clamp(r.frac(), 0f, 1f)), ry + 11, Ui.fade(r.color(), 0.9f));
            }
        }
    }

    // ---- 22: Keystrokes + CPS ----
    public static final class Keystrokes extends HudWidget {
        private final float[] press = new float[7];

        public Keystrokes() {
            super("keystrokes", "Keystrokes", "WASD, Leertaste, Maus und CPS mit weichem Aufleuchten", Category.HUD, 0.01f, 0.55f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            PlayerState s = PlayerState.I;
            float dt = dt();
            boolean[] down = {mc.options.keyUp.isDown(), mc.options.keyLeft.isDown(), mc.options.keyDown.isDown(),
                    mc.options.keyRight.isDown(), mc.options.keyJump.isDown(), s.attackPressed, s.usePressed};
            for (int i = 0; i < press.length; i++) {
                press[i] = HudStyle.approach(press[i], down[i] ? 1f : 0f, down[i] ? 30f : 10f, dt);
            }
            w = 68;
            h = 78;
            key(g, x + 23, y, 22, 20, "W", press[0]);
            key(g, x, y + 22, 22, 20, "A", press[1]);
            key(g, x + 23, y + 22, 22, 20, "S", press[2]);
            key(g, x + 46, y + 22, 22, 20, "D", press[3]);
            key(g, x, y + 44, 68, 12, "", press[4]);
            // Leertaste als Strich statt Wort
            int bar = Ui.fade(Ui.mix(color.get(), 0xFFFFFFFF, press[4]), 0.45f + 0.5f * press[4]);
            g.fill(x + 22, y + 49, x + 46, y + 51, bar);
            key(g, x, y + 58, 33, 20, "", press[5]);
            key(g, x + 35, y + 58, 33, 20, "", press[6]);
            cps(g, x, y + 58, 33, "L", s.cpsLeft(), press[5]);
            cps(g, x + 35, y + 58, 33, "R", s.cpsRight(), press[6]);
        }

        private void key(GuiGraphics g, int x, int y, int width, int height, String label, float pressed) {
            int accent = Theme.get().primary();
            Ui.roundRect(g, x, y, width, height, 3, Ui.mix(Ui.mix(accent, 0xFF000000, 0.6f), accent, pressed));
            int fill = Ui.mix(Theme.get().panel() | 0xFF000000, Ui.mix(accent, 0xFF000000, 0.15f), pressed);
            Ui.roundRect(g, x + 1, y + 1, width - 2, height - 2, 2, Ui.fade(fill, 0.55f + 0.4f * pressed));
            if (pressed > 0.05f) {
                g.fillGradient(x + 2, y + 1, x + width - 2, y + 1 + height / 2, Ui.fade(0xFFFFFFFF, 0.14f * pressed), 0x00FFFFFF);
            }
            if (!label.isEmpty()) {
                Draw.text(g, label, x + (width - Draw.width(label)) / 2, y + (height - 8) / 2 + 1,
                        Ui.mix(color.get(), 0xFFFFFFFF, pressed));
            }
        }

        private void cps(GuiGraphics g, int x, int y, int width, String label, int value, float pressed) {
            String v = String.valueOf(value);
            Draw.text(g, label, x + 5, y + 6, Ui.mix(MUTED, 0xFFFFFFFF, pressed));
            Draw.text(g, v, x + width - 5 - Draw.width(v), y + 6, value > 0 ? 0xFFFFFFFF : MUTED);
        }
    }

    // ---- 23: Item-Counter ----
    public static final class ItemCounter extends HudWidget {
        private static final Item[] TRACKED = {Items.ARROW, Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE,
                Items.ENDER_PEARL};
        private final ItemStack[] icons = new ItemStack[TRACKED.length];

        public ItemCounter() {
            super("item_counter", "Item-Counter", "Pfeile, Totems, Goldaepfel und Enderperlen", Category.HUD, 0.9f, 0.4f);
            for (int i = 0; i < TRACKED.length; i++) {
                icons[i] = new ItemStack(TRACKED[i]);
            }
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            int[] counts = new int[TRACKED.length];
            var inv = p.getInventory();
            for (int slot = 0; slot < inv.getContainerSize(); slot++) {
                ItemStack st = inv.getItem(slot);
                for (int i = 0; i < TRACKED.length; i++) {
                    if (st.is(TRACKED[i])) {
                        counts[i] += st.getCount();
                    }
                }
            }
            int rows = 0;
            for (int c : counts) {
                if (c > 0) {
                    rows++;
                }
            }
            if (rows == 0 && demo()) {
                counts = new int[]{32, 2, 5, 16};
                rows = 4;
            }
            w = 52;
            h = Math.max(16, rows * 19 + 6);
            if (rows == 0) {
                return;
            }
            HudStyle.card(g, x, y, w, h);
            int row = 0;
            for (int i = 0; i < TRACKED.length; i++) {
                if (counts[i] > 0) {
                    int ry = y + 4 + row * 19;
                    g.renderItem(icons[i], x + 4, ry);
                    String c = String.valueOf(counts[i]);
                    Draw.text(g, c, x + w - 5 - Draw.width(c), ry + 4, color.get());
                    row++;
                }
            }
        }
    }

    // ---- 24: Kompass-Leiste ----
    public static final class Compass extends HudWidget {
        private static final String[] NAMES = {"N", "NO", "O", "SO", "S", "SW", "W", "NW"};

        public Compass() {
            super("compass_bar", "Kompass-Leiste", "Blickrichtung als Leiste mit Gradzahl", Category.HUD, 0.38f, 0.02f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            w = 190;
            h = 24;
            HudStyle.card(g, x, y, w, h);
            float heading = Mth.wrapDegrees(p.getYRot() + 180f);
            if (heading < 0f) {
                heading += 360f;
            }
            int cx = x + w / 2;
            int accent = Theme.get().primary();
            // Mittellinie schwach durch die ganze Karte
            g.fillGradient(cx, y + 3, cx + 1, y + h - 3, Ui.fade(accent, 0.0f), Ui.fade(accent, 0.35f));
            for (int deg = 0; deg < 360; deg += 15) {
                float delta = Mth.wrapDegrees(deg - heading);
                float ad = Math.abs(delta);
                if (ad > 85f) {
                    continue;
                }
                float fade = 1f - (ad / 85f) * (ad / 85f);
                int px = cx + (int) (delta / 85f * (w / 2f - 8));
                boolean main = deg % 45 == 0;
                if (main) {
                    String label = NAMES[deg / 45];
                    int col = deg == 0 ? 0xFFFF6E6E : accent;
                    Draw.text(g, label, px - Draw.width(label) / 2, y + 5, Ui.fade(Ui.mix(col, 0xFFFFFFFF, 0.3f), fade));
                    g.fill(px, y + 15, px + 1, y + 20, Ui.fade(0xFFFFFFFF, 0.8f * fade));
                } else {
                    g.fill(px, y + 16, px + 1, y + 19, Ui.fade(0xFFFFFFFF, 0.4f * fade));
                }
            }
            // Zeiger und Gradzahl
            g.fill(cx - 1, y + h - 3, cx + 2, y + h - 2, accent);
            g.fill(cx, y + h - 4, cx + 1, y + h - 3, accent);
        }
    }

    // ---- 27: XP-Leiste ----
    public static final class XpBar extends HudWidget {
        private float shown = -1f;

        public XpBar() {
            super("xp_bar", "XP-Leiste", "Eigene Erfahrungsleiste mit Level", Category.HUD, 0.35f, 0.79f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            float dt = dt();
            float prog = Mth.clamp(p.experienceProgress, 0f, 1f);
            shown = shown < 0f || prog < shown - 0.5f ? prog : HudStyle.approach(shown, prog, 8f, dt);
            String lvl = String.valueOf(p.experienceLevel);
            w = 150;
            h = 20;
            HudStyle.card(g, x, y, w, h);
            HudStyle.icon(g, Icon.STAR, x + 6, y + 6, 0xFF9BFF4F);
            Draw.text(g, lvl, x + 17, y + 6, color.get());
            int bx = x + 17 + Draw.width(lvl) + 6;
            HudStyle.meter(g, bx, y + 7, x + w - 7 - bx - 26, 6, shown, shown, 0xFFC9FF8A, 0xFF2E9D4A, 1f);
            String pct = Math.round(prog * 100) + "%";
            Draw.text(g, pct, x + w - 6 - Draw.width(pct), y + 6, MUTED);
        }
    }

    // ---- Selbst-Anzeige des eigenen Namens im gewaehlten Stil (Teil von Feature 64/101) ----
    public static final class OwnNameTag extends HudWidget {
        private final BoolSetting rainbow = add(new BoolSetting("Regenbogen", true));

        public OwnNameTag() {
            super("own_nametag", "Eigener Nametag (HUD)", "Dein Name als Regenbogen-Tag mit Stern im HUD",
                    Category.ITEMS, 0.45f, 0.73f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            String name = mc.player.getName().getString();
            float phase = Draw.seconds() * 0.4f * Theme.get().animationSpeed();
            w = Draw.width(name) + Icon.STAR.width() + 18;
            h = 18;
            HudStyle.card(g, x, y, w, h, rainbow.get() ? Theme.rainbow(phase, 0.8f) : Theme.get().primary(), 1f);
            HudStyle.icon(g, Icon.STAR, x + 6, y + 5, rainbow.get() ? Theme.rainbow(phase + 0.3f, 0.7f) : color.get());
            int tx = x + 6 + Icon.STAR.width() + 5;
            if (rainbow.get()) {
                Draw.rainbowText(g, name, tx, y + 5, phase, 0.06f, 0.8f);
            } else {
                Draw.text(g, name, tx, y + 5, color.get());
            }
        }
    }
}
