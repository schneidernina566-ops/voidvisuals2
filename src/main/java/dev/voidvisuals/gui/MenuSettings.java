package dev.voidvisuals.gui;

import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.Feature;

/** Menue-Look: animierter Hintergrund und Animationen an/aus. Wirkt auch, wenn das Feature selbst aus ist. */
public final class MenuSettings extends Feature {
    public static final String[] BACKDROPS = {"Nebula", "Aurora", "Grid", "Embers"};

    public static MenuSettings instance;

    private final ChoiceSetting backdrop = add(new ChoiceSetting("Hintergrund", 0, BACKDROPS));
    private final BoolSetting animations = add(new BoolSetting("Animationen", true));

    public MenuSettings() {
        super("menu_look", "Menü-Look", "Animierter Hintergrund und Öffnen-Effekte im Menü", Category.MENUS);
        instance = this;
    }

    public static int backdropIndex() {
        return instance == null ? 0 : instance.backdrop.get();
    }

    public static void cycleBackdrop() {
        if (instance != null) {
            instance.backdrop.cycle();
        }
    }

    public static String backdropName() {
        return BACKDROPS[backdropIndex()];
    }

    public static boolean animations() {
        return instance == null || instance.animations.get();
    }

    public static void toggleAnimations() {
        if (instance != null) {
            instance.animations.set(!instance.animations.get());
        }
    }
}
