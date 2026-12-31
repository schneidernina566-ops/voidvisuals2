package de.voidvisuals.client.ui;

import com.mojang.blaze3d.font.GlyphProvider;
import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.mixin.FontManagerAccess;
import de.voidvisuals.client.mixin.MinecraftAccess;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.font.FontManager;
import net.minecraft.client.gui.font.FontOption;
import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/** Fonts of the HUD: the ones in this mod (open licence, see assets/voidvisuals/font/licenses) and .ttf files of the player. */
public final class Fonts {
	/** id is what is saved. font null = the normal font of the game. */
	public record Face(String id, String name, Identifier font) {
	}

	private static final List<Face> BUILT_IN = List.of(new Face("", "Minecraft", null), new Face("uniform", "Uniform", Identifier.withDefaultNamespace("uniform")),
		face("orbitron", "Orbitron"), face("rajdhani", "Rajdhani"), face("exo2", "Exo 2"), face("jetbrains", "JetBrains Mono"), face("quicksand", "Quicksand"), face("audiowide", "Audiowide"));
	private static final long MAX_FILE = 12_000_000;

	private static List<Face> all = BUILT_IN;
	private static final Map<String, Path> FILES = new HashMap<>();
	private static final Map<String, GlyphProvider> LOADED = new HashMap<>();
	private static final Set<String> BROKEN = new java.util.HashSet<>();
	private static final Map<String, Style> STYLES = new HashMap<>();

	private Fonts() {
	}

	private static Face face(String id, String name) {
		return new Face(id, name, Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, id));
	}

	public static Path dir() {
		return FabricLoader.getInstance().getConfigDir().resolve("voidvisuals").resolve("fonts");
	}

	public static List<Face> all() {
		return all;
	}

	/** Looks for .ttf files in the font folder. Broken files are left out, their names are returned. */
	public static List<String> scan() {
		List<Face> found = new ArrayList<>(BUILT_IN);
		List<String> bad = new ArrayList<>();
		FILES.clear();
		BROKEN.clear();
		try {
			Files.createDirectories(dir());
			try (Stream<Path> s = Files.list(dir())) {
				for (Path p : s.sorted().toList()) {
					String file = p.getFileName().toString();
					if (!file.toLowerCase(Locale.ROOT).endsWith(".ttf")) {
						continue;
					}
					String name = file.substring(0, file.length() - 4);
					String id = "own_" + name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
					if (Files.size(p) > MAX_FILE || !trueType(p) || FILES.containsKey(id)) {
						bad.add(file);
						continue;
					}
					FILES.put(id, p);
					found.add(new Face(id, name.length() > 24 ? name.substring(0, 24) : name, Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, id)));
				}
			}
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("The font folder could not be read", e);
		}
		all = List.copyOf(found);
		STYLES.clear();
		return bad;
	}

	private static boolean trueType(Path p) throws IOException {
		try (InputStream in = Files.newInputStream(p)) {
			byte[] b = in.readNBytes(4);
			return b.length == 4 && (b[0] == 0 && b[1] == 1 && b[2] == 0 && b[3] == 0 || b[0] == 't' && b[1] == 'r' && b[2] == 'u' && b[3] == 'e');
		}
	}

	public static Face get(String id) {
		for (Face f : all) {
			if (f.id.equals(id)) {
				return f;
			}
		}
		return BUILT_IN.get(0);
	}

	/** Reloading resources throws all fonts away, so own fonts are put back when they are missing. */
	private static boolean ready(Face f) {
		if (!FILES.containsKey(f.id)) {
			return true;
		}
		if (BROKEN.contains(f.id)) {
			return false;
		}
		FontManager manager = ((MinecraftAccess) Minecraft.getInstance()).voidvisuals$fonts();
		FontManagerAccess access = (FontManagerAccess) manager;
		if (access.voidvisuals$sets().containsKey(f.font)) {
			return true;
		}
		Path file = FILES.get(f.id);
		try {
			var definition = new TrueTypeGlyphProviderDefinition(f.font, 9.5f, 6f, new TrueTypeGlyphProviderDefinition.Shift(0, 0.5f), "");
			GlyphProvider p = definition.unpack().left().orElseThrow().load(new OneFile(file));
			access.voidvisuals$sets().put(f.font, access.voidvisuals$create(f.font, List.of(new GlyphProvider.Conditional(p, FontOption.Filter.ALWAYS_PASS)), Set.of()));
			access.voidvisuals$providers().add(p);
			LOADED.put(f.id, p);
			return true;
		} catch (IOException | RuntimeException e) {
			VoidVisuals.LOGGER.warn("The font {} can not be used: {}", file, e.toString());
			BROKEN.add(f.id);
			return false;
		}
	}

	/** Text in a font. Falls back to the normal font when the file is broken or a letter is missing. */
	public static Component of(String text, String id) {
		if (id == null || id.isEmpty()) {
			return Component.literal(text);
		}
		Face f = get(id);
		if (f.font == null || !ready(f)) {
			return Component.literal(text);
		}
		GlyphProvider own = LOADED.get(id);
		if (own != null && FILES.containsKey(id)) {
			boolean all = text.codePoints().allMatch(c -> c == ' ' || own.getGlyph(c) != null);
			if (!all) {
				return Component.literal(text);
			}
		}
		return Component.literal(text).withStyle(STYLES.computeIfAbsent(id, k -> Style.EMPTY.withFont(new FontDescription.Resource(f.font))));
	}

	public static int width(String text, String id) {
		return Minecraft.getInstance().font.width(of(text, id));
	}

	/** Gives the loader of the game exactly one file from the disk. */
	private record OneFile(Path file) implements ResourceManager {
		@Override
		public Optional<Resource> getResource(Identifier id) {
			return Optional.of(new Resource(null, () -> Files.newInputStream(file)));
		}

		@Override
		public Set<String> getNamespaces() {
			return Set.of();
		}

		@Override
		public List<Resource> getResourceStack(Identifier id) {
			return List.of();
		}

		@Override
		public Map<Identifier, Resource> listResources(String path, Predicate<Identifier> filter) {
			return Map.of();
		}

		@Override
		public Map<Identifier, List<Resource>> listResourceStacks(String path, Predicate<Identifier> filter) {
			return Map.of();
		}

		@Override
		public Stream<PackResources> listPacks() {
			return Stream.empty();
		}
	}
}
