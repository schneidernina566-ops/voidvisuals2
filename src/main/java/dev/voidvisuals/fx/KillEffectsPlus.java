package dev.voidvisuals.fx;

import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.feature.FloatSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * 17 animierte Kill-Effekte. Alles ist rein optisch und nur fuer dich sichtbar:
 * Partikel und Toene entstehen lokal, es wird nichts an den Server gesendet und kein Block veraendert.
 */
public final class KillEffectsPlus extends Feature {
    public static final String[] NAMES = {
            "Blitz und Donner", "Grabstein", "Regenbogen-Feuerwerk", "Flammenspirale", "Herzring",
            "Rauchsäule", "Explosion (harmlos)", "Staubwolke", "Aufsteigende Seelen", "Totem-Burst",
            "Doppel-Helix", "Lichtstrahl", "Blut-Splash", "Expandierender Ring",
            "Void: Schwarzes Loch", "Void: Portal-Riss", "Void: Schatten-Wisps"};

    private final ChoiceSetting effect = add(new ChoiceSetting("Effekt", 0, NAMES));
    private final FloatSetting size = add(new FloatSetting("Größe", 1f, 0.5f, 2.5f));
    private final FloatSetting seconds = add(new FloatSetting("Dauer (s)", 1.5f, 0.5f, 4f));
    private final FloatSetting volume = add(new FloatSetting("Lautstärke", 0.5f, 0f, 1f));
    private final BoolSetting mobs = add(new BoolSetting("Auch bei Mobs", false));
    private final BoolSetting preview = add(new BoolSetting("Vorschau abspielen", false));

    private final List<Active> active = new ArrayList<>();
    private static final Random RND = new Random();

    public KillEffectsPlus() {
        super("kill_effect_ex", "Kill-Effekte Extra", "17 animierte Effekte am besiegten Gegner, inkl. Void-Effekte",
                Category.COMBAT);
    }

    @Override
    protected void onDisable() {
        active.clear();
    }

    @Override
    protected void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            active.clear();
            return;
        }
        if (preview.get()) {
            preview.set(false);
            Vec3 look = p.getLookAngle();
            Vec3 at = new Vec3(p.getX() + look.x * 4.0, p.getY(), p.getZ() + look.z * 4.0);
            spawn(mc, at, "Vorschau");
        }
        PlayerState s = PlayerState.I;
        if (s.killThisTick && s.killed != null && (mobs.get() || s.killed instanceof Player)) {
            spawn(mc, s.killed.position(), s.killed.getName().getString());
        }
        for (Iterator<Active> it = active.iterator(); it.hasNext(); ) {
            Active a = it.next();
            a.step(mc);
            if (++a.age > a.dur) {
                it.remove();
            }
        }
    }

    private void spawn(Minecraft mc, Vec3 at, String name) {
        if (active.size() >= 6) {
            active.remove(0);
        }
        int dur = Math.max(10, (int) (seconds.get() * 20f));
        active.add(new Active(effect.get(), at, dur, size.get(), volume.get(), name));
        Active a = active.get(active.size() - 1);
        a.start(mc);
    }

    // ------------------------------------------------------------------ Helfer
    private static void p(Minecraft mc, ParticleOptions o, double x, double y, double z, double vx, double vy, double vz) {
        mc.level.addParticle(o, x, y, z, vx, vy, vz);
    }

    private static ParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(rgb, size);
    }

    private static void sound(Minecraft mc, SoundEvent ev, float pitch, float vol) {
        if (vol > 0.01f) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ev, pitch, vol));
        }
    }

    // ------------------------------------------------------------------ Ein laufender Effekt
    private static final class Active {
        final int kind;
        final Vec3 base;
        final int dur;
        final double size;
        final float vol;
        final String name;
        int age;

        Active(int kind, Vec3 base, int dur, double size, float vol, String name) {
            this.kind = kind;
            this.base = base;
            this.dur = dur;
            this.size = size;
            this.vol = vol;
            this.name = name;
        }

        /** Einmaliges bei Beginn: Ton und Texteinblendung. */
        void start(Minecraft mc) {
            switch (kind) {
                case 0 -> sound(mc, SoundEvents.LIGHTNING_BOLT_THUNDER, 1f, vol);
                case 1 -> {
                    mc.gui.setOverlayMessage(Component.literal("† " + name + " †"), false);
                    sound(mc, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6f, vol * 0.8f);
                }
                case 6 -> sound(mc, SoundEvents.GENERIC_EXPLODE.value(), 1.2f, vol * 0.6f);
                case 9 -> sound(mc, SoundEvents.TOTEM_USE, 1f, vol * 0.7f);
                case 11 -> sound(mc, SoundEvents.BEACON_ACTIVATE, 1.4f, vol * 0.5f);
                case 14 -> sound(mc, SoundEvents.ENDER_DRAGON_GROWL, 0.5f, vol * 0.25f);
                case 15 -> sound(mc, SoundEvents.ZOMBIE_VILLAGER_CURE, 0.6f, vol * 0.4f);
                default -> {
                }
            }
        }

        void step(Minecraft mc) {
            double bx = base.x;
            double by = base.y;
            double bz = base.z;
            switch (kind) {
                case 0 -> lightning(mc, bx, by, bz);
                case 1 -> gravestone(mc, bx, by, bz);
                case 2 -> {
                    if (age < 8) {
                        p(mc, ParticleTypes.FIREWORK, bx, by + age * 0.55 * size, bz, 0, 0.02, 0);
                    } else if (age == 8) {
                        sound(mc, SoundEvents.FIREWORK_ROCKET_BLAST, 1f, vol * 0.6f);
                        for (int i = 0; i < 80; i++) {
                            double ax = RND.nextGaussian();
                            double ay = RND.nextGaussian();
                            double az = RND.nextGaussian();
                            double len = Math.max(0.001, Math.sqrt(ax * ax + ay * ay + az * az));
                            double sp = 0.28 * size;
                            p(mc, KillEffects.rainbowDust(i / 80f, 1.4f), bx, by + 4.4 * size, bz,
                                    ax / len * sp, ay / len * sp, az / len * sp);
                        }
                    }
                }
                case 3 -> {
                    for (int k = 0; k < 3; k++) {
                        double[] h = EffectMath.helixPoint(0, age * 3 + k, dur * 3, 0.8 * size, 2.6 * size);
                        p(mc, ParticleTypes.FLAME, bx + h[0], by + h[1], bz + h[2], 0, 0.01, 0);
                    }
                }
                case 4 -> {
                    if (age % 3 == 0) {
                        double r = (0.6 + 0.8 * EffectMath.easeOut((double) age / dur)) * size;
                        for (int i = 0; i < 10; i++) {
                            double a = i * Math.PI * 2 / 10 + age * 0.15;
                            p(mc, ParticleTypes.HEART, bx + Math.cos(a) * r, by + 1.0 + age * 0.02, bz + Math.sin(a) * r, 0, 0.02, 0);
                        }
                    }
                }
                case 5 -> {
                    for (int i = 0; i < 3; i++) {
                        p(mc, ParticleTypes.LARGE_SMOKE, bx + (RND.nextDouble() - 0.5) * 0.4 * size, by + 0.1,
                                bz + (RND.nextDouble() - 0.5) * 0.4 * size, 0, 0.09 * size, 0);
                    }
                }
                case 6 -> {
                    if (age == 0) {
                        p(mc, ParticleTypes.EXPLOSION, bx, by + 0.9, bz, 0, 0, 0);
                        for (int i = 0; i < 24; i++) {
                            double a = i * Math.PI * 2 / 24;
                            p(mc, ParticleTypes.POOF, bx, by + 0.6, bz, Math.cos(a) * 0.25 * size, 0.05, Math.sin(a) * 0.25 * size);
                        }
                    }
                }
                case 7 -> {
                    if (age < 6) {
                        for (int i = 0; i < 8; i++) {
                            double a = RND.nextDouble() * Math.PI * 2;
                            double sp = (0.08 + RND.nextDouble() * 0.12) * size;
                            p(mc, ParticleTypes.CLOUD, bx, by + 0.2, bz, Math.cos(a) * sp, 0.02, Math.sin(a) * sp);
                        }
                    }
                }
                case 8 -> {
                    for (int i = 0; i < 2; i++) {
                        p(mc, ParticleTypes.SOUL, bx + (RND.nextDouble() - 0.5) * 1.4 * size, by + RND.nextDouble() * 0.5,
                                bz + (RND.nextDouble() - 0.5) * 1.4 * size, 0, 0.07, 0);
                    }
                }
                case 9 -> {
                    if (age == 0) {
                        for (int i = 0; i < 70; i++) {
                            p(mc, ParticleTypes.TOTEM_OF_UNDYING, bx, by + 1.0, bz,
                                    RND.nextGaussian() * 0.35 * size, RND.nextGaussian() * 0.35 * size + 0.2,
                                    RND.nextGaussian() * 0.35 * size);
                        }
                    }
                }
                case 10 -> {
                    for (int strand = 0; strand < 2; strand++) {
                        for (int k = 0; k < 2; k++) {
                            double[] h = EffectMath.helixPoint(strand, age * 2 + k, dur * 2, 0.7 * size, 3.0 * size);
                            p(mc, strand == 0 ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
                                    bx + h[0], by + h[1], bz + h[2], 0, 0, 0);
                        }
                    }
                }
                case 11 -> {
                    if (age < dur - 4) {
                        for (double y = 0; y < 16.0 * size; y += 0.6) {
                            p(mc, ParticleTypes.END_ROD, bx + (RND.nextDouble() - 0.5) * 0.15, by + y,
                                    bz + (RND.nextDouble() - 0.5) * 0.15, 0, 0, 0);
                        }
                    }
                }
                case 12 -> {
                    if (age == 0) {
                        for (int i = 0; i < 46; i++) {
                            p(mc, dust(0xA00000, 1.2f), bx, by + 1.0, bz, (RND.nextDouble() - 0.5) * 0.35 * size,
                                    0.05 + RND.nextDouble() * 0.18 * size, (RND.nextDouble() - 0.5) * 0.35 * size);
                        }
                    }
                }
                case 13 -> {
                    double r = EffectMath.ringRadius(age, dur, 3.5 * size);
                    int n = Math.max(12, (int) (r * 10));
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n;
                        p(mc, age % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK,
                                bx + Math.cos(a) * r, by + 0.2, bz + Math.sin(a) * r, 0, 0, 0);
                    }
                }
                case 14 -> blackHole(mc, bx, by, bz);
                case 15 -> rift(mc, bx, by, bz);
                case 16 -> wisps(mc, bx, by, bz);
                default -> {
                }
            }
        }

        private void lightning(Minecraft mc, double bx, double by, double bz) {
            if (age > 6 || age % 2 != 0) {
                return;
            }
            List<double[]> path = EffectMath.lightningPath(RND, 14.0 * size, 12, 2.2);
            for (int i = 0; i + 1 < path.size(); i++) {
                double[] a = path.get(i);
                double[] b = path.get(i + 1);
                for (int k = 0; k < 4; k++) {
                    double t = k / 4.0;
                    p(mc, ParticleTypes.ELECTRIC_SPARK, bx + Mth.lerp(t, a[0], b[0]), by + Mth.lerp(t, a[1], b[1]),
                            bz + Mth.lerp(t, a[2], b[2]), 0, 0, 0);
                }
            }
            if (age == 0) {
                sound(mc, SoundEvents.LIGHTNING_BOLT_IMPACT, 1f, vol * 0.7f);
                for (int i = 0; i < 20; i++) {
                    p(mc, ParticleTypes.END_ROD, bx, by + 0.2, bz, (RND.nextDouble() - 0.5) * 0.5,
                            RND.nextDouble() * 0.3, (RND.nextDouble() - 0.5) * 0.5);
                }
            }
        }

        private void gravestone(Minecraft mc, double bx, double by, double bz) {
            LocalPlayer me = mc.player;
            double dx = me.getX() - bx;
            double dz = me.getZ() - bz;
            double len = Math.max(0.001, Math.hypot(dx, dz));
            // Der Stein steht quer zur Blickrichtung des Spielers, damit man die Vorderseite sieht.
            double ux = -dz / len;
            double uz = dx / len;
            List<double[]> outline = EffectMath.gravestone(8, 0.9 * size, 1.4 * size);
            for (int i = 0; i < 14; i++) {
                double[] pt = outline.get(RND.nextInt(outline.size()));
                p(mc, dust(0x9A9AA6, 1.0f), bx + ux * pt[0], by + pt[1], bz + uz * pt[0], 0, 0, 0);
            }
            // Kreuz in der Mitte
            double cy = by + 0.8 * size;
            for (int i = 0; i < 4; i++) {
                double t = RND.nextDouble() - 0.5;
                p(mc, dust(0xD0D0DA, 0.8f), bx, cy + t * 0.55 * size, bz, 0, 0, 0);
                p(mc, dust(0xD0D0DA, 0.8f), bx + ux * t * 0.4 * size, cy + 0.15 * size, bz + uz * t * 0.4 * size, 0, 0, 0);
            }
            if (age % 4 == 0) {
                p(mc, ParticleTypes.SOUL, bx + (RND.nextDouble() - 0.5) * 0.6, by + 0.1, bz + (RND.nextDouble() - 0.5) * 0.6,
                        0, 0.04, 0);
            }
        }

        private void blackHole(Minecraft mc, double bx, double by, double bz) {
            for (int i = 0; i < 18; i++) {
                double[] q = EffectMath.implodePoint(i, 18, age, dur, 3.6 * size);
                p(mc, dust(i % 3 == 0 ? 0x5A189A : 0x10002B, 1.5f), bx + q[0], by + q[1], bz + q[2], 0, 0, 0);
            }
            p(mc, ParticleTypes.SMOKE, bx, by + 0.9, bz, 0, 0, 0);
            if (age == dur) {
                sound(mc, SoundEvents.GENERIC_EXPLODE.value(), 0.5f, vol * 0.4f);
                for (int i = 0; i < 50; i++) {
                    p(mc, ParticleTypes.REVERSE_PORTAL, bx, by + 0.9, bz, RND.nextGaussian() * 0.3,
                            RND.nextGaussian() * 0.3, RND.nextGaussian() * 0.3);
                }
            }
        }

        private void rift(Minecraft mc, double bx, double by, double bz) {
            double open = EffectMath.easeOut(Math.min(1.0, age / 8.0));
            double h = 2.4 * size * open;
            for (int i = 0; i < 10; i++) {
                double y = RND.nextDouble() * h;
                double wob = Math.sin(y * 3.0 + age * 0.4) * 0.12 * size;
                p(mc, dust(RND.nextBoolean() ? 0xB388FF : 0x7C4DFF, 1.1f), bx + wob, by + y, bz, 0, 0, 0);
            }
            for (int i = 0; i < 4; i++) {
                p(mc, ParticleTypes.PORTAL, bx + (RND.nextDouble() - 0.5) * 1.2 * size, by + RND.nextDouble() * h,
                        bz + (RND.nextDouble() - 0.5) * 1.2 * size, 0, 0, 0);
            }
        }

        private void wisps(Minecraft mc, double bx, double by, double bz) {
            double shrink = 1.0 - 0.5 * EffectMath.clamp01((double) age / dur);
            for (int k = 0; k < 3; k++) {
                double a = age * 0.22 + k * 2.094;
                double r = 0.95 * size * shrink;
                double y = 0.5 + k * 0.55 + Math.sin(age * 0.12 + k) * 0.25;
                double x = bx + Math.cos(a) * r;
                double z = bz + Math.sin(a) * r;
                p(mc, dust(0x240046, 1.6f), x, by + y, z, 0, 0, 0);
                p(mc, ParticleTypes.SMOKE, x, by + y, z, 0, 0.02, 0);
                if (age % 3 == 0) {
                    p(mc, dust(0x9D4EDD, 0.9f), x, by + y + 0.1, z, 0, 0, 0);
                }
            }
        }
    }
}
