package dev.voidvisuals.fx;

import dev.voidvisuals.hud.HudStyle;
import dev.voidvisuals.theme.Theme;
import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.ColorSetting;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.feature.FloatSetting;
import dev.voidvisuals.Keys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Overlay- und Kamera-Features, die ohne Mixins auskommen: alles wird ueber HUD-Zeichnen
 * oder ueber Minecraft-Optionen umgesetzt.
 */
public final class ScreenEffects {
    private ScreenEffects() {
    }

    // ---- 33: Screen-Flash bei Schaden ----
    public static final class DamageFlash extends Feature {
        private final ColorSetting color = add(new ColorSetting("Farbe", 0xFFFF2020));
        private final FloatSetting strength = add(new FloatSetting("Staerke", 0.35f, 0.05f, 0.8f));
        private float flash;

        public DamageFlash() {
            super("damage_flash", "Schaden-Flash", "Kurzer Farbblitz, wenn du Schaden nimmst", Category.COMBAT);
        }

        @Override
        protected void onTick(Minecraft mc) {
            flash = Math.max(0f, flash - 0.08f);
            if (PlayerState.I.damageTaken > 0f) {
                flash = 1f;
            }
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            if (flash > 0f) {
                g.fill(0, 0, g.guiWidth(), g.guiHeight(), Draw.alpha(color.get(), flash * strength.get()));
            }
        }
    }

    // ---- 34: Pulsierende Low-Health-Vignette ----
    public static final class LowHealthVignette extends Feature {
        private final FloatSetting threshold = add(new FloatSetting("Schwelle (Herzen)", 6f, 1f, 10f));
        private final ColorSetting color = add(new ColorSetting("Farbe", 0xFFB00000));

        public LowHealthVignette() {
            super("low_health_vignette", "Low-Health-Vignette", "Roter Rand, der bei wenig Leben pulsiert", Category.COMBAT);
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null || p.getHealth() > threshold.get() * 2f) {
                return;
            }
            float urgency = 1f - p.getHealth() / (threshold.get() * 2f);
            float pulse = 0.5f + 0.5f * Mth.sin(Draw.seconds() * (3f + urgency * 5f));
            Draw.vignette(g, color.get(), 0.25f + 0.55f * urgency * pulse, 70);
        }
    }

    // ---- 40: Schadensrichtung ----
    public static final class DamageDirection extends Feature {
        private float life;
        private float relativeYaw;

        public DamageDirection() {
            super("damage_direction", "Schadensrichtung", "Roter Marker am Rand zeigt, woher der Schaden kam", Category.COMBAT);
        }

        @Override
        protected void onTick(Minecraft mc) {
            life = Math.max(0f, life - 0.05f);
            PlayerState s = PlayerState.I;
            LocalPlayer p = mc.player;
            if (p != null && s.damageTaken > 0f && s.damageSource != null) {
                Vec3 d = s.damageSource.subtract(p.position());
                float yawTo = (float) (Mth.atan2(-d.x, d.z) * 57.29578);
                relativeYaw = Mth.wrapDegrees(yawTo - p.getYRot());
                life = 1f;
            }
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            if (life <= 0f) {
                return;
            }
            double rad = Math.toRadians(relativeYaw);
            int cx = g.guiWidth() / 2;
            int cy = g.guiHeight() / 2;
            int r = Math.min(cx, cy) - 30;
            int x = cx + (int) (Math.sin(rad) * r);
            int y = cy - (int) (Math.cos(rad) * r);
            g.fill(x - 8, y - 3, x + 8, y + 3, Draw.alpha(0xFFFF2020, life));
            g.fill(x - 3, y - 8, x + 3, y + 8, Draw.alpha(0xFFFF2020, life));
        }
    }

    // ---- 32: Aufsteigende Schadenszahlen ----
    public static final class DamageNumbers extends Feature {
        private record Num(String text, float born, int dx, boolean heavy) {
        }

        private final List<Num> numbers = new ArrayList<>();
        private final ColorSetting color = add(new ColorSetting("Farbe", 0xFFFFD54F));
        private final ColorSetting heavyColor = add(new ColorSetting("Farbe schwerer Treffer", 0xFFFF5252));
        private final FloatSetting heavyFrom = add(new FloatSetting("Schwer ab (Schaden)", 6f, 2f, 20f));

        public DamageNumbers() {
            super("damage_numbers", "Schadenszahlen", "Zahlen steigen am Fadenkreuz auf, schwere Treffer größer und rot",
                    Category.COMBAT);
        }

        @Override
        protected void onTick(Minecraft mc) {
            PlayerState s = PlayerState.I;
            if (s.hitThisTick && s.lastDealt > 0f) {
                numbers.add(new Num(String.format("%.1f", s.lastDealt), Draw.seconds(), (int) (Math.random() * 40) - 20,
                        s.lastDealt >= heavyFrom.get()));
            }
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            float now = Draw.seconds();
            for (Iterator<Num> it = numbers.iterator(); it.hasNext(); ) {
                Num n = it.next();
                float age = now - n.born();
                if (age > 1.2f) {
                    it.remove();
                    continue;
                }
                float scale = n.heavy() ? 1.7f : 1f;
                int x = g.guiWidth() / 2 + 14 + n.dx();
                int y = g.guiHeight() / 2 - 8 - (int) (age * 30f);
                int col = Draw.alpha(n.heavy() ? heavyColor.get() : color.get(), 1f - age / 1.2f);
                g.pose().pushMatrix();
                g.pose().translate(x, y);
                g.pose().scale(scale, scale);
                int edge = Draw.alpha(0xFF000000, (1f - age / 1.2f) * 0.7f);
                g.drawString(Draw.mc().font, n.text(), -1, 0, edge, false);
                g.drawString(Draw.mc().font, n.text(), 1, 0, edge, false);
                g.drawString(Draw.mc().font, n.text(), 0, -1, edge, false);
                g.drawString(Draw.mc().font, n.text(), 0, 1, edge, false);
                g.drawString(Draw.mc().font, n.text(), 0, 0, col, false);
                g.pose().popMatrix();
            }
        }
    }

    // ---- 36: Combo-Zaehler ----
    public static final class ComboCounter extends Feature {
        private final ComboTracker tracker = new ComboTracker(3000);
        private final BoolSetting showBest = add(new BoolSetting("Beste Combo anzeigen", true));
        private int lastShown;
        private long popAt;

        public ComboCounter() {
            super("combo_counter", "Combo-Zähler", "Zählt Treffer in Folge (3 s Fenster) und merkt sich die beste Combo",
                    Category.COMBAT);
        }

        @Override
        protected void onTick(Minecraft mc) {
            if (PlayerState.I.hitThisTick) {
                tracker.onHit(System.currentTimeMillis());
            }
            if (PlayerState.I.damageTaken > 0f) {
                tracker.onDamageTaken();
            }
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            long now = System.currentTimeMillis();
            int combo = tracker.current(now);
            if (combo < 2) {
                lastShown = 0;
                return;
            }
            if (combo != lastShown) {
                lastShown = combo;
                popAt = now;
            }
            float pop = Math.max(0f, 1f - (now - popAt) / 180f);
            float scale = 2f + 0.6f * pop;
            String num = combo + "x";
            String label = "COMBO";
            String best = showBest.get() ? "Beste " + tracker.best() : "";
            int numW = (int) (Draw.width(num) * scale);
            int w = Math.max(76, Math.max(numW, Math.max(Draw.width(label), Draw.width(best))) + 28);
            int h = showBest.get() ? 56 : 46;
            int x = g.guiWidth() / 2 - w / 2;
            int y = g.guiHeight() / 2 + 22;
            float phase = Draw.seconds() * 0.6f;
            int tone = combo >= 10 ? Theme.rainbow(phase, 0.8f) : Theme.get().primary();
            HudStyle.card(g, x, y, w, h, tone, 1f);
            g.pose().pushMatrix();
            g.pose().translate(g.guiWidth() / 2f - numW / 2f, y + 7 - 4 * pop);
            g.pose().scale(scale, scale);
            if (combo >= 10) {
                Draw.rainbowText(g, num, 0, 0, phase, 0.07f, 0.8f);
            } else {
                Draw.text(g, num, 0, 0, 0xFFFFFFFF);
            }
            g.pose().popMatrix();
            Draw.text(g, label, g.guiWidth() / 2 - Draw.width(label) / 2, y + 27, 0xFFB9ADD1);
            if (showBest.get()) {
                Draw.text(g, best, g.guiWidth() / 2 - Draw.width(best) / 2, y + 37, 0xFF8F82AD);
            }
            // Restzeit des Combo-Fensters
            HudStyle.meter(g, x + 8, y + h - 8, w - 16, 3, tracker.windowLeft(now), tracker.windowLeft(now),
                    dev.voidvisuals.gui.Ui.mix(tone, 0xFFFFFFFF, 0.3f), tone, 1f);
        }
    }

    // ---- 92: Vignette ----
    public static final class Vignette extends Feature {
        private final FloatSetting strength = add(new FloatSetting("Staerke", 0.45f, 0.05f, 0.9f));
        private final FloatSetting edge = add(new FloatSetting("Breite", 70f, 20f, 160f));
        private final ColorSetting color = add(new ColorSetting("Farbe", 0xFF000000));

        public Vignette() {
            super("vignette", "Vignette", "Dunkle Raender fuer einen kinoartigen Look", Category.POST);
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            Draw.vignette(g, color.get(), strength.get(), (int) edge.get().floatValue());
        }
    }

    // ---- 93/96/97: Farbfilter (Naeherung per Overlay) ----
    public static final class ColorFilter extends Feature {
        private final ChoiceSetting preset = add(new ChoiceSetting("Preset", 0, "Warm", "Kalt", "Noir", "Retro"));
        private final FloatSetting strength = add(new FloatSetting("Staerke", 0.18f, 0.02f, 0.6f));
        private final FloatSetting brightness = add(new FloatSetting("Helligkeit", 0f, -0.3f, 0.3f));

        public ColorFilter() {
            super("color_filter", "Farbfilter", "Warm, Kalt, Noir oder Retro als Overlay (Naeherung, kein Shader)", Category.POST);
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            int w = g.guiWidth();
            int h = g.guiHeight();
            int tint = switch (preset.selected()) {
                case "Kalt" -> 0xFF3A6BFF;
                case "Noir" -> 0xFF202020;
                case "Retro" -> 0xFFB58A3C;
                default -> 0xFFFF9A3C;
            };
            g.fill(0, 0, w, h, Draw.alpha(tint, strength.get()));
            if (brightness.get() > 0f) {
                g.fill(0, 0, w, h, Draw.alpha(0xFFFFFFFF, brightness.get()));
            } else if (brightness.get() < 0f) {
                g.fill(0, 0, w, h, Draw.alpha(0xFF000000, -brightness.get()));
            }
            if (preset.selected().equals("Retro")) {
                for (int y = 0; y < h; y += 3) {
                    g.fill(0, y, w, y + 1, 0x22000000);
                }
            }
        }
    }

    // ---- 98: Tageszeit-Farbstimmung ----
    public static final class TimeTint extends Feature {
        private final FloatSetting strength = add(new FloatSetting("Staerke", 0.15f, 0.02f, 0.4f));

        public TimeTint() {
            super("time_tint", "Tageszeit-Stimmung", "Leichte Farbstimmung je nach Ingame-Uhrzeit", Category.POST);
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                return;
            }
            long t = mc.level.getDayTime() % 24000L;
            int tint;
            float k;
            if (t >= 12000 && t < 13800) {            // Daemmerung
                tint = 0xFFFF7A3C;
                k = 1f;
            } else if (t >= 13800 && t < 22500) {     // Nacht
                tint = 0xFF1B2A6B;
                k = 0.8f;
            } else if (t >= 22500 || t < 1000) {      // Morgengrauen
                tint = 0xFFFFB46B;
                k = 0.8f;
            } else {
                return;
            }
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), Draw.alpha(tint, strength.get() * k));
        }
    }

    // ---- 71: Zoom mit Easing ----
    public static final class Zoom extends Feature {
        private final FloatSetting zoomFov = add(new FloatSetting("Ziel-FOV", 30f, 10f, 60f));
        private final FloatSetting smoothing = add(new FloatSetting("Glaettung", 0.18f, 0.05f, 0.6f));
        private int baseFov = -1;
        private float current = -1f;
        private boolean active;

        public Zoom() {
            super("zoom", "Zoom", "Taste halten zum Zoomen, mit weichem Easing (Standard: C)", Category.CAMERA);
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            Minecraft mc = Minecraft.getInstance();
            boolean held = Keys.zoom != null && Keys.zoom.isDown() && mc.screen == null;
            if (held && !active) {
                baseFov = mc.options.fov().get();
                current = baseFov;
                active = true;
            }
            if (!active) {
                return;
            }
            float target = held ? zoomFov.get() : baseFov;
            current += (target - current) * smoothing.get();
            mc.options.fov().set(Math.round(current));
            if (!held && Math.abs(current - baseFov) < 0.6f) {
                mc.options.fov().set(baseFov);
                active = false;
            }
        }

        @Override
        protected void onDisable() {
            if (active && baseFov > 0) {
                Minecraft.getInstance().options.fov().set(baseFov);
            }
            active = false;
        }
    }

    // ---- 74: FOV-Dynamik (Sprint/Speed-Effekte) ----
    public static final class FovDynamics extends Feature {
        private final FloatSetting scale = add(new FloatSetting("Staerke", 0.3f, 0f, 1f));
        private double original = -1;

        public FovDynamics() {
            super("fov_dynamics", "FOV-Dynamik", "Staerke der FOV-Aenderung beim Sprinten", Category.CAMERA);
        }

        @Override
        protected void onEnable() {
            original = Minecraft.getInstance().options.fovEffectScale().get();
        }

        @Override
        protected void onTick(Minecraft mc) {
            mc.options.fovEffectScale().set((double) scale.get());
        }

        @Override
        protected void onDisable() {
            if (original >= 0) {
                Minecraft.getInstance().options.fovEffectScale().set(original);
            }
        }
    }

    // ---- 76: Screenshot-Modus ----
    public static final class ScreenshotMode extends Feature {
        public ScreenshotMode() {
            super("screenshot_mode", "Screenshot-Modus", "Taste blendet das ganze HUD ein/aus (Taste in den Steuerungen belegen)", Category.CAMERA);
        }

        @Override
        protected void onTick(Minecraft mc) {
            while (Keys.screenshotMode != null && Keys.screenshotMode.consumeClick()) {
                mc.options.hideGui = !mc.options.hideGui;
            }
        }

        @Override
        protected void onDisable() {
            Minecraft.getInstance().options.hideGui = false;
        }
    }

    // ---- 78: Bobbing-Schalter ----
    public static final class NoBobbing extends Feature {
        private boolean original = true;

        public NoBobbing() {
            super("no_bobbing", "Kein View-Bobbing", "Schaltet das Wackeln der Ansicht beim Gehen ab", Category.CAMERA);
        }

        @Override
        protected void onEnable() {
            original = Minecraft.getInstance().options.bobView().get();
            Minecraft.getInstance().options.bobView().set(false);
        }

        @Override
        protected void onDisable() {
            Minecraft.getInstance().options.bobView().set(original);
        }
    }
}
