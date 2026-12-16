package dev.voidvisuals.fx;

import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.gui.Ui;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.Set;

/**
 * Vorschau im Spiel: schliesst das Menue fuer ein paar Sekunden, schaltet das Modul bei Bedarf kurz ein
 * und spielt simulierte Ereignisse (Treffer, Kills, Schaden, Bewegung ...) ab. Danach ist alles wieder wie vorher.
 * Die simulierten Ereignisse aendern keine Statistik und senden nichts an den Server.
 */
public final class PreviewRunner {
    private PreviewRunner() {
    }

    public enum Plan { NONE, CONTINUOUS, HIT, STREAK, DAMAGE, MOVE, JUMP, LAND, SPLASH, LEVELUP, RESPAWN, SWING }

    private static final int TOTAL_TICKS = 140;

    private static final Set<String> NO_PREVIEW = Set.of("texture_mixer", "auto_update", "menu_look");
    private static final Set<String> THIRD_PERSON = Set.of("cosmetics", "name_badge", "own_nametag", "mod_users",
            "custom_cape", "player_aura", "rainbow_trail", "levelup_effect", "respawn_effect");

    private static final Map<String, Plan> PLANS = Map.ofEntries(
            Map.entry("hit_particles", Plan.HIT), Map.entry("crit_particles", Plan.HIT),
            Map.entry("damage_numbers", Plan.HIT), Map.entry("hit_marker", Plan.HIT),
            Map.entry("combo_counter", Plan.HIT), Map.entry("hit_sounds", Plan.HIT),
            Map.entry("kill_banner", Plan.STREAK), Map.entry("kill_sound", Plan.STREAK),
            Map.entry("kill_effect", Plan.STREAK), Map.entry("kill_effect_ex", Plan.STREAK),
            Map.entry("kill_flash", Plan.STREAK), Map.entry("kill_burst", Plan.STREAK),
            Map.entry("damage_flash", Plan.DAMAGE), Map.entry("damage_direction", Plan.DAMAGE),
            Map.entry("rainbow_trail", Plan.MOVE), Map.entry("walk_particles", Plan.MOVE),
            Map.entry("speed", Plan.MOVE), Map.entry("swing_trail", Plan.SWING),
            Map.entry("levelup_effect", Plan.LEVELUP), Map.entry("respawn_effect", Plan.RESPAWN));

    private static final Map<String, String> HINTS = Map.of(
            "mining_particles", "Baue selbst einen Block ab",
            "place_effect", "Setze selbst einen Block",
            "torch_flames", "Halte eine Fackel in der Hand",
            "zoom", "Halte die Zoom-Taste",
            "totem_pops", "Zeigt Pops, sobald jemand ein Totem verbraucht",
            "kill_tracker", "Zeigt echte Kills und Tode, die Vorschau zählt nicht mit");

    // laufender Zustand
    private static Feature active;
    private static Plan plan = Plan.NONE;
    private static Screen back;
    private static int age;
    private static boolean wasEnabled;
    private static CameraType oldCamera;

    public static Plan planOf(Feature f) {
        if (NO_PREVIEW.contains(f.getId())) {
            return Plan.NONE;
        }
        Plan p = PLANS.get(f.getId());
        if (p != null) {
            return p;
        }
        if (f instanceof ParticleFeature pf) {
            return switch (pf.getTrigger()) {
                case WALK -> Plan.MOVE;
                case JUMP -> Plan.JUMP;
                case LAND -> Plan.LAND;
                case SPLASH -> Plan.SPLASH;
                case HIT, CRIT_HIT -> Plan.HIT;
                case KILL -> Plan.STREAK;
                case SWING -> Plan.SWING;
                default -> Plan.CONTINUOUS;
            };
        }
        return Plan.CONTINUOUS;
    }

    public static boolean canPreview(Feature f) {
        return planOf(f) != Plan.NONE;
    }

    public static boolean isPreviewing(Feature f) {
        return active == f;
    }

    /** Startet die Vorschau. {@code returnTo} wird danach wieder geoeffnet. */
    public static void start(Feature f, Screen returnTo) {
        Minecraft mc = Minecraft.getInstance();
        Plan p = planOf(f);
        if (p == Plan.NONE) {
            Ui.toast("Für dieses Modul gibt es keine Vorschau");
            return;
        }
        if (mc.player == null || mc.level == null) {
            Ui.toast("Die Vorschau geht nur in einer Welt", Ui.WARN);
            return;
        }
        if (active != null) {
            restore(mc);
        }
        active = f;
        plan = p;
        back = returnTo;
        age = 0;
        wasEnabled = f.isEnabled();
        if (!wasEnabled) {
            f.setEnabled(true);
        }
        oldCamera = null;
        if (THIRD_PERSON.contains(f.getId()) || f.getCategory() == dev.voidvisuals.feature.Category.COSMETICS) {
            oldCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        mc.setScreen(null);
    }

    /** Vor dem PlayerState-Update aufrufen: legt fest, welches Ereignis im naechsten Tick simuliert wird. */
    public static void tick(Minecraft mc) {
        if (active == null) {
            return;
        }
        if (mc.player == null || mc.level == null) {
            restore(mc);
            return;
        }
        if (mc.screen != null) {
            // Esc (oder ein anderes Fenster): Vorschau beenden und zum Menue zurueck.
            finish(mc);
            return;
        }
        age++;
        PlayerState s = PlayerState.I;
        Vec3 spot = spot(mc);
        switch (plan) {
            case HIT -> {
                if (age % 20 == 0 && age >= 20 && age <= 100) {
                    s.simulate(PlayerState.SIM_HIT, spot, "Vorschau", 1);
                }
            }
            case STREAK -> {
                if (age == 20 || age == 50 || age == 80) {
                    s.simulate(PlayerState.SIM_KILL, spot, "Vorschau", age == 20 ? 1 : age == 50 ? 2 : 3);
                }
            }
            case DAMAGE -> {
                if (age == 20 || age == 70) {
                    s.simulate(PlayerState.SIM_DAMAGE, spot, "", 1);
                }
            }
            case MOVE -> s.simMove = true;
            case JUMP -> {
                if (age == 20 || age == 60) {
                    s.simulate(PlayerState.SIM_JUMP, spot, "", 1);
                }
            }
            case LAND -> {
                if (age == 20 || age == 60) {
                    s.simulate(PlayerState.SIM_LAND, spot, "", 1);
                }
            }
            case SPLASH -> {
                if (age == 20 || age == 60) {
                    s.simulate(PlayerState.SIM_SPLASH, spot, "", 1);
                }
            }
            case LEVELUP -> {
                if (age == 20) {
                    s.simulate(PlayerState.SIM_LEVEL, spot, "", 1);
                }
            }
            case RESPAWN -> {
                if (age == 20) {
                    s.simulate(PlayerState.SIM_RESPAWN, spot, "", 1);
                }
            }
            case SWING -> {
                if (age == 15 || age == 40 || age == 65 || age == 90) {
                    mc.player.swing(InteractionHand.MAIN_HAND);
                }
            }
            default -> {
            }
        }
        if (age == 10 && active instanceof CombatHud.ArmorBreakAlert alert) {
            alert.demo();
        }
        if (age >= TOTAL_TICKS) {
            finish(mc);
        }
    }

    /** Hinweiszeile unten waehrend der Vorschau. */
    public static void render(GuiGraphics g) {
        if (active == null) {
            return;
        }
        String hint = HINTS.getOrDefault(active.getId(), switch (plan) {
            case HIT -> "Simulierte Treffer";
            case STREAK -> "Simulierte Kills: 1, 2 und 3 in Folge";
            case DAMAGE -> "Simulierter Schaden";
            case MOVE -> "Simulierte Bewegung";
            case JUMP -> "Simulierte Sprünge";
            case LAND -> "Simulierte Landungen";
            case SPLASH -> "Simulierter Wassereintritt";
            case LEVELUP -> "Simulierter Level-Aufstieg";
            case RESPAWN -> "Simulierter Respawn";
            case SWING -> "Simulierte Schläge";
            default -> "Läuft live";
        });
        int left = Math.max(0, (TOTAL_TICKS - age + 19) / 20);
        String text = "Vorschau: " + active.getName() + "  |  " + hint + "  |  noch " + left + " s  |  Esc: zurück";
        int w = Draw.width(text) + 16;
        int x = g.guiWidth() / 2 - w / 2;
        int y = g.guiHeight() - 64;
        Draw.panel(g, x, y, w, 20);
        Draw.text(g, text, x + 8, y + 6, 0xFFFFFFFF);
        Draw.bar(g, x + 4, y + 17, w - 8, 2, age / (float) TOTAL_TICKS, 0xFF9D4EDD, 0xFFB388FF);
    }

    private static Vec3 spot(Minecraft mc) {
        Vec3 look = mc.player.getLookAngle();
        double len = Math.max(0.001, Math.hypot(look.x, look.z));
        return new Vec3(mc.player.getX() + look.x / len * 4.0, mc.player.getY(), mc.player.getZ() + look.z / len * 4.0);
    }

    private static void finish(Minecraft mc) {
        Screen target = back;
        restore(mc);
        if (mc.player != null && target != null) {
            mc.setScreen(target);
        }
    }

    private static void restore(Minecraft mc) {
        if (active != null && !wasEnabled) {
            active.setEnabled(false);
        }
        if (oldCamera != null && mc.options != null) {
            mc.options.setCameraType(oldCamera);
        }
        PlayerState.I.simMove = false;
        active = null;
        plan = Plan.NONE;
        back = null;
        oldCamera = null;
    }
}
