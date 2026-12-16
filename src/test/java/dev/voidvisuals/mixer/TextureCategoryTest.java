package dev.voidvisuals.mixer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextureCategoryTest {
    private static TextureCategory c(String rel) {
        return TextureCategory.of("assets/minecraft/textures/" + rel);
    }

    @Test
    void sortsItems() {
        assertEquals(TextureCategory.SWORDS, c("item/diamond_sword.png"));
        assertEquals(TextureCategory.SWORDS, c("item/netherite_axe.png"));
        assertEquals(TextureCategory.RANGED, c("item/crossbow_standby.png"));
        assertEquals(TextureCategory.ARMOR_ITEMS, c("item/iron_chestplate.png"));
        assertEquals(TextureCategory.TOOLS, c("item/diamond_pickaxe.png"));
        assertEquals(TextureCategory.FOOD, c("item/golden_apple.png"));
        assertEquals(TextureCategory.ITEMS_OTHER, c("item/stick.png"));
    }

    @Test
    void sortsBlocksAndFire() {
        assertEquals(TextureCategory.FIRE_LIGHT, c("block/fire_0.png"));
        assertEquals(TextureCategory.ORES, c("block/diamond_ore.png"));
        assertEquals(TextureCategory.WOOD_PLANTS, c("block/oak_log.png"));
        assertEquals(TextureCategory.STONE_EARTH, c("block/cobblestone.png"));
        assertEquals(TextureCategory.BLOCKS_OTHER, c("block/crafting_table_top.png"));
    }

    @Test
    void sortsOtherFolders() {
        assertEquals(TextureCategory.SKY_WEATHER, c("environment/sun.png"));
        assertEquals(TextureCategory.PARTICLES, c("particle/flame.png"));
        assertEquals(TextureCategory.HUD, c("gui/sprites/hud/hotbar.png"));
        assertEquals(TextureCategory.GLINT, c("misc/enchanted_glint_item.png"));
        assertEquals(TextureCategory.PLAYER, c("entity/player/wide/steve.png"));
        assertEquals(TextureCategory.CHESTS, c("entity/chest/normal.png"));
        assertEquals(TextureCategory.MOBS, c("entity/zombie/zombie.png"));
        assertEquals(TextureCategory.EFFECTS, c("mob_effect/speed.png"));
    }

    @Test
    void displayNameIsReadable() {
        assertEquals("Fire 0", TextureCategory.displayName("assets/minecraft/textures/block/fire_0.png"));
        assertEquals("Diamond Sword", TextureCategory.displayName("assets/minecraft/textures/item/diamond_sword.png"));
    }
}
