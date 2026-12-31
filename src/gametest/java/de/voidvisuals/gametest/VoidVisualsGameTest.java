package de.voidvisuals.gametest;

import de.voidvisuals.client.Module;
import de.voidvisuals.client.Modules;
import de.voidvisuals.client.Setting;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.features.Calculator;
import de.voidvisuals.client.features.Combat;
import de.voidvisuals.client.features.Tweaks;
import de.voidvisuals.client.features.Waypoints;
import de.voidvisuals.client.gui.HudEditorScreen;
import de.voidvisuals.client.gui.VoidScreen;
import de.voidvisuals.client.profiles.ProfileManager;
import de.voidvisuals.client.resourcepacks.ResourcepackMixer;
import de.voidvisuals.client.ui.Theme;
import de.voidvisuals.client.vfx.Vfx;
import java.io.StringReader;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.lwjgl.glfw.GLFW;

/** Starts the real game, uses every module and every menu page and takes screenshots. */
public final class VoidVisualsGameTest implements FabricClientGameTest {
	private static final String[] PAGES = {"HOME", "ALL", "PVP", "HUD", "WORLD", "ITEMS", "TOOLS", "VFX", "THEME", "BACKGROUND", "MIXER", "PROFILES", "SETTINGS", "BADGES", "PERFORMANCE", "ABOUT", "LINES", "NOTIFY"};
	private static final List<String> FAILURES = new ArrayList<>();

	static void log(String s) {
		System.out.println("[VVTEST] " + s);
	}

	static void check(boolean ok, String what) {
		log((ok ? "PASS " : "FAIL ") + what);
		if (!ok) {
			FAILURES.add(what);
		}
	}

	static void cfg(ClientGameTestContext ctx, Consumer<VoidConfig> change) {
		ctx.runOnClient(mc -> change.accept(VoidConfig.get()));
	}

	static void only(ClientGameTestContext ctx, String... on) {
		cfg(ctx, c -> {
			for (Module m : Modules.ALL) {
				c.set(m.id, false);
			}
			c.set("custom_bg", true);
			c.set("hud_panels", true);
			for (String id : on) {
				c.set(id, true);
			}
		});
	}

	private static Object call(Object target, String name, Class<?> type, Object arg) {
		try {
			Method m = VoidScreen.class.getDeclaredMethod(name, type);
			m.setAccessible(true);
			return m.invoke(target, arg);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	static void page(ClientGameTestContext ctx, String name) {
		ctx.runOnClient(mc -> {
			try {
				Class type = Class.forName("de.voidvisuals.client.gui.VoidScreen$Page");
				call(mc.screen, "setPage", type, Enum.valueOf(type, name));
			} catch (ClassNotFoundException e) {
				throw new IllegalStateException(e);
			}
		});
		ctx.waitTicks(9);
	}

	static void open(ClientGameTestContext ctx, String id) {
		ctx.runOnClient(mc -> call(mc.screen, "open", Module.class, Modules.get(id)));
		ctx.waitTicks(9);
	}

	/** {centerX, centerY, x, w} of the control with this id, scrolled into view when needed. */
	static float[] zone(ClientGameTestContext ctx, String id) {
		for (int attempt = 0; attempt < 40; attempt++) {
			float[] r = ctx.computeOnClient(mc -> {
				try {
					Class<?> type = mc.screen.getClass();
					while (!type.getSimpleName().equals("Ui")) {
						type = type.getSuperclass();
					}
					var f = type.getDeclaredField("zones");
					f.setAccessible(true);
					for (Object z : (List<?>) f.get(mc.screen)) {
						if (value(z, "id").equals(id)) {
							float x = (float) value(z, "x");
							float y = (float) value(z, "y");
							float w = (float) value(z, "w");
							float h = (float) value(z, "h");
							return new float[] {x + w / 2, y + h / 2, x, w, (int) value(z, "clipTop"), (int) value(z, "clipBottom")};
						}
					}
					return null;
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException(e);
				}
			});
			if (r != null && r[1] > r[4] + 6 && r[1] < r[5] - 6) {
				return r;
			}
			boolean up = r != null && r[1] <= r[4] + 6;
			int[] size = ctx.computeOnClient(mc -> new int[] {mc.screen.width, mc.screen.height});
			move(ctx, size[0] * (id.startsWith("side_") ? 0.14 : ctx.computeOnClient(mc -> mc.screen instanceof de.voidvisuals.client.gui.CosmeticsScreen) ? 0.5 : 0.75), size[1] * 0.6);
			ctx.getInput().scroll(up ? 1 : -1);
			ctx.waitTicks(4);
		}
		throw new IllegalStateException("control not found: " + id);
	}

	static Object value(Object record, String name) throws ReflectiveOperationException {
		Method m = record.getClass().getDeclaredMethod(name);
		m.setAccessible(true);
		return m.invoke(record);
	}

	static void move(ClientGameTestContext ctx, double x, double y) {
		int s = ctx.computeOnClient(mc -> mc.getWindow().getGuiScale());
		ctx.getInput().setCursorPos(x * s + 1, y * s + 1);
		ctx.waitTicks(1);
	}

	static void click(ClientGameTestContext ctx, String id) {
		click(ctx, id, 0);
	}

	static void click(ClientGameTestContext ctx, String id, int button) {
		float[] z = zone(ctx, id);
		move(ctx, z[0], z[1]);
		ctx.getInput().pressMouse(button);
		ctx.waitTicks(3);
	}

	static void menu(ClientGameTestContext ctx) {
		ctx.getInput().pressKey(GLFW.GLFW_KEY_K);
		ctx.waitForScreen(VoidScreen.class);
		ctx.waitTicks(12);
	}

	static double num(ClientGameTestContext ctx, String id) {
		return ctx.computeOnClient(mc -> VoidConfig.num(id));
	}

	// ---------------------------------------------------------------------------------------------

	private static void logic() {
		check("1740".equals(Calculator.solve("27*64+12")) && "27 x 64 + 12".equals(Calculator.stacks("1740")), "calculator 27*64+12");
		check("14".equals(Calculator.solve("2+3*4")) && "20".equals(Calculator.solve("(2+3)x4")) && "512".equals(Calculator.solve("2^3^2")) && "2.5".equals(Calculator.solve("5/2"))
			&& Calculator.solve("2+") == null && Calculator.solve("1/0") == null && Calculator.solve("abc") == null, "calculator rules and errors");
		VoidConfig old = VoidConfig.fromJson(new StringReader("{\"modules\":{\"fps\":false,\"vfx_aura\":true},\"itemDropScale\":2.5,\"crossSize\":9,\"crossOutline\":false,\"handZ\":0.3,\"worldTime\":13000,"
			+ "\"perfMode\":2,\"language\":\"de\",\"bgPreset\":\"custom\",\"customTop\":255,\"hud\":{\"info\":[5.0,6.0,1.5]}}"));
		check(old != null && old.values.get("floor_items.scale") == 2.5 && old.values.get("custom_crosshair.size") == 9 && old.values.get("custom_crosshair.outline") == 0
			&& old.values.get("perf.mode") == 2 && old.values.get("backdrop.bg") == 1 && old.german() && !old.modules.get("fps") && old.hud.get("info")[2] == 1.5f, "settings of version 1.4 are taken over");
		check(VoidConfig.fromJson(new StringReader("{ broken")) == null && VoidConfig.fromJson(new StringReader("[]")) == null, "broken settings are detected");
		VoidConfig odd = VoidConfig.fromJson(new StringReader("{\"values\":{\"floor_items.scale\":99999,\"x\":null},\"recent\":[\"nope\",null],\"waypoints\":[null]}"));
		check(odd != null && odd.recent.isEmpty() && odd.waypoints.isEmpty(), "odd settings are cleaned");
	}

	/** Every module with every choice and both ends of every slider for a moment. */
	private static void everyModule(ClientGameTestContext ctx) {
		int combos = 0;
		for (Module m : Modules.ALL) {
			if (m.isLink()) {
				continue;
			}
			only(ctx, m.id);
			ctx.waitTicks(2);
			for (Setting s : m.settings) {
				if (s.type == Setting.Type.TEXT || s.type == Setting.Type.COLOR) {
					continue;
				}
				double[] values = s.type == Setting.Type.CHOICE ? java.util.stream.IntStream.range(0, s.choices.length).asDoubleStream().toArray() : new double[] {s.min, s.max};
				for (double v : values) {
					cfg(ctx, c -> VoidConfig.put(s.id, v));
					ctx.waitTick();
					combos++;
				}
				cfg(ctx, c -> VoidConfig.put(s.id, s.def));
			}
		}
		log("tried " + combos + " option values");
	}

	private static void world(ClientGameTestContext ctx, TestServerContext server) {
		TestInput in = ctx.getInput();
		server.runCommand("gamerule advance_time false");
		server.runCommand("gamerule spawn_mobs false");
		server.runCommand("gamemode creative @a");
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:diamond_sword");
		server.runCommand("item replace entity @a armor.chest with minecraft:diamond_chestplate[damage=200]");
		server.runCommand("item replace entity @a armor.head with minecraft:netherite_helmet");
		server.runCommand("item replace entity @a weapon.offhand with minecraft:shield");
		server.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 18");
		server.runCommand("effect give @a minecraft:speed 90 1");
		server.runCommand("effect give @a minecraft:strength 8 0");
		String[] items = {"diamond", "enchanted_golden_apple", "nether_star"};
		for (int i = 0; i < 3; i++) {
			server.runCommand("execute at @p run summon minecraft:item ~" + ((i - 1) * 1.6) + " ~ ~4 {Item:{id:\"minecraft:" + items[i] + "\",count:" + (i + 1) + "},PickupDelay:32767,Age:-32768}");
		}
		ctx.waitTicks(30);

		only(ctx, "floor_items", "drop_effects", "item_labels", "item_highlight", "fps", "cps", "armor_hud", "totem_counter", "potions", "hotbar", "shield", "minimap", "custom_crosshair", "keystrokes", "coords", "clock", "widget", "inv_counter");
		cfg(ctx, c -> VoidConfig.put("floor_items.scale", 1.6));
		ctx.waitTicks(40);
		ctx.takeScreenshot("world_items_hud");
		cfg(ctx, c -> { VoidConfig.put("minimap.round", 1); VoidConfig.put("minimap.zoom", 32); });
		server.runCommand("execute at @p run fill ~4 ~-1 ~-6 ~9 ~-1 ~6 minecraft:water");
		server.runCommand("execute at @p run fill ~-9 ~-1 ~-6 ~-5 ~3 ~2 minecraft:pink_concrete");
		ctx.waitTicks(25);
		ctx.takeScreenshot("world_minimap_round");
		server.runCommand("kill @e[type=item]");
		server.runCommand("effect clear @a");
		server.runCommand("execute at @p run fill ~-9 ~-1 ~-6 ~-5 ~3 ~2 minecraft:air");
		server.runCommand("execute at @p run fill ~-9 ~-1 ~-6 ~9 ~-1 ~6 minecraft:grass_block");

		// light, time, filter
		only(ctx, "world_time", "fps");
		cfg(ctx, c -> VoidConfig.put("world_time.preset", 4));
		ctx.waitTicks(25);
		ctx.takeScreenshot("night_plain");
		only(ctx, "world_time", "fullbright", "sky_fx");
		cfg(ctx, c -> VoidConfig.put("sky_fx.amount", 3));
		server.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 -30");
		ctx.waitTicks(70);
		ctx.takeScreenshot("night_fullbright_sky");
		server.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 8");
		ctx.waitTicks(3);
		ctx.takeScreenshot("night_fullbright");
		server.runCommand("execute at @p run setblock ~1 ~ ~4 minecraft:gold_block");
		server.runCommand("execute at @p run setblock ~-1 ~ ~4 minecraft:red_wool");
		only(ctx, "color_filter");
		cfg(ctx, c -> VoidConfig.put("color_filter.type", 4));
		ctx.waitTicks(10);
		check(ctx.computeOnClient(mc -> mc.gameRenderer.currentPostEffect() != null), "color filter is active");
		ctx.takeScreenshot("filter_purple");
		cfg(ctx, c -> VoidConfig.put("color_filter.type", 3));
		ctx.waitTicks(5);
		ctx.takeScreenshot("filter_mono");
		cfg(ctx, c -> VoidConfig.put("color_filter.type", 1));
		ctx.waitTicks(5);
		ctx.takeScreenshot("filter_vivid");
		only(ctx);
		ctx.waitTicks(5);
		ctx.takeScreenshot("filter_none");
		server.runCommand("execute at @p run fill ~-1 ~ ~4 ~1 ~ ~4 minecraft:air");
		check(ctx.computeOnClient(mc -> mc.gameRenderer.currentPostEffect() == null), "color filter is removed again");

		// weather
		server.runCommand("weather rain");
		ctx.waitTicks(130);
		check(ctx.computeOnClient(mc -> mc.level.getRainLevel(1f)) > 0.9f, "it rains");
		only(ctx, "clear_weather");
		ctx.waitTicks(2);
		check(ctx.computeOnClient(mc -> mc.level.getRainLevel(1f)) == 0f, "Clear Weather hides rain");
		only(ctx);
		ctx.waitTicks(1);
		check(ctx.computeOnClient(mc -> mc.level.getRainLevel(1f)) > 0.9f, "rain is back after switching off");
		server.runCommand("weather clear");

		// third person auras
		only(ctx, "vfx_aura", "world_dust");
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		for (int i : new int[] {0, 1, 3, 4}) {
			cfg(ctx, c -> { VoidConfig.put("vfx_aura.type", i); VoidConfig.put("vfx_aura.amount", 2); });
			ctx.waitTicks(28);
			ctx.takeScreenshot("aura_" + i);
		}
		only(ctx, "vfx_trail", "jump_rings");
		cfg(ctx, c -> { VoidConfig.put("vfx_trail.mode", 3); VoidConfig.put("vfx_trail.amount", 2); });
		in.holdKey(o -> o.keyRight);
		ctx.waitTicks(16);
		in.holdKeyFor(o -> o.keyJump, 2);
		ctx.waitTicks(4);
		ctx.takeScreenshot("trail_jump");
		in.releaseKey(o -> o.keyRight);
		only(ctx, "vfx_custom");
		cfg(ctx, c -> { VoidConfig.put("vfx_custom.trigger", 4); VoidConfig.put("vfx_custom.pattern", 3); });
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		ctx.waitTicks(48);
		ctx.takeScreenshot("custom_heart");

		// hide armor
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		only(ctx);
		ctx.waitTicks(25);
		ctx.takeScreenshot("armor_on");
		only(ctx, "hide_armor");
		ctx.waitTicks(5);
		ctx.takeScreenshot("armor_hidden");
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

		// freelook
		only(ctx, "freelook");
		float yaw = ctx.computeOnClient(mc -> mc.player.getYRot());
		in.holdKey(GLFW.GLFW_KEY_LEFT_ALT);
		ctx.waitTicks(3);
		check(ctx.computeOnClient(mc -> Tweaks.looking), "freelook starts");
		ctx.runOnClient(mc -> Tweaks.look(600, 0));
		ctx.waitTicks(2);
		check(Math.abs(ctx.computeOnClient(mc -> mc.gameRenderer.getMainCamera().yRot()) - yaw - 90) < 1 && ctx.computeOnClient(mc -> mc.player.getYRot()) == yaw, "freelook turns the camera, not the player");
		in.releaseKey(GLFW.GLFW_KEY_LEFT_ALT);
		ctx.waitTicks(3);
		check(ctx.computeOnClient(mc -> !Tweaks.looking && mc.options.getCameraType() == CameraType.FIRST_PERSON), "freelook ends and restores the view");

		// outline, hitboxes, waypoints, tnt
		server.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 25");
		server.runCommand("execute at @p run setblock ~ ~ ~3 minecraft:amethyst_block");
		server.runCommand("execute at @p run summon minecraft:pig ~2 ~ ~5 {NoAI:1b}");
		server.runCommand("execute at @p run summon minecraft:tnt ~-2 ~ ~5 {fuse:90}");
		only(ctx, "block_outline", "hitboxes", "waypoints", "tnt_timer");
		cfg(ctx, c -> { VoidConfig.put("block_outline.fill", 0.25); VoidConfig.put("block_outline.width", 5); });
		ctx.runOnClient(mc -> {
			VoidConfig.Waypoint w = Waypoints.add(mc, "Basis");
			w.x -= 14;
			w.z += 60;
		});
		ctx.waitTicks(12);
		ctx.takeScreenshot("outline_hitbox_waypoint_tnt");
		server.runCommand("kill @e[type=!player]");
		server.runCommand("execute at @p run setblock ~ ~ ~3 minecraft:air");
		ctx.waitTicks(30);
	}

	private static void combat(ClientGameTestContext ctx, TestServerContext server) {
		TestInput in = ctx.getInput();
		server.runCommand("gamemode survival @a");
		server.runCommand("effect give @a minecraft:resistance infinite 4 true");
		server.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 18");
		server.runCommand("execute at @p run summon minecraft:zombie ~ ~ ~2.4 {NoAI:1b,Health:20f,CustomName:\"Testgegner\",equipment:{head:{id:\"minecraft:stone_button\"}}}");
		only(ctx, "vfx_hit", "damage_ind", "target_hud", "combo", "reach", "hit_color", "kill_fx", "kill_text", "hotbar", "custom_crosshair");
		cfg(ctx, c -> { VoidConfig.put("hit_color.power", 0.7); VoidConfig.put("kill_text.text", "VOIDED"); });
		ctx.waitTicks(25);
		int particles = ctx.computeOnClient(mc -> Vfx.spawnedTotal());
		in.pressKey(o -> o.keyAttack);
		ctx.waitTicks(4);
		ctx.takeScreenshot("combat_hit");
		check(ctx.computeOnClient(mc -> Vfx.spawnedTotal()) > particles, "hit effect spawns particles");
		check(ctx.computeOnClient(mc -> Combat.combo()) == 1, "combo counts the first hit");
		String reach = ctx.computeOnClient(mc -> Combat.reachText());
		check(reach.matches("[12]\\.\\d\\d m"), "reach display shows " + reach);
		server.runCommand("effect give @a minecraft:strength 20 20 true");
		ctx.waitTicks(18);
		in.pressKey(o -> o.keyAttack);
		ctx.waitTicks(4);
		ctx.takeScreenshot("combat_kill");
		check(ctx.computeOnClient(mc -> Combat.combo()) == 2, "combo counts the second hit");
		ctx.waitTicks(40);

		// totem
		server.runCommand("effect clear @a");
		server.runCommand("item replace entity @a weapon.offhand with minecraft:totem_of_undying");
		only(ctx, "pop_rings", "totem_pops", "totem_counter");
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		ctx.waitTicks(3);
		server.runCommand("damage @p 1000 minecraft:generic");
		ctx.waitTicks(7);
		ctx.takeScreenshot("totem_pop");
		check("1".equals(ctx.computeOnClient(mc -> Combat.popsText()).split(" ")[0]), "totem pop is counted");
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		only(ctx, "low_health");
		server.runCommand("effect clear @a");
		server.runCommand("damage @p 16 minecraft:generic");
		ctx.waitTicks(12);
		ctx.takeScreenshot("low_health");
		server.runCommand("gamemode creative @a");
		server.runCommand("effect give @a minecraft:instant_health 1 10");

		// bow trail
		only(ctx, "vfx_projectile");
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:bow");
		server.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 -12");
		ctx.waitTicks(8);
		particles = ctx.computeOnClient(mc -> Vfx.spawnedTotal());
		in.holdKeyFor(o -> o.keyUse, 24);
		ctx.waitTicks(7);
		ctx.takeScreenshot("arrow_trail");
		check(ctx.computeOnClient(mc -> Vfx.spawnedTotal()) > particles + 10, "arrows leave a trail");

		// item guard
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:diamond_sword");
		ctx.waitTicks(5);
		cfg(ctx, c -> { c.guarded.clear(); c.guarded.add("minecraft:diamond_sword"); });
		only(ctx, "item_guard");
		in.pressKey(o -> o.keyDrop);
		ctx.waitTicks(3);
		check(ctx.computeOnClient(mc -> !mc.player.getMainHandItem().isEmpty()), "item guard keeps the sword");
		only(ctx);
		in.pressKey(o -> o.keyDrop);
		ctx.waitTicks(3);
		check(ctx.computeOnClient(mc -> mc.player.getMainHandItem().isEmpty()), "without item guard the sword is dropped");
		server.runCommand("kill @e[type=item]");
	}

	private static void inventory(ClientGameTestContext ctx, TestServerContext server) {
		only(ctx, "shulker");
		server.runCommand("gamemode survival @a");
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:purple_shulker_box[container=[{slot:0,item:{id:\"minecraft:diamond\",count:12}},{slot:5,item:{id:\"minecraft:golden_apple\",count:3}},{slot:26,item:{id:\"minecraft:netherite_ingot\",count:7}}]]");
		ctx.waitTicks(5);
		ctx.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
		ctx.waitTicks(3);
		int[] size = ctx.computeOnClient(mc -> new int[] {mc.screen.width, mc.screen.height});
		move(ctx, size[0] / 2.0 - 88 + 16, size[1] / 2.0 - 83 + 150);
		ctx.waitTicks(3);
		ctx.takeScreenshot("shulker_tooltip");
		ctx.setScreen(() -> null);
		server.runCommand("gamemode creative @a");
	}

	private static void png(Path file, int rgb) throws java.io.IOException {
		var img = new java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_RGB);
		for (int i = 0; i < 256; i++) {
			img.setRGB(i % 16, i / 16, rgb);
		}
		Files.createDirectories(file.getParent());
		javax.imageio.ImageIO.write(img, "png", file.toFile());
	}

	static void makePacks(Path dir) throws java.io.IOException {
		int[] colors = {0xFF2020, 0x20FF20};
		String[] lang = {"{\"block.minecraft.stone\":\"A-Stone\"}", "{\"block.minecraft.dirt\":\"B-Dirt\"}"};
		Files.createDirectories(dir);
		try (var files = Files.list(dir)) {
			for (Path f : files.filter(q -> q.getFileName().toString().startsWith("VoidMix_")).toList()) {
				Files.delete(f);
			}
		}
		for (int i = 0; i < 2; i++) {
			Path root = dir.resolve(i == 0 ? "PackA" : "PackB");
			Files.createDirectories(root.resolve("assets/minecraft/lang"));
			Files.writeString(root.resolve("pack.mcmeta"), "{\"pack\":{\"description\":\"t\",\"min_format\":75,\"max_format\":75}}");
			Files.writeString(root.resolve("assets/minecraft/lang/en_us.json"), lang[i]);
			png(root.resolve("assets/minecraft/textures/block/stone.png"), colors[i]);
			png(root.resolve("assets/minecraft/textures/block/dirt.png"), colors[i]);
		}
	}

	private static void clicks(ClientGameTestContext ctx) {
		TestInput in = ctx.getInput();
		cfg(ctx, c -> { c.modules.clear(); c.values.clear(); c.hud.clear(); c.waypoints.clear(); c.guarded.clear(); c.recent.clear(); });
		menu(ctx);
		page(ctx, "PVP");
		click(ctx, "m_combo");
		check(ctx.computeOnClient(mc -> VoidConfig.get().isOn("combo")), "left click switches a module on");
		click(ctx, "m_combo", 1);
		check(ctx.computeOnClient(mc -> mc.screen).getClass() == VoidScreen.class && zone(ctx, "combo.own") != null, "right click opens the settings");
		click(ctx, "combo.own");
		check(num(ctx, "combo.own") == 1, "switch in the settings works");
		in.pressKey(GLFW.GLFW_KEY_ESCAPE);
		ctx.waitTicks(8);
		check(zone(ctx, "m_combo") != null, "Esc goes back to the module list");

		open(ctx, "floor_items");
		float[] z = zone(ctx, "floor_items.scale");
		move(ctx, z[0], z[1]);
		in.holdMouse(0);
		ctx.waitTicks(2);
		move(ctx, z[2] + z[3] + 20, z[1]);
		ctx.waitTicks(1);
		in.releaseMouse(0);
		ctx.waitTicks(3);
		check(num(ctx, "floor_items.scale") == 3, "slider reaches 3.0");
		ctx.takeScreenshot("detail_floor_items");
		click(ctx, "reset_module");
		check(num(ctx, "floor_items.scale") == 1, "reset module");

		// color picker with the mouse
		open(ctx, "vfx_hit");
		click(ctx, "vfx_hit.mode");
		ctx.waitTicks(8);
		click(ctx, "vfx_hit.mode#2");
		check(num(ctx, "vfx_hit.mode") == 2, "drop-down choice");
		click(ctx, "vfx_hit.mode");
		ctx.waitTicks(8);
		ctx.takeScreenshot("detail_vfx_hit");
		click(ctx, "vfx_hit.c1");
		ctx.waitTicks(4);
		z = zone(ctx, "-hue");
		move(ctx, z[0], z[1]);
		in.pressMouse(0);
		ctx.waitTicks(2);
		ctx.takeScreenshot("color_picker");
		int c = (int) num(ctx, "vfx_hit.c1");
		float hue = Theme.toHsv(c)[0];
		check(Math.abs(hue - 0.5f) < 0.05f, "hue bar changes the color, hue " + hue);
		click(ctx, "-swfalse8");
		check((int) num(ctx, "vfx_hit.c1") == 0xFFB347, "palette color");
		click(ctx, "-save");
		check(ctx.computeOnClient(mc -> VoidConfig.get().savedColors.contains(0xFFB347)), "color is saved");
		in.pressKey(GLFW.GLFW_KEY_ESCAPE);
		ctx.waitTicks(3);

		// search
		page(ctx, "ALL");
		z = zone(ctx, "m_combo");
		move(ctx, z[2] + 40, z[4] - 12);
		in.pressMouse(0);
		in.typeChars("nebel");
		ctx.waitTicks(3);
		cfg(ctx, q -> q.language = "de");
		ctx.waitTicks(4);
		ctx.takeScreenshot("search_german");
		check(zone(ctx, "m_no_fog") != null, "German search finds No Fog");
		cfg(ctx, q -> q.language = "en");
		ctx.setScreen(() -> null);

		// themes, profiles
		menu(ctx);
		page(ctx, "THEME");
		click(ctx, "theme_aurora");
		check(ctx.computeOnClient(mc -> VoidConfig.get().theme).equals("aurora"), "theme by click");
		page(ctx, "PROFILES");
		z = zone(ctx, "prof_save");
		move(ctx, z[2] - 60, z[1]);
		in.pressMouse(0);
		in.typeChars("Test 1");
		ctx.waitTicks(3);
		click(ctx, "prof_save");
		check(ProfileManager.exists("Test 1"), "profile file saved");
		cfg(ctx, q -> q.theme = "void_purple");
		click(ctx, "pload_Test 1");
		check(ctx.computeOnClient(mc -> VoidConfig.get().theme).equals("aurora"), "profile restores the theme");
		ctx.takeScreenshot("profile_loaded");
		cfg(ctx, q -> q.theme = "void_purple");

		// waypoint page
		open(ctx, "waypoints");
		click(ctx, "wp_add");
		check(ctx.computeOnClient(mc -> VoidConfig.get().waypoints.size()) == 1, "waypoint added");
		ctx.takeScreenshot("detail_waypoints");
		open(ctx, "calculator");
		z = zone(ctx, "back");
		move(ctx, z[0] + 60, z[1] + 62);
		ctx.waitTicks(2);
		ctx.takeScreenshot("detail_calculator");

		// HUD editor
		cfg(ctx, q -> { q.set("combo", true); q.set("coords", true); q.set("minimap", true); q.set("keystrokes", true); });
		page(ctx, "HUD");
		click(ctx, "move_hud");
		ctx.waitForScreen(HudEditorScreen.class);
		ctx.waitTicks(5);
		move(ctx, 20, 12);
		in.holdMouse(0);
		ctx.waitTicks(2);
		move(ctx, 120, 72);
		in.releaseMouse(0);
		ctx.waitTicks(3);
		float[] b = ctx.computeOnClient(mc -> de.voidvisuals.client.hud.HudLayout.bounds("info", mc.screen.width, mc.screen.height));
		check(Math.abs(b[0] - 104) < 3 && Math.abs(b[1] - 64) < 3, "HUD drag, now at " + b[0] + "/" + b[1]);
		in.scroll(4);
		ctx.waitTicks(3);
		ctx.takeScreenshot("hud_editor");
		in.pressKey(GLFW.GLFW_KEY_ESCAPE);
		ctx.waitForScreen(VoidScreen.class);

		// mixer
		Path dir = ResourcepackMixer.packDir();
		try {
			makePacks(dir);
		} catch (java.io.IOException e) {
			throw new IllegalStateException(e);
		}
		cfg(ctx, q -> { q.mixOrder.clear(); q.mixPrefs.clear(); q.mixFiles.clear(); q.mixName = ""; });
		ctx.waitTicks(5);
		page(ctx, "MIXER");
		click(ctx, "mxtab_0");
		click(ctx, "mxadd_PackA");
		click(ctx, "mxadd_PackB");
		ctx.waitTicks(20);
		click(ctx, "mx_textures/block");
		ctx.waitTicks(8);
		click(ctx, "mx_textures/block#2");
		check("PackB".equals(ctx.computeOnClient(mc -> VoidConfig.get().mixPrefs.get("textures/block"))), "mixer winner by click");
		ctx.takeScreenshot("mixer");
		click(ctx, "mx_build");
		ctx.waitFor(mc -> !ResourcepackMixer.busy(), 400);
		ctx.waitTicks(4);
		check(Files.exists(dir.resolve("VoidMix_Mix.zip")), "mixed pack written: " + ctx.computeOnClient(mc -> ResourcepackMixer.status()));
		ctx.setScreen(() -> null);

		// confirm disconnect
		cfg(ctx, q -> q.set("confirm_quit", true));
		ctx.setScreen(() -> new PauseScreen(true));
		ctx.waitTicks(4);
		ctx.takeScreenshot("pause_menu");
		ctx.clickScreenButton("menu.returnToMenu");
		ctx.waitTicks(4);
		check(ctx.computeOnClient(mc -> mc.screen instanceof ConfirmScreen && mc.level != null), "disconnect asks first");
		ctx.takeScreenshot("confirm_quit");
		ctx.clickScreenButton("gui.no");
		ctx.waitTicks(3);
		check(ctx.computeOnClient(mc -> mc.screen instanceof PauseScreen), "No goes back to the pause menu");
		ctx.setScreen(() -> null);
	}

	private static void pages(ClientGameTestContext ctx, String prefix, String... pages) {
		menu(ctx);
		for (String p : pages) {
			page(ctx, p);
			move(ctx, 3, 3);
			ctx.waitTicks(4);
			ctx.takeScreenshot(prefix + "_" + p.toLowerCase());
		}
		ctx.setScreen(() -> null);
	}

	private static void menus(ClientGameTestContext ctx) {
		cfg(ctx, c -> { c.modules.clear(); c.values.clear(); c.hud.clear(); c.recent.clear(); VoidConfig.put("perf.auto", 0); c.recent.addAll(List.of("vfx_aura", "minimap", "target_hud", "floor_items")); });
		pages(ctx, "en", PAGES);
		cfg(ctx, c -> c.language = "de");
		pages(ctx, "de", PAGES);

		// long pages from top to bottom, and the detail page of every module
		menu(ctx);
		int details = 0;
		for (Module m : Modules.ALL) {
			if (m.link == null || m.link.equals("module")) {
				open(ctx, m.id);
				details++;
			}
		}
		log("opened " + details + " module pages");
		for (String p : new String[] {"THEME", "BACKGROUND", "SETTINGS", "VFX"}) {
			page(ctx, p);
			int[] size = ctx.computeOnClient(mc -> new int[] {mc.screen.width, mc.screen.height});
			move(ctx, size[0] * 0.75, size[1] * 0.5);
			ctx.getInput().scroll(-50);
			ctx.waitTicks(14);
			ctx.takeScreenshot("end_" + p.toLowerCase());
		}
		ctx.setScreen(() -> null);

		// themes and big window
		ctx.getInput().resizeWindow(1920, 1080);
		ctx.waitTicks(10);
		for (Theme.Palette p : Theme.ALL) {
			cfg(ctx, c -> { c.theme = p.id(); Theme.refresh(); });
			pages(ctx, "hd_" + p.id(), p.id().equals("void_purple") ? new String[] {"HOME", "ALL", "VFX", "THEME", "BACKGROUND"} : new String[] {"HOME"});
		}
		cfg(ctx, c -> { c.theme = "void_purple"; VoidConfig.put("perf.mode", 0); });
		pages(ctx, "hd_low", "ALL");
		cfg(ctx, c -> VoidConfig.put("perf.mode", 1));
		ctx.getInput().resizeWindow(854, 480);
		ctx.waitTicks(5);
		cfg(ctx, c -> c.language = "en");
	}

	/** Real server: lost connection, automatic reconnect and leaving with the confirm window. */
	private static void server(ClientGameTestContext ctx) {
		cfg(ctx, c -> { c.modules.clear(); c.values.clear(); });
		only(ctx, "auto_reconnect", "server", "ping", "confirm_quit");
		cfg(ctx, c -> VoidConfig.put("auto_reconnect.delay", 3));
		try (var server = ctx.worldBuilder().createServer()) {
			server.connect();
			ctx.waitTicks(40);
			ctx.takeScreenshot("server_hud");
			server.runCommand("kick @a Testabbruch");
			ctx.waitForScreen(net.minecraft.client.gui.screens.DisconnectedScreen.class);
			ctx.waitTicks(25);
			ctx.takeScreenshot("reconnect_wait");
			ctx.waitFor(mc -> mc.level != null && mc.player != null, 600);
			check(true, "auto reconnect joins the server again");
			ctx.waitTicks(40);
			ctx.setScreen(() -> new PauseScreen(true));
			ctx.waitTicks(3);
			ctx.clickScreenButton("menu.disconnect");
			ctx.waitTicks(3);
			check(ctx.computeOnClient(mc -> mc.screen instanceof ConfirmScreen && mc.level != null), "leaving a server asks first");
			ctx.clickScreenButton("gui.yes");
			ctx.waitFor(mc -> mc.level == null, 200);
			check(true, "Yes leaves the server");
			ctx.waitTicks(100);
			check(ctx.computeOnClient(mc -> mc.level == null), "no reconnect after leaving on purpose");
			ctx.setScreen(net.minecraft.client.gui.screens.TitleScreen::new);
		}
	}

	private static boolean part(String name) {
		String p = System.getenv("VV_PART");
		return p == null || p.isBlank() || p.contains(name);
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		ctx.waitTicks(20);
		logic();
		UpdateTest.logic();
		cfg(ctx, c -> { VoidConfig.reset(); VoidConfig.get().waypoints.clear(); VoidConfig.get().guarded.clear(); VoidConfig.get().language = "en"; });
		cfg(ctx, c -> VoidConfig.put("perf.auto", 0));
		ctx.takeScreenshot("title");
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			world.getClientWorld().waitForChunksRender();
			if (part("v22")) {
				UpdateTest.hud(ctx, world.getServer());
				UpdateTest.effects(ctx, world.getServer());
				UpdateTest.badges(ctx, world.getServer());
				UpdateTest.pages(ctx);
				UpdateTest.mixer(ctx);
			}
			if (part("world")) {
				world(ctx, world.getServer());
				combat(ctx, world.getServer());
				inventory(ctx, world.getServer());
			}
			if (part("modules")) {
				everyModule(ctx);
			}
			if (part("clicks")) {
				clicks(ctx);
			}
			if (part("quick")) {
				cfg(ctx, c -> c.language = "de");
				pages(ctx, "de", "PVP", "WORLD");
			}
			if (part("menus")) {
				menus(ctx);
			}
			if (part("cosmetics")) {
				CosmeticsTest.run(ctx, world.getServer());
			}
		}
		if (part("server")) {
			server(ctx);
		}
		if (!FAILURES.isEmpty()) {
			throw new AssertionError("Failed: " + FAILURES);
		}
	}
}
