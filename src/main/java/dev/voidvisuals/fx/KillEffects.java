package dev.voidvisuals.fx;

import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.ColorSetting;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.feature.FloatSetting;
import dev.voidvisuals.fx.ParticleShapes.P;
import dev.voidvisuals.fx.ParticleShapes.Shape;
import dev.voidvisuals.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Random;
import java.util.function.Supplier;

/**
 * Kill-Effekte und weitere rein optische Effekte. Alles laeuft clientseitig: Partikel,
 * Overlays und Toene, die nur du siehst und hoerst. Kein Feature hier aendert Spielwerte.
 */
public final class KillEffects {
    private KillEffects() {
    }

    private static final Random RND = new Random();

    /** Spawnt ein Partikelmuster relativ zu {@code base}. */
    static void shape(Minecraft mc, Vec3 base, Shape shape, int count, Supplier<ParticleOptions> particle) {
        if (mc.level == null) {
            return;
        }
        for (P p : ParticleShapes.generate(shape, count, RND)) {
            mc.level.addParticle(particle.get(), base.x + p.x(), base.y + p.y(), base.z + p.z(), p.vx(), p.vy(), p.vz());
        }
    }

    static ParticleOptions rainbowDust(float hue, float size) {
        return new DustParticleOptions(Mth.hsvToRgb(hue - (float) Math.floor(hue), 0.85f, 1f), size);
    }

    // ------------------------------------------------------------------ Kill-Effekt
    private static final String[] KILL_STYLES = {"Seelen", "Feuerwerk", "Blitz-Funken", "Totem", "Herzen",
            "Flammen", "Eis", "Kirschblüten", "Konfetti", "Explosion"};

    static ParticleOptions killParticle(String style) {
        return switch (style) {
            case "Feuerwerk" -> ParticleTypes.FIREWORK;
            case "Blitz-Funken" -> ParticleTypes.ELECTRIC_SPARK;
            case "Totem" -> ParticleTypes.TOTEM_OF_UNDYING;
            case "Herzen" -> ParticleTypes.HEART;
            case "Flammen" -> ParticleTypes.FLAME;
            case "Eis" -> ParticleTypes.SNOWFLAKE;
            case "Kirschblüten" -> ParticleTypes.CHERRY_LEAVES;
            case "Konfetti" -> rainbowDust(RND.nextFloat(), 1.4f);
            case "Explosion" -> ParticleTypes.POOF;
            default -> ParticleTypes.SOUL;
        };
    }

    public static final class KillEffect extends Feature {
        private final ChoiceSetting style = add(new ChoiceSetting("Stil", 0, KILL_STYLES));
        private final ChoiceSetting pattern = add(new ChoiceSetting("Muster", 0, Shape.labels()));
        private final FloatSetting amount = add(new FloatSetting("Menge", 30f, 8f, 80f));
        private final BoolSetting scaleWithMulti = add(new BoolSetting("Bei Multi-Kills verstärken", true));

        public KillEffect() {
            super("kill_effect", "Kill-Effekt", "Partikel-Muster am besiegten Gegner (Säule, Ring, Spirale ...)",
                    Category.COMBAT);
        }

        @Override
        protected void onTick(Minecraft mc) {
            PlayerState s = PlayerState.I;
            if (!s.killThisTick || s.killPos() == null) {
                return;
            }
            int n = (int) amount.get().floatValue();
            if (scaleWithMulti.get()) {
                n = Math.min(120, (int) (n * (1f + 0.4f * (Math.max(1, s.killMulti) - 1))));
            }
            String st = style.selected();
            Shape sh = Shape.values()[pattern.get()];
            shape(mc, s.killPos(), sh, n, () -> killParticle(st));
        }
    }

    // ------------------------------------------------------------------ Kill-Banner
    public static final class KillBanner extends Feature {
        private final ColorSetting color = add(new ColorSetting("Farbe", 0xFFFF5252));
        private final BoolSetting rainbow = add(new BoolSetting("Regenbogen", false));
        private final FloatSetting size = add(new FloatSetting("Größe", 2.4f, 1f, 4f));
        private String title = "";
        private String victim = "";
        private long born;

        public KillBanner() {
            super("kill_banner", "Kill-Banner", "Großer Schriftzug mit Multi-Kill-Titel (Double, Triple ...)",
                    Category.COMBAT);
        }

        @Override
        protected void onTick(Minecraft mc) {
            PlayerState s = PlayerState.I;
            if (s.killThisTick && s.killPos() != null) {
                title = KillStreak.title(s.killMulti);
                victim = s.killName();
                born = System.currentTimeMillis();
            }
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            if (title.isEmpty()) {
                return;
            }
            float age = (System.currentTimeMillis() - born) / 1000f;
            if (age > 2.2f) {
                return;
            }
            float pop = age < 0.25f ? 1f + 0.5f * (1f - age / 0.25f) : 1f;
            float alpha = age > 1.6f ? 1f - (age - 1.6f) / 0.6f : 1f;
            float scale = size.get() * pop;
            int w = Draw.width(title);
            int cx = g.guiWidth() / 2;
            int y = (int) (g.guiHeight() * 0.2f);

            int tone = rainbow.get() ? Theme.rainbow(Draw.seconds() * 0.8f, 0.8f) : color.get();
            // Schein hinter dem Titel und eine Linie, die aufgeht
            dev.voidvisuals.gui.Ui.halo(g, cx, y + 4 * scale, 18f * scale, tone, 0.22f * alpha);
            int line = (int) (w * scale * 0.9f * dev.voidvisuals.gui.Ui.outCubic(age / 0.3f));
            int ly = y + (int) (10 * scale) + 1;
            g.fillGradient(cx - line / 2, ly, cx + line / 2, ly + 1, Draw.alpha(tone, alpha), Draw.alpha(tone, alpha * 0.4f));
            g.pose().pushMatrix();
            g.pose().translate(cx, y);
            g.pose().scale(scale, scale);
            if (rainbow.get()) {
                int x = -w / 2;
                for (int i = 0; i < title.length(); i++) {
                    String ch = String.valueOf(title.charAt(i));
                    int col = Draw.alpha(Theme.rainbow(Draw.seconds() * 0.8f + i * 0.06f, 0.8f), alpha);
                    Minecraft.getInstance();
                    Draw.text(g, ch, x, 0, col);
                    x += Draw.width(ch);
                }
            } else {
                Draw.text(g, title, -w / 2, 0, Draw.alpha(color.get(), alpha));
            }
            g.pose().popMatrix();

            if (!victim.isEmpty()) {
                int sw = Draw.width(victim) + dev.voidvisuals.hud.HudStyle.Icon.SWORD.width() + 20;
                int sy = y + (int) (10 * scale) + 6;
                dev.voidvisuals.hud.HudStyle.card(g, cx - sw / 2, sy, sw, 16, tone, alpha);
                dev.voidvisuals.hud.HudStyle.icon(g, dev.voidvisuals.hud.HudStyle.Icon.SWORD, cx - sw / 2 + 7, sy + 4,
                        Draw.alpha(tone, alpha));
                Draw.text(g, victim, cx - sw / 2 + 7 + dev.voidvisuals.hud.HudStyle.Icon.SWORD.width() + 5, sy + 4,
                        Draw.alpha(0xFFFFFFFF, alpha));
            }
        }
    }

    // ------------------------------------------------------------------ Kill-Flash
    public static final class KillFlash extends Feature {
        private final ColorSetting color = add(new ColorSetting("Farbe", 0xFFFFFFFF));
        private final FloatSetting strength = add(new FloatSetting("Stärke", 0.25f, 0.05f, 0.8f));
        private float flash;

        public KillFlash() {
            super("kill_flash", "Kill-Flash", "Kurzer Farbblitz über den ganzen Bildschirm bei einem Kill",
                    Category.COMBAT);
        }

        @Override
        protected void onTick(Minecraft mc) {
            flash = Math.max(0f, flash - 0.1f);
            if (PlayerState.I.killThisTick) {
                flash = 1f;
            }
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            if (flash > 0f) {
                g.fill(0, 0, g.guiWidth(), g.guiHeight(), Draw.alpha(color.get(), flash * strength.get()));
                Draw.vignette(g, color.get(), flash * 0.5f, 60);
            }
        }
    }

    // ------------------------------------------------------------------ Kill-Sound
    private static final String[] SOUND_NAMES = {"Level-Up", "Erfahrung", "Kristall", "Feuerwerk", "Totem", "Donner"};

    private static SoundEvent sound(String name) {
        return switch (name) {
            case "Erfahrung" -> SoundEvents.EXPERIENCE_ORB_PICKUP;
            case "Kristall" -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case "Feuerwerk" -> SoundEvents.FIREWORK_ROCKET_BLAST;
            case "Totem" -> SoundEvents.TOTEM_USE;
            case "Donner" -> SoundEvents.LIGHTNING_BOLT_THUNDER;
            default -> SoundEvents.PLAYER_LEVELUP;
        };
    }

    public static final class KillSound extends Feature {
        private final ChoiceSetting which = add(new ChoiceSetting("Ton", 0, SOUND_NAMES));
        private final FloatSetting pitch = add(new FloatSetting("Tonhöhe", 1f, 0.5f, 2f));
        private final FloatSetting volume = add(new FloatSetting("Lautstärke", 0.6f, 0.1f, 1f));

        public KillSound() {
            super("kill_sound", "Kill-Sound", "Eigener Ton bei einem Kill, steigt bei Multi-Kills an (nur für dich hörbar)",
                    Category.COMBAT);
        }

        @Override
        protected void onTick(Minecraft mc) {
            PlayerState s = PlayerState.I;
            if (!s.killThisTick) {
                return;
            }
            int step = Math.max(s.killMulti, Math.min(12, s.kills.streak()));
            float p = Mth.clamp(pitch.get() * (1f + 0.06f * (Math.max(1, step) - 1)), 0.5f, 2f);
            mc.getSoundManager().play(SimpleSoundInstance.forUI(sound(which.selected()), p, volume.get()));
        }
    }

    // ------------------------------------------------------------------ Hit-Marker
    public static final class HitMarker extends Feature {
        private final ColorSetting hitColor = add(new ColorSetting("Farbe Treffer", 0xFFFFFFFF));
        private final ColorSetting killColor = add(new ColorSetting("Farbe Kill", 0xFFFF3030));
        private float life;
        private boolean kill;

        public HitMarker() {
            super("hit_marker", "Hit-Marker", "Kleines X am Fadenkreuz bei Treffern, rot bei Kills", Category.COMBAT);
        }

        @Override
        protected void onTick(Minecraft mc) {
            life = Math.max(0f, life - 0.2f);
            PlayerState s = PlayerState.I;
            if (s.hitThisTick) {
                life = 1f;
                kill = s.killThisTick;
            }
        }

        @Override
        protected void onRender(GuiGraphics g, float td) {
            if (life <= 0f) {
                return;
            }
            int cx = g.guiWidth() / 2;
            int cy = g.guiHeight() / 2;
            int gap = kill ? 5 : 4;
            int len = kill ? 8 : 5;
            int c = Draw.alpha(kill ? killColor.get() : hitColor.get(), life);
            for (int i = 0; i < len; i++) {
                int o = gap + i;
                g.fill(cx + o, cy + o, cx + o + 2, cy + o + 2, c);
                g.fill(cx - o - 2, cy + o, cx - o, cy + o + 2, c);
                g.fill(cx + o, cy - o - 2, cx + o + 2, cy - o, c);
                g.fill(cx - o - 2, cy - o - 2, cx - o, cy - o, c);
            }
        }
    }

    // ------------------------------------------------------------------ Aura
    private static final String[] AURA_STYLES = {"Flammen", "Seelen", "End-Rod", "Herzen", "Verzauberung", "Regenbogen", "Void", "Glut", "Frost", "Nebel"};

    public static final class Aura extends Feature {
        private final ChoiceSetting style = add(new ChoiceSetting("Stil", 1, AURA_STYLES));
        private final FloatSetting radius = add(new FloatSetting("Radius", 0.8f, 0.4f, 1.6f));
        private final FloatSetting speed = add(new FloatSetting("Tempo", 1f, 0.4f, 3f));
        private final BoolSetting firstPerson = add(new BoolSetting("In 1. Person zeigen", false));

        public Aura() {
            super("player_aura", "Aura", "Umlaufende Partikel um deinen Spieler (nur für dich sichtbar)",
                    Category.COSMETICS);
        }

        private ParticleOptions particle(long t) {
            return switch (style.selected()) {
                case "Flammen" -> ParticleTypes.FLAME;
                case "End-Rod" -> ParticleTypes.END_ROD;
                case "Herzen" -> ParticleTypes.HEART;
                case "Verzauberung" -> ParticleTypes.ENCHANT;
                case "Regenbogen" -> rainbowDust(t * 0.02f, 1.1f);
                case "Void" -> t % 2 == 0 ? new DustParticleOptions(0x3C096C, 1.4f) : ParticleTypes.PORTAL;
                case "Glut" -> t % 3 == 0 ? ParticleTypes.FLAME : new DustParticleOptions(0xFF6A00, 1.1f);
                case "Frost" -> t % 2 == 0 ? ParticleTypes.SNOWFLAKE : new DustParticleOptions(0xB3E5FC, 1.0f);
                case "Nebel" -> new DustParticleOptions(new int[]{0x7C4DFF, 0xE040FB, 0x40C4FF}[(int) (t % 3)], 1.2f);
                default -> ParticleTypes.SOUL_FIRE_FLAME;
            };
        }

        @Override
        protected void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null || mc.level == null) {
                return;
            }
            if (!firstPerson.get() && mc.options.getCameraType().isFirstPerson()) {
                return;
            }
            long t = PlayerState.I.tick;
            double sp = speed.get();
            double ang = t * 0.25 * sp;
            double y = (Math.sin(t * 0.06 * sp) + 1.0) * 0.9;
            double r = radius.get();
            for (int k = 0; k < 2; k++) {
                double a = ang + k * Math.PI;
                mc.level.addParticle(particle(t), p.getX() + Math.cos(a) * r, p.getY() + y, p.getZ() + Math.sin(a) * r,
                        0, 0.005, 0);
            }
        }
    }

    // ------------------------------------------------------------------ Regenbogen-Spur
    public static final class RainbowTrail extends Feature {
        private final ChoiceSetting mode = add(new ChoiceSetting("Farbe", 0, "Regenbogen", "Eigene Farbe"));
        private final ColorSetting color = add(new ColorSetting("Eigene Farbe", 0xFF7C4DFF));
        private final FloatSetting amount = add(new FloatSetting("Menge", 2f, 1f, 6f));

        public RainbowTrail() {
            super("rainbow_trail", "Farbspur", "Farbige Partikelspur hinter dir beim Laufen und Fliegen",
                    Category.COSMETICS);
        }

        @Override
        protected void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            PlayerState s = PlayerState.I;
            if (p == null || mc.level == null || s.speed < 0.8) {
                return;
            }
            int n = (int) amount.get().floatValue();
            for (int i = 0; i < n; i++) {
                ParticleOptions opt = mode.get() == 0
                        ? rainbowDust(s.tick * 0.02f + i * 0.03f, 1.2f)
                        : new DustParticleOptions(color.get() & 0xFFFFFF, 1.2f);
                mc.level.addParticle(opt, p.getX() + (RND.nextDouble() - 0.5) * 0.4, p.getY() + 0.1 + RND.nextDouble() * 0.3,
                        p.getZ() + (RND.nextDouble() - 0.5) * 0.4, 0, 0, 0);
            }
        }
    }

    // ------------------------------------------------------------------ Level-Up-Effekt
    public static final class LevelUpEffect extends Feature {
        private final FloatSetting amount = add(new FloatSetting("Menge", 36f, 10f, 80f));

        public LevelUpEffect() {
            super("levelup_effect", "Level-Up-Effekt", "Funken-Spirale um dich, wenn du ein XP-Level aufsteigst",
                    Category.COSMETICS);
        }

        @Override
        protected void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null || !PlayerState.I.leveledUp) {
                return;
            }
            int n = (int) amount.get().floatValue();
            shape(mc, p.position(), Shape.SPIRAL, n, () -> ParticleTypes.END_ROD);
            shape(mc, p.position(), Shape.RING, n / 2, () -> ParticleTypes.FIREWORK);
        }
    }

    // ------------------------------------------------------------------ Respawn-Effekt
    public static final class RespawnEffect extends Feature {
        private final FloatSetting amount = add(new FloatSetting("Menge", 30f, 10f, 80f));

        public RespawnEffect() {
            super("respawn_effect", "Respawn-Effekt", "Totem-Säule, wenn du wieder ins Spiel kommst",
                    Category.COSMETICS);
        }

        @Override
        protected void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null || !PlayerState.I.respawned) {
                return;
            }
            shape(mc, p.position(), Shape.COLUMN, (int) amount.get().floatValue(), () -> ParticleTypes.TOTEM_OF_UNDYING);
        }
    }

    /** Hilfsmethode fuer Tests und andere Features: Name des getoeteten Ziels. */
    static String nameOf(LivingEntity e) {
        return e == null ? "" : e.getName().getString();
    }
}
