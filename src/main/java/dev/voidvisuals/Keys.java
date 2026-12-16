package dev.voidvisuals;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** Alle Tastenbelegungen der Mod an einer Stelle. */
public final class Keys {
    public static KeyMapping openConfig;
    public static KeyMapping openMixer;
    public static KeyMapping openHudEditor;
    public static KeyMapping zoom;
    public static KeyMapping screenshotMode;
    public static KeyMapping nextProfile;

    private Keys() {
    }

    public static void register() {
        // Ab 1.21.9 gehoert jede Taste zu einem KeyMapping.Category-Objekt.
        // Uebersetzungsschluessel: key.category.voidvisuals.main
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(VoidVisualsClient.MOD_ID, "main"));
        openConfig = make("open_config", GLFW.GLFW_KEY_RIGHT_SHIFT, category);
        openMixer = make("open_mixer", GLFW.GLFW_KEY_M, category);
        openHudEditor = make("open_hud_editor", GLFW.GLFW_KEY_UNKNOWN, category);
        zoom = make("zoom", GLFW.GLFW_KEY_C, category);
        screenshotMode = make("screenshot_mode", GLFW.GLFW_KEY_UNKNOWN, category);
        nextProfile = make("next_profile", GLFW.GLFW_KEY_UNKNOWN, category);
    }

    private static KeyMapping make(String name, int key, KeyMapping.Category category) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.voidvisuals." + name, InputConstants.Type.KEYSYM, key, category));
    }
}
