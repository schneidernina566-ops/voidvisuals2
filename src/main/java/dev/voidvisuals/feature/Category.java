package dev.voidvisuals.feature;

public enum Category {
    TEXTURE_MIXER("Texture-Mixer"),
    HUD("HUD"),
    COMBAT("Kampf-Optik"),
    WORLD("Partikel & Welt"),
    ITEMS("Items & Rendering"),
    COSMETICS("Cosmetics"),
    CAMERA("Kamera"),
    MENUS("Menüs & UI"),
    POST("Post-Processing & System");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
