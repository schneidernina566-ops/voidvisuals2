package dev.voidvisuals.fx;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatLogicTest {

    @Test
    void comboCountsHitsInsideWindow() {
        ComboTracker c = new ComboTracker(3000);
        c.onHit(1000);
        c.onHit(2000);
        c.onHit(4500);
        assertEquals(3, c.current(4600));
        assertEquals(3, c.best());
    }

    @Test
    void comboResetsAfterWindowAndKeepsBest() {
        ComboTracker c = new ComboTracker(3000);
        c.onHit(0);
        c.onHit(1000);
        assertEquals(0, c.current(10_000));
        c.onHit(10_000);
        assertEquals(1, c.current(10_001));
        assertEquals(2, c.best());
    }

    @Test
    void damageBreaksCombo() {
        ComboTracker c = new ComboTracker(3000);
        c.onHit(0);
        c.onHit(500);
        c.onDamageTaken();
        assertEquals(0, c.current(600));
        assertEquals(2, c.best());
    }

    @Test
    void statsSeparateSessionAndTotal() {
        KillStats s = KillStats.fromJson(null);
        s.onKill(1);
        s.onKill(2);
        s.onDeath();
        assertEquals(2, s.sessionKills());
        assertEquals(1, s.sessionDeaths());
        assertEquals(2, s.totalBest());
        s.resetSession();
        assertEquals(0, s.sessionKills());
        assertEquals(2, s.totalKills());
    }

    @Test
    void statsRoundTripAndBrokenInput() {
        KillStats s = new KillStats();
        s.onKill(3);
        s.onDeath();
        KillStats back = KillStats.fromJson(s.toJson());
        assertEquals(1, back.totalKills());
        assertEquals(1, back.totalDeaths());
        assertEquals(3, back.totalBest());
        assertEquals(0, back.sessionKills());

        JsonObject bad = new JsonObject();
        bad.addProperty("kills", "kaputt");
        bad.addProperty("deaths", -5);
        KillStats safe = KillStats.fromJson(bad);
        assertEquals(0, safe.totalKills());
        assertEquals(0, safe.totalDeaths());
    }

    @Test
    void ratioDoesNotDivideByZero() {
        assertEquals(7.0, KillStats.ratio(7, 0));
        assertEquals(2.5, KillStats.ratio(5, 2));
    }

    @Test
    void ringGrowsAndStopsAtMax() {
        assertEquals(0.0, EffectMath.ringRadius(0, 20, 4.0), 1e-9);
        assertEquals(4.0, EffectMath.ringRadius(20, 20, 4.0), 1e-9);
        assertTrue(EffectMath.ringRadius(5, 20, 4.0) > EffectMath.ringRadius(2, 20, 4.0));
        assertEquals(4.0, EffectMath.ringRadius(99, 20, 4.0), 1e-9);
    }

    @Test
    void helixRisesAndKeepsRadius() {
        double[] a = EffectMath.helixPoint(0, 0, 40, 1.0, 3.0);
        double[] b = EffectMath.helixPoint(0, 40, 40, 1.0, 3.0);
        assertEquals(0.0, a[1], 1e-9);
        assertEquals(3.0, b[1], 1e-9);
        assertEquals(1.0, Math.hypot(b[0], b[2]), 1e-9);
    }

    @Test
    void helixStrandsAreOpposite() {
        double[] a = EffectMath.helixPoint(0, 7, 40, 1.0, 3.0);
        double[] b = EffectMath.helixPoint(1, 7, 40, 1.0, 3.0);
        assertEquals(-a[0], b[0], 1e-9);
        assertEquals(-a[2], b[2], 1e-9);
    }

    @Test
    void implodeEndsAtCenter() {
        double[] start = EffectMath.implodePoint(3, 20, 0, 30, 4.0);
        double[] end = EffectMath.implodePoint(3, 20, 30, 30, 4.0);
        assertEquals(4.0, Math.hypot(start[0], start[2]), 1e-9);
        assertEquals(0.0, Math.hypot(end[0], end[2]), 1e-9);
    }

    @Test
    void lightningHitsTargetAtGround() {
        List<double[]> path = EffectMath.lightningPath(new Random(1), 12.0, 10, 2.0);
        assertEquals(11, path.size());
        assertEquals(12.0, path.get(0)[1], 1e-9);
        double[] last = path.get(path.size() - 1);
        assertEquals(0.0, last[0], 1e-9);
        assertEquals(0.0, last[1], 1e-9);
        assertEquals(0.0, last[2], 1e-9);
    }

    @Test
    void gravestoneStaysInsideItsBox() {
        for (double[] p : EffectMath.gravestone(6, 0.8, 1.3)) {
            assertTrue(Math.abs(p[0]) <= 0.4 + 1e-9);
            assertTrue(p[1] >= -1e-9 && p[1] <= 1.3 + 1e-9);
        }
    }
}
