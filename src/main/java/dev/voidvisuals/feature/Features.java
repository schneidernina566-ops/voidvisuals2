package dev.voidvisuals.feature;

import dev.voidvisuals.fx.Clarity;
import dev.voidvisuals.fx.CombatHud;
import dev.voidvisuals.fx.HitSounds;
import dev.voidvisuals.fx.KillEffects;
import dev.voidvisuals.fx.KillEffectsPlus;
import dev.voidvisuals.fx.ParticleFeature;
import dev.voidvisuals.fx.ParticleFeature.Trigger;
import dev.voidvisuals.fx.ScreenEffects;
import dev.voidvisuals.hud.CrosshairFeature;
import dev.voidvisuals.hud.HudStyle;
import dev.voidvisuals.hud.HudTextWidget;
import dev.voidvisuals.hud.HudWidgets;
import dev.voidvisuals.mixer.MixerFeature;
import dev.voidvisuals.cosmetics.CosmeticsFeature;
import dev.voidvisuals.net.ModUsersFeature;
import dev.voidvisuals.net.NameBadgeFeature;
import dev.voidvisuals.update.AutoUpdateFeature;
import net.minecraft.client.player.LocalPlayer;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Registriert alle Features. Eine Zeile pro Feature, damit die Liste leicht zu pruefen ist. */
public final class Features {
    private Features() {
    }

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");

    public static CrosshairFeature crosshair;

    private static int pingMs(net.minecraft.client.Minecraft mc) {
        var conn = mc.getConnection();
        var info = conn == null || mc.player == null ? null : conn.getPlayerInfo(mc.player.getUUID());
        return info == null ? 0 : info.getLatency();
    }

    /** "minecraft:dark_forest" wird zu "Dark Forest". */
    static String prettyBiome(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        StringBuilder sb = new StringBuilder();
        for (String part : path.split("_")) {
            if (part.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }

    public static void registerAll(FeatureRegistry r) {
        // ---- Texture-Mixer (1-15) ----
        r.register(new MixerFeature());

        // ---- HUD (16-30) ----
        r.register(new HudWidgets.HotbarHighlight());                       // 16
        r.register(new HudWidgets.Vitals());                                // 17
        r.register(new HudWidgets.Armor());                                 // 18
        r.register(new HudTextWidget("coordinates", "Koordinaten",          // 19
                "XYZ-Position und Blickrichtung", 0.01f, 0.2f, HudStyle.Icon.PIN, mc -> {
            LocalPlayer p = mc.player;
            return String.format("%.1f / %.1f / %.1f  %s", p.getX(), p.getY(), p.getZ(), p.getDirection().getName());
        }, null));
        r.register(new HudTextWidget("biome", "Biom", "Name des aktuellen Bioms", 0.01f, 0.25f,
                HudStyle.Icon.LEAF, mc -> prettyBiome(mc.level.getBiome(mc.player.blockPosition()).getRegisteredName()),
                null));  // 19
        r.register(new HudTextWidget("fps", "FPS", "Bilder pro Sekunde, Symbol faerbt sich nach Leistung",
                0.01f, 0.01f, HudStyle.Icon.BOLT, mc -> mc.getFps() + " FPS",
                mc -> mc.getFps() >= 60 ? 0xFF62E6A0 : mc.getFps() >= 30 ? 0xFFFFC857 : 0xFFFF6E6E));  // 20
        r.register(new HudTextWidget("ping", "Ping", "Latenz zum Server, Balken zeigen die Qualitaet", 0.08f, 0.01f,
                HudStyle.Icon.SIGNAL, mc -> pingMs(mc) + " ms",
                mc -> pingMs(mc) < 80 ? 0xFF62E6A0 : pingMs(mc) < 200 ? 0xFFFFC857 : 0xFFFF6E6E));   // 20
        r.register(new HudWidgets.Effects());                               // 21
        r.register(new HudWidgets.Keystrokes());                            // 22
        r.register(new HudWidgets.ItemCounter());                           // 23
        r.register(new HudWidgets.Compass());                               // 24
        r.register(new HudTextWidget("clock", "Uhrzeit",                    // 25
                "Echtzeit und Ingame-Zeit", 0.01f, 0.3f, HudStyle.Icon.CLOCK, mc -> {
            long t = (mc.level.getDayTime() + 6000L) % 24000L;
            return String.format("%s | Ingame %02d:%02d", LocalTime.now().format(CLOCK), t / 1000, (t % 1000) * 60 / 1000);
        }, null));
        r.register(new HudTextWidget("speed", "Geschwindigkeit",            // 26
                "Bewegungstempo in Bloecken pro Sekunde", 0.01f, 0.35f, HudStyle.Icon.ARROW,
                mc -> String.format("%.1f Bloecke/s", dev.voidvisuals.fx.PlayerState.I.speed), null));
        r.register(new HudWidgets.XpBar());                                 // 27

        // ---- Kampf-Optik (31-40) ----
        r.register(new ParticleFeature("hit_particles", "Treffer-Partikel", "Partikel, wenn du ein Ziel triffst",
                Category.COMBAT, Trigger.HIT, "ENCHANTED_HIT"));            // 31
        r.register(new ScreenEffects.DamageNumbers());                      // 32
        r.register(new ScreenEffects.DamageFlash());                        // 33
        r.register(new ScreenEffects.LowHealthVignette());                  // 34
        r.register(new ParticleFeature("kill_burst", "Kill-Partikelburst", "Grosser Partikelausbruch bei einem Kill",
                Category.COMBAT, Trigger.KILL, "FIREWORK"));                // 35
        r.register(new ScreenEffects.ComboCounter());                       // 36
        r.register(new ParticleFeature("crit_particles", "Crit-Partikel", "Extra-Partikel bei Treffern im Fallen",
                Category.COMBAT, Trigger.CRIT_HIT, "CRIT"));                // 37
        r.register(new ParticleFeature("swing_trail", "Waffen-Swing-Trail", "Partikelspur beim Schwingen",
                Category.COMBAT, Trigger.SWING, "ELECTRIC_SPARK"));         // 39
        r.register(new ScreenEffects.DamageDirection());                    // 40

        // ---- Kill-Effekte und weitere Effekte (105+) ----
        r.register(new KillEffects.KillEffect());                           // 105
        r.register(new KillEffects.KillBanner());                           // 106
        r.register(new KillEffects.KillFlash());                            // 107
        r.register(new KillEffects.KillSound());                            // 108
        r.register(new KillEffects.HitMarker());                            // 109
        r.register(new HudTextWidget("kill_counter", "Kill-Zaehler",        // 110
                "Kills, Serie ohne Tod und Multi-Kill", 0.01f, 0.4f, HudStyle.Icon.SWORD, mc ->
                "Kills " + dev.voidvisuals.fx.PlayerState.I.kills.total()
                        + " | Serie " + dev.voidvisuals.fx.PlayerState.I.kills.streak(), null));
        r.register(new KillEffects.Aura());                                 // 111
        r.register(new KillEffects.RainbowTrail());                         // 112
        r.register(new KillEffects.LevelUpEffect());                        // 113
        r.register(new KillEffects.RespawnEffect());                        // 114
        r.register(new KillEffectsPlus());                                  // 115
        r.register(new HitSounds());                                        // 116
        r.register(new CombatHud.PvpHud());                                 // 117
        r.register(new CombatHud.TotemWarning());                           // 118
        r.register(new CombatHud.ArmorBreakAlert());                        // 119
        r.register(new CombatHud.TotemPopCounter());                        // 120
        r.register(new CombatHud.EnemyHud());                               // 121
        r.register(new CombatHud.KillTracker());                            // 122
        r.register(new Clarity.CpvpClarity());                              // 123
        r.register(new Clarity.ParticleFilter());                           // 124
        r.register(new Clarity.Brightness());                               // 125
        r.register(new Clarity.FpsBoost());                                 // 126

        // ---- Partikel und Welt (41-49) ----
        r.register(new ParticleFeature("walk_particles", "Lauf-Partikel", "Partikel unter deinen Fuessen beim Laufen",
                Category.WORLD, Trigger.WALK, "CLOUD"));                    // 41
        r.register(new ParticleFeature("jump_particles", "Sprung-Partikel", "Partikel beim Abspringen",
                Category.WORLD, Trigger.JUMP, "POOF"));                     // 42
        r.register(new ParticleFeature("land_dust", "Landungs-Staub", "Staubwolke beim Landen",
                Category.WORLD, Trigger.LAND, "CLOUD"));                    // 43
        r.register(new ParticleFeature("mining_particles", "Blockabbau-Partikel", "Zusatzpartikel beim Abbauen",
                Category.WORLD, Trigger.MINING, "CRIT"));                   // 44
        r.register(new ParticleFeature("place_effect", "Platzier-Effekt", "Funken beim Setzen von Bloecken",
                Category.WORLD, Trigger.PLACE, "END_ROD"));                 // 45
        r.register(new ParticleFeature("water_splash", "Wasser-Splash", "Extra-Spritzer beim Eintauchen",
                Category.WORLD, Trigger.SPLASH, "SNOWFLAKE"));              // 46
        r.register(new ParticleFeature("torch_flames", "Fackel-Flammen", "Flammen an der Fackel in deiner Hand",
                Category.WORLD, Trigger.TORCH, "FLAME"));                   // 48
        r.register(new ParticleFeature("ambient_glow", "Schwebe-Partikel", "Gluehwuermchen-Effekt um dich herum",
                Category.WORLD, Trigger.AMBIENT, "END_ROD"));              // 49

        // ---- Items und Namen (64/101-104) ----
        r.register(new HudWidgets.OwnNameTag());                            // 64 (HUD-Variante)
        r.register(new ModUsersFeature());                                  // 101-104

        // ---- Kamera (71-78) ----
        r.register(new ScreenEffects.Zoom());                               // 71
        r.register(new ScreenEffects.FovDynamics());                        // 74
        r.register(new ScreenEffects.ScreenshotMode());                     // 76
        r.register(new ScreenEffects.NoBobbing());                          // 78

        // ---- Auto-Update ----
        r.register(new dev.voidvisuals.gui.MenuSettings());
        r.register(new AutoUpdateFeature());
        r.register(new NameBadgeFeature());
        r.register(new CosmeticsFeature());
        r.register(new dev.voidvisuals.cosmetics.CapeFeature());

        // ---- Menues und UI (89) ----
        crosshair = new CrosshairFeature();
        r.register(crosshair);                                              // 89

        // ---- Post-Processing (92, 93, 96, 97, 98) ----
        r.register(new ScreenEffects.Vignette());                           // 92
        r.register(new ScreenEffects.ColorFilter());                        // 93, 96, 97 (Naeherung)
        r.register(new ScreenEffects.TimeTint());                           // 98
    }
}
