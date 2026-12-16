package dev.voidvisuals.cosmetics;

import dev.voidvisuals.cosmetics.CosmeticCatalog.Slot;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CosmeticCatalogTest {
    @Test
    void idsAreUniqueAndLowercase() {
        Set<String> seen = new HashSet<>();
        for (CosmeticCatalog.Def d : CosmeticCatalog.ALL) {
            assertTrue(seen.add(d.id()), "doppelt: " + d.id());
            assertTrue(d.id().matches("[a-z_]{1,24}"), d.id());
        }
    }

    @Test
    void everySlotHasEntries() {
        for (Slot s : Slot.values()) {
            assertTrue(CosmeticCatalog.of(s).size() >= 2, s.name());
        }
        assertEquals(18, CosmeticCatalog.ALL.size());
    }

    @Test
    void validForRejectsWrongSlotAndUnknownIds() {
        assertEquals("halo", CosmeticCatalog.validFor(Slot.HEAD, "halo"));
        assertNull(CosmeticCatalog.validFor(Slot.WINGS, "halo"));
        assertNull(CosmeticCatalog.validFor(Slot.HEAD, "nope"));
        assertNull(CosmeticCatalog.validFor(Slot.HEAD, null));
    }

    @Test
    void slotKeysRoundTrip() {
        for (Slot s : Slot.values()) {
            assertEquals(s, Slot.ofKey(s.key()));
        }
        assertNull(Slot.ofKey("x"));
    }
}
