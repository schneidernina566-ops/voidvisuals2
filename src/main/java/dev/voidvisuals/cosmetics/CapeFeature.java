package dev.voidvisuals.cosmetics;

import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.ColorSetting;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.feature.FloatSetting;
import dev.voidvisuals.feature.StringSetting;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Eigener Umhang: aus dem Generator (Muster und Farben) oder aus einer PNG in config/voidvisuals/capes.
 * Sichtbar nur auf deinem Bildschirm; andere sehen ihn nur, wenn ein Server-Relay das verteilt (noch nicht gebaut).
 */
public final class CapeFeature extends Feature {
    public static volatile CapeFeature instance;
    public static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("voidvisuals").resolve("capes");
    private static final Identifier TEX = Identifier.fromNamespaceAndPath("voidvisuals", "dynamic/cape");
    private static final long MAX_BYTES = 1024L * 1024L;

    private final ChoiceSetting source = add(new ChoiceSetting("Quelle", 0, "Generator", "PNG-Datei"));
    private final ChoiceSetting pattern = add(new ChoiceSetting("Muster", 0, CapeGenerator.PATTERNS));
    private final ColorSetting color1 = add(new ColorSetting("Farbe 1", 0xFF1A0033));
    private final ColorSetting color2 = add(new ColorSetting("Farbe 2", 0xFF9D4EDD));
    private final FloatSetting variant = add(new FloatSetting("Variante", 1f, 0f, 99f));
    private final StringSetting file = add(new StringSetting("PNG-Datei", "cape.png", 64));

    private String builtFor = "";
    private DynamicTexture texture;
    private volatile boolean ready;

    public CapeFeature() {
        super("custom_cape", "Eigener Umhang", "Umhang aus dem Generator oder aus einer PNG-Datei (nur für dich sichtbar)",
                Category.COSMETICS);
        instance = this;
    }

    public static boolean active() {
        CapeFeature f = instance;
        return f != null && f.isEnabled() && f.ready;
    }

    /** Liefert die Haut mit dem eigenen Umhang. */
    public static PlayerSkin apply(PlayerSkin skin) {
        ClientAsset.ResourceTexture cape = new ClientAsset.ResourceTexture(TEX, TEX);
        return new PlayerSkin(skin.body(), cape, skin.elytra(), skin.model(), skin.secure());
    }

    @Override
    protected void onDisable() {
        ready = false;
        builtFor = "";
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(TEX);
            texture = null;
        }
    }

    @Override
    protected void onTick(Minecraft mc) {
        String sig = source.get() + "|" + pattern.get() + "|" + color1.get() + "|" + color2.get() + "|"
                + (int) variant.get().floatValue() + "|" + file.get();
        if (!sig.equals(builtFor)) {
            builtFor = sig;
            rebuild(mc);
        }
    }

    private void rebuild(Minecraft mc) {
        NativeImage img = null;
        try {
            if (source.get() == 1) {
                img = readPng();
            }
            if (img == null) {
                img = generated();
            }
            if (texture != null) {
                mc.getTextureManager().release(TEX);
            }
            texture = new DynamicTexture(() -> "voidvisuals_cape", img);
            mc.getTextureManager().register(TEX, texture);
            ready = true;
        } catch (RuntimeException e) {
            ready = false;
            VoidVisualsClient.LOGGER.warn("Umhang konnte nicht erstellt werden: {}", e.toString());
        }
    }

    private NativeImage generated() {
        int[] px = CapeGenerator.render(pattern.get(), color1.get(), color2.get(), (long) variant.get().floatValue());
        NativeImage img = new NativeImage(CapeGenerator.W, CapeGenerator.H, true);
        for (int y = 0; y < CapeGenerator.H; y++) {
            for (int x = 0; x < CapeGenerator.W; x++) {
                img.setPixel(x, y, px[y * CapeGenerator.W + x]);
            }
        }
        return img;
    }

    /** Liest die PNG aus dem Umhang-Ordner; bei jedem Problem null (dann gilt der Generator). */
    private NativeImage readPng() {
        String name = CapeGenerator.safePngName(file.get());
        if (name.isEmpty()) {
            return null;
        }
        Path p = DIR.resolve(name).normalize();
        try {
            if (!p.startsWith(DIR.normalize()) || !Files.isRegularFile(p) || Files.size(p) > MAX_BYTES) {
                return null;
            }
            try (InputStream in = Files.newInputStream(p)) {
                NativeImage img = NativeImage.read(in);
                if (img.getWidth() < CapeGenerator.REGION_W || img.getHeight() < CapeGenerator.REGION_H
                        || img.getWidth() > 1024 || img.getHeight() > 1024) {
                    img.close();
                    return null;
                }
                return img;
            }
        } catch (IOException | RuntimeException e) {
            VoidVisualsClient.LOGGER.warn("Umhang-PNG konnte nicht gelesen werden: {}", e.toString());
            return null;
        }
    }
}
