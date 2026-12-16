package dev.voidvisuals.mixer;

import dev.voidvisuals.mixer.TextureMixer.Blend;
import dev.voidvisuals.mixer.TextureMixer.Layer;
import dev.voidvisuals.mixer.TextureMixer.Mask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Testet die Mischlogik des Texture-Mixers ohne Minecraft: echte ZIP-Packs, echte Pixel. */
class TextureMixerTest {
    private static final String STONE = "assets/minecraft/textures/block/stone.png";
    private static final String EXTRA = "assets/minecraft/textures/block/extra.png";

    private final TextureMixer mixer = TextureMixer.I;

    @TempDir
    Path root;

    @BeforeEach
    void setUp() throws IOException {
        TextureMixer.useTestRoot(root);
        Files.createDirectories(root.resolve("resourcepacks"));
        mixer.layers.clear();
        mixer.overrides.clear();
        pack("a.zip", new Object[][]{{STONE, 200, 100, 50}});
        pack("b.zip", new Object[][]{{STONE, 100, 200, 255}, {EXTRA, 10, 20, 30}});
    }

    /** Legt ein ZIP-Pack an. Jede Zeile: Pfad, r, g, b (4x4 Pixel einfarbig). */
    private void pack(String name, Object[][] textures) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(root.resolve("resourcepacks").resolve(name)))) {
            for (Object[] t : textures) {
                BufferedImage img = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
                int rgb = 0xFF000000 | ((int) t[1] << 16) | ((int) t[2] << 8) | (int) t[3];
                for (int y = 0; y < 4; y++) {
                    for (int x = 0; x < 4; x++) {
                        img.setRGB(x, y, rgb);
                    }
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                ImageIO.write(img, "png", out);
                zip.putNextEntry(new ZipEntry((String) t[0]));
                zip.write(out.toByteArray());
                zip.closeEntry();
            }
        }
    }

    private static int r(int argb) {
        return (argb >> 16) & 0xFF;
    }

    private static int g(int argb) {
        return (argb >> 8) & 0xFF;
    }

    private static int b(int argb) {
        return argb & 0xFF;
    }

    private void layers(String... packs) {
        for (String p : packs) {
            mixer.layers.add(new Layer(p));
        }
    }

    @Test
    void listsPacksAndTheirTextures() {
        assertEquals(java.util.List.of("a.zip", "b.zip"), TextureMixer.listPacks());
        assertTrue(mixer.entries("b.zip").contains(EXTRA));
        assertEquals(2, mixer.entries("b.zip").size());
    }

    @Test
    void singleLayerReturnsTheTexture() {
        layers("a.zip");
        BufferedImage img = mixer.compose(STONE);
        assertNotNull(img);
        assertEquals(200, r(img.getRGB(0, 0)));
        assertEquals(100, g(img.getRGB(2, 2)));
    }

    @Test
    void normalBlendAtFullOpacityShowsTopLayer() {
        layers("a.zip", "b.zip");
        BufferedImage img = mixer.compose(STONE);
        assertEquals(100, r(img.getRGB(1, 1)));
        assertEquals(200, g(img.getRGB(1, 1)));
        assertEquals(255, b(img.getRGB(1, 1)));
    }

    @Test
    void halfOpacityBlendsBothLayers() {
        layers("a.zip", "b.zip");
        mixer.layers.get(1).opacity = 0.5f;
        BufferedImage img = mixer.compose(STONE);
        // 200*0.5 + 100*0.5 = 150, 100*0.5 + 200*0.5 = 150, 50*0.5 + 255*0.5 = 152
        assertEquals(150, r(img.getRGB(0, 0)), 1);
        assertEquals(150, g(img.getRGB(0, 0)), 1);
        assertEquals(152, b(img.getRGB(0, 0)), 2);
    }

    @Test
    void multiplyBlend() {
        layers("a.zip", "b.zip");
        mixer.layers.get(1).blend = Blend.MULTIPLY;
        BufferedImage img = mixer.compose(STONE);
        assertEquals(200 * 100 / 255, r(img.getRGB(0, 0)), 2);
        assertEquals(100 * 200 / 255, g(img.getRGB(0, 0)), 2);
        assertEquals(50, b(img.getRGB(0, 0)), 2);
    }

    @Test
    void screenAddAndDifferenceBlends() {
        layers("a.zip", "b.zip");
        mixer.layers.get(1).blend = Blend.ADD;
        assertEquals(255, r(mixer.compose(STONE).getRGB(0, 0)));            // 200+100 gekappt
        mixer.layers.get(1).blend = Blend.DIFFERENCE;
        assertEquals(100, r(mixer.compose(STONE).getRGB(0, 0)), 1);        // |200-100|
        mixer.layers.get(1).blend = Blend.SCREEN;
        int expected = 255 - (255 - 200) * (255 - 100) / 255;
        assertEquals(expected, r(mixer.compose(STONE).getRGB(0, 0)), 2);
    }

    @Test
    void maskLeftHalfOnlyAffectsLeftSide() {
        layers("a.zip", "b.zip");
        mixer.layers.get(1).mask = Mask.LEFT_HALF;
        BufferedImage img = mixer.compose(STONE);
        assertEquals(100, r(img.getRGB(0, 0)));  // links: Ebene B
        assertEquals(200, r(img.getRGB(3, 0)));  // rechts: weiter Ebene A
    }

    @Test
    void gradientMaskFadesAcross() {
        layers("a.zip", "b.zip");
        mixer.layers.get(1).mask = Mask.GRADIENT_H;
        BufferedImage img = mixer.compose(STONE);
        assertEquals(200, r(img.getRGB(0, 0)), 1);   // x=0: Maske 0, nur A
        assertEquals(100, r(img.getRGB(3, 0)), 1);   // x=3: Maske 1, nur B
    }

    @Test
    void colorAdjustmentChangesPixels() {
        layers("a.zip");
        mixer.layers.get(0).brightness = 0.2f;
        int bright = mixer.compose(STONE).getRGB(0, 0);
        mixer.layers.get(0).brightness = 0f;
        mixer.layers.get(0).saturation = 0f;
        int gray = mixer.compose(STONE).getRGB(0, 0);
        assertTrue(r(bright) > 200);
        assertEquals(r(gray), g(gray));
        assertEquals(g(gray), b(gray));
    }

    @Test
    void layerOnlyInOnePackStillAppears() {
        layers("a.zip", "b.zip");
        BufferedImage extra = mixer.compose(EXTRA);
        assertEquals(10, r(extra.getRGB(0, 0)));
    }

    @Test
    void disabledLayersAreSkipped() {
        layers("a.zip", "b.zip");
        mixer.layers.get(1).enabled = false;
        assertEquals(200, r(mixer.compose(STONE).getRGB(0, 0)));
    }

    @Test
    void overrideUsesOnlyThatPackForTheAsset() {
        layers("a.zip", "b.zip");
        mixer.layers.get(1).opacity = 0.5f;
        mixer.overrides.put(STONE, "a.zip");
        assertEquals(200, r(mixer.compose(STONE).getRGB(0, 0)));
    }

    @Test
    void vanillaOverrideSkipsLayersAndExport() throws IOException {
        layers("a.zip", "b.zip");
        mixer.overrides.put(STONE, TextureMixer.VANILLA);
        assertNull(mixer.compose(STONE));
        Path out = root.resolve("out.zip");
        mixer.export(out);
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(out.toFile())) {
            assertNull(zip.getEntry(STONE));
            assertTrue(zip.getEntry(EXTRA) != null);
        }
    }

    @Test
    void loadImageReadsSinglePackWithoutMixing() {
        BufferedImage img = TextureMixer.loadImage("b.zip", STONE);
        assertEquals(100, r(img.getRGB(0, 0)));
        assertNull(TextureMixer.loadImage("a.zip", EXTRA));
    }

    @Test
    void missingAssetGivesNull() {
        layers("a.zip");
        assertNull(mixer.compose("assets/minecraft/textures/block/nope.png"));
    }

    @Test
    void exportWritesAValidPack() throws IOException {
        layers("a.zip", "b.zip");
        mixer.layers.get(1).opacity = 0.5f;
        Path out = root.resolve("resourcepacks").resolve("mix.zip");
        int written = mixer.export(out);
        assertEquals(2, written);
        try (ZipFile zip = new ZipFile(out.toFile())) {
            assertNotNull(zip.getEntry("pack.mcmeta"));
            ZipEntry stone = zip.getEntry(STONE);
            assertNotNull(stone);
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(zip.getInputStream(stone).readAllBytes()));
            assertEquals(150, r(img.getRGB(0, 0)), 1);
            assertNotNull(zip.getEntry(EXTRA));
        }
    }

    @Test
    void secondExportUsesCacheAndTracksChanges() throws IOException {
        layers("a.zip", "b.zip");
        Path out = root.resolve("resourcepacks").resolve("mix.zip");
        mixer.export(out);
        mixer.layers.get(1).opacity = 0f;
        mixer.export(out);
        try (ZipFile zip = new ZipFile(out.toFile())) {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(zip.getInputStream(zip.getEntry(STONE)).readAllBytes()));
            assertEquals(200, r(img.getRGB(0, 0)), 1);   // Aenderung kam an, kein veralteter Cache
        }
    }

    @Test
    void undoRedoRestoresState() {
        mixer.addLayer("a.zip");
        mixer.addLayer("b.zip");
        assertEquals(2, mixer.layers.size());
        assertTrue(mixer.undo());
        assertEquals(1, mixer.layers.size());
        assertTrue(mixer.redo());
        assertEquals(2, mixer.layers.size());
    }

    @Test
    void moveAndRemoveLayers() {
        layers("a.zip", "b.zip");
        mixer.moveLayer(0, 1);
        assertEquals("b.zip", mixer.layers.get(0).pack);
        mixer.removeLayer(0);
        assertEquals(1, mixer.layers.size());
        assertEquals("a.zip", mixer.layers.get(0).pack);
    }

    @Test
    void presetRoundTrip() throws IOException {
        layers("a.zip", "b.zip");
        mixer.layers.get(1).blend = Blend.OVERLAY;
        mixer.layers.get(1).opacity = 0.3f;
        mixer.overrides.put(STONE, "a.zip");
        mixer.savePreset("test-1");
        assertEquals(java.util.List.of("test-1"), mixer.listPresets());
        mixer.layers.clear();
        mixer.overrides.clear();
        assertTrue(mixer.loadPreset("test-1"));
        assertEquals(2, mixer.layers.size());
        assertEquals(Blend.OVERLAY, mixer.layers.get(1).blend);
        assertEquals(0.3f, mixer.layers.get(1).opacity, 0.001f);
        assertEquals("a.zip", mixer.overrides.get(STONE));
        mixer.deletePreset("test-1");
        assertTrue(mixer.listPresets().isEmpty());
    }

    @Test
    void randomMixIsReproducibleForTheSameSeed() {
        layers("a.zip", "b.zip");
        mixer.randomize(42L);
        String first = mixer.toJsonString();
        mixer.fromJsonString("{\"layers\":[{\"pack\":\"a.zip\"},{\"pack\":\"b.zip\"}]}");
        mixer.randomize(42L);
        assertEquals(first, mixer.toJsonString());
    }

    @Test
    void importCopiesZipIntoPackFolder() throws IOException {
        Path outside = Files.createDirectories(root.resolve("downloads"));
        Path src = outside.resolve("neu.zip");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(src))) {
            z.putNextEntry(new ZipEntry("pack.mcmeta"));
            z.write("{}".getBytes());
            z.closeEntry();
        }
        assertEquals(1, mixer.importPacks(java.util.List.of(src)));
        assertTrue(Files.exists(root.resolve("resourcepacks").resolve("neu.zip")));
        assertEquals("neu.zip", mixer.layers.get(mixer.layers.size() - 1).pack);
    }
}
