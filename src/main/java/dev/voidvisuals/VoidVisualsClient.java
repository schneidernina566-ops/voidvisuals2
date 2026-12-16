package dev.voidvisuals;

import dev.voidvisuals.config.ConfigManager;
import dev.voidvisuals.config.ProfileManager;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.feature.FeatureRegistry;
import dev.voidvisuals.feature.Features;
import dev.voidvisuals.gui.HomeScreen;
import dev.voidvisuals.hud.HudEditorScreen;
import dev.voidvisuals.update.UpdateChecker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VoidVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "voidvisuals";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static FeatureRegistry registry;
    private static ConfigManager config;
    private static ProfileManager profiles;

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

        Keys.register();
        Features.registerAll(registry);
        Features.crosshair.installVanillaHide();
        registry.hookEvents();

        config.loadMain();
        if (!config.loadProfile(config.getActiveProfile(), registry)) {
            // Erster Start: ein paar Features sind von Anfang an an, den Rest schaltest du im Menue (Rechts-Shift).
            for (String id : new String[]{"texture_mixer", "fps", "vitals", "hotbar_highlight", "damage_flash", "auto_update", "name_badge", "cosmetics", "kill_effect", "kill_banner", "hit_marker", "menu_look"}) {
                Feature f = registry.get(id);
                if (f != null) {
                    f.setEnabled(true);
                }
            }
            profiles.save(ConfigManager.DEFAULT_PROFILE);
        }

        UpdateChecker.resumePending();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (Keys.openConfig.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new HomeScreen());
                }
            }
            while (Keys.openHudEditor.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new HudEditorScreen());
                }
            }
            while (Keys.nextProfile.consumeClick()) {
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
