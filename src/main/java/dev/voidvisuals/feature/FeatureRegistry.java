package dev.voidvisuals.feature;

import com.google.gson.JsonObject;
import dev.voidvisuals.VoidVisualsClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Zentrale Verwaltung aller Features. Jeder Hook-Aufruf ist einzeln abgesichert:
 * wirft ein Feature, wird nur dieses deaktiviert.
 */
public final class FeatureRegistry {
    private final Map<String, Feature> features = new LinkedHashMap<>();

    public void register(Feature feature) {
        if (features.containsKey(feature.getId())) {
            throw new IllegalArgumentException("Feature-ID doppelt vergeben: " + feature.getId());
        }
        features.put(feature.getId(), feature);
    }

    public Feature get(String id) {
        return features.get(id);
    }

    public List<Feature> all() {
        return Collections.unmodifiableList(new ArrayList<>(features.values()));
    }

    public List<Feature> byCategory(Category category) {
        List<Feature> result = new ArrayList<>();
        for (Feature feature : features.values()) {
            if (feature.getCategory() == category) {
                result.add(feature);
            }
        }
        return result;
    }

    /** Haengt die Tick- und HUD-Hooks ein. Einmal beim Start aufrufen. */
    public void hookEvents() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(VoidVisualsClient.MOD_ID, "features"), this::renderHud);
    }

    private void tick(Minecraft client) {
        try {
            dev.voidvisuals.fx.PreviewRunner.tick(client);
        } catch (Throwable t) {
            VoidVisualsClient.LOGGER.error("Vorschau fehlgeschlagen", t);
        }
        try {
            dev.voidvisuals.fx.PlayerState.I.update(client);
        } catch (Throwable t) {
            VoidVisualsClient.LOGGER.error("PlayerState-Update fehlgeschlagen", t);
        }
        for (Feature feature : features.values()) {
            if (!feature.isEnabled()) {
                continue;
            }
            try {
                feature.runTick(client);
            } catch (Throwable t) {
                feature.fail("onTick", t);
            }
        }
    }

    private void renderHud(GuiGraphics context, DeltaTracker tickCounter) {
        float tickDelta = tickCounter.getGameTimeDeltaPartialTick(false);
        for (Feature feature : features.values()) {
            if (!feature.isEnabled()) {
                continue;
            }
            try {
                feature.runRender(context, tickDelta);
            } catch (Throwable t) {
                feature.fail("onRender", t);
            }
        }
        try {
            dev.voidvisuals.fx.PreviewRunner.render(context);
        } catch (Throwable t) {
            VoidVisualsClient.LOGGER.error("Vorschau-Anzeige fehlgeschlagen", t);
        }
    }

    // ---- Persistenz ----

    public JsonObject toJson() {
        JsonObject root = new JsonObject();
        for (Feature feature : features.values()) {
            root.add(feature.getId(), feature.toJson());
        }
        return root;
    }

    public void fromJson(JsonObject root) {
        if (root == null) {
            return;
        }
        for (Feature feature : features.values()) {
            if (!root.has(feature.getId()) || !root.get(feature.getId()).isJsonObject()) {
                continue;
            }
            try {
                feature.fromJson(root.getAsJsonObject(feature.getId()));
            } catch (Throwable t) {
                VoidVisualsClient.LOGGER.error("Konnte Einstellungen von '{}' nicht laden", feature.getId(), t);
            }
        }
    }

    /** Schaltet alle Features aus (z. B. vor dem Laden eines anderen Profils). */
    public void disableAll() {
        for (Feature feature : features.values()) {
            feature.setEnabled(false);
        }
    }
}
