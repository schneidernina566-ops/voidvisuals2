package dev.voidvisuals.config;

import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.feature.FeatureRegistry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/** Profile speichern, laden, wechseln und per Hotkey durchschalten (Feature 100). */
public final class ProfileManager {
    private final ConfigManager config;
    private final FeatureRegistry registry;

    public ProfileManager(ConfigManager config, FeatureRegistry registry) {
        this.config = config;
        this.registry = registry;
    }

    /** Erlaubt nur Buchstaben, Ziffern, '-' und '_' (kein Pfad-Trick wie "../"). */
    public static String sanitizeName(String raw) {
        if (raw == null) {
            return ConfigManager.DEFAULT_PROFILE;
        }
        String cleaned = raw.trim().replaceAll("[^A-Za-z0-9_-]", "");
        if (cleaned.isEmpty()) {
            return ConfigManager.DEFAULT_PROFILE;
        }
        return cleaned.length() > 32 ? cleaned.substring(0, 32) : cleaned;
    }

    public List<String> list() {
        Path dir = config.getProfileDir();
        if (!Files.isDirectory(dir)) {
            return Collections.emptyList();
        }
        List<String> names = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            files.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - ".json".length()))
                    .sorted()
                    .forEach(names::add);
        } catch (IOException e) {
            VoidVisualsClient.LOGGER.error("Profile konnten nicht aufgelistet werden", e);
        }
        return names;
    }

    /** Speichert die aktuellen Einstellungen unter dem Namen und macht ihn zum aktiven Profil. */
    public void save(String name) {
        String clean = sanitizeName(name);
        config.saveProfile(clean, registry);
        config.setActiveProfile(clean);
        config.saveMain();
    }

    /** Wechselt das Profil: alles aus, dann Werte des Profils laden. */
    public boolean load(String name) {
        String clean = sanitizeName(name);
        if (!Files.isRegularFile(config.profileFile(clean))) {
            return false;
        }
        registry.disableAll();
        boolean ok = config.loadProfile(clean, registry);
        if (ok) {
            config.setActiveProfile(clean);
            config.saveMain();
        }
        return ok;
    }

    public void delete(String name) {
        String clean = sanitizeName(name);
        if (clean.equals(ConfigManager.DEFAULT_PROFILE)) {
            return; // Das Standardprofil bleibt immer erhalten.
        }
        try {
            Files.deleteIfExists(config.profileFile(clean));
        } catch (IOException e) {
            VoidVisualsClient.LOGGER.error("Profil '{}' konnte nicht geloescht werden", clean, e);
        }
    }

    /** Hotkey-Aktion: naechstes Profil in alphabetischer Reihenfolge laden. */
    public String cycleNext() {
        List<String> names = list();
        if (names.isEmpty()) {
            return null;
        }
        int index = names.indexOf(config.getActiveProfile());
        String next = names.get((index + 1) % names.size());
        return load(next) ? next : null;
    }
}
