package de.voidvisuals.client.resourcepacks;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.SharedConstants;
import net.minecraft.server.packs.PackType;

/** Finds damaged files in resource packs and checks whether a pack was made for this version of the game. */
public final class PackCheck {
	public record Problem(String pack, String entry, String reason) {
	}

	/** fits: 1 = made for this version, 0 = other version, -1 = no readable pack.mcmeta. */
	public record Format(String pack, String text, int fits) {
	}

	private static final int LIMIT = 60;

	private PackCheck() {
	}

	/** Pack format of the running game. */
	public static int game() {
		return SharedConstants.getCurrentVersion().packVersion(PackType.CLIENT_RESOURCES).major();
	}

	public static Format format(PackSource p) {
		try {
			JsonObject pack = JsonParser.parseString(new String(p.read("pack.mcmeta"), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("pack");
			int min;
			int max;
			if (pack.has("min_format") || pack.has("max_format")) {
				min = pack.has("min_format") ? number(pack.get("min_format")) : 0;
				max = pack.has("max_format") ? number(pack.get("max_format")) : Integer.MAX_VALUE;
			} else if (pack.has("supported_formats")) {
				JsonElement s = pack.get("supported_formats");
				if (s.isJsonObject()) {
					min = s.getAsJsonObject().get("min_inclusive").getAsInt();
					max = s.getAsJsonObject().get("max_inclusive").getAsInt();
				} else if (s.isJsonArray()) {
					JsonArray a = s.getAsJsonArray();
					min = a.get(0).getAsInt();
					max = a.get(a.size() - 1).getAsInt();
				} else {
					min = max = s.getAsInt();
				}
			} else {
				min = max = number(pack.get("pack_format"));
			}
			int now = game();
			String text = min == max ? String.valueOf(min) : min + " - " + (max == Integer.MAX_VALUE ? "..." : max);
			return new Format(p.fileName, text, now >= min && now <= max ? 1 : 0);
		} catch (IOException | RuntimeException e) {
			return new Format(p.fileName, "?", -1);
		}
	}

	private static int number(JsonElement e) {
		return e.isJsonArray() ? e.getAsJsonArray().get(0).getAsInt() : e.getAsInt();
	}

	/** Reads every picture and JSON file of a pack once. */
	public static List<Problem> problems(PackSource p) {
		List<Problem> r = new ArrayList<>();
		try (ZipFile zip = p.openZip()) {
			for (String entry : p.entries()) {
				if (r.size() >= LIMIT) {
					break;
				}
				if (!entry.startsWith("assets/")) {
					continue;
				}
				if (!entry.matches("[a-z0-9/._-]+")) {
					r.add(new Problem(p.fileName, entry, "The game ignores names with capitals or spaces"));
					continue;
				}
				boolean png = entry.endsWith(".png");
				boolean json = entry.endsWith(".json") || entry.endsWith(".mcmeta");
				if (!png && !json) {
					continue;
				}
				String bad;
				try {
					byte[] data = read(p, zip, entry);
					bad = png ? png(data) : json(data);
				} catch (IOException | RuntimeException e) {
					bad = "The file can not be read";
				}
				if (bad != null) {
					r.add(new Problem(p.fileName, entry, bad));
				}
			}
		} catch (IOException e) {
			r.add(new Problem(p.fileName, "", "The file can not be read"));
		}
		return r;
	}

	private static byte[] read(PackSource p, ZipFile zip, String entry) throws IOException {
		if (zip == null) {
			return p.read(entry);
		}
		ZipEntry e = zip.getEntry(entry);
		try (InputStream in = zip.getInputStream(e)) {
			return in.readAllBytes();
		}
	}

	/** Checks a picture completely: signature, size, every block with its checksum and the end. Null = fine. */
	public static String png(byte[] d) {
		if (d.length == 0) {
			return "The file is empty";
		}
		int[] sign = {137, 80, 78, 71, 13, 10, 26, 10};
		for (int i = 0; i < 8; i++) {
			if (d.length <= i || (d[i] & 255) != sign[i]) {
				return "This is not a PNG picture";
			}
		}
		int at = 8;
		boolean first = true;
		boolean data = false;
		while (at + 12 <= d.length) {
			int length = number(d, at);
			if (length < 0 || at + 12L + length > d.length) {
				return "The picture is cut off";
			}
			String type = new String(d, at + 4, 4, StandardCharsets.US_ASCII);
			CRC32 crc = new CRC32();
			crc.update(d, at + 4, length + 4);
			if ((int) crc.getValue() != number(d, at + 8 + length)) {
				return "The picture is damaged";
			}
			if (first) {
				int w = number(d, at + 8);
				int h = number(d, at + 12);
				if (!type.equals("IHDR") || w <= 0 || h <= 0 || w > 16384 || h > 65536) {
					return "The picture is damaged";
				}
				first = false;
			}
			data |= type.equals("IDAT");
			if (type.equals("IEND")) {
				return data ? null : "The picture is damaged";
			}
			at += 12 + length;
		}
		return "The picture is cut off";
	}

	private static int number(byte[] d, int at) {
		return (d[at] & 255) << 24 | (d[at + 1] & 255) << 16 | (d[at + 2] & 255) << 8 | d[at + 3] & 255;
	}

	private static String json(byte[] d) {
		if (d.length == 0) {
			return "The file is empty";
		}
		try {
			JsonElement e = JsonParser.parseString(new String(d, StandardCharsets.UTF_8));
			return e.isJsonObject() || e.isJsonArray() ? null : "The text file has a mistake";
		} catch (RuntimeException e) {
			return "The text file has a mistake";
		}
	}
}
