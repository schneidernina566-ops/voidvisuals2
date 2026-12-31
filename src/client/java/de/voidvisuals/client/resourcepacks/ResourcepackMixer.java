package de.voidvisuals.client.resourcepacks;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.Lang;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.profiles.ProfileManager;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Mixes several resource packs into ONE new zip. The source packs are only read, never changed.
 * The new pack is written next to them and can then be enabled in Options > Resource Packs.
 *
 * Rules: for a file that exists in several packs the pack higher in the list wins, unless you
 * chose a different winner for that category. Language files and sounds.json are merged key by key.
 */
public final class ResourcepackMixer {
	public static final String OUTPUT_PREFIX = "VoidMix_";
	/** Name of the source with textures the player imported. */
	public static final String OWN = "@own";

	/** Result of looking at the selected packs. */
	public static final class Analysis {
		public final List<String> packs;
		public final int totalFiles;
		public final int conflictFiles;
		/** category -> {pack file names that contain conflicting files, count as string} */
		public final Map<String, List<String>> categoryPacks;
		public final Map<String, Integer> categoryCounts;
		/** Every picture and the sources that contain it. */
		public final Map<String, List<String>> textures;
		/** Damaged files, filled a moment later in the background. Null while it is still checked. */
		public volatile List<PackCheck.Problem> problems;
		public volatile List<PackCheck.Format> formats = List.of();

		Analysis(List<String> packs, int totalFiles, int conflictFiles, Map<String, List<String>> categoryPacks, Map<String, Integer> categoryCounts, Map<String, List<String>> textures) {
			this.textures = textures;
			this.packs = packs;
			this.totalFiles = totalFiles;
			this.conflictFiles = conflictFiles;
			this.categoryPacks = categoryPacks;
			this.categoryCounts = categoryCounts;
		}
	}

	private static volatile List<PackSource> available = new ArrayList<>();
	private static volatile Analysis analysis;
	private static volatile String status = "";
	private static volatile boolean busy;
	private static volatile int generation;
	private static volatile String lastBuilt;

	private ResourcepackMixer() {
	}

	public static Path packDir() {
		return FabricLoader.getInstance().getGameDir().resolve("resourcepacks");
	}

	public static List<PackSource> available() {
		return available;
	}

	public static Analysis analysis() {
		return analysis;
	}

	public static String status() {
		return status;
	}

	public static boolean busy() {
		return busy;
	}

	public static void rescan() {
		available = PackSource.scan(packDir());
		VoidConfig cfg = VoidConfig.get();
		List<String> names = new ArrayList<>();
		for (PackSource s : available) {
			names.add(s.fileName);
		}
		cfg.mixOrder.removeIf(n -> !names.contains(n));
		lastBuilt = lastBuilt != null && Files.exists(packDir().resolve(lastBuilt)) ? lastBuilt : null;
		analyzeAsync();
	}

	public static PackSource find(String fileName) {
		for (PackSource s : available) {
			if (s.fileName.equals(fileName)) {
				return s;
			}
		}
		return null;
	}

	/** Category of a file, e.g. "textures/block" or "lang". Used to choose winners. */
	public static String category(String entry) {
		String[] parts = entry.split("/");
		if (parts.length >= 4 && parts[0].equals("assets")) {
			return parts.length >= 5 ? parts[2] + "/" + parts[3] : parts[2];
		}
		return parts.length > 1 ? parts[0] : "other";
	}

	private static boolean special(String entry) {
		return entry.equals("pack.mcmeta") || entry.equals("pack.png");
	}

	private static boolean mergedJson(String entry) {
		return entry.startsWith("assets/") && (entry.endsWith("sounds.json") && entry.split("/").length == 3
			|| entry.contains("/lang/") && entry.endsWith(".json"));
	}

	/** Re-reads the selected packs in the background. */
	public static void analyzeAsync() {
		List<PackSource> selected = selected();
		int gen = ++generation;
		if (selected.isEmpty()) {
			analysis = null;
			status = "";
			return;
		}
		status = "Analyzing ...";
		Thread t = new Thread(() -> {
			try {
				Analysis result = analyze(selected);
				if (gen == generation) {
					analysis = result;
					status = "";
				}
				List<PackCheck.Format> formats = new ArrayList<>();
				List<PackCheck.Problem> problems = new ArrayList<>();
				for (PackSource p : selected) {
					if (!p.fileName.equals(OWN)) {
						formats.add(PackCheck.format(p));
					}
				}
				result.formats = formats;
				for (PackSource p : selected) {
					if (gen != generation) {
						return;
					}
					problems.addAll(PackCheck.problems(p));
				}
				result.problems = problems;
			} catch (Exception e) {
				VoidVisuals.LOGGER.error("Pack analysis failed", e);
				if (gen == generation) {
					analysis = null;
					status = "Could not read a pack: " + e.getMessage();
				}
			}
		}, "voidvisuals-pack-analysis");
		t.setDaemon(true);
		t.start();
	}

	/** Folder with the textures the player imported. */
	public static Path ownDir() {
		return FabricLoader.getInstance().getConfigDir().resolve("voidvisuals").resolve("textures");
	}

	public static Path exportDir() {
		return ProfileManager.exports().resolve("textures");
	}

	/** Everything that takes part: own textures first, then the packs in their order. */
	public static List<PackSource> selected() {
		List<PackSource> list = new ArrayList<>();
		if (hasOwn()) {
			list.add(PackSource.own(ownDir()));
		}
		for (String name : VoidConfig.get().mixOrder) {
			PackSource s = find(name);
			if (s != null) {
				list.add(s);
			}
		}
		return list;
	}

	private static boolean hasOwn() {
		try {
			return Files.isDirectory(ownDir()) && !PackSource.own(ownDir()).entries().isEmpty();
		} catch (IOException e) {
			return false;
		}
	}

	/** Reads one file from a pack or from the own textures. */
	public static byte[] bytes(String source, String entry) throws IOException {
		if (!PackSource.safe(entry)) {
			throw new IOException("Bad name");
		}
		PackSource p = source.equals(OWN) ? PackSource.own(ownDir()) : find(source);
		if (p == null) {
			throw new IOException("Missing pack " + source);
		}
		return p.read(entry);
	}

	/** The source that wins for a file with the present choices. */
	public static String winner(String entry, List<String> sources) {
		VoidConfig cfg = VoidConfig.get();
		return pick(entry, sources, cfg.mixPrefs, cfg.mixFiles);
	}

	private static String pick(String entry, List<String> sources, Map<String, String> prefs, Map<String, String> files) {
		String one = files.get(entry);
		if (one != null && sources.contains(one)) {
			return one;
		}
		String cat = prefs.get(category(entry));
		return cat != null && sources.contains(cat) && !sources.get(0).equals(OWN) ? cat : sources.get(0);
	}

	/**
	 * Puts an own picture in the place of a texture.
	 *
	 * @return null when it worked, otherwise the reason
	 */
	public static String importTexture(String entry, Path png) {
		try {
			if (!PackSource.safe(entry) || !entry.endsWith(".png")) {
				return "Choose a texture first";
			}
			if (Files.size(png) > 16_000_000) {
				return "The picture is too large";
			}
			byte[] data = Files.readAllBytes(png);
			String bad = PackCheck.png(data);
			if (bad != null) {
				return bad;
			}
			Path to = ownDir().resolve(entry);
			Files.createDirectories(to.getParent());
			Files.write(to, data);
			VoidConfig.get().mixFiles.put(entry, OWN);
			VoidConfig.save();
			return null;
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("The texture could not be imported", e);
			return "Could not do that";
		}
	}

	public static void removeOwn(String entry) {
		try {
			if (PackSource.safe(entry)) {
				Files.deleteIfExists(ownDir().resolve(entry));
			}
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("The texture could not be removed", e);
		}
		VoidConfig.get().mixFiles.remove(entry, OWN);
		VoidConfig.save();
	}

	/** Writes one texture into the export folder. Returns the file or null. */
	public static Path exportTexture(String source, String entry) {
		try {
			Path to = exportDir().resolve(entry.replaceFirst("^assets/", ""));
			Files.createDirectories(to.getParent());
			Files.write(to, bytes(source, entry));
			return to;
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("The texture could not be exported", e);
			return null;
		}
	}

	/** File name of the pack that was built last, null when there is none. */
	public static String lastBuilt() {
		return lastBuilt;
	}

	/** Puts the last mixed pack on top of the active resource packs and loads them. */
	public static boolean activate(net.minecraft.client.Minecraft mc) {
		String file = lastBuilt;
		if (file == null) {
			return false;
		}
		var repo = mc.getResourcePackRepository();
		repo.reload();
		String id = "file/" + file;
		if (!repo.isAvailable(id)) {
			return false;
		}
		// older mixes would lie on top of each other
		for (String old : new ArrayList<>(repo.getSelectedIds())) {
			if (old.startsWith("file/" + OUTPUT_PREFIX)) {
				repo.removePack(old);
			}
		}
		repo.addPack(id);
		mc.options.updateResourcePacks(repo);
		return true;
	}

	// ----- saved selections ------------------------------------------------------------------------

	public static void saveProfile(String name) {
		VoidConfig cfg = VoidConfig.get();
		VoidConfig.MixProfile p = new VoidConfig.MixProfile();
		p.order.addAll(cfg.mixOrder);
		p.prefs.putAll(cfg.mixPrefs);
		p.files.putAll(cfg.mixFiles);
		cfg.mixProfiles.put(name, p);
		VoidConfig.save();
	}

	/** Returns the number of packs that are missing by now. */
	public static int loadProfile(String name) {
		VoidConfig cfg = VoidConfig.get();
		VoidConfig.MixProfile p = cfg.mixProfiles.get(name);
		if (p == null) {
			return -1;
		}
		cfg.mixOrder = new ArrayList<>(p.order);
		cfg.mixPrefs = new LinkedHashMap<>(p.prefs);
		cfg.mixFiles = new LinkedHashMap<>(p.files);
		rescan();
		VoidConfig.save();
		return p.order.size() - cfg.mixOrder.size();
	}

	private static Analysis analyze(List<PackSource> packs) throws IOException {
		Map<String, List<Integer>> owners = new HashMap<>();
		for (int i = 0; i < packs.size(); i++) {
			for (String entry : packs.get(i).entries()) {
				if (!special(entry)) {
					owners.computeIfAbsent(entry, k -> new ArrayList<>()).add(i);
				}
			}
		}
		Map<String, List<String>> textures = new TreeMap<>();
		owners.forEach((entry, list) -> {
			if (entry.endsWith(".png")) {
				textures.put(entry, list.stream().map(i -> packs.get(i).fileName).toList());
			}
		});
		int conflicts = 0;
		Map<String, java.util.Set<String>> catPacks = new TreeMap<>();
		Map<String, Integer> catCounts = new TreeMap<>();
		for (Map.Entry<String, List<Integer>> e : owners.entrySet()) {
			if (e.getValue().size() > 1) {
				conflicts++;
				String cat = category(e.getKey());
				catCounts.merge(cat, 1, Integer::sum);
				java.util.Set<String> set = catPacks.computeIfAbsent(cat, k -> new java.util.LinkedHashSet<>());
				for (int idx : e.getValue()) {
					set.add(packs.get(idx).fileName);
				}
			}
		}
		Map<String, List<String>> catList = new TreeMap<>();
		for (Map.Entry<String, java.util.Set<String>> e : catPacks.entrySet()) {
			catList.put(e.getKey(), new ArrayList<>(e.getValue()));
		}
		List<String> names = new ArrayList<>();
		for (PackSource p : packs) {
			names.add(p.fileName);
		}
		return new Analysis(names, owners.size(), conflicts, catList, catCounts, textures);
	}

	/** Builds the mixed pack in the background. */
	public static void buildAsync(String rawName) {
		if (busy) {
			return;
		}
		List<PackSource> packs = selected();
		String name = ProfileManager.clean(rawName);
		if (packs.size() < 2) {
			status = "Select at least two packs or import a texture.";
			return;
		}
		if (name.isEmpty()) {
			name = "Mix";
		}
		String finalName = name;
		Map<String, String> prefs = new LinkedHashMap<>(VoidConfig.get().mixPrefs);
		Map<String, String> single = new LinkedHashMap<>(VoidConfig.get().mixFiles);
		busy = true;
		status = "Building ...";
		Thread t = new Thread(() -> {
			try {
				status = build(packs, prefs, single, finalName, packDir());
			} catch (Exception e) {
				VoidVisuals.LOGGER.error("Pack mix failed", e);
				status = Lang.tr("Failed") + ": " + e.getMessage();
				net.minecraft.client.Minecraft.getInstance().execute(() -> de.voidvisuals.client.Notify.error("The pack could not be built"));
			} finally {
				busy = false;
			}
		}, "voidvisuals-pack-build");
		t.setDaemon(true);
		t.start();
	}

	private static Path uniqueOutput(Path dir, String name) {
		Path out = dir.resolve(OUTPUT_PREFIX + name + ".zip");
		int n = 2;
		while (Files.exists(out)) {
			out = dir.resolve(OUTPUT_PREFIX + name + "_" + n++ + ".zip");
		}
		return out;
	}

	static String build(List<PackSource> packs, Map<String, String> prefs, Map<String, String> single, String name, Path outDir) throws IOException {
		// winner per file
		Map<String, List<Integer>> owners = new TreeMap<>();
		for (int i = 0; i < packs.size(); i++) {
			for (String entry : packs.get(i).entries()) {
				if (!special(entry)) {
					owners.computeIfAbsent(entry, k -> new ArrayList<>()).add(i);
				}
			}
		}
		byte[] mcmeta = null;
		PackSource metaSource = null;
		for (PackSource p : packs) {
			try {
				mcmeta = p.read("pack.mcmeta");
				metaSource = p;
				break;
			} catch (IOException ignored) {
				// try the next pack
			}
		}
		if (mcmeta == null) {
			throw new IOException("none of the packs has a pack.mcmeta");
		}
		JsonObject meta = JsonParser.parseString(new String(mcmeta, StandardCharsets.UTF_8)).getAsJsonObject();
		JsonObject packSection = meta.has("pack") && meta.get("pack").isJsonObject() ? meta.getAsJsonObject("pack") : new JsonObject();
		StringBuilder desc = new StringBuilder("Void Visuals mix: ");
		for (int i = 0; i < packs.size(); i++) {
			desc.append(i > 0 ? " + " : "").append(packs.get(i).fileName.equals(OWN) ? Lang.tr("My textures") : packs.get(i).fileName.replaceAll("\\.zip$", ""));
		}
		packSection.addProperty("description", desc.toString());
		meta.add("pack", packSection);
		meta.remove("overlays");
		meta.remove("filter");

		// open zips once
		ZipFile[] zips = new ZipFile[packs.size()];
		Path out = uniqueOutput(outDir, name);
		Path tmp = out.resolveSibling(out.getFileName() + ".part");
		int files = 0;
		int conflicts = 0;
		int merged = 0;
		try {
			for (int i = 0; i < packs.size(); i++) {
				zips[i] = packs.get(i).openZip();
			}
			try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(tmp))) {
				putBytes(zos, "pack.mcmeta", meta.toString().getBytes(StandardCharsets.UTF_8));
				// pack.png from the highest priority pack that has one
				for (int i = 0; i < packs.size(); i++) {
					try {
						putBytes(zos, "pack.png", read(packs, zips, i, "pack.png"));
						break;
					} catch (IOException ignored) {
						// no icon in this pack
					}
				}
				for (Map.Entry<String, List<Integer>> e : owners.entrySet()) {
					String entry = e.getKey();
					List<Integer> list = e.getValue();
					if (entry.endsWith(".png.mcmeta")) {
						// an animation only fits to the picture of the same pack
						List<Integer> pictures = owners.get(entry.substring(0, entry.length() - 7));
						if (pictures != null) {
							int from = winner(packs, pictures, entry.substring(0, entry.length() - 7), prefs, single);
							if (!list.contains(from)) {
								continue;
							}
							putBytes(zos, entry, read(packs, zips, from, entry));
							files++;
							continue;
						}
					}
					int winner = winner(packs, list, entry, prefs, single);
					if (list.size() > 1) {
						conflicts++;
					}
					byte[] data = null;
					if (list.size() > 1 && mergedJson(entry)) {
						data = mergeJson(packs, zips, list, winner, entry);
						if (data != null) {
							merged++;
						}
					}
					if (data == null) {
						data = read(packs, zips, winner, entry);
					}
					putBytes(zos, entry, data);
					files++;
				}
			}
			Files.move(tmp, out);
			lastBuilt = out.getFileName().toString();
		} finally {
			for (ZipFile z : zips) {
				if (z != null) {
					try {
						z.close();
					} catch (IOException ignored) {
						// closing a read-only zip
					}
				}
			}
			Files.deleteIfExists(tmp);
		}
		return String.format(Lang.tr("Done: %s (%d files, %d conflicts resolved, %d merged). Pack info from %s"),
			out.getFileName(), files, conflicts, merged, metaSource.fileName);
	}

	private static int winner(List<PackSource> packs, List<Integer> list, String entry, Map<String, String> prefs, Map<String, String> single) {
		String name = pick(entry, list.stream().map(i -> packs.get(i).fileName).toList(), prefs, single);
		for (int i : list) {
			if (packs.get(i).fileName.equals(name)) {
				return i;
			}
		}
		return list.get(0);
	}

	private static byte[] read(List<PackSource> packs, ZipFile[] zips, int index, String entry) throws IOException {
		if (zips[index] == null) {
			return packs.get(index).read(entry);
		}
		ZipEntry ze = zips[index].getEntry(entry);
		if (ze == null) {
			throw new IOException("Missing " + entry);
		}
		try (InputStream in = zips[index].getInputStream(ze)) {
			return in.readAllBytes();
		}
	}

	/** Merges lang / sounds.json: keys of the winner win, keys only in other packs are added. */
	private static byte[] mergeJson(List<PackSource> packs, ZipFile[] zips, List<Integer> list, int winner, String entry) {
		try {
			List<Integer> order = new ArrayList<>(list);
			order.remove((Integer) winner);
			order.add(0, winner);
			JsonObject result = new JsonObject();
			// lowest priority first so later (higher) packs overwrite
			for (int i = order.size() - 1; i >= 0; i--) {
				JsonElement el = JsonParser.parseString(new String(read(packs, zips, order.get(i), entry), StandardCharsets.UTF_8));
				if (!el.isJsonObject()) {
					return null;
				}
				for (Map.Entry<String, JsonElement> kv : el.getAsJsonObject().entrySet()) {
					result.add(kv.getKey(), kv.getValue());
				}
			}
			return result.toString().getBytes(StandardCharsets.UTF_8);
		} catch (Exception e) {
			return null;
		}
	}

	private static void putBytes(ZipOutputStream zos, String name, byte[] data) throws IOException {
		ZipEntry ze = new ZipEntry(name);
		ze.setTime(0L);
		zos.putNextEntry(ze);
		zos.write(data);
		zos.closeEntry();
	}
}
