package de.voidvisuals.client.resourcepacks;

import com.mojang.blaze3d.platform.NativeImage;
import de.voidvisuals.VoidVisuals;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** Small previews of textures inside packs. They are read in the background and thrown away when there are too many. */
public final class Thumbs {
	/** w and h of the picture. An animation is a tall strip, only its first square is shown. */
	public record Thumb(Identifier id, int w, int h) {
	}

	private static final int MAX = 160;
	private static final Map<String, Thumb> DONE = new LinkedHashMap<>(64, 0.75f, true);
	private static final Map<String, CompletableFuture<NativeImage>> RUNNING = new HashMap<>();
	private static final Thumb BAD = new Thumb(null, 0, 0);
	private static int number;

	private Thumbs() {
	}

	/** Null while it is loading. A thumb without id could not be read. */
	public static Thumb get(String source, String entry) {
		String key = source + "|" + entry;
		Thumb t = DONE.get(key);
		if (t != null) {
			return t;
		}
		CompletableFuture<NativeImage> f = RUNNING.get(key);
		if (f == null) {
			if (RUNNING.size() < 12) {
				RUNNING.put(key, CompletableFuture.supplyAsync(() -> {
					try {
						return NativeImage.read(ResourcepackMixer.bytes(source, entry));
					} catch (IOException | RuntimeException e) {
						return null;
					}
				}, Util.ioPool()));
			}
			return null;
		}
		if (!f.isDone()) {
			return null;
		}
		RUNNING.remove(key);
		NativeImage img = f.getNow(null);
		if (img == null) {
			DONE.put(key, BAD);
			return BAD;
		}
		Identifier id = Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, "mixer_thumb/" + number++);
		t = new Thumb(id, img.getWidth(), img.getHeight());
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "voidvisuals thumb", img));
		DONE.put(key, t);
		Iterator<Map.Entry<String, Thumb>> it = DONE.entrySet().iterator();
		while (DONE.size() > MAX && it.hasNext()) {
			release(it.next().getValue());
			it.remove();
		}
		return t;
	}

	private static void release(Thumb t) {
		if (t.id != null) {
			Minecraft.getInstance().getTextureManager().release(t.id);
		}
	}

	public static void clear() {
		DONE.values().forEach(Thumbs::release);
		DONE.clear();
		RUNNING.values().forEach(f -> f.thenAccept(i -> {
			if (i != null) {
				i.close();
			}
		}));
		RUNNING.clear();
	}
}
