package dev.voidvisuals.cosmetics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class CapeGeneratorTest {
    @Test
    void regionIsOpaqueAndRestTransparent() {
        for (int p = 0; p < CapeGenerator.PATTERNS.length; p++) {
            int[] px = CapeGenerator.render(p, 0x112233, 0xCCDDEE, 1);
            assertEquals(CapeGenerator.W * CapeGenerator.H, px.length);
            for (int y = 0; y < CapeGenerator.H; y++) {
                for (int x = 0; x < CapeGenerator.W; x++) {
                    boolean inside = x < CapeGenerator.REGION_W && y < CapeGenerator.REGION_H;
                    int alpha = px[y * CapeGenerator.W + x] >>> 24;
                    assertEquals(inside ? 0xFF : 0, alpha, "Muster " + p + " bei " + x + "," + y);
                }
            }
        }
    }

    @Test
    void sameInputGivesSamePicture() {
        assertArrayEquals(CapeGenerator.render(0, 0x101010, 0x9D4EDD, 5), CapeGenerator.render(0, 0x101010, 0x9D4EDD, 5));
    }

    @Test
    void variantChangesStars() {
        assertNotEquals(java.util.Arrays.hashCode(CapeGenerator.render(0, 0x101010, 0x9D4EDD, 1)),
                java.util.Arrays.hashCode(CapeGenerator.render(0, 0x101010, 0x9D4EDD, 2)));
    }

    @Test
    void checkerAlternates() {
        int[] px = CapeGenerator.render(4, 0xFF0000, 0x0000FF, 0);
        assertEquals(0xFFFF0000, px[0]);
        assertEquals(0xFF0000FF, px[2]);
    }

    @Test
    void mixEndpoints() {
        assertEquals(0x102030, CapeGenerator.mix(0x102030, 0xFFFFFF, 0f));
        assertEquals(0xFFFFFF, CapeGenerator.mix(0x102030, 0xFFFFFF, 1f));
    }

    @Test
    void pngNameIsSanitized() {
        assertEquals("a.png", CapeGenerator.safePngName("../../etc/a.png"));
        assertEquals("", CapeGenerator.safePngName("a.txt"));
        assertEquals("", CapeGenerator.safePngName(".png"));
        assertEquals("", CapeGenerator.safePngName(null));
    }
}
