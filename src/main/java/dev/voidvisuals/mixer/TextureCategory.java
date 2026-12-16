package dev.voidvisuals.mixer;

import java.util.Locale;

/** Sortiert Texturen in Kategorien fuer die Texturen-Ansicht (links in Abschnitten gruppiert). */
public enum TextureCategory {
    SWORDS("KAMPF", "Schwerter & Aexte"),
    RANGED("KAMPF", "Boegen & Pfeile"),
    ARMOR_ITEMS("KAMPF", "Ruestung (Items)"),
    ARMOR_WORN("KAMPF", "Ruestung (Koerper)"),

    FIRE_LIGHT("BLOECKE", "Feuer & Licht"),
    ORES("BLOECKE", "Erze & Mineralien"),
    WOOD_PLANTS("BLOECKE", "Holz & Pflanzen"),
    STONE_EARTH("BLOECKE", "Steine & Erde"),
    BLOCKS_OTHER("BLOECKE", "Weitere Bloecke"),

    SKY_WEATHER("WELT", "Himmel & Wetter"),
    PARTICLES("WELT", "Partikel"),
    MOBS("WELT", "Mobs"),
    PLAYER("WELT", "Spieler & Skins"),
    CHESTS("WELT", "Truhen & Behaelter"),

    HUD("OBERFLAECHE", "HUD & Menues"),
    EFFECTS("OBERFLAECHE", "Effekte"),
    GLINT("OBERFLAECHE", "Glanz & Overlays"),
    FONT("OBERFLAECHE", "Schrift"),
    PAINTINGS("OBERFLAECHE", "Gemaelde"),

    TOOLS("MEHR", "Werkzeuge"),
    FOOD("MEHR", "Essen & Traenke"),
    ITEMS_OTHER("MEHR", "Weitere Items"),
    MISC("MEHR", "Sonstiges");

    private final String section;
    private final String label;

    TextureCategory(String section, String label) {
        this.section = section;
        this.label = label;
    }

    public String section() {
        return section;
    }

    public String label() {
        return label;
    }

    private static boolean has(String name, String... parts) {
        for (String p : parts) {
            if (name.contains(p)) {
                return true;
            }
        }
        return false;
    }

    /** Teil nach "/textures/", z. B. "block/fire_0.png"; sonst der ganze Pfad. */
    static String relative(String asset) {
        int i = asset.indexOf("/textures/");
        return i < 0 ? asset : asset.substring(i + "/textures/".length());
    }

    public static TextureCategory of(String asset) {
        String rel = relative(asset).toLowerCase(Locale.ROOT);
        int slash = rel.indexOf('/');
        String folder = slash < 0 ? "" : rel.substring(0, slash);
        String name = rel.substring(slash + 1);
        switch (folder) {
            case "item" -> {
                return item(name);
            }
            case "block" -> {
                return block(name);
            }
            case "entity" -> {
                if (name.startsWith("player") || name.startsWith("steve") || name.startsWith("alex")) {
                    return PLAYER;
                }
                if (has(name, "chest", "shulker", "barrel", "ender_chest", "bed/")) {
                    return CHESTS;
                }
                if (has(name, "equipment")) {
                    return ARMOR_WORN;
                }
                return MOBS;
            }
            case "models" -> {
                return ARMOR_WORN;
            }
            case "environment" -> {
                return SKY_WEATHER;
            }
            case "particle" -> {
                return PARTICLES;
            }
            case "gui" -> {
                return HUD;
            }
            case "mob_effect" -> {
                return EFFECTS;
            }
            case "font" -> {
                return FONT;
            }
            case "painting" -> {
                return PAINTINGS;
            }
            case "misc" -> {
                return has(name, "glint", "vignette", "pumpkin", "shadow", "underwater") ? GLINT : MISC;
            }
            default -> {
                return MISC;
            }
        }
    }

    private static TextureCategory item(String n) {
        if (has(n, "sword", "_axe", "mace", "spear", "trident")) {
            return SWORDS;
        }
        if (has(n, "bow", "arrow", "crossbow")) {
            return RANGED;
        }
        if (has(n, "helmet", "chestplate", "leggings", "boots", "shield", "elytra")) {
            return ARMOR_ITEMS;
        }
        if (has(n, "pickaxe", "shovel", "hoe", "shears", "fishing_rod", "flint_and_steel", "brush", "compass", "clock")) {
            return TOOLS;
        }
        if (has(n, "apple", "bread", "cooked", "beef", "chicken", "mutton", "porkchop", "rabbit", "carrot", "potato",
                "potion", "soup", "stew", "cookie", "melon", "pie", "berries", "honey", "cod", "salmon", "bottle",
                "beetroot", "kelp", "pufferfish", "chorus")) {
            return FOOD;
        }
        return ITEMS_OTHER;
    }

    private static TextureCategory block(String n) {
        if (has(n, "fire", "torch", "lantern", "campfire", "glowstone", "sea_lantern", "shroomlight", "lava",
                "candle", "froglight")) {
            return FIRE_LIGHT;
        }
        if (has(n, "_ore", "diamond_block", "iron_block", "gold_block", "netherite", "emerald", "amethyst",
                "redstone", "lapis", "copper", "coal_block", "quartz")) {
            return ORES;
        }
        if (has(n, "log", "planks", "leaves", "sapling", "oak", "birch", "spruce", "jungle", "acacia", "cherry",
                "mangrove", "bamboo", "grass", "flower", "tulip", "fern", "vine", "moss", "mushroom", "wheat",
                "carrots", "potatoes", "pumpkin", "melon", "cactus", "sugar_cane", "azalea", "dandelion", "poppy")) {
            return WOOD_PLANTS;
        }
        if (has(n, "stone", "dirt", "cobble", "sand", "gravel", "deepslate", "andesite", "diorite", "granite",
                "brick", "terracotta", "concrete", "clay", "netherrack", "basalt", "blackstone", "obsidian", "tuff",
                "calcite", "mud", "snow", "ice", "podzol", "mycelium")) {
            return STONE_EARTH;
        }
        return BLOCKS_OTHER;
    }

    /** Lesbarer Name aus dem Dateipfad: "block/fire_0.png" wird zu "Fire 0". */
    public static String displayName(String asset) {
        String rel = relative(asset);
        int slash = rel.lastIndexOf('/');
        String file = slash < 0 ? rel : rel.substring(slash + 1);
        if (file.endsWith(".png")) {
            file = file.substring(0, file.length() - 4);
        }
        StringBuilder sb = new StringBuilder();
        for (String part : file.split("_")) {
            if (part.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.length() == 0 ? file : sb.toString();
    }
}
