package de.voidvisuals.client.resourcepacks;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** A resource pack on disk: a .zip file or an unpacked folder. It is only ever read. */
public final class PackSource {
	public final String fileName;
	public final Path path;
	public final boolean folder;

	private PackSource(String fileName, Path path, boolean folder) {
		this.fileName = fileName;
		this.path = path;
		this.folder = folder;
	}

	/** The own textures of the player, they have the same folders as a resource pack. */
	static PackSource own(Path dir) {
		return new PackSource(ResourcepackMixer.OWN, dir, true);
	}

	/** Finds all packs in the resourcepacks folder. */
	public static List<PackSource> scan(Path dir) {
		List<PackSource> result = new ArrayList<>();
		if (!Files.isDirectory(dir)) {
			return result;
		}
		try (Stream<Path> stream = Files.list(dir)) {
			stream.forEach(p -> {
				String name = p.getFileName().toString();
				if (name.startsWith(ResourcepackMixer.OUTPUT_PREFIX)) {
					return;
				}
				if (Files.isDirectory(p) && Files.exists(p.resolve("pack.mcmeta"))) {
					result.add(new PackSource(name, p, true));
				} else if (Files.isRegularFile(p) && name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
					result.add(new PackSource(name, p, false));
				}
			});
		} catch (IOException e) {
			return result;
		}
		result.sort(Comparator.comparing(s -> s.fileName.toLowerCase(Locale.ROOT)));
		return result;
	}

	/** Entry names (forward slashes, no directories). Unsafe names are skipped. */
	public List<String> entries() throws IOException {
		List<String> names = new ArrayList<>();
		if (folder && !Files.isDirectory(path)) {
			return names;
		}
		if (folder) {
			try (Stream<Path> stream = Files.walk(path)) {
				stream.filter(Files::isRegularFile).forEach(p -> {
					String rel = path.relativize(p).toString().replace('\\', '/');
					if (safe(rel)) {
						names.add(rel);
					}
				});
			}
		} else {
			try (ZipFile zip = new ZipFile(path.toFile())) {
				var en = zip.entries();
				while (en.hasMoreElements()) {
					ZipEntry e = en.nextElement();
					if (!e.isDirectory() && safe(e.getName())) {
						names.add(e.getName());
					}
				}
			}
		}
		Collections.sort(names);
		return names;
	}

	/** Reads one entry fully. */
	public byte[] read(String entry) throws IOException {
		if (folder) {
			return Files.readAllBytes(path.resolve(entry));
		}
		try (ZipFile zip = new ZipFile(path.toFile())) {
			ZipEntry e = zip.getEntry(entry);
			if (e == null) {
				throw new IOException("Missing entry " + entry);
			}
			try (InputStream in = zip.getInputStream(e)) {
				return in.readAllBytes();
			}
		}
	}

	/** Opens a zip once so many entries can be read quickly. Null for folders. */
	public ZipFile openZip() throws IOException {
		return folder ? null : new ZipFile(path.toFile());
	}

	public static boolean safe(String name) {
		if (name.isEmpty() || name.startsWith("/") || name.contains("\\") || name.contains(":")) {
			return false;
		}
		for (String part : name.split("/")) {
			if (part.equals("..") || part.equals(".")) {
				return false;
			}
		}
		return true;
	}
}
