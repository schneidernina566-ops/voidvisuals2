package dev.voidvisuals.hud;

import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.fx.PlayerState;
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

import java.util.Collection;

/** Die groesseren HUD-Elemente. Kleine Textzeilen laufen ueber {@link HudTextWidget}. */
public final class HudWidgets {
    private HudWidgets() {
    }

    // ---- 16: Hotbar-Hervorhebung ----
    public static final class HotbarHighlight extends HudWidget {
        public HotbarHighlight() {
            super("hotbar_highlight", "Hotbar-Hervorhebung",
                    "Leuchtender Rahmen um den gewaehlten Hotbar-Slot", Category.HUD, 0f, 0f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            int slot = p.getInventory().getSelectedSlot();
            int bx = g.guiWidth() / 2 - 91 + slot * 20 - 1;
            int by = g.guiHeight() - 23;
            float pulse = 0.6f + 0.4f * Mth.sin(Draw.seconds() * 3f * Theme.get().animationSpeed());
            Draw.outline(g, bx - 1, by - 1, 24, 24, Draw.alpha(Theme.get().accent(), pulse));
            Draw.outline(g, bx - 2, by - 2, 26, 26, Draw.alpha(Theme.get().primary(), pulse * 0.5f));
        }
    }

    // ---- 17: Animierte Health/Hunger-Leisten ----
    public static final class Vitals extends HudWidget {
        private float shownHealth = -1f;
        private float shownFood = -1f;

        public Vitals() {
            super("vitals", "Leben & Hunger", "Animierte Leisten fuer Leben und Hunger", Category.HUD, 0.01f, 0.85f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            if (shownHealth < 0f) {
                shownHealth = p.getHealth();
                shownFood = p.getFoodData().getFoodLevel();
            }
            shownHealth += (p.getHealth() - shownHealth) * 0.12f;
            shownFood += (p.getFoodData().getFoodLevel() - shownFood) * 0.12f;
            w = 104;
            h = 24;
            Draw.panel(g, x, y, w, h);
            Draw.bar(g, x + 4, y + 5, 96, 6, shownHealth / p.getMaxHealth(), 0xFFFF6B6B, 0xFFB00020);
            Draw.bar(g, x + 4, y + 14, 96, 6, shownFood / 20f, 0xFFFFC857, 0xFFB5651D);
        }
    }

    // ---- 18: Ruestungsanzeige mit Haltbarkeit ----
    public static final class Armor extends HudWidget {
        private static final EquipmentSlot[] SLOTS = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

        public Armor() {
            super("armor_status", "Ruestungsanzeige", "Ruestung mit Haltbarkeitsbalken", Category.HUD, 0.01f, 0.4f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            w = 56;
            h = SLOTS.length * 20 + 4;
            Draw.panel(g, x, y, w, h);
            for (int i = 0; i < SLOTS.length; i++) {
                ItemStack stack = p.getItemBySlot(SLOTS[i]);
                int ry = y + 3 + i * 20;
                if (stack.isEmpty()) {
                    continue;
                }
                g.renderItem(stack, x + 3, ry);
                if (stack.isDamageableItem()) {
                    int max = stack.getMaxDamage();
                    float left = (max - stack.getDamageValue()) / (float) max;
                    Draw.text(g, (int) (left * 100) + "%", x + 22, ry + 4,
                            left > 0.5f ? 0xFF7CFC00 : left > 0.2f ? 0xFFFFC857 : 0xFFFF5555);
                }
            }
        }
    }

    // ---- 21: Effekt-Panel mit Timern ----
    public static final class Effects extends HudWidget {
        public Effects() {
            super("effects_panel", "Effekt-Panel", "Aktive Traenke mit Restzeit", Category.HUD, 0.8f, 0.05f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            Collection<MobEffectInstance> effects = p.getActiveEffects();
            h = Math.max(14, effects.size() * 11 + 6);
            w = 110;
            if (effects.isEmpty()) {
                return;
            }
            Draw.panel(g, x, y, w, h);
            int row = 0;
            for (MobEffectInstance e : effects) {
                String name = e.getEffect().value().getDisplayName().getString();
                String time = e.isInfiniteDuration() ? "inf"
                        : String.format("%d:%02d", e.getDuration() / 1200, (e.getDuration() / 20) % 60);
                Draw.text(g, name + " " + time, x + 4, y + 4 + row * 11, color.get());
                row++;
            }
        }
    }

    // ---- 22: Keystrokes + CPS ----
    public static final class Keystrokes extends HudWidget {
        public Keystrokes() {
            super("keystrokes", "Keystrokes", "WASD, Leertaste, Maus und CPS", Category.HUD, 0.01f, 0.55f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            PlayerState s = PlayerState.I;
            w = 66;
            h = 92;
            key(g, x + 22, y, 22, "W", mc.options.keyUp.isDown());
            key(g, x, y + 24, 22, "A", mc.options.keyLeft.isDown());
            key(g, x + 22, y + 24, 22, "S", mc.options.keyDown.isDown());
            key(g, x + 44, y + 24, 22, "D", mc.options.keyRight.isDown());
            key(g, x, y + 48, 66, "SPACE", mc.options.keyJump.isDown());
            key(g, x, y + 70, 33, s.cpsLeft() + " CPS", s.attackPressed);
            key(g, x + 33, y + 70, 33, s.cpsRight() + " CPS", s.usePressed);
        }

        private void key(GuiGraphics g, int x, int y, int width, String label, boolean pressed) {
            int bg = pressed ? Draw.alpha(Theme.get().accent(), 0.7f) : Theme.get().panel();
            g.fill(x, y, x + width - 1, y + (width == 22 ? 22 : 20) - 1, bg);
            Draw.text(g, label, x + (width - 1 - Draw.width(label)) / 2, y + 6, pressed ? 0xFF000000 : color.get());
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
            w = 44;
            int rows = 0;
            for (int c : counts) {
                if (c > 0) {
                    rows++;
                }
            }
            h = Math.max(14, rows * 18 + 4);
            if (rows == 0) {
                return;
            }
            Draw.panel(g, x, y, w, h);
            int row = 0;
            for (int i = 0; i < TRACKED.length; i++) {
                if (counts[i] > 0) {
                    g.renderItem(icons[i], x + 3, y + 3 + row * 18);
                    Draw.text(g, "x" + counts[i], x + 21, y + 7 + row * 18, color.get());
                    row++;
                }
            }
        }
    }

    // ---- 24: Kompass-Leiste ----
    public static final class Compass extends HudWidget {
        private static final String[] NAMES = {"N", "NO", "O", "SO", "S", "SW", "W", "NW"};

        public Compass() {
            super("compass_bar", "Kompass-Leiste", "Blickrichtung als Leiste", Category.HUD, 0.38f, 0.02f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            w = 180;
            h = 16;
            Draw.panel(g, x, y, w, h);
            float heading = Mth.wrapDegrees(p.getYRot() + 180f);
            if (heading < 0f) {
                heading += 360f;
            }
            for (int deg = 0; deg < 360; deg += 15) {
                float delta = Mth.wrapDegrees(deg - heading);
                if (Math.abs(delta) > 80f) {
                    continue;
                }
                int px = x + w / 2 + (int) (delta / 80f * (w / 2f - 6));
                boolean main = deg % 45 == 0;
                String label = main ? NAMES[deg / 45] : "|";
                Draw.text(g, label, px - Draw.width(label) / 2, y + 4,
                        main ? Theme.get().accent() : Theme.get().textMuted());
            }
            g.fill(x + w / 2, y + h - 3, x + w / 2 + 1, y + h, Theme.get().primary());
        }
    }

    // ---- 27: XP-Leiste ----
    public static final class XpBar extends HudWidget {
        public XpBar() {
            super("xp_bar", "XP-Leiste", "Eigene Erfahrungsleiste", Category.HUD, 0.35f, 0.79f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) {
                return;
            }
            w = 130;
            h = 16;
            Draw.panel(g, x, y, w, h);
            Draw.bar(g, x + 4, y + 8, w - 8, 4, p.experienceProgress, 0xFF9BFF4F, 0xFF2E7D32);
            String lvl = "Lv " + p.experienceLevel;
            Draw.text(g, lvl, x + (w - Draw.width(lvl)) / 2, y + 0, color.get());
        }
    }

    // ---- Selbst-Anzeige des eigenen Namens im gewaehlten Stil (Teil von Feature 64/101) ----
    public static final class OwnNameTag extends HudWidget {
        private final BoolSetting rainbow = add(new BoolSetting("Regenbogen", true));

        public OwnNameTag() {
            super("own_nametag", "Eigener Nametag (HUD)", "Dein Name als Regenbogen-Tag im HUD",
                    Category.ITEMS, 0.45f, 0.73f);
        }

        @Override
        protected void draw(GuiGraphics g, int x, int y, float td) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            String name = mc.player.getName().getString();
            w = Draw.width(name) + 10;
            h = 14;
            Draw.panel(g, x, y, w, h);
            if (rainbow.get()) {
                Draw.rainbowText(g, name, x + 5, y + 3, Draw.seconds() * 0.4f * Theme.get().animationSpeed(), 0.06f, 0.8f);
            } else {
                Draw.text(g, name, x + 5, y + 3, color.get());
            }
        }
    }
}
