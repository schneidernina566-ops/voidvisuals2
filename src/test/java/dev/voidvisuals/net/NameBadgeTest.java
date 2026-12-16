package dev.voidvisuals.net;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NameBadgeTest {
    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @Test
    void ownNameAlwaysGetsTheStarWhenFeatureIsOn() {
        assertTrue(NameBadge.shouldShow(me, me, true, false));
    }

    @Test
    void otherPlayersOnlyWhenKnownAsModUsers() {
        assertTrue(NameBadge.shouldShow(other, me, true, true));
        assertFalse(NameBadge.shouldShow(other, me, true, false));
    }

    @Test
    void nothingWhenFeatureIsOff() {
        assertFalse(NameBadge.shouldShow(me, me, false, true));
        assertFalse(NameBadge.shouldShow(other, me, false, true));
    }

    @Test
    void backendUuidIsLowercaseWithoutDashes() {
        UUID u = UUID.fromString("AB12CD34-0000-4000-8000-00000000FFEE");
        org.junit.jupiter.api.Assertions.assertEquals("ab12cd34000040008000" + "00000000ffee", ModUsersFeature.backendUuid(u));
    }
}
