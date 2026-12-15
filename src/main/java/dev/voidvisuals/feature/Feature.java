package dev.voidvisuals.feature;

import com.google.gson.JsonObject;
import dev.voidvisuals.VoidVisualsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Basisklasse aller 100 Features. Ein Feature = eine Klasse.
 * Fehler in den on*-Methoden werden von der {@link FeatureRegistry} abgefangen:
 * das Feature wird dann deaktiviert, das Spiel laeuft weiter.
 */
public abstract class Feature {
    private final String id;
    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting<?>> settings = new ArrayList<>();

    private boolean enabled;
    private boolean failed;
    private String failureReason;

    protected Feature(String id, String name, String description, Category category) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
    }

    protected final <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    public List<Setting<?>> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean hasFailed() {
        return failed;
    }

    public String getFailureReason() {
        return failureReason;
    }

    // ---- Lebenszyklus (von der Registry aufgerufen) ----

    /** Schaltet das Feature um. Fehler in onEnable/onDisable deaktivieren nur dieses Feature. */
    public final void setEnabled(boolean value) {
        if (value == enabled) {
            return;
        }
        if (value) {
            failed = false;
            failureReason = null;
            enabled = true;
            try {
                onEnable();
            } catch (Throwable t) {
                fail("onEnable", t);
            }
        } else {
            enabled = false;
            try {
                onDisable();
            } catch (Throwable t) {
                VoidVisualsClient.LOGGER.error("Feature '{}' warf einen Fehler in onDisable", id, t);
            }
        }
    }

    /** Wird von der Registry aufgerufen, wenn ein Hook einen Fehler wirft. */
    final void fail(String hook, Throwable t) {
        VoidVisualsClient.LOGGER.error("Feature '{}' ist in {} abgestuerzt und wurde deaktiviert", id, hook, t);
        failed = true;
        failureReason = hook + ": " + t.getClass().getSimpleName() + ": " + t.getMessage();
        enabled = false;
        try {
            onDisable();
        } catch (Throwable ignored) {
            // Aufraeumen ist best effort.
        }
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    protected void onTick(MinecraftClient client) {
    }

    protected void onRender(DrawContext context, float tickDelta) {
    }

    final void runTick(MinecraftClient client) {
        onTick(client);
    }

    final void runRender(DrawContext context, float tickDelta) {
        onRender(context, tickDelta);
    }

    // ---- Persistenz ----

    public final JsonObject toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("enabled", enabled);
        JsonObject values = new JsonObject();
        for (Setting<?> setting : settings) {
            values.add(setting.getName(), setting.toJson());
        }
        root.add("settings", values);
        return root;
    }

    public final void fromJson(JsonObject root) {
        if (root == null) {
            return;
        }
        if (root.has("settings") && root.get("settings").isJsonObject()) {
            JsonObject values = root.getAsJsonObject("settings");
            for (Setting<?> setting : settings) {
                if (values.has(setting.getName())) {
                    setting.fromJson(values.get(setting.getName()));
                }
            }
        }
        if (root.has("enabled") && root.get("enabled").isJsonPrimitive()
                && root.get("enabled").getAsJsonPrimitive().isBoolean()) {
            setEnabled(root.get("enabled").getAsBoolean());
        }
    }

    public final void resetSettings() {
        for (Setting<?> setting : settings) {
            setting.reset();
        }
    }
}
