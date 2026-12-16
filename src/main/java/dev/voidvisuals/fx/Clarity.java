package dev.voidvisuals.fx;

import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.feature.FloatSetting;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;

/**
 * Klarheit und Leistung: Toene und Overlays ausblenden, Partikel begrenzen, Helligkeit, FPS-Boost.
 * Die Mixins lesen nur die Schalter in dieser Klasse. Es wird nichts am Spielgeschehen veraendert.
 */
public final class Clarity {
    private Clarity() {
    }

    // Schalter fuer die Mixins (nur auf dem Client-Thread geschrieben und gelesen)
    public static volatile boolean muteTotemSound;
    public static volatile boolean muteExplosionSound;
    public static volatile boolean hideTotemAnimation;
    public static volatile boolean hideFireOverlay;
    public static volatile boolean hideWaterOverlay;
    public static volatile boolean hidePumpkinOverlay;
    public static volatile boolean hidePowderSnowOverlay;

    public static volatile boolean filterActive;
    public static volatile boolean hideExplosions;
    public static volatile boolean hideSmoke;
    public static volatile boolean hideFlames;
    public static volatile int particleCap;
    private static int particlesThisTick;

    /** true = Partikel wird nicht erzeugt. Zaehlt pro Tick fuer die Obergrenze. */
    public static boolean shouldDrop(ParticleOptions o) {
        if (!filterActive) {
            return false;
        }
        ParticleType<?> t = o.getType();
        if (hideExplosions && (t == ParticleTypes.EXPLOSION || t == ParticleTypes.EXPLOSION_EMITTER)) {
            return true;
        }
        if (hideSmoke && (t == ParticleTypes.SMOKE || t == ParticleTypes.LARGE_SMOKE)) {
            return true;
        }
        if (hideFlames && (t == ParticleTypes.FLAME || t == ParticleTypes.SOUL_FIRE_FLAME)) {
            return true;
        }
        return particleCap > 0 && ++particlesThisTick > particleCap;
    }

    /** Ob eine Pfadangabe zu einem Sound gehoert, der stumm geschaltet werden soll. */
    public static boolean isMuted(String soundPath) {
        if (soundPath == null) {
            return false;
        }
        if (muteTotemSound && soundPath.equals("item.totem.use")) {
            return true;
        }
        return muteExplosionSound && soundPath.equals("entity.generic.explode");
    }

    /** true, wenn ein Kamera-Overlay mit diesem Texturpfad ausgeblendet werden soll. */
    public static boolean hidesOverlay(String path) {
        if (path == null) {
            return false;
        }
        return (hidePumpkinOverlay && path.contains("pumpkinblur"))
                || (hidePowderSnowOverlay && path.contains("powder_snow"));
    }

    static void newTick() {
        particlesThisTick = 0;
    }

    static void resetAll() {
        muteTotemSound = false;
        muteExplosionSound = false;
        hideTotemAnimation = false;
        hideFireOverlay = false;
        hideWaterOverlay = false;
        hidePumpkinOverlay = false;
        hidePowderSnowOverlay = false;
        filterActive = false;
        hideExplosions = false;
        hideSmoke = false;
        hideFlames = false;
        particleCap = 0;
    }

    // ------------------------------------------------------------------ CPvP-Klarheit
    public static final class CpvpClarity extends Feature {
        private final BoolSetting totemSound = add(new BoolSetting("Totem-Ton stumm", true));
        private final BoolSetting explosionSound = add(new BoolSetting("Explosions-Ton stumm", true));
        private final BoolSetting totemAnim = add(new BoolSetting("Totem-Animation ausblenden", true));
        private final BoolSetting fire = add(new BoolSetting("Feuer-Overlay ausblenden", true));
        private final BoolSetting water = add(new BoolSetting("Unterwasser-Overlay ausblenden", false));
        private final BoolSetting pumpkin = add(new BoolSetting("Kürbis-Overlay ausblenden", true));
        private final BoolSetting snow = add(new BoolSetting("Pulverschnee-Overlay ausblenden", false));

        public CpvpClarity() {
            super("cpvp_clarity", "CPvP-Klarheit", "Weniger Ablenkung: Totem-/Explosions-Ton und Overlays ausblenden",
                    Category.COMBAT);
        }

        @Override
        protected void onTick(Minecraft mc) {
            muteTotemSound = totemSound.get();
            muteExplosionSound = explosionSound.get();
            hideTotemAnimation = totemAnim.get();
            hideFireOverlay = fire.get();
            hideWaterOverlay = water.get();
            hidePumpkinOverlay = pumpkin.get();
            hidePowderSnowOverlay = snow.get();
        }

        @Override
        protected void onDisable() {
            muteTotemSound = false;
            muteExplosionSound = false;
            hideTotemAnimation = false;
            hideFireOverlay = false;
            hideWaterOverlay = false;
            hidePumpkinOverlay = false;
            hidePowderSnowOverlay = false;
        }
    }

    // ------------------------------------------------------------------ Partikel-Filter
    public static final class ParticleFilter extends Feature {
        private final FloatSetting cap = add(new FloatSetting("Max. Partikel pro Tick (0 = unbegrenzt)", 150f, 0f, 600f));
        private final BoolSetting explosions = add(new BoolSetting("Explosions-Partikel aus", true));
        private final BoolSetting smoke = add(new BoolSetting("Rauch aus", false));
        private final BoolSetting flames = add(new BoolSetting("Flammen aus", false));

        public ParticleFilter() {
            super("particle_filter", "Partikel-Filter", "Begrenzt Partikel und blendet Explosionen, Rauch oder Flammen aus",
                    Category.COMBAT);
        }

        @Override
        protected void onTick(Minecraft mc) {
            newTick();
            filterActive = true;
            particleCap = (int) cap.get().floatValue();
            hideExplosions = explosions.get();
            hideSmoke = smoke.get();
            hideFlames = flames.get();
        }

        @Override
        protected void onDisable() {
            filterActive = false;
            particleCap = 0;
            hideExplosions = false;
            hideSmoke = false;
            hideFlames = false;
        }
    }

    // ------------------------------------------------------------------ Helligkeit
    public static final class Brightness extends Feature {
        private final FloatSetting percent = add(new FloatSetting("Helligkeit (%)", 100f, 10f, 100f));
        private Double original;

        public Brightness() {
            super("brightness", "Helligkeit", "Setzt die Helligkeit (10-100 %) und stellt sie beim Ausschalten wieder her",
                    Category.WORLD);
        }

        @Override
        protected void onEnable() {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options != null) {
                original = mc.options.gamma().get();
            }
        }

        @Override
        protected void onTick(Minecraft mc) {
            double target = Math.max(0.1, Math.min(1.0, percent.get() / 100.0));
            if (Math.abs(mc.options.gamma().get() - target) > 0.001) {
                mc.options.gamma().set(target);
            }
        }

        @Override
        protected void onDisable() {
            Minecraft mc = Minecraft.getInstance();
            if (original != null && mc.options != null) {
                mc.options.gamma().set(original);
            }
            original = null;
        }
    }

    // ------------------------------------------------------------------ FPS-Boost
    public static final class FpsBoost extends Feature {
        private final BoolSetting cullDistance = add(new BoolSetting("Renderdistanz begrenzen", false));
        private final FloatSetting maxDistance = add(new FloatSetting("Max. Renderdistanz (Chunks)", 12f, 4f, 32f));

        private Boolean oldVsync;
        private Boolean oldShadows;
        private Integer oldFps;
        private Integer oldBlend;
        private Integer oldDistance;
        private CloudStatus oldClouds;

        public FpsBoost() {
            super("fps_boost", "FPS-Boost", "VSync, FPS-Limit, Schatten, Wolken und Biom-Übergang aus. Beim Ausschalten wie vorher",
                    Category.WORLD);
        }

        @Override
        protected void onEnable() {
            Minecraft mc = Minecraft.getInstance();
            var o = mc.options;
            if (o == null) {
                return;
            }
            oldVsync = o.enableVsync().get();
            oldShadows = o.entityShadows().get();
            oldFps = o.framerateLimit().get();
            oldBlend = o.biomeBlendRadius().get();
            oldClouds = o.cloudStatus().get();
            oldDistance = o.renderDistance().get();
            o.enableVsync().set(false);
            o.entityShadows().set(false);
            o.framerateLimit().set(260);
            o.biomeBlendRadius().set(0);
            o.cloudStatus().set(CloudStatus.OFF);
        }

        @Override
        protected void onTick(Minecraft mc) {
            if (cullDistance.get()) {
                int max = (int) maxDistance.get().floatValue();
                if (mc.options.renderDistance().get() > max) {
                    mc.options.renderDistance().set(max);
                }
            }
        }

        @Override
        protected void onDisable() {
            Minecraft mc = Minecraft.getInstance();
            var o = mc.options;
            if (o == null || oldVsync == null) {
                return;
            }
            o.enableVsync().set(oldVsync);
            o.entityShadows().set(oldShadows);
            o.framerateLimit().set(oldFps);
            o.biomeBlendRadius().set(oldBlend);
            o.cloudStatus().set(oldClouds);
            if (oldDistance != null) {
                o.renderDistance().set(oldDistance);
            }
            oldVsync = null;
        }
    }
}
