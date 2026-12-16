package dev.voidvisuals.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudStyleTest {
    @Test
    void everyIconHasSaneSize() {
        for (HudStyle.Icon icon : HudStyle.Icon.values()) {
            assertTrue(icon.width() >= 5 && icon.width() <= 9, icon + " width");
            assertTrue(icon.height() >= 5 && icon.height() <= 7, icon + " height");
        }
    }

    @Test
    void approachMovesTowardsTargetWithoutOvershoot() {
        float v = 0f;
        for (int i = 0; i < 200; i++) {
            float next = HudStyle.approach(v, 10f, 8f, 0.016f);
            assertTrue(next >= v && next <= 10f);
            v = next;
        }
        assertEquals(10f, v, 0.05f);
    }

    @Test
    void approachIsFramerateIndependent() {
        float coarse = HudStyle.approach(0f, 1f, 5f, 0.1f);
        float fine = 0f;
        for (int i = 0; i < 10; i++) {
            fine = HudStyle.approach(fine, 1f, 5f, 0.01f);
        }
        assertEquals(coarse, fine, 0.001f);
    }
}
