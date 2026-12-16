package dev.voidvisuals.fx;

/**
 * Zaehlt Treffer in Folge. Reine Logik ohne Minecraft-Klassen, damit sie testbar ist.
 * Die Combo reisst ab, wenn das Zeitfenster ablaeuft oder du Schaden nimmst.
 */
public final class ComboTracker {
    private final long windowMs;
    private int combo;
    private int best;
    private long last;

    public ComboTracker(long windowMs) {
        this.windowMs = windowMs;
    }

    public void onHit(long now) {
        if (combo > 0 && now - last > windowMs) {
            combo = 0;
        }
        combo++;
        last = now;
        best = Math.max(best, combo);
    }

    public void onDamageTaken() {
        combo = 0;
    }

    /** Aktuelle Combo; 0, wenn das Zeitfenster abgelaufen ist. */
    public int current(long now) {
        return combo > 0 && now - last <= windowMs ? combo : 0;
    }

    /** Wie viel vom Zeitfenster noch uebrig ist (1 = gerade getroffen, 0 = abgelaufen). */
    public float windowLeft(long now) {
        if (combo <= 0) {
            return 0f;
        }
        return Math.max(0f, 1f - (now - last) / (float) windowMs);
    }

    public int best() {
        return best;
    }

    public void reset() {
        combo = 0;
        best = 0;
        last = 0;
    }
}
