package de.voidvisuals.client.badges;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.voidvisuals.VoidVisuals;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;

/**
 * The list of official badges. It is only used when its signature fits to the public key below. The private key
 * belongs to KINGPIGGY17 and is not part of this mod, so neither players nor changed files can hand out badges.
 */
public final class OfficialList {
	/** Public half of the badge key (Ed25519). It can check signatures but not make them. */
	static final String PUBLIC_KEY = "MCowBQYDK2VwAyEAeM1FxFTJgAIHqQnQh8NZt9AceJn4cF+k3Y/gYKNr8KM=";
	private static final int MAX = 2_000_000;

	private static volatile Map<UUID, Set<String>> players = Map.of();
	private static volatile long serial = -1;

	private OfficialList() {
	}

	private static Path dir() {
		return FabricLoader.getInstance().getConfigDir().resolve("voidvisuals").resolve("official");
	}

	static boolean has(UUID id, String badge) {
		Set<String> s = players.get(id);
		return s != null && s.contains(badge);
	}

	/** Number of the list, higher = newer. -1 = none. */
	public static long serial() {
		return serial;
	}

	public static int size() {
		return players.size();
	}

	/** Reads the list inside the mod and the last one that was downloaded. The newer one counts. */
	public static void load() {
		try (InputStream list = OfficialList.class.getResourceAsStream("/assets/voidvisuals/official/badges.json"); InputStream sig = OfficialList.class.getResourceAsStream("/assets/voidvisuals/official/badges.sig")) {
			if (list != null && sig != null) {
				accept(list.readAllBytes(), new String(sig.readAllBytes(), StandardCharsets.US_ASCII));
			}
			Path file = dir().resolve("badges.json");
			Path fileSig = dir().resolve("badges.sig");
			if (Files.exists(file) && Files.exists(fileSig) && Files.size(file) < MAX) {
				accept(Files.readAllBytes(file), Files.readString(fileSig, StandardCharsets.US_ASCII));
			}
		} catch (IOException | RuntimeException e) {
			VoidVisuals.LOGGER.warn("The list of official badges could not be read: {}", e.toString());
		}
	}

	/** A list from the internet. It is stored only when it is genuine and newer. */
	public static boolean download(byte[] list, String signature) {
		if (!accept(list, signature)) {
			return false;
		}
		try {
			Files.createDirectories(dir());
			Files.write(dir().resolve("badges.json"), list);
			Files.writeString(dir().resolve("badges.sig"), signature.strip(), StandardCharsets.US_ASCII);
		} catch (IOException e) {
			VoidVisuals.LOGGER.warn("The list of official badges could not be stored", e);
		}
		return true;
	}

	/** Takes a list over. Returns false when the signature is wrong, the list is older or not readable. */
	static synchronized boolean accept(byte[] list, String signature) {
		if (list.length > MAX || !genuine(list, signature)) {
			return false;
		}
		try {
			JsonObject o = JsonParser.parseString(new String(list, StandardCharsets.UTF_8)).getAsJsonObject();
			long n = o.get("serial").getAsLong();
			if (n <= serial) {
				return false;
			}
			Map<UUID, Set<String>> map = new HashMap<>();
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("players").entrySet()) {
				Set<String> set = new HashSet<>();
				for (JsonElement b : e.getValue().getAsJsonArray()) {
					Badge kind = Badge.official(b.getAsString());
					// the creator badge can not be given away, not even by a signed list
					if (kind != null && !kind.creator()) {
						set.add(kind.id());
					}
				}
				if (!set.isEmpty()) {
					map.put(UUID.fromString(e.getKey()), set);
				}
			}
			players = map;
			serial = n;
			return true;
		} catch (RuntimeException e) {
			return false;
		}
	}

	static boolean genuine(byte[] list, String signature) {
		try {
			PublicKey key = KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(PUBLIC_KEY)));
			Signature s = Signature.getInstance("Ed25519");
			s.initVerify(key);
			s.update(list);
			return s.verify(Base64.getDecoder().decode(signature.strip()));
		} catch (GeneralSecurityException | RuntimeException e) {
			return false;
		}
	}
}
