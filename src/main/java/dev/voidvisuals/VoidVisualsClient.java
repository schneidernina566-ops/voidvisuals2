package dev.voidvisuals;

import com.mojang.blaze3d.platform.InputConstants;
import dev.voidvisuals.config.ConfigManager;
import dev.voidvisuals.config.ProfileManager;
import dev.voidvisuals.feature.FeatureRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VoidVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "voidvisuals";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static FeatureRegistry registry;
    private static ConfigManager config;
    private static ProfileManager profiles;

    private static KeyMapping nextProfileKey;

    public static FeatureRegistry registry() {
        return registry;
    }

    public static ConfigManager config() {
        return config;
    }

    public static ProfileManager profiles() {
        return profiles;
    }

    @Override
    public void onInitializeClient() {
        registry = new FeatureRegistry();
        config = new ConfigManager();
        profiles = new ProfileManager(config, registry);

        // Phase 1 ff.: hier werden die Feature-Module registriert (Features.registerAll(registry)).

        registry.hookEvents();

        config.loadMain();
        if (!config.loadProfile(config.getActiveProfile(), registry)) {
            // Erster Start: Standardprofil anlegen.
            profiles.save(ConfigManager.DEFAULT_PROFILE);
        }

        // Ab 1.21.9 gehoert jede Taste zu einem KeyMapping.Category-Objekt.
        // Uebersetzungsschluessel: key.category.voidvisuals.main
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        nextProfileKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.voidvisuals.next_profile",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (nextProfileKey.consumeClick()) {
                String loaded = profiles.cycleNext();
                if (loaded != null && client.player != null) {
                    client.player.displayClientMessage(
                            Component.literal("VoidVisuals: Profil \"" + loaded + "\""), true);
                }
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            profiles.save(config.getActiveProfile());
            config.saveMain();
        });

        LOGGER.info("VoidVisuals gestartet: {} Features registriert", registry.all().size());
    }
}
