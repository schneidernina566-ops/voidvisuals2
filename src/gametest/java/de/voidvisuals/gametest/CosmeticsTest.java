package de.voidvisuals.gametest;

import static de.voidvisuals.gametest.VoidVisualsGameTest.cfg;
import static de.voidvisuals.gametest.VoidVisualsGameTest.check;
import static de.voidvisuals.gametest.VoidVisualsGameTest.click;
import static de.voidvisuals.gametest.VoidVisualsGameTest.log;
import static de.voidvisuals.gametest.VoidVisualsGameTest.menu;
import static de.voidvisuals.gametest.VoidVisualsGameTest.move;
import static de.voidvisuals.gametest.VoidVisualsGameTest.only;
import static de.voidvisuals.gametest.VoidVisualsGameTest.zone;

import com.google.gson.JsonObject;
import de.voidvisuals.client.Setting;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.cosmetics.Catalog;
import de.voidvisuals.client.cosmetics.Cosmetic;
import de.voidvisuals.client.cosmetics.Cosmetics;
import de.voidvisuals.client.cosmetics.Creations;
import de.voidvisuals.client.cosmetics.HatBuilder;
import de.voidvisuals.client.cosmetics.Importer;
import de.voidvisuals.client.cosmetics.ModelData;
import de.voidvisuals.client.cosmetics.Opt;
import de.voidvisuals.client.cosmetics.Slot;
import de.voidvisuals.client.cosmetics.Wardrobe;
import de.voidvisuals.client.cosmetics.Worn;
import de.voidvisuals.client.gui.CosmeticsScreen;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.CameraType;
import org.lwjgl.glfw.GLFW;

/** Cosmetics Studio in the real game. */
final class CosmeticsTest {
	private CosmeticsTest() {
	}

	private static boolean part(String name) {
		String p = System.getenv("VV_COS");
		return p == null || p.isEmpty() || List.of(p.split(",")).contains(name);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	static void page(ClientGameTestContext ctx, String name) {
		ctx.runOnClient(mc -> {
			try {
				Class type = Class.forName("de.voidvisuals.client.gui.CosmeticsScreen$Page");
				Method m = CosmeticsScreen.class.getDeclaredMethod("setPage", type);
				m.setAccessible(true);
				m.invoke(mc.screen, Enum.valueOf(type, name));
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
		ctx.waitTicks(8);
	}

	static void open(ClientGameTestContext ctx, String id) {
		ctx.runOnClient(mc -> {
			try {
				Method m = CosmeticsScreen.class.getDeclaredMethod("open", Cosmetic.class);
				m.setAccessible(true);
				m.invoke(mc.screen, Catalog.get(id));
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
		ctx.waitTicks(8);
	}

	static void wear(ClientGameTestContext ctx, String... ids) {
		ctx.runOnClient(mc -> {
			Wardrobe.clear();
			for (String id : ids) {
				Cosmetic c = Catalog.get(id);
				if (c == null) {
					throw new IllegalStateException("unknown cosmetic " + id);
				}
				c.modelNow();
				Wardrobe.wear(c);
			}
		});
	}

	static void studio(ClientGameTestContext ctx) {
		menu(ctx);
		click(ctx, "side_COSMETICS");
		ctx.waitForScreen(CosmeticsScreen.class);
		ctx.waitTicks(25);
	}

	static void run(ClientGameTestContext ctx, TestServerContext server) {
		only(ctx);
		cfg(ctx, c -> {
			c.language = "en";
			for (String k : new String[] {"on", "show_capes"}) {
				VoidConfig.put("cosmetics." + k, 1);
			}
			VoidConfig.put("cosmetics.auto", 0);
		});
		if (part("first")) {
			first(ctx, server);
		}
		if (part("cards")) {
			cards(ctx, "ALL", "cards_");
		}
		if (part("update")) {
			update(ctx, server);
		}
		if (part("physics")) {
			physics(ctx, server);
		}
		if (part("studio")) {
			clicks(ctx);
			outfits(ctx);
		}
		if (part("creator")) {
			creator(ctx);
		}
		if (part("import")) {
			imports(ctx);
		}
		if (part("others")) {
			others(ctx, server);
		}
		if (part("trails")) {
			trails(ctx, server);
		}
		if (part("pages")) {
			pages(ctx);
		}
		if ("gallery".equals(System.getenv("VV_COS"))) {
			gallery(ctx);
		}
		if ("film".equals(System.getenv("VV_COS"))) {
			film(ctx, server);
		}
	}

	/** Trails are real particles that stay behind in the world. */
	private static void trails(ClientGameTestContext ctx, TestServerContext server) {
		window(ctx, 1280, 720, 2);
		server.runCommand("gamemode creative @a");
		server.runCommand("time set 13500");
		server.runCommand("tp @a 0 -60 0 90 20");
		ctx.runOnClient(mc -> {
			mc.options.hideGui = true;
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
		ctx.waitTicks(20);
		for (String id : new String[] {"star", "heart", "flame", "snow", "petal", "rainbow", "void", "electric", "notes", "crystal", "bubble", "leaf", "feather", "pixel", "moon", "comet", "rune", "smoke", "butterfly", "coin", "clover", "confetti", "paw", "galaxy", "toxic"}) {
			wear(ctx, "trail/" + id);
			int before = ctx.computeOnClient(mc -> de.voidvisuals.client.vfx.Vfx.spawnedTotal());
			ctx.waitTicks(10);
			int still = ctx.computeOnClient(mc -> de.voidvisuals.client.vfx.Vfx.spawnedTotal());
			ctx.getInput().holdKey(o -> o.keyUp);
			ctx.waitTicks(14);
			ctx.takeScreenshot("trail_" + id);
			ctx.getInput().releaseKey(o -> o.keyUp);
			int moved = ctx.computeOnClient(mc -> de.voidvisuals.client.vfx.Vfx.spawnedTotal());
			ctx.waitTicks(12);
			check(still - before < 6 && moved - still > 8, "trail " + id + ": " + (still - before) + " standing, " + (moved - still) + " walking");
		}
		wear(ctx);
		ctx.runOnClient(mc -> mc.options.hideGui = false);
	}

	/** Every page in German, small and large. */
	private static void pages(ClientGameTestContext ctx) {
		wear(ctx, "cape/aurora_waves", "hat/samurai_helmet", "back/giant_sword", "pet/mini_enderman", "aura/void", "trail/star", "head/round_glasses");
		cfg(ctx, c -> c.language = "de");
		for (int[] size : new int[][] {{854, 480}, {1600, 900}}) {
			window(ctx, size[0], size[1], 2);
			studio(ctx);
			for (String p : new String[] {"SETTINGS", "OUTFITS", "CREATOR", "IMPORT"}) {
				page(ctx, p);
				ctx.takeScreenshot("de_" + size[0] + "_" + p.toLowerCase());
			}
			open(ctx, "cape/aurora_waves");
			ctx.takeScreenshot("de_" + size[0] + "_cape");
			open(ctx, "aura/void");
			ctx.takeScreenshot("de_" + size[0] + "_aura");
			ctx.runOnClient(mc -> mc.setScreen(null));
		}
		cfg(ctx, c -> c.language = "en");
	}

	/** One second of the film: 20 pictures while the camera turns around the player. */
	private static int shoot(ClientGameTestContext ctx, int frame, int ticks, float from, float to, float pitch) {
		for (int i = 0; i < ticks; i++) {
			float k = (float) i / ticks;
			ctx.runOnClient(mc -> {
				de.voidvisuals.client.features.Tweaks.lookYaw = mc.player.getYRot() + from + (to - from) * k;
				de.voidvisuals.client.features.Tweaks.lookPitch = pitch;
			});
			ctx.takeScreenshot(String.format("film_%04d", frame + i));
			ctx.waitTicks(1);
		}
		return frame + ticks;
	}

	/** Pictures for a short film, only on request (VV_COS=film). */
	private static void film(ClientGameTestContext ctx, TestServerContext server) {
		window(ctx, 960, 720, 2);
		server.runCommand("gamemode creative @a");
		server.runCommand("gamerule advance_time false");
		server.runCommand("time set 12600");
		server.runCommand("tp @a 0 -60 0 0 6");
		ctx.runOnClient(mc -> {
			mc.options.hideGui = true;
			mc.options.fov().set(44);
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
		cfg(ctx, c -> {
			c.set("freelook", true);
			c.set("fullbright", true);
			VoidConfig.put("freelook.third", 1);
		});
		ctx.getInput().holdKey(GLFW.GLFW_KEY_LEFT_ALT);
		ctx.waitTicks(3);
		int f = 0;
		wear(ctx, "cape/void", "hat/purple_crown", "wings/crystal_wings", "pet/mini_dragon", "aura/purple", "head/round_glasses");
		ctx.waitTicks(25);
		f = shoot(ctx, f, 60, 185, 20, 8);
		wear(ctx, "cape/galaxy_animated", "hat/santa_hat", "pet/baby_phoenix", "trail/star");
		ctx.waitTicks(15);
		ctx.getInput().holdKey(o -> o.keyUp);
		ctx.getInput().holdKey(o -> o.keySprint);
		f = shoot(ctx, f, 34, 20, -58, 10);
		ctx.getInput().holdKey(o -> o.keyJump);
		f = shoot(ctx, f, 34, -58, -95, 8);
		ctx.getInput().releaseKey(o -> o.keyJump);
		f = shoot(ctx, f, 14, -95, -60, 8);
		ctx.getInput().releaseKey(o -> o.keyUp);
		ctx.getInput().releaseKey(o -> o.keySprint);
		wear(ctx, "wings/phoenix_wings", "hat/dragon_horns", "back/dragon_tail", "aura/fire", "trail/flame");
		ctx.waitTicks(10);
		ctx.runOnClient(mc -> {
			mc.player.getAbilities().flying = true;
			mc.player.onUpdateAbilities();
			mc.player.setDeltaMovement(0, 0.42, 0);
		});
		f = shoot(ctx, f, 22, 25, -10, 4);
		ctx.getInput().holdKey(o -> o.keyUp);
		f = shoot(ctx, f, 44, -10, -80, 4);
		ctx.getInput().releaseKey(o -> o.keyUp);
		ctx.runOnClient(mc -> {
			mc.player.getAbilities().flying = false;
			mc.player.onUpdateAbilities();
		});
		server.runCommand("time set 14800");
		ctx.waitTicks(30);
		wear(ctx, "cape/purple_energy", "hat/neon_headphones", "wings/neon_wings", "mask/cyber_visor", "aura/lightning", "back/energy_reactor");
		ctx.waitTicks(20);
		f = shoot(ctx, f, 64, 200, 10, 6);
		log("film pictures " + f);
		ctx.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_ALT);
		ctx.waitTicks(2);
		ctx.runOnClient(mc -> {
			mc.options.hideGui = false;
			mc.options.fov().set(70);
		});
	}

	/** Pictures for the description, only on request (VV_COS=gallery). */
	private static void gallery(ClientGameTestContext ctx) {
		window(ctx, 1600, 900, 2);
		cfg(ctx, c -> c.language = "de");
		ctx.runOnClient(mc -> {
			for (int i = 0; i < Wardrobe.OUTFITS; i++) {
				Wardrobe.delete(i);
			}
		});
		String[][] looks = {{"Void", "cape/void", "hat/purple_crown", "wings/crystal_wings", "pet/mini_dragon", "aura/purple"}, {"Engel", "hat/angel_halo", "wings/angel_wings", "pet/mini_ghost", "aura/star"}, {"Phönix", "hat/dragon_horns", "wings/phoenix_wings", "back/dragon_tail", "aura/fire", "trail/flame"}, {"Neon", "cape/neon_flow", "hat/neon_headphones", "wings/neon_wings", "mask/cyber_visor", "aura/lightning"}};
		for (int i = 0; i < looks.length; i++) {
			wear(ctx, java.util.Arrays.copyOfRange(looks[i], 1, looks[i].length));
			int k = i;
			ctx.runOnClient(mc -> {
				Wardrobe.store(k);
				Wardrobe.rename(k, looks[k][0]);
			});
		}
		studio(ctx);
		gallery2(ctx);
	}

	private static void gallery2(ClientGameTestContext ctx) {
		ctx.runOnClient(mc -> Wardrobe.apply(0));
		for (String id : new String[] {"hat/purple_crown", "wings/crystal_wings", "pet/mini_dragon", "cape/void"}) {
			ctx.runOnClient(mc -> Wardrobe.favorite(Catalog.get(id), true));
		}
		page(ctx, "HAT");
		ctx.runOnClient(mc -> doll().yaw = 28);
		ctx.waitTicks(20);
		ctx.takeScreenshot("g_hats");
		page(ctx, "OUTFITS");
		ctx.runOnClient(mc -> {
			Wardrobe.apply(2);
			doll().yaw = 150;
			doll().action = 4;
		});
		ctx.waitTicks(30);
		ctx.takeScreenshot("g_outfits");
		ctx.runOnClient(mc -> {
			doll().action = 2;
			Wardrobe.apply(0);
		});
		open(ctx, "cape/galaxy_animated");
		ctx.runOnClient(mc -> doll().yaw = 118);
		ctx.waitTicks(30);
		ctx.takeScreenshot("g_cape");
		ctx.runOnClient(mc -> {
			doll().action = 0;
			Wardrobe.clear();
			Wardrobe.wear(Catalog.get("hat/cat_ears"));
		});
		page(ctx, "CREATOR");
		click(ctx, "tab_cape");
		click(ctx, "new_design");
		click(ctx, "canvas");
		ctx.waitTicks(10);
		click(ctx, "canvas#2");
		ctx.waitTicks(4);
		click(ctx, "color1");
		ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		click(ctx, "Fill the cape7");
		click(ctx, "pal1");
		click(ctx, "Fill the cape1");
		String[][] stamps = {{"pal9", "Stamps3", "0", "-62"}, {"pal5", "Stamps0", "0", "24"}, {"pal4", "Stamps7", "-46", "84"}, {"pal4", "Stamps7", "-54", "-14"}};
		for (String[] q : stamps) {
			click(ctx, q[0]);
			click(ctx, q[1]);
			float[] z = zone(ctx, "paint");
			move(ctx, z[0] + Float.parseFloat(q[2]), z[1] + Float.parseFloat(q[3]));
			ctx.getInput().pressMouse(0);
			ctx.waitTicks(3);
			click(ctx, q[1]);
		}
		click(ctx, "pal4");
		click(ctx, "Fill the cape6");
		ctx.waitTicks(20);
		ctx.takeScreenshot("g_painter");
		click(ctx, "tab_hat");
		ctx.waitTicks(6);
		ctx.runOnClient(mc -> {
			try {
				var f = Class.forName("de.voidvisuals.client.gui.Creator").getDeclaredField("recipe");
				f.setAccessible(true);
				JsonObject r = (JsonObject) f.get(null);
				Object[][] v = {{"shape", 2}, {"height", 12}, {"brim", 3}, {"lean", 28}, {"pattern", 5}, {"c1", 0x4C1D95}, {"c2", 0xFFE27A}, {"c3", 0xE879F9}, {"front", 5}, {"top", 2}, {"side", 1}, {"fx", 1}};
				for (Object[] q : v) {
					r.addProperty((String) q[0], (Number) q[1]);
				}
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
		click(ctx, "tab_hat");
		ctx.runOnClient(mc -> doll().yaw = 24);
		ctx.waitTicks(25);
		ctx.takeScreenshot("g_hatbuilder");
		cfg(ctx, c -> c.language = "en");
		ctx.runOnClient(mc -> mc.setScreen(null));
	}

	private static String worn(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> {
			StringBuilder s = new StringBuilder();
			for (Slot slot : Slot.values()) {
				if (Wardrobe.now().get(slot) != null) {
					s.append(Wardrobe.now().get(slot).c().id).append(' ');
				}
			}
			return s.toString().trim();
		});
	}

	/** Uses the wardrobe with the mouse, like a player. */
	private static void clicks(ClientGameTestContext ctx) {
		window(ctx, 854, 480, 2);
		wear(ctx);
		studio(ctx);
		click(ctx, "side_HAT");
		ctx.waitTicks(8);
		click(ctx, "c_hat/crown");
		ctx.waitTicks(4);
		check(worn(ctx).equals("hat/crown"), "a click puts the crown on");
		click(ctx, "c_hat/wizard_hat");
		ctx.waitTicks(4);
		check(worn(ctx).equals("hat/wizard_hat"), "one hat at a time: " + worn(ctx));
		click(ctx, "fav_hat/wizard_hat");
		check(ctx.computeOnClient(mc -> Wardrobe.favorite(Catalog.get("hat/wizard_hat"))), "favorite by click");
		click(ctx, "side_WINGS");
		ctx.waitTicks(8);
		click(ctx, "c_wings/phoenix_wings");
		ctx.waitTicks(4);
		check(worn(ctx).equals("hat/wizard_hat wings/phoenix_wings"), "hat and wings at the same time");
		click(ctx, "side_FAVORITES");
		ctx.waitTicks(8);
		zone(ctx, "c_hat/wizard_hat");
		ctx.takeScreenshot("studio_favorites");
		click(ctx, "c_hat/wizard_hat", 1);
		ctx.waitTicks(8);
		// slider to the right end
		float[] z = zone(ctx, "o_SIZE");
		move(ctx, z[2] + z[3] - 6, z[1]);
		ctx.getInput().pressMouse(0);
		ctx.waitTicks(4);
		double size = ctx.computeOnClient(mc -> Wardrobe.options(Catalog.get("hat/wizard_hat")).get(Opt.SIZE));
		check(size > 2.4, "size slider changes the hat: " + size);
		ctx.takeScreenshot("studio_big_hat");
		click(ctx, "o_MODE");
		ctx.waitTicks(10);
		click(ctx, "o_MODE#1");
		ctx.waitTicks(6);
		check(ctx.computeOnClient(mc -> Wardrobe.options(Catalog.get("hat/wizard_hat")).i(Opt.MODE)) == 1, "own colors by click");
		zone(ctx, "o_C1");
		click(ctx, "reset_item");
		check(ctx.computeOnClient(mc -> !Wardrobe.options(Catalog.get("hat/wizard_hat")).changed()), "options are reset");
		ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		ctx.waitTicks(6);
		// search in the menu language
		click(ctx, "side_ALL");
		cfg(ctx, c -> c.language = "de");
		ctx.waitTicks(6);
		move(ctx, 190, 48);
		ctx.getInput().pressMouse(0);
		ctx.getInput().typeChars("drache");
		ctx.waitTicks(12);
		zone(ctx, "c_wings/dragon_wings");
		ctx.takeScreenshot("studio_search");
		check(ctx.computeOnClient(mc -> hasZone(mc, "c_back/dragon_tail") && !hasZone(mc, "c_hat/crown")), "German search finds dragon things");
		cfg(ctx, c -> c.language = "en");
		// take off by right click on the small field
		click(ctx, "slot_WINGS", 1);
		check(worn(ctx).equals("hat/wizard_hat"), "right click takes the wings off");
		// turn the player with the mouse
		float before = ctx.computeOnClient(mc -> doll().yaw);
		float[] d = zone(ctx, "-doll");
		move(ctx, d[0], d[1]);
		ctx.getInput().holdMouse(0);
		ctx.waitTicks(1);
		move(ctx, d[0] + 30, d[1]);
		ctx.waitTicks(1);
		ctx.getInput().releaseMouse(0);
		ctx.waitTicks(2);
		float after = ctx.computeOnClient(mc -> doll().yaw);
		check(Math.abs(after - before) > 15, "dragging turns the player: " + before + " -> " + after);
		ctx.getInput().scroll(3);
		ctx.waitTicks(3);
		check(ctx.computeOnClient(mc -> doll().zoom) > 1.2f, "the wheel zooms");
		click(ctx, "view");
		// every movement of the preview
		ctx.runOnClient(mc -> {
			Wardrobe.wear(Catalog.get("cape/purple_energy"));
			Wardrobe.wear(Catalog.get("wings/demon_wings"));
			doll().yaw = 125;
		});
		StringBuilder wings = new StringBuilder();
		for (int i = 0; i < 6; i++) {
			click(ctx, "act_" + i);
			ctx.waitTicks(i == 3 ? 12 : 26);
			String wing = ctx.computeOnClient(mc -> doll().wings());
			wings.append(wing).append(' ');
			ctx.takeScreenshot("doll_" + i);
			float[] c = ctx.computeOnClient(mc -> doll().cape());
			boolean ok = c != null;
			for (float f : c == null ? new float[0] : c) {
				ok &= !Float.isNaN(f) && Math.abs(f) < 60;
			}
			check(ok, "cape in the preview, movement " + i);
		}
		check(wings.toString().startsWith("idle walking running") && wings.toString().contains("sneaking"), "wings in the preview: " + wings);
		click(ctx, "act_0");
		click(ctx, "view");
		ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		ctx.waitTicks(6);
		check(ctx.computeOnClient(mc -> mc.screen instanceof de.voidvisuals.client.gui.VoidScreen), "Esc goes back to the main menu");
		ctx.runOnClient(mc -> mc.setScreen(null));
	}

	private static de.voidvisuals.client.cosmetics.Doll doll() {
		try {
			Method m = CosmeticsScreen.class.getDeclaredMethod("doll");
			m.setAccessible(true);
			return (de.voidvisuals.client.cosmetics.Doll) m.invoke(null);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static boolean hasZone(net.minecraft.client.Minecraft mc, String id) {
		try {
			var f = Class.forName("de.voidvisuals.client.gui.Ui").getDeclaredField("zones");
			f.setAccessible(true);
			for (Object z : (List<?>) f.get(mc.screen)) {
				if (VoidVisualsGameTest.value(z, "id").equals(id)) {
					return true;
				}
			}
			return false;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void outfits(ClientGameTestContext ctx) {
		ctx.runOnClient(mc -> {
			for (int i = 0; i < Wardrobe.OUTFITS; i++) {
				Wardrobe.delete(i);
			}
		});
		wear(ctx, "hat/angel_halo", "wings/angel_wings", "aura/star", "pet/mini_cat");
		ctx.runOnClient(mc -> Wardrobe.options(Catalog.get("wings/angel_wings")).put(Opt.SIZE, 1.3));
		studio(ctx);
		click(ctx, "side_OUTFITS");
		ctx.waitTicks(8);
		click(ctx, "store0");
		check(ctx.computeOnClient(mc -> Wardrobe.outfit(0) != null && Wardrobe.outfit(0).items.size() == 4), "outfit 1 saved by click");
		wear(ctx, "hat/devil_horns", "wings/demon_wings", "aura/fire", "mask/oni_mask", "cape/shadow");
		click(ctx, "store1");
		ctx.runOnClient(mc -> Wardrobe.rename(1, "Demon"));
		ctx.runOnClient(mc -> Wardrobe.options(Catalog.get("wings/angel_wings")).put(Opt.SIZE, 0.5));
		click(ctx, "load0");
		check(worn(ctx).equals("hat/angel_halo wings/angel_wings pet/mini_cat aura/star") && ctx.computeOnClient(mc -> Wardrobe.options(Catalog.get("wings/angel_wings")).get(Opt.SIZE)) == 1.3, "outfit 1 is back with its options: " + worn(ctx));
		click(ctx, "oact1_1");
		check(ctx.computeOnClient(mc -> Wardrobe.outfit(2) != null && Wardrobe.outfit(2).name.equals("Demon 2")), "outfit duplicated");
		ctx.takeScreenshot("outfits");
		click(ctx, "oact1_2");
		String code = ctx.computeOnClient(mc -> mc.keyboardHandler.getClipboard());
		check(code.startsWith("VVOUTFIT1:"), "outfit copied as text, " + code.length() + " characters");
		click(ctx, "outfit_paste");
		check(ctx.computeOnClient(mc -> Wardrobe.outfit(3) != null && Wardrobe.outfit(3).items.size() == 5), "outfit from the clipboard");
		click(ctx, "oact1_3");
		check(ctx.computeOnClient(mc -> java.nio.file.Files.exists(Wardrobe.folder().resolve("outfits/Demon.json"))), "outfit exported as a file");
		click(ctx, "oact3_4");
		click(ctx, "oact3_4");
		check(ctx.computeOnClient(mc -> Wardrobe.outfit(3) == null), "outfit deleted after the second click");
		boolean bad = ctx.computeOnClient(mc -> {
			boolean ok = true;
			for (String s : new String[] {"", "hello", "VVOUTFIT1:", "VVOUTFIT1:%%%", "VVOUTFIT1:AAAA", "{}", "{\"items\":5}", "[1,2]", "{\"items\":{}}", "null", code.substring(0, code.length() / 2), "{".repeat(50000)}) {
				ok &= Wardrobe.read(s) == null;
			}
			var odd = Wardrobe.read("{\"name\":\"X\",\"items\":{\"hat\":{\"id\":\"hat/crown\",\"options\":{\"size\":999,\"nope\":1,\"x\":\"abc\"}},\"wings\":{\"id\":\"wings/nope\"},\"foo\":{\"id\":\"hat/crown\"}}}");
			return ok && odd != null && odd.missing == 1 && odd.get(Slot.HAT).o().get(Opt.SIZE) == 2.5;
		});
		check(bad, "broken outfits are refused, odd values are cleaned");
		// everything is still there after a restart
		String saved = worn(ctx);
		ctx.runOnClient(mc -> {
			Wardrobe.save();
			Wardrobe.load();
		});
		check(worn(ctx).equals(saved) && ctx.computeOnClient(mc -> Wardrobe.outfit(1).name.equals("Demon") && Wardrobe.favorite(Catalog.get("hat/wizard_hat")) && Wardrobe.options(Catalog.get("wings/angel_wings")).get(Opt.SIZE) == 1.3), "look, outfits, favorites and options survive a restart");
		ctx.runOnClient(mc -> mc.setScreen(null));
	}

	private static int own(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> (int) Catalog.all().stream().filter(c -> c.custom).count());
	}

	private static void deleteOwn(ClientGameTestContext ctx) {
		ctx.runOnClient(mc -> Catalog.all().stream().filter(c -> c.custom).toList().forEach(Creations::delete));
	}

	/** Paints a cape and builds hats with the mouse. */
	private static void creator(ClientGameTestContext ctx) {
		window(ctx, 1280, 720, 2);
		deleteOwn(ctx);
		wear(ctx);
		studio(ctx);
		click(ctx, "side_CREATOR");
		ctx.waitTicks(8);
		click(ctx, "tab_cape");
		click(ctx, "new_design");
		int[] start = pixels(ctx);
		// a stroke from the left to the middle, mirrored to the right
		float[] z = zone(ctx, "paint");
		move(ctx, z[2] + 12, z[1] - 40);
		ctx.getInput().holdMouse(0);
		ctx.waitTicks(1);
		move(ctx, z[2] + 50, z[1] - 10);
		ctx.waitTicks(1);
		ctx.getInput().releaseMouse(0);
		ctx.waitTicks(3);
		int[] line = pixels(ctx);
		int changed = 0;
		boolean mirrored = true;
		for (int i = 0; i < line.length; i++) {
			if (line[i] != start[i]) {
				changed++;
				mirrored &= line[i / 20 * 20 + 19 - i % 20] == line[i];
			}
		}
		check(changed >= 10 && mirrored, "pencil paints a mirrored line, " + changed + " pixels");
		click(ctx, "undo");
		check(java.util.Arrays.equals(pixels(ctx), start), "undo");
		click(ctx, "redo");
		check(java.util.Arrays.equals(pixels(ctx), line), "redo");
		click(ctx, "Stamps3");
		z = zone(ctx, "paint");
		move(ctx, z[0], z[1] + 20);
		ctx.getInput().pressMouse(0);
		ctx.waitTicks(3);
		check(!java.util.Arrays.equals(pixels(ctx), line), "stamp");
		click(ctx, "tool2");
		click(ctx, "pal6");
		z = zone(ctx, "paint");
		move(ctx, z[2] + 6, z[1] + 60);
		ctx.getInput().pressMouse(0);
		ctx.waitTicks(3);
		ctx.takeScreenshot("creator_cape");
		for (int i = 0; i < 8; i++) {
			click(ctx, "Fill the cape" + i);
			check(java.util.Arrays.stream(pixels(ctx)).allMatch(c -> c >>> 24 == 255), "fill " + i);
		}
		click(ctx, "undo");
		click(ctx, "overlay");
		ctx.waitTicks(10);
		click(ctx, "overlay#1");
		ctx.waitTicks(6);
		click(ctx, "canvas");
		ctx.waitTicks(10);
		click(ctx, "canvas#2");
		ctx.waitTicks(4);
		check(pixels(ctx).length == 40 * 64, "finer canvas");
		// name and save
		z = zone(ctx, "save_design");
		move(ctx, z[2] - 60, z[1]);
		ctx.getInput().pressMouse(0);
		ctx.getInput().typeChars("Mein Test: Cape/1");
		ctx.waitTicks(2);
		click(ctx, "save_design");
		ctx.waitTicks(10);
		check(own(ctx) == 1 && worn(ctx).startsWith("custom/cape_mein_test_cape_1"), "own cape saved and worn: " + worn(ctx));
		check(ctx.computeOnClient(mc -> Catalog.get(worn1()).animated), "moving light makes the cape animated");
		ctx.takeScreenshot("creator_saved");
		click(ctx, "edit");
		ctx.waitTicks(8);
		click(ctx, "Fill the cape1");
		click(ctx, "save_design");
		ctx.waitTicks(8);
		check(own(ctx) == 1, "changing a design does not make a second one");
		// hats
		click(ctx, "side_CREATOR");
		ctx.waitTicks(8);
		click(ctx, "tab_hat");
		ctx.waitTicks(6);
		ctx.takeScreenshot("creator_hat");
		for (int i = 0; i < 6; i++) {
			click(ctx, "surprise");
			ctx.waitTicks(5);
			ctx.takeScreenshot("hat_" + i);
		}
		click(ctx, "save_design");
		ctx.waitTicks(10);
		check(own(ctx) == 2 && worn(ctx).contains("custom/hat_my_hat"), "own hat saved and worn: " + worn(ctx));
		String all = ctx.computeOnClient(mc -> {
			// every answer of the hat builder has to give a valid model
			int n = 0;
			try {
				for (Setting s : HatBuilder.PARTS) {
					for (int shape = 0; shape < 8; shape++) {
						for (double v = s.min; v <= s.max; v += s.type == Setting.Type.COLOR ? 0x7FFFFF : Math.max(s.step, (s.max - s.min) / 14)) {
							JsonObject r = HatBuilder.fresh();
							r.addProperty("shape", shape);
							r.addProperty(s.key, v);
							Creations.draft(HatBuilder.build(r));
							n++;
						}
					}
				}
				return n + " ok";
			} catch (ModelData.Invalid | RuntimeException e) {
				return "error after " + n + ": " + e;
			}
		});
		check(all.endsWith("ok"), "hat builder variants: " + all);
		ctx.runOnClient(mc -> {
			Catalog.load();
			Creations.load();
			Wardrobe.load();
		});
		check(own(ctx) == 2 && worn(ctx).contains("custom/hat_my_hat") && worn(ctx).contains("custom/cape_"), "own designs survive a restart");
		// delete with two clicks
		page(ctx, "CUSTOM");
		ctx.takeScreenshot("custom_page");
		click(ctx, "c_custom/hat_my_hat", 1);
		ctx.waitTicks(8);
		click(ctx, "delete");
		check(own(ctx) == 2, "one click does not delete");
		click(ctx, "delete");
		ctx.waitTicks(5);
		check(own(ctx) == 1 && !worn(ctx).contains("hat_my_hat"), "own hat deleted and taken off");
		ctx.runOnClient(mc -> mc.setScreen(null));
	}

	private static net.minecraft.client.renderer.entity.state.AvatarRenderState state(net.minecraft.client.Minecraft mc) {
		return mc.getEntityRenderDispatcher().getPlayerRenderer(mc.player).createRenderState(mc.player, 1f);
	}

	private static String worn1() {
		return Wardrobe.now().get(Slot.CAPE).c().id;
	}

	private static int[] pixels(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> {
			try {
				var f = Class.forName("de.voidvisuals.client.gui.Creator").getDeclaredField("px");
				f.setAccessible(true);
				return ((int[]) f.get(null)).clone();
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
	}

	private static byte[] png(int w, int h, java.util.function.IntBinaryOperator c) throws IOException {
		var img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				img.setRGB(x, y, c.applyAsInt(x, y));
			}
		}
		var out = new java.io.ByteArrayOutputStream();
		javax.imageio.ImageIO.write(img, "png", out);
		return out.toByteArray();
	}

	/** Good and broken files in the import folder. Nothing may crash. */
	private static void imports(ClientGameTestContext ctx) {
		window(ctx, 1280, 720, 2);
		deleteOwn(ctx);
		wear(ctx);
		try {
			Path dir = ctx.computeOnClient(mc -> Importer.folder());
			if (Files.isDirectory(dir)) {
				try (var s = Files.list(dir)) {
					for (Path p : s.toList()) {
						Files.delete(p);
					}
				}
			}
			Files.createDirectories(dir);
			// usable files
			Files.write(dir.resolve("Red Cape.png"), png(64, 32, (x, y) -> x < 22 && y < 17 && (x > 0 || y > 0) ? x == 0 || x > 10 || y == 0 ? 0xFF400000 : y % 4 < 2 ? 0xFFE02040 : 0xFFFFD34D : 0));
			Files.write(dir.resolve("photo.png"), png(200, 320, (x, y) -> 0xFF000000 | x << 16 | y / 2 << 8 | 128));
			Files.write(dir.resolve("strip.png"), png(20, 128, (x, y) -> 0xFF000000 | (y / 32 * 80) << 16 | 0x80));
			Files.writeString(dir.resolve("strip.png.mcmeta"), "{\"animation\":{\"frametime\":4}}");
			Files.write(dir.resolve("cube_hat.png"), png(16, 16, (x, y) -> (x + y) % 2 == 0 ? 0xFF8B35FF : 0xFFE9D5FF));
			Files.writeString(dir.resolve("cube_hat.json"), "{\"textures\":{\"0\":\"pack:item/cube_hat\"},\"elements\":[{\"from\":[0,16,0],\"to\":[16,22,16],\"faces\":{\"north\":{\"uv\":[0,0,16,6],\"texture\":\"#0\"},\"south\":{\"texture\":\"#0\"},\"east\":{\"texture\":\"#0\"},\"west\":{\"texture\":\"#0\"},\"up\":{\"texture\":\"#0\"},\"down\":{\"texture\":\"#0\"}}},{\"from\":[6,22,6],\"to\":[10,30,10],\"rotation\":{\"origin\":[8,22,8],\"axis\":\"z\",\"angle\":22.5},\"faces\":{\"north\":{\"texture\":\"#0\"},\"south\":{\"texture\":\"#0\"},\"east\":{\"texture\":\"#0\"},\"west\":{\"texture\":\"#0\"}}}]}");
			Files.copy(CosmeticsTest.class.getResourceAsStream("/assets/voidvisuals/cosmetics/wings/demon_wings.json"), dir.resolve("my_wings.json"));
			Files.copy(CosmeticsTest.class.getResourceAsStream("/assets/voidvisuals/cosmetics/wings/demon_wings.png"), dir.resolve("my_wings.png"));
			Files.write(dir.resolve("second_layout.png"), png(92, 44, (x, y) -> x > 1 && x < 22 && y > 1 && y < 34 ? 0xFF22CC88 : 0xFF000000));
			// broken files
			Files.writeString(dir.resolve("bad_name.json"), "{'textures':{'0':'a:b/<c>|?*\\u0000'},'elements':[{'from':[0,0,0],'to':[1,1,1],'faces':{'up':{}}}]}".replace('\'', '"'));
			Files.writeString(dir.resolve("bad_text.png"), "this is not a picture, only some text that is long enough to be read");
			byte[] huge = png(8, 8, (x, y) -> -1);
			huge[16] = 0x7F;
			Files.write(dir.resolve("bad_huge.png"), huge);
			byte[] cut = png(64, 32, (x, y) -> 0xFF000000 | x * y * 7919);
			Files.write(dir.resolve("bad_cut.png"), java.util.Arrays.copyOf(cut, cut.length / 2));
			Files.write(dir.resolve("bad_empty.png"), png(64, 32, (x, y) -> 0));
			Files.write(dir.resolve("bad_wide.png"), png(600, 20, (x, y) -> -1));
			Files.write(dir.resolve("bad_zero.png"), new byte[0]);
			Files.writeString(dir.resolve("bad_json.json"), "{ \"elements\": [ {");
			Files.writeString(dir.resolve("bad_deep.json"), "[".repeat(60000));
			Files.writeString(dir.resolve("bad_other.json"), "{\"hello\":1}");
			Files.write(dir.resolve("bad_other.png"), png(16, 16, (x, y) -> -1));
			Files.writeString(dir.resolve("bad_missing.json"), "{\"textures\":{\"0\":\"../../secret\"},\"elements\":[]}");
			for (String[] m : new String[][] {{"bad_nan", "{\"cubes\":[{\"f\":[NaN,0,0],\"s\":[1,1,1],\"uv\":[[0,0,1,1],null,null,null,null,null]}]}"}, {"bad_far", "{\"cubes\":[{\"f\":[9000,0,0],\"s\":[1,1,1],\"uv\":[[0,0,1,1],null,null,null,null,null]}]}"},
				{"bad_bone", "{\"cubes\":[{\"b\":7,\"f\":[0,0,0],\"s\":[1,1,1],\"uv\":[[0,0,1,1],null,null,null,null,null]}]}"}, {"bad_loop", "{\"bones\":[{\"n\":\"a\",\"p\":-1},{\"n\":\"b\",\"p\":2},{\"n\":\"c\",\"p\":1}],\"cubes\":[]}"},
				{"bad_anim", "{\"bones\":[{\"n\":\"a\",\"p\":-1,\"a\":[{\"d\":\"explode\"}]}],\"cubes\":[]}"}, {"bad_type", "{\"cubes\":\"many\"}"}, {"bad_none", "{\"cubes\":[]}"}, {"bad_many", "{\"elements\":[" + "{\"from\":[0,0,0],\"to\":[1,1,1],\"faces\":{}},".repeat(1100) + "{}]}"},
				{"bad_face", "{\"elements\":[{\"from\":[0,0],\"to\":[1,1,1],\"faces\":[]}]}"}}) {
				Files.writeString(dir.resolve(m[0] + ".json"), m[1]);
				Files.write(dir.resolve(m[0] + ".png"), png(16, 16, (x, y) -> -1));
			}
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
		String result = ctx.computeOnClient(mc -> {
			StringBuilder s = new StringBuilder();
			for (Importer.Entry e : Importer.scan()) {
				if (e.error == null == e.name.startsWith("bad")) {
					s.append(e.name).append(" -> ").append(e.error).append("; ");
				}
				if (e.error != null) {
					String.format(de.voidvisuals.client.Lang.tr(e.error), (Object[]) e.args);
				}
			}
			return s + "count " + Importer.scan().size();
		});
		check(result.equals("count 26"), "6 good files accepted, 20 broken ones refused: " + result);
		studio(ctx);
		cfg(ctx, c -> c.language = "de");
		click(ctx, "side_IMPORT");
		ctx.waitTicks(8);
		ctx.takeScreenshot("import_a");
		for (String n : new String[] {"Red Cape", "strip", "cube_hat", "my_wings", "photo"}) {
			String path = ctx.computeOnClient(mc -> Importer.scan().stream().filter(e -> e.name.equals(n)).findFirst().orElseThrow().file.toString());
			click(ctx, "try_" + path);
			ctx.waitTicks(4);
			if (n.equals("cube_hat")) {
				ctx.takeScreenshot("import_try");
			}
			click(ctx, "take_" + path);
			ctx.waitTicks(10);
			ctx.takeScreenshot("import_" + n.replace(' ', '_'));
			page(ctx, "IMPORT");
		}
		check(own(ctx) == 5, "five files imported: " + own(ctx));
		check(worn(ctx).contains("custom/hat_cube_hat") && worn(ctx).contains("custom/wings_my_wings") && worn(ctx).contains("custom/cape_photo"), "imported things are worn: " + worn(ctx));
		// dropping files onto the window
		ctx.runOnClient(mc -> mc.screen.onFilesDrop(List.of(Importer.folder().resolve("photo.png"), Path.of("nope.png"), Path.of("/"))));
		ctx.waitTicks(6);
		check(ctx.computeOnClient(mc -> mc.screen instanceof CosmeticsScreen), "dropped files do not crash");
		// a damaged own design is skipped
		ctx.runOnClient(mc -> {
			try {
				Files.writeString(Creations.folder().resolve("hat_cube_hat/model.json"), "{ broken");
				Files.write(Creations.folder().resolve("cape_photo/texture.png"), new byte[] {1, 2, 3});
				Files.createDirectories(Creations.folder().resolve("empty"));
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
			Catalog.load();
			Creations.load();
			Wardrobe.load();
		});
		check(own(ctx) == 3, "damaged own designs are skipped at the start: " + own(ctx));
		cfg(ctx, c -> c.language = "en");
		ctx.runOnClient(mc -> mc.setScreen(null));
		deleteOwn(ctx);
	}

	/** Cosmetics on other players and the time they need. */
	private static void others(ClientGameTestContext ctx, TestServerContext server) {
		window(ctx, 1280, 720, 2);
		server.runCommand("gamemode creative @a");
		server.runCommand("time set 2000");
		server.runCommand("tp @a 0 -60 0 0 8");
		wear(ctx, "cape/void_portal", "hat/galaxy_crown", "wings/galaxy_wings", "pet/mini_dragon", "aura/purple", "back/katana", "mask/fox_mask");
		ctx.waitTicks(10);
		ctx.runOnClient(mc -> {
			mc.options.setCameraType(CameraType.FIRST_PERSON);
			mc.options.hideGui = true;
			for (int i = 0; i < 30; i++) {
				var p = new net.minecraft.client.player.RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(("p" + i).getBytes()), "Player" + (100 + i)));
				p.setId(90000 + i);
				p.setPos((i % 6 - 2.5) * 2.2, -60, 5 + i / 6 * 2.4);
				p.xo = p.getX();
				p.yo = p.getY();
				p.zo = p.getZ();
				p.xOld = p.getX();
				p.yOld = p.getY();
				p.zOld = p.getZ();
				p.setYRot(i % 2 == 0 ? 180 : 0);
				p.yBodyRot = p.yBodyRotO = p.yHeadRot = p.yHeadRotO = i % 2 == 0 ? 180 : 0;
				mc.level.addEntity(p);
			}
			VoidConfig.put("cosmetics.others", 0);
		});
		ctx.waitTicks(10);
		check(ctx.computeOnClient(mc -> Cosmetics.capeOf(90000) == null), "others wear nothing when it is off");
		cfg(ctx, c -> VoidConfig.put("cosmetics.others", 1));
		ctx.waitTicks(20);
		ctx.takeScreenshot("others_all");
		check(ctx.computeOnClient(mc -> Cosmetics.capeOf(90000) != null && Cosmetics.capeOf(90029) != null), "my look on everyone");
		ctx.runOnClient(mc -> {
			Wardrobe.store(0);
			Wardrobe.assign("Player100", 0);
			Wardrobe.assign("player103", -1);
			VoidConfig.put("cosmetics.others", 2);
		});
		ctx.waitTicks(30);
		ctx.takeScreenshot("others_chosen");
		check(ctx.computeOnClient(mc -> Wardrobe.playerOutfit("PLAYER100") == 0 && Wardrobe.playerNames().size() == 2), "chosen players");
		// the switches of the settings page
		String wrong = ctx.computeOnClient(mc -> {
			StringBuilder bad = new StringBuilder();
			String[][] parts = {{"show_capes", "CAPE"}, {"show_hats", "HAT"}, {"show_wings", "WINGS"}, {"show_back", "BACK"}, {"show_pets", "PET"}, {"show_face", "MASK"}, {"show_auras", "AURA"}};
			for (String[] q : parts) {
				for (int v = 0; v < 2; v++) {
					VoidConfig.put("cosmetics." + q[0], v);
					Worn w = state(mc).getData(Worn.KEY);
					if (w == null || w.shows(Slot.valueOf(q[1])) != (v == 1)) {
						bad.append(q[0]).append(' ');
					}
				}
			}
			VoidConfig.put("cosmetics.hide_own", 1);
			if (state(mc).getData(Worn.KEY) != null) {
				bad.append("hide_own ");
			}
			VoidConfig.put("cosmetics.hide_own", 0);
			VoidConfig.put("cosmetics.on", 0);
			if (state(mc).getData(Worn.KEY) != null) {
				bad.append("on ");
			}
			VoidConfig.put("cosmetics.on", 1);
			mc.player.setInvisible(true);
			if (state(mc).getData(Worn.KEY) != null) {
				bad.append("invisible ");
			}
			mc.player.setInvisible(false);
			return bad.toString();
		});
		check(wrong.isEmpty(), "all visibility switches work, nothing on invisible players " + wrong);
		cfg(ctx, c -> VoidConfig.put("cosmetics.others", 1));
		// every item on every player, all qualities
		for (int q = 0; q < 4; q++) {
			int quality = q;
			cfg(ctx, c -> {
				VoidConfig.put("cosmetics.particles", quality);
				VoidConfig.put("cosmetics.animation", quality);
			});
			ctx.waitTicks(12);
			String time = ctx.computeOnClient(Cosmetics::measure);
			log("quality " + q + ", 31 players: " + time);
		}
		cfg(ctx, c -> {
			VoidConfig.put("cosmetics.others", 0);
			VoidConfig.put("cosmetics.particles", 2);
			VoidConfig.put("cosmetics.animation", 2);
		});
		ctx.runOnClient(mc -> {
			for (int i = 0; i < 30; i++) {
				mc.level.removeEntity(90000 + i, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
			}
			Wardrobe.assign("Player100", -2);
			Wardrobe.assign("Player103", -2);
			mc.options.hideGui = false;
		});
	}

	/** Lowest row of the cape: average distance from the back and average height, in model pixels. */
	private static float[] hem(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> {
			float[] c = Cosmetics.capeOf(mc.player.getId());
			if (c == null) {
				return new float[] {-99, -99, -99, 0};
			}
			int cols = 6;
			float x = 0;
			float y = 0;
			float z = 0;
			float bad = 0;
			for (int i = c.length - cols * 3; i < c.length; i += 3) {
				x += c[i] / cols;
				y += c[i + 1] / cols;
				z += c[i + 2] / cols;
			}
			for (float f : c) {
				if (Float.isNaN(f) || Math.abs(f) > 60) {
					bad = 1;
				}
			}
			return new float[] {x, y, z, bad};
		});
	}

	private static String text(float[] h) {
		return String.format(java.util.Locale.ROOT, "x %.1f y %.1f z %.1f", h[0], h[1], h[2]);
	}

	/** The cape has to react to running, jumping, turning, flying and swimming. */
	private static void physics(ClientGameTestContext ctx, TestServerContext server) {
		window(ctx, 1280, 720, 2);
		server.runCommand("gamemode creative @a");
		server.runCommand("time set 2000");
		server.runCommand("tp @a 0 -60 0 90 5");
		wear(ctx, "cape/galaxy_animated", "wings/angel_wings", "hat/santa_hat");
		ctx.runOnClient(mc -> {
			mc.options.hideGui = true;
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
		ctx.waitTicks(40);
		float[] rest = hem(ctx);
		check(rest[3] == 0 && rest[1] > 13 && rest[2] > 1.5f && rest[2] < 6, "cape hangs down in rest: " + text(rest));
		check("idle".equals(ctx.computeOnClient(mc -> Cosmetics.wingsOf(mc.player.getId()))), "wings idle");
		ctx.takeScreenshot("phys_rest");
		ctx.getInput().holdKey(o -> o.keyUp);
		ctx.waitTicks(20);
		float[] walk = hem(ctx);
		check("walking".equals(ctx.computeOnClient(mc -> Cosmetics.wingsOf(mc.player.getId()))), "wings walking");
		ctx.takeScreenshot("phys_walk");
		ctx.getInput().holdKey(o -> o.keySprint);
		ctx.waitTicks(20);
		float[] run = hem(ctx);
		check("running".equals(ctx.computeOnClient(mc -> Cosmetics.wingsOf(mc.player.getId()))), "wings running");
		ctx.takeScreenshot("phys_run");
		check(walk[2] > rest[2] + 2 && run[2] > walk[2] + 1 && run[3] == 0, "cape blows back while walking (" + text(walk) + ") and more while running (" + text(run) + ")");
		ctx.getInput().holdKey(o -> o.keyJump);
		float high = 99;
		boolean flew = false;
		for (int i = 0; i < 16; i++) {
			ctx.waitTicks(1);
			high = Math.min(high, hem(ctx)[1]);
			flew |= "flying".equals(ctx.computeOnClient(mc -> Cosmetics.wingsOf(mc.player.getId())));
			if (i == 7) {
				ctx.takeScreenshot("phys_jump");
			}
		}
		check(flew, "wings beat while jumping");
		check(high < run[1] + 0.5f, "cape rises while falling, highest hem y " + high);
		ctx.getInput().releaseKey(o -> o.keyJump);
		ctx.getInput().releaseKey(o -> o.keySprint);
		ctx.getInput().releaseKey(o -> o.keyUp);
		ctx.waitTicks(44);
		float[] still = hem(ctx);
		check(Math.abs(still[2] - rest[2]) < 2.5f && still[1] > 13, "cape comes to rest again: " + text(still));
		// turn quickly
		ctx.runOnClient(mc -> {
			mc.player.setYRot(mc.player.getYRot() + 120);
			mc.player.yBodyRot += 120;
		});
		ctx.waitTicks(3);
		float[] turn = hem(ctx);
		check(turn[3] == 0 && turn[1] > 6, "cape after a quick turn: " + text(turn));
		// sneak
		ctx.getInput().holdKey(o -> o.keyShift);
		ctx.waitTicks(25);
		float[] sneak = hem(ctx);
		check(sneak[3] == 0 && sneak[2] > rest[2] + 1, "cape while sneaking: " + text(sneak));
		ctx.takeScreenshot("phys_sneak");
		ctx.getInput().releaseKey(o -> o.keyShift);
		// fly
		ctx.runOnClient(mc -> {
			mc.player.getAbilities().flying = true;
			mc.player.onUpdateAbilities();
			mc.player.setDeltaMovement(0, 0.6, 0);
		});
		ctx.waitTicks(12);
		check("flying".equals(ctx.computeOnClient(mc -> Cosmetics.wingsOf(mc.player.getId()))), "wings flying");
		ctx.getInput().holdKey(o -> o.keyUp);
		ctx.waitTicks(18);
		float[] fly = hem(ctx);
		ctx.takeScreenshot("phys_fly");
		check(fly[3] == 0 && fly[2] > run[2], "cape while flying fast: " + text(fly));
		ctx.getInput().releaseKey(o -> o.keyUp);
		ctx.runOnClient(mc -> {
			mc.player.getAbilities().flying = false;
			mc.player.onUpdateAbilities();
		});
		boolean landed = false;
		for (int i = 0; i < 80 && !landed; i++) {
			ctx.waitTicks(1);
			landed = "landing".equals(ctx.computeOnClient(mc -> Cosmetics.wingsOf(mc.player.getId())));
		}
		check(landed, "wings landing");
		ctx.waitTicks(20);
		// side view while running, body and camera are turned with commands
		ctx.runOnClient(mc -> VoidConfig.get().set("freelook", true));
		// elytra: cape and wings make room
		server.runCommand("item replace entity @a armor.chest with elytra");
		ctx.waitTicks(10);
		ctx.takeScreenshot("phys_elytra");
		server.runCommand("item replace entity @a armor.chest with netherite_chestplate");
		server.runCommand("item replace entity @a armor.head with netherite_helmet");
		server.runCommand("item replace entity @a armor.legs with netherite_leggings");
		ctx.waitTicks(10);
		ctx.takeScreenshot("phys_armor");
		// water
		server.runCommand("item replace entity @a armor.chest with air");
		server.runCommand("item replace entity @a armor.head with air");
		server.runCommand("item replace entity @a armor.legs with air");
		server.runCommand("fill -10 -60 -10 10 -56 10 water");
		server.runCommand("tp @a 0 -59 0 90 0");
		ctx.waitTicks(10);
		ctx.getInput().holdKey(o -> o.keyUp);
		ctx.getInput().holdKey(o -> o.keySprint);
		ctx.waitTicks(16);
		float[] swim = hem(ctx);
		check(swim[3] == 0, "cape while swimming: " + text(swim));
		ctx.takeScreenshot("phys_swim");
		ctx.getInput().releaseKey(o -> o.keyUp);
		ctx.getInput().releaseKey(o -> o.keySprint);
		server.runCommand("fill -10 -60 -10 10 -56 10 air");
		server.runCommand("tp @a 0 -60 0 90 5");
		ctx.waitTicks(20);
		// inventory picture uses the same cosmetics
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		server.runCommand("gamemode survival @a");
		ctx.waitTicks(10);
		ctx.getInput().pressKey(o -> o.keyInventory);
		ctx.waitTicks(15);
		ctx.takeScreenshot("phys_inventory");
		ctx.runOnClient(mc -> {
			mc.setScreen(null);
			mc.options.hideGui = false;
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
	}

	static void window(ClientGameTestContext ctx, int w, int h, int scale) {
		ctx.runOnClient(mc -> {
			mc.getWindow().setWindowed(w, h);
			mc.options.guiScale().set(scale);
			mc.resizeDisplay();
		});
		ctx.waitTicks(5);
	}

	/** All cards of the wardrobe at a normal window size. */
	private static void cards(ClientGameTestContext ctx, String page, String shot) {
		window(ctx, 1600, 900, 2);
		wear(ctx, "cape/galaxy_animated", "hat/wizard_hat", "back/magic_staff", "pet/purple_bat");
		studio(ctx);
		page(ctx, page);
		int n = 0;
		for (int i = 0; i < 26; i++) {
			ctx.takeScreenshot(shot + (char) ('a' + n++));
			move(ctx, 330, 300);
			boolean end = ctx.computeOnClient(mc -> {
				try {
					var type = Class.forName("de.voidvisuals.client.gui.Window");
					var target = type.getDeclaredField("target");
					var max = type.getDeclaredField("maxScroll");
					target.setAccessible(true);
					max.setAccessible(true);
					boolean done = target.getFloat(mc.screen) >= max.getInt(mc.screen);
					target.setFloat(mc.screen, target.getFloat(mc.screen) + 318);
					return done;
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException(e);
				}
			});
			if (end) {
				break;
			}
			ctx.waitTicks(16);
		}
		ctx.runOnClient(mc -> mc.setScreen(null));
	}

	private static long fresh(ClientGameTestContext ctx, de.voidvisuals.client.cosmetics.Slot slot) {
		return ctx.computeOnClient(mc -> Catalog.of(slot).stream().filter(c -> c.fresh).count());
	}

	/** Everything that came with version 2.2. */
	private static void update(ClientGameTestContext ctx, TestServerContext server) {
		var S = de.voidvisuals.client.cosmetics.Slot.class;
		Object[][] wanted = {{"CAPE", 25}, {"HAT", 20}, {"WINGS", 15}, {"PET", 15}, {"MASK", 15}, {"TRAIL", 15}, {"AURA", 10}, {"BACK", 0}, {"HEAD", 0}, {"BANDANA", 0}};
		for (Object[] q : wanted) {
			long n = fresh(ctx, Enum.valueOf(S, (String) q[0]));
			check(n == (Integer) q[1], "new " + q[0] + ": " + n);
		}
		cards(ctx, "NEW", "new_");
		studio(ctx);
		page(ctx, "BADGES");
		ctx.takeScreenshot("cos_badges");
		page(ctx, "OUTFITS");
		ctx.takeScreenshot("cos_outfits");
		ctx.runOnClient(mc -> {
			for (int i = 0; i < Wardrobe.OUTFITS; i++) {
				Wardrobe.delete(i);
			}
		});
		int[] at = ctx.computeOnClient(mc -> {
			int[] r = new int[11];
			for (int i = 0; i < 11; i++) {
				r[i] = Wardrobe.add(Wardrobe.now().copy("Look " + i), -1);
			}
			return r;
		});
		check(at[9] >= 0 && at[10] < 0, "ten places for outfits " + java.util.Arrays.toString(at));
		ctx.waitTicks(5);
		ctx.takeScreenshot("cos_outfits_full");
		ctx.runOnClient(mc -> {
			for (int i = 1; i < Wardrobe.OUTFITS; i++) {
				Wardrobe.delete(i);
			}
		});
		// own designs: export into one file, delete, import again
		String[] trip = ctx.computeOnClient(mc -> {
			try {
				var recipe = de.voidvisuals.client.cosmetics.HatBuilder.fresh();
				recipe.addProperty("shape", 3);
				var b = de.voidvisuals.client.cosmetics.HatBuilder.build(recipe);
				Cosmetic hat = Creations.saveModel(null, de.voidvisuals.client.cosmetics.Slot.HAT, "Trip H\u00fct", b.json, b.picture(), recipe);
				int[] px = new int[40 * 64];
				java.util.Arrays.fill(px, 0xFF336699);
				Cosmetic cape = Creations.saveCape(null, "Trip Cape", new de.voidvisuals.client.cosmetics.CapeImage(new int[][] {px, px}, 40, 64, 0.2f, "aurora", 0x112233, 0x445566), null);
				List<java.nio.file.Path> out = List.of(Creations.export(hat), Creations.export(cape));
				Creations.delete(hat);
				Creations.delete(cape);
				boolean gone = Catalog.get(hat.id) == null && Catalog.get(cape.id) == null;
				Importer.drop(out);
				Cosmetic hat2 = null;
				Cosmetic cape2 = null;
				for (Importer.Entry e : Importer.scan()) {
					if (e.design && e.error == null) {
						Cosmetic c = Importer.take(e);
						if (c.slot == de.voidvisuals.client.cosmetics.Slot.HAT) {
							hat2 = c;
						} else {
							cape2 = c;
						}
					}
				}
				boolean same = hat2 != null && hat2.name.equals("Trip H\u00fct") && hat2.editable() && hat2.modelNow() != null && cape2 != null && cape2.image().frames.length == 2 && cape2.image().overlay.equals("aurora") && cape2.image().frames[1][77] == 0xFF336699;
				java.nio.file.Path broken = Importer.folder().resolve("broken_design.json");
				java.nio.file.Files.writeString(broken, "{\"voidvisuals\":\"design\",\"info\":{\"slot\":\"hat\"},\"texture\":\"!!\"}");
				String error = Importer.scan().stream().filter(e -> e.name.equals("broken_design")).findFirst().map(e -> e.error).orElse(null);
				if (hat2 != null) {
					Creations.delete(hat2);
				}
				if (cape2 != null) {
					Creations.delete(cape2);
				}
				try (var files = java.nio.file.Files.list(Importer.folder())) {
					for (var f : files.toList()) {
						java.nio.file.Files.deleteIfExists(f);
					}
				}
				return new String[] {"" + gone, "" + same, "" + error};
			} catch (java.io.IOException | de.voidvisuals.client.cosmetics.ModelData.Invalid e) {
				return new String[] {"false", "false", e.toString()};
			}
		});
		check(trip[0].equals("true") && trip[1].equals("true"), "own designs exported and imported again " + java.util.Arrays.toString(trip));
		check(trip[2].contains("damaged"), "broken design file is refused: " + trip[2]);
		// own gradient on a model, a cape and an aura
		int before = ctx.computeOnClient(mc -> de.voidvisuals.client.Notify.log().size());
		wear(ctx, "cape/plasma", "hat/crown", "wings/golden_wings", "pet/mini_fox");
		page(ctx, "HAT");
		click(ctx, "c_hat/viking_helmet");
		ctx.waitTicks(4);
		check(ctx.computeOnClient(mc -> de.voidvisuals.client.Notify.log()).stream().anyMatch(l -> l.equals("COSMETICS:Viking Helmet:Now worn")), "message after putting something on (" + before + ")");
		String[] ids = {"cape/plasma", "hat/viking_helmet", "wings/golden_wings", "pet/mini_fox"};
		ctx.runOnClient(mc -> {
			for (String id : ids) {
				var o = Wardrobe.options(Catalog.get(id));
				o.put(de.voidvisuals.client.cosmetics.Opt.MODE, 4);
				o.put(de.voidvisuals.client.cosmetics.Opt.C1, 0xFF3D6E);
				o.put(de.voidvisuals.client.cosmetics.Opt.C2, 0xFFD34D);
				o.put(de.voidvisuals.client.cosmetics.Opt.C3, 0x2DD4FF);
				o.put(de.voidvisuals.client.cosmetics.Opt.FLOW, id.startsWith("pet") ? 0 : 1);
			}
			Wardrobe.save();
		});
		open(ctx, "wings/golden_wings");
		ctx.waitTicks(10);
		ctx.takeScreenshot("cos_gradient");
		check(ctx.computeOnClient(mc -> de.voidvisuals.client.cosmetics.Outfit.class != null && Wardrobe.options(Catalog.get("hat/viking_helmet")).gradient()), "own gradient is stored");
		int[] g = ctx.computeOnClient(mc -> {
			var o = new de.voidvisuals.client.cosmetics.Options(Catalog.get("hat/crown"));
			o.put(de.voidvisuals.client.cosmetics.Opt.MODE, 4);
			o.put(de.voidvisuals.client.cosmetics.Opt.C1, 0x112233);
			o.put(de.voidvisuals.client.cosmetics.Opt.C2, 0x445566);
			o.put(de.voidvisuals.client.cosmetics.Opt.C3, 0x778899);
			o.put(de.voidvisuals.client.cosmetics.Opt.FLOW, 0);
			return new int[] {o.grad(0, 5), o.grad(0.5f, 5), o.grad(1, 5)};
		});
		check(g[0] == 0x112233 && g[1] == 0x445566 && g[2] == 0x778899, "three colors of the gradient " + Integer.toHexString(g[0]) + " " + Integer.toHexString(g[1]) + " " + Integer.toHexString(g[2]));
		ctx.runOnClient(mc -> {
			for (String id : ids) {
				Wardrobe.options(Catalog.get(id)).reset();
			}
			mc.setScreen(null);
		});
		// in the world
		window(ctx, 960, 720, 2);
		server.runCommand("gamemode creative @a");
		server.runCommand("time set noon");
		server.runCommand("tp @a 0 -60 0 0 8");
		int fov = ctx.computeOnClient(mc -> mc.options.fov().get());
		ctx.runOnClient(mc -> {
			mc.options.hideGui = true;
			mc.options.fov().set(38);
		});
		String[][] looks = {{"cape/koi", "hat/pirate_hat", "pet/mini_owl"}, {"wings/void_wings", "mask/void_mask"}, {"cape/black_hole", "hat/ufo_hat", "pet/mini_robot"}, {"wings/clockwork_wings", "hat/propeller_cap", "pet/puppy"}, {"wings/sakura_wings", "mask/moon_mask", "pet/mini_bunny"},
			{"wings/aurora_wings", "hat/ice_crown", "pet/baby_axolotl"}, {"wings/fairy_wings", "hat/unicorn_horn", "pet/baby_unicorn"}, {"wings/jet_wings", "mask/robot_mask", "pet/honey_bee"}, {"cape/neon_city", "mask/led_mask", "pet/jellyfish"}, {"wings/pixel_wings", "hat/frog_hat", "pet/baby_turtle"}};
		for (int i = 0; i < looks.length; i++) {
			wear(ctx, looks[i]);
			for (boolean back : new boolean[] {true, false}) {
				ctx.runOnClient(mc -> mc.options.setCameraType(back ? CameraType.THIRD_PERSON_BACK : CameraType.THIRD_PERSON_FRONT));
				ctx.waitTicks(back ? 14 : 6);
				ctx.takeScreenshot("look" + i + (back ? "_back" : "_front"));
			}
		}
		server.runCommand("time set 13200");
		for (Cosmetic c : ctx.computeOnClient(mc -> Catalog.of(de.voidvisuals.client.cosmetics.Slot.AURA))) {
			if (c.fresh) {
				wear(ctx, c.id);
				ctx.waitTicks(26);
				ctx.takeScreenshot(c.id.replace('/', '_'));
			}
		}
		wear(ctx);
		ctx.runOnClient(mc -> {
			mc.options.hideGui = false;
			mc.options.fov().set(fov);
		});
	}

	private static void first(ClientGameTestContext ctx, TestServerContext server) {
		check(ctx.computeOnClient(mc -> Catalog.all().size()) == 234, "234 built in cosmetics");
		List<String> broken = ctx.computeOnClient(mc -> {
			List<String> bad = new ArrayList<>();
			for (Cosmetic c : Catalog.all()) {
				if (c.slot.model() && c.modelNow() == null) {
					bad.add(c.id);
				}
			}
			return bad;
		});
		check(broken.isEmpty(), "all models can be read " + broken);
		wear(ctx, "cape/void", "hat/purple_crown", "wings/crystal_wings", "pet/mini_dragon", "aura/purple", "mask/fox_mask");
		studio(ctx);
		ctx.takeScreenshot("cos_all");
		page(ctx, "WINGS");
		ctx.takeScreenshot("cos_wings");
		open(ctx, "wings/dragon_wings");
		ctx.takeScreenshot("cos_item");
		ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		page(ctx, "AURA");
		ctx.takeScreenshot("cos_aura");
		page(ctx, "CREATOR");
		ctx.takeScreenshot("cos_creator");
		ctx.runOnClient(mc -> mc.setScreen(null));
		server.runCommand("time set noon");
		ctx.runOnClient(mc -> {
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			mc.player.setXRot(8);
		});
		ctx.waitTicks(30);
		ctx.takeScreenshot("cos_world_back");
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		ctx.waitTicks(10);
		ctx.takeScreenshot("cos_world_front");
		log("cape points " + ctx.computeOnClient(mc -> Cosmetics.capeOf(mc.player.getId()) != null));
	}
}
