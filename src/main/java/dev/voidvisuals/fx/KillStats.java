package dev.voidvisuals.fx;

import com.google.gson.JsonObject;

/**
 * Kill-Statistik: Kills, Tode, beste Serie. Zwei Staende: diese Sitzung und gespeichert (gesamt).
 * Reine Logik, die Datei wird vom Feature gelesen und geschrieben.
 */
public final class KillStats {
    private long totalKills;
    private long totalDeaths;
    private int totalBest;
    private int sessionKills;
    private int sessionDeaths;
    private int sessionBest;

    public void onKill(int streakNow) {
        totalKills++;
        sessionKills++;
        totalBest = Math.max(totalBest, streakNow);
        sessionBest = Math.max(sessionBest, streakNow);
    }

    public void onDeath() {
        totalDeaths++;
        sessionDeaths++;
    }

    public void resetSession() {
        sessionKills = 0;
        sessionDeaths = 0;
        sessionBest = 0;
    }

    public long totalKills() {
        return totalKills;
    }

    public long totalDeaths() {
        return totalDeaths;
    }

    public int totalBest() {
        return totalBest;
    }

    public int sessionKills() {
        return sessionKills;
    }

    public int sessionDeaths() {
        return sessionDeaths;
    }

    public int sessionBest() {
        return sessionBest;
    }

    /** K/D: bei 0 Toden zaehlt die Kill-Zahl selbst (kein Teilen durch 0). */
    public static double ratio(long kills, long deaths) {
        return deaths <= 0 ? kills : (double) kills / deaths;
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("kills", totalKills);
        o.addProperty("deaths", totalDeaths);
        o.addProperty("bestStreak", totalBest);
        return o;
    }

    /** Liest gespeicherte Werte; fehlende oder kaputte Felder werden zu 0. */
    public static KillStats fromJson(JsonObject o) {
        KillStats s = new KillStats();
        if (o == null) {
            return s;
        }
        s.totalKills = Math.max(0L, readLong(o, "kills"));
        s.totalDeaths = Math.max(0L, readLong(o, "deaths"));
        s.totalBest = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, readLong(o, "bestStreak")));
        return s;
    }

    private static long readLong(JsonObject o, String key) {
        try {
            return o.has(key) ? o.get(key).getAsLong() : 0L;
        } catch (RuntimeException e) {
            return 0L;
        }
    }
}
