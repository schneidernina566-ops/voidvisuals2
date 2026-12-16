package dev.voidvisuals.mixer;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.GsonBuilder;
import dev.voidvisuals.VoidVisualsClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Kern des Texture-Mixers (Features 1-15). Mischt Texturen mehrerer Resource Packs zur
 * Laufzeit mit java.awt.image/ImageIO (kein NativeImage), schreibt das Ergebnis als Resource-Pack
 * und laedt die Ressourcen neu.
 */
public final class TextureMixer {
    public static final TextureMixer I = new TextureMixer();
    public static final String OUTPUT_NAME = "voidvisuals_mix.zip";
    /** Override-Wert: fuer dieses Asset gilt die Original-Textur von Minecraft (kein Pack, keine Ebenen). */
    public static final String VANILLA = "@vanilla";

    public enum Blend { NORMAL, MULTIPLY, SCREEN, OVERLAY, ADD, DIFFERENCE }

    public enum Mask { NONE, LEFT_HALF, TOP_HALF, GRADIENT_H, GRADIENT_V, EDGES }

    public static final class Layer {
        public String pack;
        public boolean enabled = true;
        public float opacity = 1f;
        public Blend blend = Blend.NORMAL;
        public Mask mask = Mask.NONE;
        public float hue = 0f;        // Grad, -180..180
        public float saturation = 1f; // 0..2
        public float brightness = 0f; // -0.5..0.5
        public float contrast = 1f;   // 0.5..2

        public Layer(String pack) {
            this.pack = pack;
        }

        Layer copy() {
            Layer l = new Layer(pack);
            l.enabled = enabled;
            l.opacity = opacity;
            l.blend = blend;
            l.mask = mask;
            l.hue = hue;
            l.saturation = saturation;
            l.brightness = brightness;
            l.contrast = contrast;
            return l;
        }

        JsonObject toJson() {
            JsonObject o = new JsonObject();
            o.addProperty("pack", pack);
            o.addProperty("enabled", enabled);
            o.addProperty("opacity", opacity);
            o.addProperty("blend", blend.name());
            o.addProperty("mask", mask.name());
            o.addProperty("hue", hue);
            o.addProperty("saturation", saturation);
            o.addProperty("brightness", brightness);
            o.addProperty("contrast", contrast);
            return o;
        }

        static Layer fromJson(JsonObject o) {
            Layer l = new Layer(o.get("pack").getAsString());
            l.enabled = !o.has("enabled") || o.get("enabled").getAsBoolean();
            l.opacity = f(o, "opacity", 1f);
            l.blend = enumOf(Blend.class, o, "blend", Blend.NORMAL);
            l.mask = enumOf(Mask.class, o, "mask", Mask.NONE);
            l.hue = f(o, "hue", 0f);
            l.saturation = f(o, "saturation", 1f);
            l.brightness = f(o, "brightness", 0f);
            l.contrast = f(o, "contrast", 1f);
            return l;
        }

        private static float f(JsonObject o, String k, float d) {
            return o.has(k) ? o.get(k).getAsFloat() : d;
        }

        private static <E extends Enum<E>> E enumOf(Class<E> c, JsonObject o, String k, E d) {
            if (!o.has(k)) {
                return d;
            }
            try {
                return Enum.valueOf(c, o.get(k).getAsString());
            } catch (IllegalArgumentException e) {
                return d;
            }
        }
    }

    /** Ebenen von unten (Index 0) nach oben. */
    public final List<Layer> layers = new ArrayList<>();
    /** Per-Asset-Override: Asset-Pfad -> Pack-Name, der fuer genau dieses Asset allein gilt. */
    public final Map<String, String> overrides = new LinkedHashMap<>();

    private final Deque<String> undoStack = new ArrayDeque<>();
    private final Deque<String> redoStack = new ArrayDeque<>();
    private final Map<String, Set<String>> entryCache = new HashMap<>();
    private final Map<String, Long> entryCacheStamp = new HashMap<>();
    private final Map<String, CachedAsset> composed = new HashMap<>();

    private record CachedAsset(String signature, byte[] png) {
    }

    private volatile boolean busy;
    private volatile String status = "";

    private TextureMixer() {
    }

    public boolean isBusy() {
        return busy;
    }

    public String getStatus() {
        return status;
    }

    // ---------------- Pfade und Packs ----------------

    private static Path testRoot;

    /** Nur fuer Tests: ersetzt Spiel- und Konfigurationsordner durch einen Temp-Ordner. */
    public static void useTestRoot(Path root) {
        testRoot = root;
    }

    public static Path packsDir() {
        if (testRoot != null) {
            return testRoot.resolve("resourcepacks");
        }
        return FabricLoader.getInstance().getGameDir().resolve("resourcepacks");
    }

    private static Path mixerDir() {
        if (testRoot != null) {
            return testRoot.resolve("config-mixer");
        }
        return FabricLoader.getInstance().getConfigDir().resolve("voidvisuals").resolve("mixer");
    }

    public static List<String> listPacks() {
        List<String> names = new ArrayList<>();
        try (Stream<Path> s = Files.list(packsDir())) {
            s.forEach(p -> {
                String n = p.getFileName().toString();
                boolean zip = Files.isRegularFile(p) && n.toLowerCase().endsWith(".zip");
                if ((zip || Files.isDirectory(p)) && !n.equals(OUTPUT_NAME)) {
                    names.add(n);
                }
            });
        } catch (IOException e) {
            VoidVisualsClient.LOGGER.warn("Resource-Pack-Ordner nicht lesbar: {}", e.toString());
        }
        Collections.sort(names);
        return names;
    }

    private static long stamp(String pack) {
        try {
            return Files.getLastModifiedTime(packsDir().resolve(pack)).toMillis();
        } catch (IOException e) {
            return -1L;
        }
    }

    /** Alle PNG-Texturen eines Packs als Pfade wie "assets/minecraft/textures/block/stone.png". */
    public synchronized Set<String> entries(String pack) {
        long st = stamp(pack);
        if (entryCache.containsKey(pack) && entryCacheStamp.getOrDefault(pack, -2L) == st) {
            return entryCache.get(pack);
        }
        Set<String> result = new LinkedHashSet<>();
        Path p = packsDir().resolve(pack);
        try {
            if (Files.isDirectory(p)) {
                try (Stream<Path> walk = Files.walk(p)) {
                    walk.filter(Files::isRegularFile).forEach(f -> {
                        String rel = p.relativize(f).toString().replace('\\', '/');
                        if (isTexture(rel)) {
                            result.add(rel);
                        }
                    });
                }
            } else {
                try (ZipFile zip = new ZipFile(p.toFile())) {
                    zip.stream().filter(e -> !e.isDirectory()).forEach(e -> {
                        if (isTexture(e.getName())) {
                            result.add(e.getName());
                        }
                    });
                }
            }
        } catch (IOException e) {
            VoidVisualsClient.LOGGER.warn("Pack '{}' konnte nicht gelesen werden: {}", pack, e.toString());
        }
        entryCache.put(pack, result);
        entryCacheStamp.put(pack, st);
        return result;
    }

    private static boolean isTexture(String name) {
        return name.startsWith("assets/") && name.contains("/textures/") && name.endsWith(".png");
    }

    private static byte[] readBytes(String pack, String entry) {
        Path p = packsDir().resolve(pack);
        try {
            if (Files.isDirectory(p)) {
                Path f = p.resolve(entry);
                return Files.isRegularFile(f) ? Files.readAllBytes(f) : null;
            }
            try (ZipFile zip = new ZipFile(p.toFile())) {
                ZipEntry ze = zip.getEntry(entry);
                if (ze == null) {
                    return null;
                }
                try (InputStream in = zip.getInputStream(ze)) {
                    return in.readAllBytes();
                }
            }
        } catch (IOException e) {
            return null;
        }
    }

    /** Liest die Textur eines einzelnen Packs (oder null). Fuer Vorschauen. */
    public static BufferedImage loadImage(String pack, String asset) {
        return readImage(pack, asset);
    }

    private static BufferedImage readImage(String pack, String entry) {
        byte[] data = readBytes(pack, entry);
        if (data == null) {
            return null;
        }
        try {
            BufferedImage img = ImageIO.read(new java.io.ByteArrayInputStream(data));
            if (img == null) {
                return null;
            }
            BufferedImage argb = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    argb.setRGB(x, y, img.getRGB(x, y));
                }
            }
            return argb;
        } catch (IOException e) {
            return null;
        }
    }

    // ---------------- Mischen ----------------

    /** Alle Assets, die in mindestens einer aktiven Ebene (oder einem Override) vorkommen. */
    public Set<String> allAssets() {
        Set<String> all = new LinkedHashSet<>();
        for (Layer l : layers) {
            if (l.enabled) {
                all.addAll(entries(l.pack));
            }
        }
        all.addAll(overrides.keySet());
        return all;
    }

    /** Feature 4/5/8/9: das gemischte Bild eines einzelnen Assets (fuer Vorschau und Export). */
    public BufferedImage compose(String asset) {
        String ov = overrides.get(asset);
        if (VANILLA.equals(ov)) {
            return null;
        }
        if (ov != null) {
            BufferedImage only = readImage(ov, asset);
            if (only != null) {
                return only;
            }
        }
        BufferedImage result = null;
        for (Layer l : layers) {
            if (!l.enabled) {
                continue;
            }
            BufferedImage src = readImage(l.pack, asset);
            if (src == null) {
                continue;
            }
            adjustColors(src, l);
            result = result == null ? initial(src, l) : blendOnto(result, src, l);
        }
        return result;
    }

    private static BufferedImage initial(BufferedImage src, Layer l) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) {
                int argb = src.getRGB(x, y);
                float a = ((argb >>> 24) & 0xFF) / 255f * l.opacity * maskFactor(l.mask, x, y, out.getWidth(), out.getHeight());
                out.setRGB(x, y, ((int) (a * 255) << 24) | (argb & 0xFFFFFF));
            }
        }
        return out;
    }

    private static void adjustColors(BufferedImage img, Layer l) {
        if (l.hue == 0f && l.saturation == 1f && l.brightness == 0f && l.contrast == 1f) {
            return;
        }
        float[] hsb = new float[3];
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                int a = argb >>> 24;
                if (a == 0) {
                    continue;
                }
                Color.RGBtoHSB((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, hsb);
                hsb[0] = (hsb[0] + l.hue / 360f) % 1f;
                if (hsb[0] < 0f) {
                    hsb[0] += 1f;
                }
                hsb[1] = clamp01(hsb[1] * l.saturation);
                hsb[2] = clamp01((hsb[2] - 0.5f) * l.contrast + 0.5f + l.brightness);
                int rgb = Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF;
                img.setRGB(x, y, (a << 24) | rgb);
            }
        }
    }

    private static BufferedImage blendOnto(BufferedImage dst, BufferedImage src, Layer l) {
        int w = dst.getWidth();
        int h = dst.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int d = dst.getRGB(x, y);
                int s = src.getRGB(x * src.getWidth() / w, y * src.getHeight() / h);
                float sa = ((s >>> 24) & 0xFF) / 255f * l.opacity * maskFactor(l.mask, x, y, w, h);
                float da = ((d >>> 24) & 0xFF) / 255f;
                if (sa <= 0f) {
                    out.setRGB(x, y, d);
                    continue;
                }
                int rgb = 0;
                for (int shift = 16; shift >= 0; shift -= 8) {
                    float dc = ((d >> shift) & 0xFF) / 255f;
                    float sc = ((s >> shift) & 0xFF) / 255f;
                    float mixed = da <= 0f ? sc : dc * (1f - sa) + blendChannel(l.blend, dc, sc) * sa;
                    rgb |= ((int) (clamp01(mixed) * 255f)) << shift;
                }
                int alpha = (int) (clamp01(Math.max(da, sa)) * 255f);
                out.setRGB(x, y, (alpha << 24) | rgb);
            }
        }
        return out;
    }

    private static float blendChannel(Blend mode, float d, float s) {
        return switch (mode) {
            case MULTIPLY -> d * s;
            case SCREEN -> 1f - (1f - d) * (1f - s);
            case OVERLAY -> d < 0.5f ? 2f * d * s : 1f - 2f * (1f - d) * (1f - s);
            case ADD -> Math.min(1f, d + s);
            case DIFFERENCE -> Math.abs(d - s);
            default -> s;
        };
    }

    private static float maskFactor(Mask m, int x, int y, int w, int h) {
        return switch (m) {
            case LEFT_HALF -> x < w / 2 ? 1f : 0f;
            case TOP_HALF -> y < h / 2 ? 1f : 0f;
            case GRADIENT_H -> w <= 1 ? 1f : x / (float) (w - 1);
            case GRADIENT_V -> h <= 1 ? 1f : y / (float) (h - 1);
            case EDGES -> {
                int e = Math.max(1, Math.min(w, h) / 8);
                yield (x < e || y < e || x >= w - e || y >= h - e) ? 1f : 0f;
            }
            default -> 1f;
        };
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : Math.min(v, 1f);
    }

    // ---------------- Export und Anwenden (Features 11, 15) ----------------

    private String signature(String asset) {
        StringBuilder sb = new StringBuilder();
        String ov = overrides.get(asset);
        if (ov != null) {
            sb.append("ov:").append(ov).append(stamp(ov));
        }
        for (Layer l : layers) {
            if (l.enabled && entries(l.pack).contains(asset)) {
                sb.append('|').append(l.pack).append(stamp(l.pack)).append(l.opacity).append(l.blend).append(l.mask)
                        .append(l.hue).append(l.saturation).append(l.brightness).append(l.contrast);
            }
        }
        return sb.toString();
    }

    private static byte[] encode(BufferedImage img) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    /** Schreibt das gemischte Pack als ZIP. Nur Assets mit geaenderter Signatur werden neu berechnet. */
    public synchronized int export(Path target) throws IOException {
        Set<String> assets = allAssets();
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        int written = 0;
        try (OutputStream raw = Files.newOutputStream(tmp); ZipOutputStream zip = new ZipOutputStream(raw)) {
            zip.putNextEntry(new ZipEntry("pack.mcmeta"));
            zip.write(("{\"pack\":{\"pack_format\":75,\"supported_formats\":{\"min_inclusive\":1,\"max_inclusive\":999},"
                    + "\"description\":\"VoidVisuals Texture-Mix\"}}").getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            for (String asset : assets) {
                String sig = signature(asset);
                CachedAsset cached = composed.get(asset);
                byte[] png;
                if (cached != null && cached.signature().equals(sig)) {
                    png = cached.png();
                } else {
                    BufferedImage img = compose(asset);
                    if (img == null) {
                        continue;
                    }
                    png = encode(img);
                    composed.put(asset, new CachedAsset(sig, png));
                }
                zip.putNextEntry(new ZipEntry(asset));
                zip.write(png);
                zip.closeEntry();
                written++;
                byte[] meta = findMeta(asset);
                if (meta != null) {
                    zip.putNextEntry(new ZipEntry(asset + ".mcmeta"));
                    zip.write(meta);
                    zip.closeEntry();
                }
            }
        }
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        return written;
    }

    private byte[] findMeta(String asset) {
        for (int i = layers.size() - 1; i >= 0; i--) {
            Layer l = layers.get(i);
            if (l.enabled) {
                byte[] m = readBytes(l.pack, asset + ".mcmeta");
                if (m != null) {
                    return m;
                }
            }
        }
        return null;
    }

    public void exportAsync(String fileName) {
        runAsync("Exportiere...", () -> {
            Path target = packsDir().resolve(fileName.endsWith(".zip") ? fileName : fileName + ".zip");
            int n = export(target);
            status = "Export fertig: " + n + " Texturen in " + target.getFileName();
        }, null);
    }

    /** Feature 15: berechnet das Mix-Pack asynchron und laedt die Ressourcen neu, ohne Neustart. */
    public void applyAsync() {
        Minecraft mc = Minecraft.getInstance();
        runAsync("Mische Texturen...", () -> {
            int n = export(packsDir().resolve(OUTPUT_NAME));
            status = "Gemischt: " + n + " Texturen, lade Ressourcen neu...";
        }, () -> mc.execute(() -> enableOutputPackAndReload(mc)));
    }

    private void enableOutputPackAndReload(Minecraft mc) {
        PackRepository repo = mc.getResourcePackRepository();
        repo.reload();
        String id = "file/" + OUTPUT_NAME;
        List<String> selected = new ArrayList<>(repo.getSelectedIds());
        boolean already = selected.contains(id);
        if (!already) {
            selected.add(id);
        }
        repo.setSelected(selected);
        if (already) {
            mc.reloadResourcePacks();
        } else {
            mc.options.updateResourcePacks(repo);
        }
        status = "Fertig: Mix-Pack ist aktiv.";
    }

    private void runAsync(String start, IoTask task, Runnable afterOk) {
        if (busy) {
            return;
        }
        busy = true;
        status = start;
        CompletableFuture.runAsync(() -> {
            try {
                task.run();
                if (afterOk != null) {
                    afterOk.run();
                }
            } catch (Throwable t) {
                VoidVisualsClient.LOGGER.error("Texture-Mixer Fehler", t);
                status = "Fehler: " + t.getMessage();
            } finally {
                busy = false;
            }
        });
    }

    @FunctionalInterface
    private interface IoTask {
        void run() throws IOException;
    }

    // ---------------- Ebenen-Verwaltung, Undo/Redo, Presets ----------------

    public String toJsonString() {
        JsonObject root = new JsonObject();
        JsonArray arr = new JsonArray();
        for (Layer l : layers) {
            arr.add(l.toJson());
        }
        root.add("layers", arr);
        JsonObject ov = new JsonObject();
        overrides.forEach(ov::addProperty);
        root.add("overrides", ov);
        return new GsonBuilder().setPrettyPrinting().create().toJson(root);
    }

    public void fromJsonString(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        layers.clear();
        overrides.clear();
        if (root.has("layers")) {
            for (JsonElement e : root.getAsJsonArray("layers")) {
                layers.add(Layer.fromJson(e.getAsJsonObject()));
            }
        }
        if (root.has("overrides")) {
            root.getAsJsonObject("overrides").entrySet()
                    .forEach(en -> overrides.put(en.getKey(), en.getValue().getAsString()));
        }
    }

    /** Vor jeder Aenderung aufrufen (Feature 14). */
    public void snapshot() {
        undoStack.push(toJsonString());
        while (undoStack.size() > 50) {
            undoStack.removeLast();
        }
        redoStack.clear();
    }

    public boolean undo() {
        if (undoStack.isEmpty()) {
            return false;
        }
        redoStack.push(toJsonString());
        fromJsonString(undoStack.pop());
        return true;
    }

    public boolean redo() {
        if (redoStack.isEmpty()) {
            return false;
        }
        undoStack.push(toJsonString());
        fromJsonString(redoStack.pop());
        return true;
    }

    public void addLayer(String pack) {
        snapshot();
        layers.add(new Layer(pack));
    }

    public void removeLayer(int index) {
        if (index >= 0 && index < layers.size()) {
            snapshot();
            layers.remove(index);
        }
    }

    public void moveLayer(int index, int delta) {
        int to = index + delta;
        if (index < 0 || index >= layers.size() || to < 0 || to >= layers.size()) {
            return;
        }
        snapshot();
        Layer l = layers.remove(index);
        layers.add(to, l);
    }

    /** Feature 13: Zufalls-Mix, reproduzierbar ueber den Seed. */
    public void randomize(long seed) {
        snapshot();
        Random r = new Random(seed);
        Blend[] blends = Blend.values();
        Mask[] masks = Mask.values();
        for (Layer l : layers) {
            l.enabled = true;
            l.opacity = 0.35f + r.nextFloat() * 0.65f;
            l.blend = blends[r.nextInt(blends.length)];
            l.mask = r.nextInt(3) == 0 ? masks[r.nextInt(masks.length)] : Mask.NONE;
            l.hue = r.nextInt(3) == 0 ? (r.nextFloat() - 0.5f) * 120f : 0f;
            l.saturation = 0.7f + r.nextFloat() * 0.8f;
        }
        Collections.shuffle(layers, r);
    }

    /** Feature 12: Pack-Dateien/-Ordner in den resourcepacks-Ordner kopieren und als Ebene anlegen. */
    public int importPacks(List<Path> files) {
        int added = 0;
        for (Path src : files) {
            try {
                String name = src.getFileName().toString();
                Path dst = packsDir().resolve(name);
                if (Files.isRegularFile(src) && name.toLowerCase().endsWith(".zip")) {
                    if (!src.toAbsolutePath().equals(dst.toAbsolutePath())) {
                        Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
                    }
                } else if (Files.isDirectory(src)) {
                    copyTree(src, dst);
                } else {
                    continue;
                }
                entryCache.remove(name);
                addLayer(name);
                added++;
            } catch (IOException e) {
                VoidVisualsClient.LOGGER.warn("Import fehlgeschlagen: {}", e.toString());
            }
        }
        return added;
    }

    private static void copyTree(Path from, Path to) throws IOException {
        try (Stream<Path> walk = Files.walk(from)) {
            for (Path p : (Iterable<Path>) walk::iterator) {
                Path target = to.resolve(from.relativize(p).toString());
                if (Files.isDirectory(p)) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(p, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    public List<String> listPresets() {
        List<String> names = new ArrayList<>();
        Path dir = mixerDir().resolve("presets");
        if (Files.isDirectory(dir)) {
            try (Stream<Path> s = Files.list(dir)) {
                s.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".json"))
                        .forEach(n -> names.add(n.substring(0, n.length() - 5)));
            } catch (IOException ignored) {
                // Leere Liste genuegt.
            }
        }
        Collections.sort(names);
        return names;
    }

    private static String clean(String name) {
        String c = name.replaceAll("[^A-Za-z0-9_-]", "");
        return c.isEmpty() ? "preset" : c;
    }

    public void savePreset(String name) throws IOException {
        Path file = mixerDir().resolve("presets").resolve(clean(name) + ".json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, toJsonString(), StandardCharsets.UTF_8);
    }

    public boolean loadPreset(String name) throws IOException {
        Path file = mixerDir().resolve("presets").resolve(clean(name) + ".json");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        snapshot();
        fromJsonString(Files.readString(file, StandardCharsets.UTF_8));
        return true;
    }

    public void deletePreset(String name) throws IOException {
        Files.deleteIfExists(mixerDir().resolve("presets").resolve(clean(name) + ".json"));
    }
}
