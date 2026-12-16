package dev.voidvisuals.update;

import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.Feature;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Sucht beim ersten Betreten einer Welt (und danach alle 6 Stunden) nach einer neuen Version und
 * meldet sie in der Aktionsleiste. Installiert wird nie von allein, nur per Klick im Menue.
 */
public final class AutoUpdateFeature extends Feature {
    private static final long INTERVAL_MS = 6L * 60 * 60 * 1000;
    private long lastCheck;
    private String notifiedVersion = "";

    public AutoUpdateFeature() {
        super("auto_update", "Auto-Update-Pruefung",
                "Prueft bei GitHub auf neue Versionen und meldet sie (installiert wird nur per Klick im Menue)",
                Category.MENUS);
    }

    @Override
    protected void onTick(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (lastCheck == 0 || now - lastCheck > INTERVAL_MS) {
            lastCheck = now;
            UpdateChecker.check();
        }
        if (UpdateChecker.updateAvailable() && !UpdateChecker.latestVersion().equals(notifiedVersion)) {
            notifiedVersion = UpdateChecker.latestVersion();
            mc.player.displayClientMessage(Component.literal(
                    "VoidVisuals " + notifiedVersion + " verfuegbar: Rechts-Shift, dann oben rechts auf Update klicken"), false);
        }
    }
}
