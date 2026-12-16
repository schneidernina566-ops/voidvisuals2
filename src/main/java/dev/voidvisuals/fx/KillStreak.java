package dev.voidvisuals.fx;

/**
 * Zaehlt Kills und Multi-Kills. Reine Logik ohne Minecraft-Klassen, damit sie testbar ist.
 * Ein Multi-Kill ist eine Serie von Kills mit hoechstens {@link #WINDOW_MS} Abstand.
 */
public final class KillStreak {
    public static final long WINDOW_MS = 4000L;

    private int total;
    private int streak;
    private int multi;
    private long lastKill;

    /** Registriert einen Kill und liefert die aktuelle Multi-Kill-Stufe (1 = einzelner Kill). */
    public int onKill(long nowMs) {
        if (multi > 0 && nowMs - lastKill <= WINDOW_MS) {
            multi++;
        } else {
            multi = 1;
        }
        lastKill = nowMs;
        total++;
        streak++;
        return multi;
    }

    /** Eigener Tod: die Serie ohne Tod ist vorbei, das Multi-Kill-Fenster auch. */
    public void onDeath() {
        streak = 0;
        multi = 0;
    }

    public void reset() {
        total = 0;
        streak = 0;
        multi = 0;
        lastKill = 0L;
    }

    public int total() {
        return total;
    }

    public int streak() {
        return streak;
    }

    public int multi() {
        return multi;
    }

    public static String title(int multi) {
        return switch (multi) {
            case 0, 1 -> "KILL";
            case 2 -> "DOUBLE KILL";
            case 3 -> "TRIPLE KILL";
            case 4 -> "QUAD KILL";
            case 5 -> "PENTA KILL";
            default -> "RAMPAGE x" + multi;
        };
    }
}
