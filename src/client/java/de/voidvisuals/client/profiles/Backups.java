package de.voidvisuals.client.profiles;

import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.cosmetics.Cosmetics;
import de.voidvisuals.client.resourcepacks.PackSource;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import net.fabricmc.loader.api.FabricLoader;

/** Copies of all settings, cosmetics, presets and own designs in config/voidvisuals/backups. */
public final class Backups {
	private static final DateTimeFormatter NAME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
	/** Folders inside config/voidvisuals that belong to a backup. */
	private static final String[] PARTS = {"cosmetics.json", "cosmetics", "profiles", "fonts", "outfits"};
	/** Automatic copies beyond this number are deleted, the oldest first. Copies made by hand stay. */
	private static final int KEEP = 12;
	private static final long MAX_ENTRY = 40_000_000;

	public record Entry(Path file, String date, String reason, long size) {
		public boolean manual() {
			return reason.equals("manual");
		}
	}

	private Backups() {
	}

	private static Path config() {
		return FabricLoader.getInstance().getConfigDir();
	}

	public static Path dir() {
		return config().resolve("voidvisuals").resolve("backups");
	}

	/** Newest first. */
	public static List<Entry> list() {
		List<Entry> r = new ArrayList<>();
		if (!Files.isDirectory(dir())) {
			return r;
		}
		try (Stream<Path> s = Files.list(dir())) {
			for (Path p : s.toList()) {
				String n = p.getFileName().toString();
				if (n.matches("\\d{4}-\\d\\d-\\d\\d_\\d\\d-\\d\\d-\\d\\d_[\\w.-]+\\.zip")) {
					r.add(new Entry(p, n.substring(8, 10) + "." + n.substring(5, 7) + "." + n.substring(0, 4) + " " + n.substring(11, 13) + ":" + n.substring(14, 16), n.substring(20, n.length() - 4), Files.size(p)));
				}
			}
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("The backups could not be listed", e);
		}
		r.sort(Comparator.comparing((Entry e) -> e.file.getFileName().toString()).reversed());
		return r;
	}

	/** Saves a copy of everything. Returns null when it did not work. */
	public static Path create(String reason) {
		Path tmp = null;
		try {
			Files.createDirectories(dir());
			Path out = dir().resolve(LocalDateTime.now().format(NAME) + "_" + reason.replaceAll("[^\\w.-]", "_") + ".zip");
			tmp = out.resolveSibling(out.getFileName() + ".part");
			try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(tmp))) {
				if (Files.exists(VoidConfig.path())) {
					put(zip, "voidvisuals.json", VoidConfig.path());
				}
				Path base = config().resolve("voidvisuals");
				for (String part : PARTS) {
					Path p = base.resolve(part);
					if (Files.isRegularFile(p)) {
						put(zip, "voidvisuals/" + part, p);
					} else if (Files.isDirectory(p)) {
						try (Stream<Path> s = Files.walk(p)) {
							for (Path f : s.filter(Files::isRegularFile).toList()) {
								put(zip, "voidvisuals/" + base.relativize(f).toString().replace('\\', '/'), f);
							}
						}
					}
				}
			}
			Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING);
			clean();
			return out;
		} catch (IOException e) {
			VoidVisuals.LOGGER.error("The backup could not be written", e);
			try {
				if (tmp != null) {
					Files.deleteIfExists(tmp);
				}
			} catch (IOException ignored) {
				// nothing else to clean up
			}
			return null;
		}
	}

	private static void put(ZipOutputStream zip, String name, Path file) throws IOException {
		zip.putNextEntry(new ZipEntry(name));
		Files.copy(file, zip);
		zip.closeEntry();
	}

	private static void clean() throws IOException {
		int n = 0;
		for (Entry e : list()) {
			if (!e.manual() && ++n > KEEP) {
				Files.deleteIfExists(e.file);
			}
		}
	}

	/** One automatic copy per day, made when the game starts. */
	public static void daily() {
		String today = LocalDate.now().toString();
		if (Files.exists(VoidConfig.path()) && list().stream().noneMatch(e -> e.file.getFileName().toString().startsWith(today))) {
			create("daily");
		}
	}

	public static boolean delete(Entry e) {
		try {
			return Files.deleteIfExists(e.file);
		} catch (IOException x) {
			VoidVisuals.LOGGER.error("The backup could not be deleted", x);
			return false;
		}
	}

	/**
	 * Brings a backup back. The present state is saved first, and the settings in the copy are checked before
	 * anything is replaced.
	 */
	public static boolean restore(Entry e) {
		try (ZipFile zip = new ZipFile(e.file.toFile())) {
			ZipEntry main = zip.getEntry("voidvisuals.json");
			if (main == null) {
				return false;
			}
			VoidConfig loaded;
			try (Reader r = new java.io.InputStreamReader(zip.getInputStream(main), StandardCharsets.UTF_8)) {
				loaded = VoidConfig.fromJson(r);
			}
			if (loaded == null || create("before_restore") == null) {
				return false;
			}
			Path root = config().toAbsolutePath().normalize();
			for (var en = zip.entries(); en.hasMoreElements();) {
				ZipEntry q = en.nextElement();
				String n = q.getName();
				if (q.isDirectory() || !PackSource.safe(n) || !n.startsWith("voidvisuals/") || q.getSize() > MAX_ENTRY) {
					continue;
				}
				Path to = root.resolve(n).normalize();
				if (!to.startsWith(root.resolve("voidvisuals"))) {
					continue;
				}
				Files.createDirectories(to.getParent());
				try (InputStream in = zip.getInputStream(q)) {
					Files.copy(in, to, StandardCopyOption.REPLACE_EXISTING);
				}
			}
			VoidConfig.replace(loaded);
			Cosmetics.reload();
			return true;
		} catch (IOException | RuntimeException x) {
			VoidVisuals.LOGGER.error("The backup could not be restored", x);
			return false;
		}
	}
}
