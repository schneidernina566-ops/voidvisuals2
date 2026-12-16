package dev.voidvisuals.update;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.voidvisuals.VoidVisualsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Auto-Updater. Fragt die neueste GitHub-Release ab, laedt die Jar auf Knopfdruck herunter und
 * ersetzt die laufende Jar, sobald Minecraft beendet ist (Windows sperrt geladene Jars).
 * Das Repo muss oeffentlich sein, sonst gibt GitHub anonymen Anfragen ein 404.
 */
public final class UpdateChecker {
    public static final String REPO = "schneidernina566-ops/voidvisuals2";
    private static final String DEFAULT_API = "https://api.github.com/repos/" + REPO + "/releases/latest";

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    private static volatile String status = "";
    private static volatile String latest;
    private static volatile String downloadUrl;
    private static volatile String digest;
    private static volatile boolean busy;
    private static volatile boolean ready;
    private static volatile boolean checked;

    // Nur fuer Tests: lokaler Server, feste Jar und feste Version statt Fabric-Loader.
    private static String apiUrl = DEFAULT_API;
    private static Path selfOverride;
    private static String versionOverride;
    private static boolean noSpawn;

    private UpdateChecker() {
    }

    static void useTest(String api, Path self, String version) {
        apiUrl = api;
        selfOverride = self;
        versionOverride = version;
        noSpawn = true;
        status = "";
        latest = null;
        downloadUrl = null;
        digest = null;
        busy = false;
        ready = false;
        checked = false;
    }

    public static String currentVersion() {
        if (versionOverride != null) {
            return versionOverride;
        }
        return FabricLoader.getInstance().getModContainer(VoidVisualsClient.MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("0.0.0");
    }

    public static String latestVersion() {
        return latest;
    }

    public static String status() {
        return status;
    }

    public static boolean isBusy() {
        return busy;
    }

    public static boolean isReady() {
        return ready;
    }

    public static boolean hasChecked() {
        return checked;
    }

    public static boolean updateAvailable() {
        return latest != null && downloadUrl != null && !ready && compare(latest, currentVersion()) > 0;
    }

    /** Vergleicht Versionen wie 0.1.12 und 0.1.9 Zahl fuer Zahl. */
    public static int compare(String a, String b) {
        String[] pa = a.replaceFirst("^v", "").split("\\.");
        String[] pb = b.replaceFirst("^v", "").split("\\.");
        for (int i = 0; i < Math.max(pa.length, pb.length); i++) {
            int x = i < pa.length ? num(pa[i]) : 0;
            int y = i < pb.length ? num(pb[i]) : 0;
            if (x != y) {
                return Integer.compare(x, y);
            }
        }
        return 0;
    }

    private static int num(String s) {
        String digits = s.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits.length() > 9 ? digits.substring(0, 9) : digits);
    }

    /** Sucht nach einer neuen Version (asynchron). */
    public static void check() {
        if (busy) {
            return;
        }
        busy = true;
        status = "Suche nach Updates...";
        CompletableFuture.runAsync(() -> {
            try {
                HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create(apiUrl))
                        .timeout(Duration.ofSeconds(10))
                        .header("Accept", "application/vnd.github+json")
                        .header("User-Agent", "VoidVisuals-Updater")
                        .GET().build(), HttpResponse.BodyHandlers.ofString());
                if (r.statusCode() == 404) {
                    status = "Keine Release gefunden (Repo muss oeffentlich sein)";
                    return;
                }
                if (r.statusCode() != 200) {
                    status = "GitHub antwortet mit HTTP " + r.statusCode();
                    return;
                }
                JsonObject json = JsonParser.parseString(r.body()).getAsJsonObject();
                String tag = json.get("tag_name").getAsString().replaceFirst("^v", "");
                JsonArray assets = json.getAsJsonArray("assets");
                String url = null;
                String dig = null;
                for (JsonElement e : assets) {
                    JsonObject a = e.getAsJsonObject();
                    String name = a.get("name").getAsString();
                    if (name.endsWith(".jar") && !name.endsWith("-sources.jar")) {
                        url = a.get("browser_download_url").getAsString();
                        dig = a.has("digest") && !a.get("digest").isJsonNull() ? a.get("digest").getAsString() : null;
                        break;
                    }
                }
                if (url == null) {
                    status = "Release " + tag + " enthaelt keine Jar";
                    return;
                }
                latest = tag;
                downloadUrl = url;
                digest = dig;
                status = compare(tag, currentVersion()) > 0
                        ? "Update verfuegbar: " + tag
                        : "Du hast die neueste Version (" + currentVersion() + ")";
            } catch (Exception e) {
                status = "Update-Suche fehlgeschlagen: " + e.getMessage();
                VoidVisualsClient.LOGGER.warn("Update-Suche fehlgeschlagen: {}", e.toString());
            } finally {
                checked = true;
                busy = false;
            }
        });
    }

    /** Laedt die neue Jar und richtet den Austausch beim Beenden von Minecraft ein. */
    public static void install() {
        if (busy || !updateAvailable()) {
            return;
        }
        busy = true;
        status = "Lade Update " + latest + "...";
        CompletableFuture.runAsync(() -> {
            try {
                Path self = ownJar();
                if (self == null) {
                    status = "Entwicklungsumgebung: kein Self-Update moeglich";
                    return;
                }
                Path pending = self.resolveSibling("voidvisuals-update.pending");
                HttpResponse<Path> r = HTTP.send(HttpRequest.newBuilder(URI.create(downloadUrl))
                        .timeout(Duration.ofSeconds(60))
                        .header("User-Agent", "VoidVisuals-Updater")
                        .GET().build(), HttpResponse.BodyHandlers.ofFile(pending));
                if (r.statusCode() != 200) {
                    Files.deleteIfExists(pending);
                    status = "Download fehlgeschlagen: HTTP " + r.statusCode();
                    return;
                }
                String problem = verify(pending);
                if (problem != null) {
                    Files.deleteIfExists(pending);
                    status = "Update verworfen: " + problem;
                    return;
                }
                scheduleReplace(pending, self);
                ready = true;
                status = "Update " + latest + " geladen. Starte Minecraft neu, dann ist es aktiv.";
            } catch (Exception e) {
                status = "Update fehlgeschlagen: " + e.getMessage();
                VoidVisualsClient.LOGGER.error("Update fehlgeschlagen", e);
            } finally {
                busy = false;
            }
        });
    }

    private static Path ownJar() {
        if (selfOverride != null) {
            return selfOverride;
        }
        try {
            Optional<Path> p = FabricLoader.getInstance().getModContainer(VoidVisualsClient.MOD_ID)
                    .flatMap(c -> c.getOrigin().getPaths().stream().findFirst());
            if (p.isPresent() && Files.isRegularFile(p.get()) && p.get().getFileName().toString().endsWith(".jar")) {
                return p.get();
            }
        } catch (RuntimeException ignored) {
            // Kein Pfad-Ursprung: Entwicklungsumgebung.
        }
        return null;
    }

    /** Prueft, dass die Datei eine ZIP/Jar ist und, falls GitHub eine Pruefsumme liefert, dass sie stimmt. */
    private static String verify(Path file) throws Exception {
        if (Files.size(file) < 10_000) {
            return "Datei zu klein";
        }
        try (InputStream in = Files.newInputStream(file)) {
            byte[] head = in.readNBytes(2);
            if (head.length < 2 || head[0] != 'P' || head[1] != 'K') {
                return "keine gueltige Jar";
            }
        }
        if (digest != null && digest.startsWith("sha256:")) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            try (InputStream in = Files.newInputStream(file)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    md.update(buf, 0, n);
                }
            }
            String actual = HexFormat.of().formatHex(md.digest());
            if (!actual.equalsIgnoreCase(digest.substring("sha256:".length()))) {
                return "Pruefsumme stimmt nicht";
            }
        }
        return null;
    }

    /** Baut den Befehl, der wartet bis der Prozess {@code pid} beendet ist und dann die Jar austauscht. */
    static String[] helperCommand(Path pending, Path target, long pid, boolean windows) {
        if (windows) {
            String ps = "try { Wait-Process -Id " + pid + " -ErrorAction SilentlyContinue } catch {}; "
                    + "Start-Sleep -Seconds 2; "
                    + "Move-Item -Force -LiteralPath '" + pending.toString().replace("'", "''")
                    + "' -Destination '" + target.toString().replace("'", "''") + "'";
            return new String[]{"powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command", ps};
        }
        String sh = "while kill -0 " + pid + " 2>/dev/null; do sleep 1; done; sleep 1; mv -f '"
                + pending.toString().replace("'", "'\\''") + "' '" + target.toString().replace("'", "'\\''") + "'";
        return new String[]{"sh", "-c", sh};
    }

    /** Startet den Helfer, der die Jar nach dem Beenden von Minecraft austauscht. */
    private static void scheduleReplace(Path pending, Path target) throws IOException {
        if (noSpawn) {
            return;
        }
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        ProcessBuilder pb = new ProcessBuilder(helperCommand(pending, target, ProcessHandle.current().pid(), windows));
        pb.redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD);
        pb.start();
    }

    /**
     * Beim Start aufrufen: liegt von einer frueheren Sitzung noch eine geladene, aber nicht
     * eingespielte Update-Datei da (z. B. weil der Launcher den Helfer beendet hat), wird der Austausch
     * erneut fuer das Ende dieser Sitzung eingeplant.
     */
    public static void resumePending() {
        try {
            Path self = ownJar();
            if (self == null) {
                return;
            }
            Path pending = self.resolveSibling("voidvisuals-update.pending");
            if (Files.isRegularFile(pending) && verify(pending) == null) {
                scheduleReplace(pending, self);
                ready = true;
                status = "Ein geladenes Update wird beim Beenden eingespielt";
            }
        } catch (Exception e) {
            VoidVisualsClient.LOGGER.warn("Gespeichertes Update konnte nicht eingeplant werden: {}", e.toString());
        }
    }
}
