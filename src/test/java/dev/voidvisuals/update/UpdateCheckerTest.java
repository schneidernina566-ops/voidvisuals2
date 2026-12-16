package dev.voidvisuals.update;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Testet den Updater gegen einen lokalen Server: Suche, Download, Pruefsumme, Austausch. */
class UpdateCheckerTest {
    private HttpServer server;
    private byte[] newJar;
    private String digest;
    private String releaseJson;
    private int apiStatus = 200;

    @TempDir
    Path dir;

    private Path self;

    private static byte[] fakeJar(String marker) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(out)) {
            z.putNextEntry(new ZipEntry("fabric.mod.json"));
            z.write(("{\"marker\":\"" + marker + "\"}").getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
            // Zufallsdaten lassen sich nicht komprimieren, so ist die Jar sicher groesser als die Mindestgroesse.
            byte[] pad = new byte[20_000];
            new java.util.Random(marker.hashCode()).nextBytes(pad);
            z.putNextEntry(new ZipEntry("pad.bin"));
            z.write(pad);
            z.closeEntry();
        }
        return out.toByteArray();
    }

    @BeforeEach
    void setUp() throws Exception {
        newJar = fakeJar("neu");
        digest = "sha256:" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(newJar));
        self = dir.resolve("voidvisuals-0.1.0.jar");
        Files.write(self, fakeJar("alt"));

        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api", ex -> {
            byte[] body = releaseJson.getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(apiStatus, body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        server.createContext("/download/voidvisuals.jar", ex -> {
            ex.sendResponseHeaders(200, newJar.length);
            ex.getResponseBody().write(newJar);
            ex.close();
        });
        server.start();
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        releaseJson = release("v0.1.7", base + "/download/voidvisuals.jar", digest);
        UpdateChecker.useTest(base + "/api", self, "0.1.0");
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private static String release(String tag, String url, String digest) {
        return "{\"tag_name\":\"" + tag + "\",\"assets\":["
                + "{\"name\":\"voidvisuals-0.1.7-sources.jar\",\"browser_download_url\":\"http://invalid/sources.jar\"},"
                + "{\"name\":\"voidvisuals-0.1.7.jar\",\"browser_download_url\":\"" + url + "\""
                + (digest == null ? "" : ",\"digest\":\"" + digest + "\"") + "}]}";
    }

    private static void waitIdle() throws Exception {
        long end = System.currentTimeMillis() + 10_000;
        while (UpdateChecker.isBusy() && System.currentTimeMillis() < end) {
            Thread.sleep(20);
        }
        assertFalse(UpdateChecker.isBusy(), "Updater wurde nicht fertig");
    }

    @Test
    void comparesVersionsNumerically() {
        assertTrue(UpdateChecker.compare("0.1.12", "0.1.9") > 0);
        assertTrue(UpdateChecker.compare("v0.2.0", "0.1.99") > 0);
        assertEquals(0, UpdateChecker.compare("0.1.5", "0.1.5"));
        assertTrue(UpdateChecker.compare("0.1.4", "0.1.5") < 0);
        assertEquals(0, UpdateChecker.compare("1.0", "1.0.0"));
    }

    @Test
    void findsNewerReleaseAndSkipsSourcesJar() throws Exception {
        UpdateChecker.check();
        waitIdle();
        assertTrue(UpdateChecker.updateAvailable());
        assertEquals("0.1.7", UpdateChecker.latestVersion());
    }

    @Test
    void noUpdateWhenAlreadyCurrent() throws Exception {
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        UpdateChecker.useTest(base + "/api", self, "0.1.7");
        UpdateChecker.check();
        waitIdle();
        assertFalse(UpdateChecker.updateAvailable());
        assertTrue(UpdateChecker.status().contains("neueste Version"));
    }

    @Test
    void notFoundGivesHelpfulMessage() throws Exception {
        apiStatus = 404;
        releaseJson = "{}";
        UpdateChecker.check();
        waitIdle();
        assertFalse(UpdateChecker.updateAvailable());
        assertTrue(UpdateChecker.status().contains("oeffentlich"));
    }

    @Test
    void installDownloadsVerifiedJarNextToTheOldOne() throws Exception {
        UpdateChecker.check();
        waitIdle();
        UpdateChecker.install();
        waitIdle();
        assertTrue(UpdateChecker.isReady(), UpdateChecker.status());
        Path pending = dir.resolve("voidvisuals-update.pending");
        assertArrayEquals(newJar, Files.readAllBytes(pending));
    }

    @Test
    void wrongChecksumIsRejectedAndFileRemoved() throws Exception {
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        releaseJson = release("v0.1.7", base + "/download/voidvisuals.jar",
                "sha256:" + "0".repeat(64));
        UpdateChecker.check();
        waitIdle();
        UpdateChecker.install();
        waitIdle();
        assertFalse(UpdateChecker.isReady());
        assertTrue(UpdateChecker.status().contains("Pruefsumme"), UpdateChecker.status());
        assertFalse(Files.exists(dir.resolve("voidvisuals-update.pending")));
    }

    @Test
    void helperReplacesJarAfterTheParentProcessEnds() throws Exception {
        Assumptions.assumeTrue(!System.getProperty("os.name").toLowerCase().contains("win"));
        Path pending = dir.resolve("voidvisuals-update.pending");
        Files.write(pending, newJar);
        Process parent = new ProcessBuilder("sleep", "2").start();
        Process helper = new ProcessBuilder(UpdateChecker.helperCommand(pending, self, parent.pid(), false)).start();
        // Solange der "Elternprozess" laeuft, darf nichts ersetzt werden.
        Thread.sleep(500);
        assertFalse(Files.readString(self, StandardCharsets.ISO_8859_1).contains("neu"));
        assertTrue(helper.waitFor(15, java.util.concurrent.TimeUnit.SECONDS));
        assertArrayEquals(newJar, Files.readAllBytes(self));
        assertFalse(Files.exists(pending));
    }

    @Test
    void helperCommandQuotesPathsWithSpacesAndApostrophes() {
        Path pending = Path.of("/tmp/Mein Ordner/it's/voidvisuals-update.pending");
        Path target = Path.of("/tmp/Mein Ordner/it's/voidvisuals.jar");
        String[] cmd = UpdateChecker.helperCommand(pending, target, 42, false);
        assertEquals("sh", cmd[0]);
        assertTrue(cmd[2].contains("it'\\''s"));
        String[] win = UpdateChecker.helperCommand(Path.of("C:\\Users\\O'Neil\\mods\\p.pending"),
                Path.of("C:\\Users\\O'Neil\\mods\\v.jar"), 42, true);
        assertEquals("powershell", win[0]);
        assertTrue(win[5].contains("O''Neil"));
        assertTrue(win[5].contains("Wait-Process -Id 42"));
    }
}
