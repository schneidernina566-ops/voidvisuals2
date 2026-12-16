package dev.voidvisuals.fx;

import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.Feature;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreviewPlanTest {
    private static Feature dummy(String id) {
        return new Feature(id, id, "test", Category.values()[0]) { };
    }

    @Test
    void killModulesGetStreakPlan() {
        assertEquals(PreviewRunner.Plan.STREAK, PreviewRunner.planOf(dummy("kill_effect_ex")));
        assertEquals(PreviewRunner.Plan.STREAK, PreviewRunner.planOf(dummy("kill_banner")));
    }

    @Test
    void hitModulesGetHitPlan() {
        assertEquals(PreviewRunner.Plan.HIT, PreviewRunner.planOf(dummy("damage_numbers")));
        assertEquals(PreviewRunner.Plan.HIT, PreviewRunner.planOf(dummy("hit_sounds")));
    }

    @Test
    void damageModulesGetDamagePlan() {
        assertEquals(PreviewRunner.Plan.DAMAGE, PreviewRunner.planOf(dummy("damage_flash")));
        assertEquals(PreviewRunner.Plan.DAMAGE, PreviewRunner.planOf(dummy("damage_direction")));
    }

    @Test
    void modulesWithoutSimulationAreContinuous() {
        assertEquals(PreviewRunner.Plan.CONTINUOUS, PreviewRunner.planOf(dummy("fps")));
        assertEquals(PreviewRunner.Plan.CONTINUOUS, PreviewRunner.planOf(dummy("vignette")));
        assertTrue(PreviewRunner.canPreview(dummy("brightness")));
    }

    @Test
    void settingsOnlyModulesHaveNoPreview() {
        assertFalse(PreviewRunner.canPreview(dummy("texture_mixer")));
        assertFalse(PreviewRunner.canPreview(dummy("auto_update")));
    }
}
