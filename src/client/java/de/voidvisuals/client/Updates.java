package de.voidvisuals.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.badges.OfficialList;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/**
 * Looks for new versions, shows what changed and checks whether a version fits to this game. It never installs
 * anything by itself, it only opens the download page. Nothing about the player is sent.
 */
public final class Updates {
	/** Folder "updates" of the project, see README. */
	private static final String BASE = "https://raw.githubusercontent.com/schneidernina566-ops/voidvisuals2/updates/";
	/** Links in the update file are only opened when they start with one of these. */
	private static final String[] TRUSTED = {"https://github.com/schneidernina566-ops/", "https://modrinth.com/"};
	private static final int MAX = 1_000_000;
	private static final long EVERY = 6 * 3600_000L;

	public enum State { NEVER, CHECKING, CURRENT, NEW, FAILED }

	public record Entry(String version, String date, List<String> en, List<String> de) {
		public List<String> lines() {
			return VoidConfig.get().german() && !de.isEmpty() ? de : en;
		}
	}

	/** One line of the compatibility check. */
	public record Check(String name, String need, String have, boolean ok) {
	}

	/** Content of update.json. */
	public record Info(String latest, String minecraft, String loader, int java, String url, List<Entry> history) {
	}

	private static volatile State state = State.NEVER;
	private static volatile Info info;
	private static List<Entry> own;
	private static long lastCheck;
	private static boolean told;

	private Updates() {
	}

	public static State state() {
		return state;
	}

	public static Info info() {
		return info;
	}

	/** All versions, newest first. Without internet the list inside the mod is used. */
	public static List<Entry> history() {
		Info i = info;
		if (own == null) {
			own = List.of();
			try (InputStream in = Updates.class.getResourceAsStream("/assets/voidvisuals/official/update.json")) {
				if (in != null) {
					own = parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)).history;
				}
			} catch (IOException | RuntimeException e) {
				VoidVisuals.LOGGER.warn("The version history could not be read: {}", e.toString());
			}
		}
		return i != null && i.history.size() >= own.size() ? i.history : own;
	}

	/** Reads update.json. Throws when something is missing. */
	public static Info parse(String json) {
		JsonObject o = JsonParser.parseString(json).getAsJsonObject();
		List<Entry> list = new ArrayList<>();
		for (JsonElement e : o.getAsJsonArray("history")) {
			JsonObject h = e.getAsJsonObject();
			list.add(new Entry(h.get("version").getAsString(), h.get("date").getAsString(), strings(h, "en"), strings(h, "de")));
		}
		return new Info(o.get("latest").getAsString(), o.get("minecraft").getAsString(), o.get("loader").getAsString(), o.get("java").getAsInt(), o.get("url").getAsString(), List.copyOf(list));
	}

	private static List<String> strings(JsonObject o, String key) {
		List<String> r = new ArrayList<>();
		if (o.has(key) && o.get(key).isJsonArray()) {
			JsonArray a = o.getAsJsonArray(key);
			for (int i = 0; i < Math.min(60, a.size()); i++) {
				String s = a.get(i).getAsString();
				r.add(s.length() > 300 ? s.substring(0, 300) : s);
			}
		}
		return r;
	}

	/** Is the first version newer than the second one? */
	public static boolean newer(String a, String b) {
		try {
			return SemanticVersion.parse(a).compareTo((Version) SemanticVersion.parse(b)) > 0;
		} catch (VersionParsingException e) {
			return false;
		}
	}

	private static boolean fits(String rule, String have) {
		try {
			return VersionPredicate.parse(rule).test(Version.parse(have));
		} catch (VersionParsingException e) {
			return false;
		}
	}

	private static String version(String mod) {
		return FabricLoader.getInstance().getModContainer(mod).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("0");
	}

	/** Compares the requirements of the new version with this game. */
	public static List<Check> compatible(Info i) {
		String mc = version("minecraft");
		String loader = version("fabricloader");
		int java = Runtime.version().feature();
		return List.of(new Check("Minecraft", i.minecraft, mc, fits(i.minecraft, mc)), new Check("Fabric Loader", i.loader, loader, fits(i.loader, loader)), new Check("Java", ">=" + i.java, String.valueOf(java), java >= i.java));
	}

	public static boolean trusted(String url) {
		for (String t : TRUSTED) {
			if (url.startsWith(t)) {
				return true;
			}
		}
		return false;
	}

	/** Called every tick, starts a check once after the start and then every six hours. */
	public static void tick(Minecraft mc) {
		if (VoidConfig.flag("updates.check") && mc.getOverlay() == null && (lastCheck == 0 || Util.getMillis() - lastCheck > EVERY)) {
			check(mc);
		}
		if (state == State.NEW && !told) {
			told = true;
			Notify.push(Notify.Kind.UPDATE, "New version available", "Void Visuals " + info.latest);
		}
	}

	public static void check(Minecraft mc) {
		if (state == State.CHECKING) {
			return;
		}
		lastCheck = Math.max(1, Util.getMillis());
		state = State.CHECKING;
		Thread t = new Thread(() -> {
			try (HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build()) {
				take(new String(get(http, "update.json"), StandardCharsets.UTF_8));
				// the list of official badges comes from the same place, its signature is checked before it is used
				byte[] list = get(http, "badges.json");
				OfficialList.download(list, new String(get(http, "badges.sig"), StandardCharsets.US_ASCII));
			} catch (IOException | RuntimeException e) {
				if (state == State.CHECKING) {
					state = State.FAILED;
				}
				VoidVisuals.LOGGER.info("No update information: {}", e.toString());
			} catch (InterruptedException e) {
				state = State.FAILED;
				Thread.currentThread().interrupt();
			}
		}, "voidvisuals-update-check");
		t.setDaemon(true);
		t.start();
	}

	/** Uses the content of update.json. */
	public static void take(String json) {
		Info i = parse(json);
		info = i;
		state = newer(i.latest, VoidVisuals.VERSION) ? State.NEW : State.CURRENT;
	}

	private static byte[] get(HttpClient http, String file) throws IOException, InterruptedException {
		HttpRequest q = HttpRequest.newBuilder(URI.create(BASE + file)).timeout(Duration.ofSeconds(10)).header("User-Agent", "VoidVisuals/" + VoidVisuals.VERSION).GET().build();
		HttpResponse<InputStream> r = http.send(q, HttpResponse.BodyHandlers.ofInputStream());
		try (InputStream in = r.body()) {
			if (r.statusCode() != 200) {
				throw new IOException("Status " + r.statusCode() + " for " + file);
			}
			byte[] b = in.readNBytes(MAX);
			if (b.length >= MAX) {
				throw new IOException(file + " is too large");
			}
			return b;
		}
	}
}
