package dev.voidvisuals.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.voidvisuals.fx.ParticleShapes.P;
import dev.voidvisuals.fx.ParticleShapes.Shape;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class KillStreakTest {
    @Test
    void multiKillWithinWindowCounts() {
        KillStreak k = new KillStreak();
        assertEquals(1, k.onKill(1000));
        assertEquals(2, k.onKill(3000));
        assertEquals(3, k.onKill(3000 + KillStreak.WINDOW_MS));
        assertEquals(3, k.total());
        assertEquals(3, k.streak());
    }

    @Test
    void gapResetsMultiButNotStreak() {
        KillStreak k = new KillStreak();
        k.onKill(0);
        assertEquals(1, k.onKill(KillStreak.WINDOW_MS + 1));
        assertEquals(2, k.streak());
    }

    @Test
    void deathResetsStreakAndMultiButKeepsTotal() {
        KillStreak k = new KillStreak();
        k.onKill(0);
        k.onKill(100);
        k.onDeath();
        assertEquals(0, k.streak());
        assertEquals(0, k.multi());
        assertEquals(2, k.total());
        assertEquals(1, k.onKill(200));
    }

    @Test
    void titles() {
        assertEquals("KILL", KillStreak.title(1));
        assertEquals("DOUBLE KILL", KillStreak.title(2));
        assertEquals("PENTA KILL", KillStreak.title(5));
        assertEquals("RAMPAGE x8", KillStreak.title(8));
    }

    @Test
    void everyShapeGeneratesRequestedCount() {
        for (Shape s : Shape.values()) {
            List<P> pts = ParticleShapes.generate(s, 30, new Random(1));
            assertEquals(30, pts.size(), s.name());
        }
        assertEquals(200, ParticleShapes.generate(Shape.RING, 9999, new Random(1)).size());
        assertEquals(0, ParticleShapes.generate(Shape.RING, -5, new Random(1)).size());
    }

    @Test
    void ringPointsLieOnRadius() {
        for (P p : ParticleShapes.generate(Shape.RING, 16, new Random(2))) {
            assertEquals(0.9, Math.hypot(p.x(), p.z()), 1e-9);
        }
    }

    @Test
    void columnRisesAndFountainGoesUp() {
        List<P> col = ParticleShapes.generate(Shape.COLUMN, 20, new Random(3));
        for (int i = 1; i < col.size(); i++) {
            assertTrue(col.get(i).y() >= col.get(i - 1).y());
        }
        for (P p : ParticleShapes.generate(Shape.FOUNTAIN, 20, new Random(4))) {
            assertTrue(p.vy() > 0.3);
        }
    }

    @Test
    void burstHasUniformSpeed() {
        for (P p : ParticleShapes.generate(Shape.BURST, 40, new Random(5))) {
            assertEquals(0.22, Math.sqrt(p.vx() * p.vx() + p.vy() * p.vy() + p.vz() * p.vz()), 1e-9);
        }
    }

    @Test
    void labelsMatchEnum() {
        assertEquals(Shape.values().length, Shape.labels().length);
    }
}
