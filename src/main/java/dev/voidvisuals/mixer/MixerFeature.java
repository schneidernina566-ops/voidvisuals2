package dev.voidvisuals.mixer;

import dev.voidvisuals.Keys;
import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.Feature;
import net.minecraft.client.Minecraft;

/**
 * Registrierungs-Eintrag fuer den Texture-Mixer (Features 1-15). Die Funktionen selbst stecken
 * in {@link TextureMixer} und {@link MixerScreen}. Oeffnen: Taste M oder ueber den Config-Screen.
 */
public final class MixerFeature extends Feature {
    private final BoolSetting applyOnJoin = add(new BoolSetting("Mix beim Spielstart anwenden", false));
    private boolean applied;

    public MixerFeature() {
        super("texture_mixer", "Texture-Mixer", "Resource Packs live mischen: Ebenen, Blend-Modi, Masken, Export (Taste M)", Category.TEXTURE_MIXER);
    }

    @Override
    protected void onTick(Minecraft mc) {
        while (Keys.openMixer != null && Keys.openMixer.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new dev.voidvisuals.gui.TexturesScreen());
            }
        }
        if (applyOnJoin.get() && !applied && mc.player != null && !TextureMixer.I.layers.isEmpty()) {
            applied = true;
            TextureMixer.I.applyAsync();
        }
        if (mc.player == null) {
            applied = false;
        }
    }
}
