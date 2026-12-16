package dev.voidvisuals.cosmetics;

import java.util.ArrayList;
import java.util.List;

/** Alle Cosmetics (ohne Minecraft-Klassen, damit testbar). Pro Platz ist hoechstens eines aktiv. */
public final class CosmeticCatalog {
    public enum Slot {
        WINGS("wings", "Flügel"),
        HEAD("head", "Kopf"),
        FACE("face", "Gesicht"),
        BACK("back", "Rücken");

        private final String key;
        private final String label;

        Slot(String key, String label) {
            this.key = key;
            this.label = label;
        }

        public String key() {
            return key;
        }

        public String label() {
            return label;
        }

        public static Slot ofKey(String key) {
            for (Slot s : values()) {
                if (s.key.equals(key)) {
                    return s;
                }
            }
            return null;
        }
    }

    public record Def(String id, String name, Slot slot) {
    }

    public static final List<Def> ALL = List.of(
            new Def("angel_wings", "Engelsflügel", Slot.WINGS),
            new Def("demon_wings", "Dämonenflügel", Slot.WINGS),
            new Def("butterfly_wings", "Schmetterlingsflügel", Slot.WINGS),
            new Def("dragon_wings", "Drachenflügel", Slot.WINGS),
            new Def("void_wings", "Void-Flügel", Slot.WINGS),
            new Def("crystal_wings", "Kristallflügel", Slot.WINGS),
            new Def("cyber_wings", "Cyber-Flügel", Slot.WINGS),
            new Def("phoenix_wings", "Phönixflügel", Slot.WINGS),

            new Def("halo", "Heiligenschein", Slot.HEAD),
            new Def("crown", "Krone", Slot.HEAD),
            new Def("horns", "Teufelshörner", Slot.HEAD),
            new Def("cat_ears", "Katzenohren", Slot.HEAD),
            new Def("bunny_ears", "Hasenohren", Slot.HEAD),
            new Def("santa_hat", "Weihnachtsmütze", Slot.HEAD),
            new Def("top_hat", "Zylinder", Slot.HEAD),
            new Def("void_star", "Schwebender Stern", Slot.HEAD),
            new Def("headphones", "Kopfhörer", Slot.HEAD),
            new Def("wizard_hat", "Zauberhut", Slot.HEAD),
            new Def("headband", "Stirnband", Slot.HEAD),
            new Def("antenna", "Antenne", Slot.HEAD),
            new Def("flower_crown", "Blumenkranz", Slot.HEAD),

            new Def("shades", "Sonnenbrille", Slot.FACE),
            new Def("mustache", "Schnurrbart", Slot.FACE),
            new Def("eyepatch", "Augenklappe", Slot.FACE),

            new Def("backpack", "Rucksack", Slot.BACK),
            new Def("jetpack", "Jetpack", Slot.BACK),
            new Def("sword_back", "Schwert auf dem Rücken", Slot.BACK),
            new Def("shield_back", "Schild auf dem Rücken", Slot.BACK),
            new Def("fox_tail", "Fuchsschwanz", Slot.BACK));

    private CosmeticCatalog() {
    }

    public static List<Def> of(Slot slot) {
        List<Def> out = new ArrayList<>();
        for (Def d : ALL) {
            if (d.slot() == slot) {
                out.add(d);
            }
        }
        return out;
    }

    public static Def byId(String id) {
        for (Def d : ALL) {
            if (d.id().equals(id)) {
                return d;
            }
        }
        return null;
    }

    /** Gueltige id fuer genau diesen Platz oder null (schuetzt vor fremden/falschen Werten aus dem Netz). */
    public static String validFor(Slot slot, String id) {
        Def d = id == null ? null : byId(id);
        return d != null && d.slot() == slot ? d.id() : null;
    }
}
