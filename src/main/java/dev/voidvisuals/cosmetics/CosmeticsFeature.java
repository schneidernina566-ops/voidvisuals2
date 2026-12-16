package dev.voidvisuals.cosmetics;

import com.google.gson.JsonObject;
import dev.voidvisuals.cosmetics.CosmeticCatalog.Def;
import dev.voidvisuals.cosmetics.CosmeticCatalog.Slot;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.net.ModUsersFeature;
import net.minecraft.client.Minecraft;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Cosmetics (Fluegel, Kopf, Gesicht, Ruecken). Die eigene Auswahl wird hier gespeichert und, wenn die
 * Mod-Erkennung laeuft, an andere VoidVisuals-Nutzer weitergegeben. Gezeichnet wird in {@link CosmeticLayer}.
 */
public final class CosmeticsFeature extends Feature {
    public static CosmeticsFeature instance;

    private final Map<Slot, ChoiceSetting> choices = new EnumMap<>(Slot.class);

    public CosmeticsFeature() {
        super("cosmetics", "Cosmetics", "Flügel, Hüte, Brillen und Rucksäcke an deiner Figur (auch für andere Mod-Nutzer sichtbar)",
                Category.COSMETICS);
        for (Slot slot : Slot.values()) {
            List<Def> defs = CosmeticCatalog.of(slot);
            String[] options = new String[defs.size() + 1];
            options[0] = "Keine";
            for (int i = 0; i < defs.size(); i++) {
                options[i + 1] = defs.get(i).name();
            }
            choices.put(slot, add(new ChoiceSetting(slot.label(), 0, options)));
        }
        instance = this;
    }

    /** Gewaehlte id fuer den Platz oder null. */
    public String selectedId(Slot slot) {
        int i = choices.get(slot).get();
        return i == 0 ? null : CosmeticCatalog.of(slot).get(i - 1).id();
    }

    public void select(Slot slot, String idOrNull) {
        int idx = 0;
        if (idOrNull != null) {
            List<Def> defs = CosmeticCatalog.of(slot);
            for (int i = 0; i < defs.size(); i++) {
                if (defs.get(i).id().equals(idOrNull)) {
                    idx = i + 1;
                }
            }
        }
        choices.get(slot).set(idx);
    }

    /** Eigene Auswahl fuer das Backend: {"wings":"angel_wings", ...} (nur gesetzte Plaetze). */
    public JsonObject selectionJson() {
        JsonObject o = new JsonObject();
        for (Slot s : Slot.values()) {
            String id = selectedId(s);
            if (id != null) {
                o.addProperty(s.key(), id);
            }
        }
        return o;
    }

    /** Alle Cosmetics, die an diesem Spieler gezeigt werden sollen. */
    public static Map<Slot, String> forPlayer(UUID uuid) {
        Map<Slot, String> out = new EnumMap<>(Slot.class);
        CosmeticsFeature f = instance;
        if (f == null || !f.isEnabled() || uuid == null) {
            return out;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && uuid.equals(mc.player.getUUID())) {
            for (Slot s : Slot.values()) {
                String id = f.selectedId(s);
                if (id != null) {
                    out.put(s, id);
                }
            }
            return out;
        }
        Map<String, String> remote = ModUsersFeature.cosmeticsOf(uuid);
        for (Map.Entry<String, String> e : remote.entrySet()) {
            Slot s = Slot.ofKey(e.getKey());
            String id = s == null ? null : CosmeticCatalog.validFor(s, e.getValue());
            if (id != null) {
                out.put(s, id);
            }
        }
        return out;
    }
}
