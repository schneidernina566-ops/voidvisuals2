package de.voidvisuals.gametest;

import static de.voidvisuals.gametest.VoidVisualsGameTest.cfg;
import static de.voidvisuals.gametest.VoidVisualsGameTest.check;
import static de.voidvisuals.gametest.VoidVisualsGameTest.click;
import static de.voidvisuals.gametest.VoidVisualsGameTest.log;
import static de.voidvisuals.gametest.VoidVisualsGameTest.menu;
import static de.voidvisuals.gametest.VoidVisualsGameTest.move;
import static de.voidvisuals.gametest.VoidVisualsGameTest.only;
import static de.voidvisuals.gametest.VoidVisualsGameTest.open;
import static de.voidvisuals.gametest.VoidVisualsGameTest.page;
import static de.voidvisuals.gametest.VoidVisualsGameTest.zone;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.Keys;
import de.voidvisuals.client.Notify;
import de.voidvisuals.client.PerfStats;
import de.voidvisuals.client.Updates;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.badges.Badge;
import de.voidvisuals.client.badges.Badges;
import de.voidvisuals.client.badges.OfficialList;
import de.voidvisuals.client.gui.HudEditorScreen;
import de.voidvisuals.client.gui.VoidScreen;
import de.voidvisuals.client.hud.HudLayout;
import de.voidvisuals.client.hud.HudStyle;
import de.voidvisuals.client.hud.Keystrokes;
import de.voidvisuals.client.profiles.Backups;
import de.voidvisuals.client.profiles.Presets;
import de.voidvisuals.client.profiles.ProfileManager;
import de.voidvisuals.client.resourcepacks.PackCheck;
import de.voidvisuals.client.resourcepacks.ResourcepackMixer;
import de.voidvisuals.client.ui.Fonts;
import de.voidvisuals.client.vfx.Lines;
import de.voidvisuals.client.vfx.Vfx;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Tests of everything that is new in 2.2.0. */
final class UpdateTest {
	/** Every module of version 2.1.1. None of them may ever get lost. */
	private static final String[] MODULES_2_1 = {
			"combo", "reach", "target_hud", "damage_ind", "low_health", "totem_pops", "pop_rings", "vfx_hit", "vfx_projectile", "kill_fx",
			"kill_text", "mace_fx", "hit_color", "hitboxes", "hand_anim", "fps", "cps", "ping", "server", "coords",
			"compass", "clock", "memory", "widget", "armor_hud", "totem_counter", "potions", "shield", "inv_counter", "keystrokes",
			"minimap", "hotbar", "scoreboard", "custom_crosshair", "streamer", "hud_panels", "world_time", "clear_weather", "fullbright", "no_fog",
			"color_filter", "sky_fx", "world_dust", "vfx_trail", "vfx_aura", "jump_rings", "break_fx", "vfx_custom", "tnt_timer", "block_outline",
			"waypoints", "floor_items", "drop_effects", "item_labels", "item_highlight", "shulker", "item_guard", "hide_armor", "custom_bg", "cursor_trail",
			"confirm_quit", "auto_reconnect", "freelook", "calculator", "fight_presets", "pack_mixer", "hud_editor", "fps_profile", "reload"};
	private static final UUID FRIEND = UUID.fromString("11111111-2222-4333-8444-555555555555");

	private UpdateTest() {
	}

	/** Rules that need no world. */
	static void logic() {
		List<String> gone = java.util.Arrays.stream(MODULES_2_1).filter(id -> de.voidvisuals.client.Modules.get(id) == null).toList();
		check(MODULES_2_1.length == 69 && gone.isEmpty(), "all 69 modules of 2.1 are still there " + gone);
		check(de.voidvisuals.client.Modules.ALL.size() == 90, "90 modules: " + de.voidvisuals.client.Modules.ALL.size());
		String plainName = de.voidvisuals.client.profiles.ProfileManager.clean("  a/b:c*\u00fc?  ");
		check(plainName.startsWith("abc") && java.nio.file.Path.of(plainName) != null && !de.voidvisuals.client.profiles.ProfileManager.clean("NUL").equalsIgnoreCase("nul") && de.voidvisuals.client.profiles.ProfileManager.clean("../..").isEmpty(), "names become safe file names: " + plainName);
		// badges
		String[] bad = {"Creator", "cre4tor", "C r e a t o r", "CRÉATOR", "Developer", "4dmin", "KINGPIGGY17", "K1NGP1GGY", "Void Visuals", "Offiziell", "", "   ", "abcdefghijklmnopqrstuvwxyz"};
		boolean all = true;
		for (String s : bad) {
			all &= Badges.problem(s) != null;
		}
		check(all, "official names are refused for own badges");
		check(Badges.problem("Lila Fuchs") == null && Badges.problem("Pro 2026") == null, "normal names are possible");
		check(Badges.isCreator(Badges.CREATOR) && !Badges.isCreator(FRIEND) && Badges.official(Badges.CREATOR).get(0) == Badge.CREATOR && Badges.official(FRIEND).isEmpty(), "only one account has the creator badge");
		check(Badges.official(UUID.nameUUIDFromBytes("OfflinePlayer:KINGPIGGY17".getBytes(StandardCharsets.UTF_8))).isEmpty(), "the same name on an offline account gets no creator badge");
		VoidConfig odd = VoidConfig.fromJson(new java.io.StringReader("{\"values\":{},\"badges\":[{\"id\":\"a\",\"name\":\"Creator\",\"icon\":\"star\"},{\"id\":\"b\",\"name\":\"Mond\",\"icon\":\"creator\"},{\"id\":\"c\",\"name\":\"Mond\",\"icon\":\"moon\",\"anim\":99}]}"));
		check(odd != null && odd.badges.size() == 1 && odd.badges.get(0).anim == Badge.ANIMATIONS.length - 1, "forged badges in the settings file are thrown away");
		byte[] list = ("{\"serial\":99,\"players\":{\"" + FRIEND + "\":[\"admin\",\"creator\"]}}").getBytes(StandardCharsets.UTF_8);
		check(!OfficialList.download(list, "AAAA") && !OfficialList.download(list, java.util.Base64.getEncoder().encodeToString(new byte[64])) && Badges.official(FRIEND).isEmpty(), "a badge list without the right signature is refused");
		check(OfficialList.serial() == 1, "the signed list in the mod is accepted");

		// updates
		check(Updates.newer("2.3.0", "2.2.0") && Updates.newer("2.10.0", "2.9.9") && !Updates.newer("2.2.0", "2.2.0") && !Updates.newer("2.1.9", "2.2.0") && !Updates.newer("quatsch?", "2.2.0"), "versions are compared correctly");
		Updates.Info i = Updates.parse("{\"latest\":\"9.0.0\",\"minecraft\":\"~1.21.11\",\"loader\":\">=0.20.1\",\"java\":21,\"url\":\"https://example.com/x\",\"history\":[{\"version\":\"9.0.0\",\"date\":\"2027\",\"en\":[\"a\"],\"de\":[\"b\"]}]}");
		check(Updates.compatible(i).stream().allMatch(Updates.Check::ok), "a fitting version is recognized: " + Updates.compatible(i));
		Updates.Info other = Updates.parse("{\"latest\":\"9.0.0\",\"minecraft\":\"~1.22\",\"loader\":\">=9\",\"java\":99,\"url\":\"\",\"history\":[]}");
		check(Updates.compatible(other).stream().noneMatch(Updates.Check::ok), "a version for another game is recognized");
		check(!Updates.trusted(i.url()) && !Updates.trusted("https://github.com.evil.example/x") && Updates.trusted("https://github.com/schneidernina566-ops/voidvisuals2/releases"), "only known download pages are opened");
		check(!Updates.history().isEmpty() && Updates.history().get(0).version().equals(VoidVisuals.VERSION) && !Updates.history().get(0).de().isEmpty(), "the history starts with this version");

		// lines
		Vec3 cam = Vec3.ZERO;
		Vec3 fwd = new Vec3(0, 0, 1);
		check(Lines.clip(new Vec3(0, 0, -5), new Vec3(1, 0, -1), cam, fwd) == null, "lines behind the camera are left out");
		Vec3[] cut = Lines.clip(new Vec3(0, 0, -2), new Vec3(0, 0, 2), cam, fwd);
		check(cut != null && cut[0].z > 0 && cut[0].z < 0.1 && cut[1].z == 2, "lines through the camera are cut in front of it");
		check(Lines.clip(new Vec3(Double.NaN, 0, 1), new Vec3(0, 0, 2), cam, fwd) == null, "broken points draw nothing");
		check(Lines.pixels(1080) == 1f && Lines.pixels(2160) == 2f && Lines.pixels(720) == 1f, "lines get wider on 4K");

		// pack check
		byte[] ok = java.util.Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==");
		byte[] broken = ok.clone();
		broken[45] ^= 1;
		check(PackCheck.png(ok) == null && PackCheck.png(broken) != null && PackCheck.png(java.util.Arrays.copyOf(ok, 50)) != null && PackCheck.png(new byte[0]) != null && PackCheck.png("text".getBytes()) != null, "damaged pictures are found");

		// styles from edited files
		HudStyle s = new HudStyle();
		s.alpha = Float.NaN;
		s.glow = 99;
		s.panel = 9;
		s.font = null;
		s.text = -7;
		s.normalize();
		check(s.alpha == 1f && s.glow == 1.5f && s.panel == 2 && s.font.isEmpty() && s.text == -1, "odd HUD looks are repaired");
	}

	// ----- HUD -----------------------------------------------------------------------------------------

	private static List<Keystrokes.Cap> caps(ClientGameTestContext ctx) {
		return ctx.computeOnClient(Keystrokes::caps);
	}

	private static String labels(ClientGameTestContext ctx) {
		return String.join(" ", caps(ctx).stream().map(c -> c.label() + (c.down() ? "*" : "")).toList());
	}

	private static void bind(ClientGameTestContext ctx, java.util.function.Function<net.minecraft.client.Options, KeyMapping> key, InputConstants.Key to) {
		ctx.runOnClient(mc -> {
			key.apply(mc.options).setKey(to);
			KeyMapping.resetMapping();
		});
	}

	static void hud(ClientGameTestContext ctx, TestServerContext server) {
		TestInput in = ctx.getInput();
		cfg(ctx, c -> { c.modules.clear(); c.values.clear(); c.hud.clear(); c.hudStyles.clear(); VoidConfig.put("perf.auto", 0); });
		server.runCommand("gamemode creative @a");
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:diamond_pickaxe[damage=1480]");
		server.runCommand("item replace entity @a armor.chest with minecraft:diamond_chestplate[damage=200]");
		server.runCommand("effect give @a minecraft:speed 90 1");
		only(ctx, "fps", "cps", "ping", "coords", "compass", "biome", "network", "playtime", "clock", "server_info", "durability", "armor_hud", "potions", "keystrokes", "badge_hud", "totem_counter", "hotbar");
		cfg(ctx, c -> {
			VoidConfig.put("keystrokes.extra", 1);
			VoidConfig.put("keystrokes.cps", 1);
			Badges.Custom b = new Badges.Custom();
			b.id = "test";
			b.name = "Mondkind";
			b.icon = "moon";
			c.badges.clear();
			c.badges.add(b);
			c.badgeOwn = "own:test";
		});
		ctx.waitTicks(60);
		ctx.takeScreenshot("v22_hud_all");
		check(ctx.computeOnClient(mc -> HudLayout.isShown("tool") && HudLayout.isShown("serverinfo") && HudLayout.isShown("badge") && HudLayout.isShown("keys")), "new HUD elements are shown");

		// key display
		check(labels(ctx).equals("W A S D LMB RMB SPACE SHIFT CTRL"), "keys: " + labels(ctx));
		in.holdKey(o -> o.keyLeft);
		in.holdMouse(1);
		ctx.waitTicks(3);
		check(labels(ctx).equals("W A* S D LMB RMB* SPACE SHIFT CTRL"), "held keys light up: " + labels(ctx));
		ctx.takeScreenshot("v22_keys_down");
		in.releaseKey(o -> o.keyLeft);
		in.releaseMouse(1);
		ctx.waitTicks(3);
		check(!labels(ctx).contains("*"), "released keys go dark: " + labels(ctx));
		for (int i = 0; i < 4; i++) {
			in.pressMouse(0);
			ctx.waitTicks(1);
		}
		int cps = ctx.computeOnClient(mc -> Keys.cps(mc.options.keyAttack));
		check(cps == 4, "clicks per second: " + cps);
		// other bindings, live
		bind(ctx, o -> o.keyUp, InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_UP));
		bind(ctx, o -> o.keyJump, InputConstants.Type.MOUSE.getOrCreate(3));
		bind(ctx, o -> o.keyUse, InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_F));
		bind(ctx, o -> o.keySprint, InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_LEFT_SHIFT));
		ctx.waitTicks(2);
		check(labels(ctx).equals("\u2191 A S D LMB F M4 SHIFT"), "changed keys show up at once and no key twice: " + labels(ctx));
		in.holdMouse(3);
		in.holdKey(GLFW.GLFW_KEY_UP);
		ctx.waitTicks(4);
		check(labels(ctx).equals("\u2191* A S D LMB F M4* SHIFT"), "mouse button as jump key: " + labels(ctx));
		cfg(ctx, c -> { VoidConfig.put("keystrokes.colors", 2); VoidConfig.put("keystrokes.size", 1.4); VoidConfig.put("keystrokes.anim", 2); });
		ctx.waitTicks(4);
		ctx.takeScreenshot("v22_keys_rebound");
		in.releaseMouse(3);
		in.releaseKey(GLFW.GLFW_KEY_UP);
		ctx.runOnClient(mc -> {
			for (KeyMapping k : new KeyMapping[] {mc.options.keyUp, mc.options.keyJump, mc.options.keyUse, mc.options.keySprint}) {
				k.setKey(k.getDefaultKey());
			}
			KeyMapping.resetMapping();
		});

		// fonts and looks
		cfg(ctx, c -> {
			String[] ids = {"info", "armor", "potions", "serverinfo", "tool", "badge", "keys", "totem"};
			String[] fonts = {"orbitron", "rajdhani", "exo2", "jetbrains", "audiowide", "quicksand", "orbitron", "uniform"};
			for (int i = 0; i < ids.length; i++) {
				HudStyle s = HudLayout.styleOf(ids[i]);
				s.font = fonts[i];
				s.glow = 0.7f;
				s.accent = new int[] {0xF43F5E, 0x34D399, 0xFBBF24, 0x38BDF8}[i % 4];
			}
			HudLayout.styleOf("info").back = 0x401020;
			HudLayout.styleOf("potions").panel = 2;
			HudLayout.styleOf("armor").alpha = 0.5f;
		});
		ctx.waitTicks(10);
		ctx.takeScreenshot("v22_hud_fonts");
		int broken = ctx.computeOnClient(mc -> {
			int n = 0;
			for (Fonts.Face f : Fonts.all()) {
				int w = Fonts.width("Koordinaten \u00c4\u00d6\u00dc\u00e4\u00f6\u00fc\u00df 0123456789", f.id());
				log("font " + f.name() + " width " + w);
				n += w < 60 || w > 400 ? 1 : 0;
			}
			return n;
		});
		check(broken == 0, "all fonts have letters and umlauts");
		// own font of the player: a copy of one of the fonts in the mod
		ctx.runOnClient(mc -> {
			try (var src = Fonts.class.getResourceAsStream("/assets/voidvisuals/font/audiowide.ttf")) {
				Files.createDirectories(Fonts.dir());
				Files.write(Fonts.dir().resolve("Meine Schrift.ttf"), src.readAllBytes());
				Files.writeString(Fonts.dir().resolve("kaputt.ttf"), "das ist keine Schrift");
			} catch (java.io.IOException e) {
				throw new IllegalStateException(e);
			}
		});
		List<String> refused = ctx.computeOnClient(mc -> Fonts.scan());
		check(refused.equals(List.of("kaputt.ttf")), "a broken font file is refused: " + refused);
		cfg(ctx, c -> { HudLayout.styleOf("info").font = "own_meine_schrift"; HudLayout.styleOf("info").back = -1; });
		ctx.waitTicks(4);
		int own = ctx.computeOnClient(mc -> Fonts.width("Test", "own_meine_schrift"));
		int normal = ctx.computeOnClient(mc -> Fonts.width("Test", ""));
		check(own != normal, "own font is used, width " + own + " instead of " + normal);
		ctx.takeScreenshot("v22_hud_own_font");
		cfg(ctx, c -> c.hudStyles.clear());

		// show and hide
		ctx.waitTicks(10);
		cfg(ctx, c -> { VoidConfig.put("hud_panels.tspeed", 0.3); c.set("server_info", false); });
		ctx.waitTicks(1);
		ctx.takeScreenshot("v22_hud_fading");
		ctx.waitTicks(20);
		check(ctx.computeOnClient(mc -> !HudLayout.isShown("serverinfo")), "a switched off element disappears");
		cfg(ctx, c -> { VoidConfig.put("hud_panels.tspeed", 1); c.set("server_info", true); HudLayout.styleOf("info").hidden = true; });
		ctx.waitTicks(15);
		check(ctx.computeOnClient(mc -> !HudLayout.isShown("info")), "single elements can be hidden");
		cfg(ctx, c -> c.hudStyles.clear());

		// editor with the look panel
		ctx.setScreen(() -> new HudEditorScreen(null));
		ctx.waitTicks(6);
		ctx.takeScreenshot("v22_editor");
		move(ctx, 20, 12);
		in.pressMouse(1);
		ctx.waitTicks(12);
		ctx.takeScreenshot("v22_editor_look");
		click(ctx, "hs_font");
		ctx.waitTicks(8);
		click(ctx, "hs_font#2");
		check("orbitron".equals(ctx.computeOnClient(mc -> HudLayout.styleOf("info").font)), "font by click in the editor");
		click(ctx, "hs_shadow");
		check(!ctx.computeOnClient(mc -> HudLayout.styleOf("info").shadow), "shadow by click in the editor");
		click(ctx, "he_swap");
		ctx.waitTicks(8);
		float[] z = zone(ctx, "hud_save");
		move(ctx, z[2] - 40, z[1]);
		in.pressMouse(0);
		in.typeChars("Mein HUD");
		ctx.waitTicks(2);
		click(ctx, "hud_save");
		check(ctx.computeOnClient(mc -> VoidConfig.get().hudPresets.containsKey("Mein HUD")), "HUD saved under a name");
		click(ctx, "hudr_Neon");
		ctx.waitTicks(8);
		ctx.takeScreenshot("v22_editor_huds");
		check(ctx.computeOnClient(mc -> HudLayout.styleOf("armor").glow) > 0.5f, "ready-made HUD changes the look");
		click(ctx, "hudl_Mein HUD");
		check(ctx.computeOnClient(mc -> HudLayout.styleOf("armor").glow) == 0f && !ctx.computeOnClient(mc -> HudLayout.styleOf("info").shadow), "saved HUD comes back");
		ctx.setScreen(() -> null);
		cfg(ctx, c -> { c.hudStyles.clear(); c.hudPresets.clear(); });
		server.runCommand("effect clear @a");
	}

	// ----- effects and lines -----------------------------------------------------------------------------

	static void effects(ClientGameTestContext ctx, TestServerContext server) {
		TestInput in = ctx.getInput();
		cfg(ctx, c -> { c.modules.clear(); c.values.clear(); VoidConfig.put("perf.auto", 0); });
		server.runCommand("gamemode creative @a");
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:air");
		server.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 12");
		only(ctx, "world_time");
		cfg(ctx, c -> VoidConfig.put("world_time.preset", 3));
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		for (String id : new String[] {"aura_purple", "aura_energy", "aura_lightning", "aura_shadow", "aura_rainbow", "float_particles", "energy_rings", "anim_circles"}) {
			only(ctx, "world_time", id);
			int before = ctx.computeOnClient(mc -> Vfx.spawnedTotal());
			ctx.waitTicks(34);
			ctx.takeScreenshot("v22_fx_" + id);
			boolean lines = ctx.computeOnClient(mc -> Lines.count()) > 20;
			check(ctx.computeOnClient(mc -> Vfx.spawnedTotal()) > before + 10 || lines, id + " draws something");
		}
		only(ctx, "world_time", "anim_circles", "energy_rings");
		cfg(ctx, c -> { VoidConfig.put("anim_circles.type", 2); VoidConfig.put("lines.anim", 2); VoidConfig.put("lines.glow", 1); VoidConfig.put("energy_rings.mode", 4); });
		ctx.waitTicks(10);
		ctx.takeScreenshot("v22_fx_circles_flow");
		cfg(ctx, c -> VoidConfig.put("lines.anim", 3));
		ctx.waitTicks(5);
		ctx.takeScreenshot("v22_fx_circles_dashes");
		cfg(ctx, c -> { VoidConfig.put("lines.anim", 0); VoidConfig.put("lines.glow", 0.5); });
		// trails
		only(ctx, "world_time", "line_trail", "lightning_trail");
		in.holdKey(o -> o.keyRight);
		ctx.waitTicks(22);
		ctx.takeScreenshot("v22_fx_trails");
		in.releaseKey(o -> o.keyRight);
		// portal
		only(ctx, "world_time", "portal_fx");
		ctx.waitTicks(5);
		server.runCommand("execute as @p at @s run tp @s ~20 ~ ~ 0 25");
		ctx.waitTicks(16);
		ctx.takeScreenshot("v22_fx_portal");
		server.runCommand("execute as @p at @s run tp @s ~-20 ~ ~ 0 18");
		ctx.waitTicks(4);
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

		// every line at once, with and without light
		server.runCommand("execute at @p run setblock ~ ~ ~3 minecraft:amethyst_block");
		server.runCommand("execute at @p run summon minecraft:pig ~2 ~ ~5 {NoAI:1b}");
		server.runCommand("execute at @p run summon minecraft:item ~-1.5 ~ ~3 {Item:{id:\"minecraft:nether_star\",count:1},PickupDelay:32767,Age:-32768}");
		only(ctx, "block_outline", "hitboxes", "item_highlight");
		ctx.waitTicks(20);
		ctx.takeScreenshot("v22_lines_normal");
		check(ctx.computeOnClient(mc -> Lines.count()) > 60, "lines with light: " + ctx.computeOnClient(mc -> Lines.count()));
		cfg(ctx, c -> { VoidConfig.put("lines.anim", 2); VoidConfig.put("lines.width", 1.6); });
		ctx.waitTicks(4);
		ctx.takeScreenshot("v22_lines_flow");
		cfg(ctx, c -> { VoidConfig.put("lines.anim", 0); VoidConfig.put("lines.width", 1); VoidConfig.put("lines.range", 8); });
		ctx.waitTicks(3);
		int near = ctx.computeOnClient(mc -> Lines.count());
		cfg(ctx, c -> { VoidConfig.put("lines.range", 64); VoidConfig.put("lines.fast", 1); });
		ctx.waitTicks(3);
		int fast = ctx.computeOnClient(mc -> Lines.count());
		check(fast < near, "performance mode draws fewer lines: " + fast + " instead of " + near);
		cfg(ctx, c -> VoidConfig.put("lines.fast", 0));
		// inside a box: nothing may shoot across the screen
		server.runCommand("execute at @p run summon minecraft:pig ~ ~ ~ {NoAI:1b,Silent:1b}");
		only(ctx, "hitboxes");
		ctx.waitTicks(10);
		ctx.takeScreenshot("v22_lines_inside");
		server.runCommand("kill @e[type=!player]");

		// hit rings
		server.runCommand("gamemode survival @a");
		server.runCommand("effect give @a minecraft:resistance infinite 4 true");
		server.runCommand("execute at @p run setblock ~ ~ ~3 minecraft:air");
		server.runCommand("execute at @p run summon minecraft:zombie ~ ~ ~2.4 {NoAI:1b,Health:20f,equipment:{head:{id:\"minecraft:stone_button\"}}}");
		only(ctx, "hit_rings");
		cfg(ctx, c -> VoidConfig.put("hit_rings.type", 2));
		ctx.waitTicks(20);
		in.pressKey(o -> o.keyAttack);
		ctx.waitTicks(4);
		ctx.takeScreenshot("v22_hit_rings");
		server.runCommand("kill @e[type=!player]");
		server.runCommand("effect clear @a");
		server.runCommand("gamemode creative @a");
	}

	// ----- badges in the world ---------------------------------------------------------------------------

	@SuppressWarnings("unchecked")
	private static void join(ClientGameTestContext ctx, UUID id, String name, double dx) {
		ctx.runOnClient(mc -> {
			try {
				GameProfile profile = new GameProfile(id, name);
				PlayerInfo info = new PlayerInfo(profile, false);
				var map = ClientPacketListener.class.getDeclaredField("playerInfoMap");
				var listed = ClientPacketListener.class.getDeclaredField("listedPlayers");
				map.setAccessible(true);
				listed.setAccessible(true);
				((Map<UUID, PlayerInfo>) map.get(mc.getConnection())).put(id, info);
				((java.util.Set<PlayerInfo>) listed.get(mc.getConnection())).add(info);
				RemotePlayer p = new RemotePlayer(mc.level, profile);
				p.setId(900 + (int) (dx * 10));
				p.setPos(mc.player.getX() + dx, mc.player.getY(), mc.player.getZ() + 4);
				p.setOldPosAndRot();
				p.setYRot(180);
				p.yBodyRot = p.yBodyRotO = p.yHeadRot = p.yHeadRotO = 180;
				mc.level.addEntity(p);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
	}

	static void badges(ClientGameTestContext ctx, TestServerContext server) {
		cfg(ctx, c -> { c.modules.clear(); c.values.clear(); });
		only(ctx);
		server.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 0");
		ctx.waitTicks(5);
		join(ctx, Badges.CREATOR, "KINGPIGGY17", -1.6);
		join(ctx, FRIEND, "LilaLuna", 0);
		join(ctx, UUID.nameUUIDFromBytes("OfflinePlayer:KINGPIGGY17".getBytes(StandardCharsets.UTF_8)), "KINGPIGGY17", 1.6);
		cfg(ctx, c -> c.badgeFriends.put("lilaluna", "test"));
		ctx.waitTicks(12);
		ctx.takeScreenshot("v22_badges_names");
		ctx.getInput().holdKey(o -> o.keyPlayerList);
		ctx.waitTicks(4);
		ctx.takeScreenshot("v22_badges_tab");
		ctx.getInput().releaseKey(o -> o.keyPlayerList);
		check(ctx.computeOnClient(mc -> Badges.of(Badges.CREATOR, "KINGPIGGY17") == Badge.CREATOR && Badges.of(FRIEND, "LilaLuna").name().equals("Mondkind")
			&& Badges.of(UUID.nameUUIDFromBytes("OfflinePlayer:KINGPIGGY17".getBytes(StandardCharsets.UTF_8)), "KINGPIGGY17") == null), "creator, friend and imitator are told apart");
		int with = ctx.computeOnClient(mc -> mc.font.width(Badges.tab(Badges.CREATOR, "KINGPIGGY17", net.minecraft.network.chat.Component.literal("KINGPIGGY17"))));
		int without = ctx.computeOnClient(mc -> mc.font.width("KINGPIGGY17"));
		check(with > without + 6 && with < without + 16, "badge in the player list needs " + (with - without) + " pixels");
		cfg(ctx, c -> VoidConfig.put("badges.on", 0));
		ctx.waitTicks(2);
		check(ctx.computeOnClient(mc -> Badges.of(Badges.CREATOR, "KINGPIGGY17")) == null, "badges can be switched off");
		cfg(ctx, c -> { VoidConfig.put("badges.on", 1); c.badgeFriends.clear(); });
		ctx.runOnClient(mc -> {
			for (int id : new int[] {884, 900, 916}) {
				mc.level.removeEntity(id, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
			}
		});
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		ctx.waitTicks(6);
		ctx.takeScreenshot("v22_badge_self");
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
	}

	// ----- pages -----------------------------------------------------------------------------------------

	static void pages(ClientGameTestContext ctx) {
		TestInput in = ctx.getInput();
		cfg(ctx, c -> { c.modules.clear(); c.values.clear(); c.hud.clear(); c.recent.clear(); c.activeProfile = ""; VoidConfig.put("perf.auto", 0); });
		ctx.runOnClient(mc -> {
			for (String n : ProfileManager.list()) {
				ProfileManager.delete(n);
			}
		});

		// presets
		menu(ctx);
		page(ctx, "PROFILES");
		int waypoints = ctx.computeOnClient(mc -> {
			de.voidvisuals.client.features.Waypoints.add(mc, "bleibt");
			return VoidConfig.get().waypoints.size();
		});
		float[] z = zone(ctx, "prof_save");
		move(ctx, z[2] - 60, z[1]);
		in.pressMouse(0);
		in.typeChars("Abend");
		ctx.waitTicks(2);
		click(ctx, "prof_save");
		check(ProfileManager.exists("Abend") && "Abend".equals(ctx.computeOnClient(mc -> VoidConfig.get().activeProfile)), "preset saved and active");
		cfg(ctx, c -> { c.set("fullbright", true); VoidConfig.save(); });
		ctx.waitTicks(50);
		String text = read(ProfileManager.dir().resolve("Abend.json"));
		check(text.contains("\"fullbright\": true"), "changes are saved into the active preset automatically");
		check(!text.contains("waypoints") && !text.contains("bleibt") && !text.contains("playedSeconds"), "presets contain nothing personal");
		click(ctx, "pmore_Abend");
		ctx.waitTicks(8);
		click(ctx, "pdup_Abend");
		check(ProfileManager.exists("Abend 2"), "preset duplicated");
		click(ctx, "pshare_Abend");
		String code = ctx.computeOnClient(mc -> mc.keyboardHandler.getClipboard());
		check(code.startsWith("VVPRESET1:") && code.length() < 6000, "preset as text, " + code.length() + " letters");
		click(ctx, "pexp_Abend");
		check(Files.exists(ProfileManager.exports().resolve("Abend.vvpreset.json")), "preset exported as a file");
		ctx.takeScreenshot("v22_presets");
		String got = ctx.computeOnClient(mc -> ProfileManager.receive(code, "x"));
		check("Abend 3".equals(got), "shared text is imported as " + got);
		check(ctx.computeOnClient(mc -> ProfileManager.receive("VVPRESET1:quatsch", "x") == null && ProfileManager.receive("{\"items\":{}}", "x") == null && ProfileManager.receive("", "x") == null), "wrong texts are refused");
		check(ctx.computeOnClient(mc -> "Morgen".equals(ProfileManager.rename("Abend 3", "Morgen")) && ProfileManager.rename("Abend 2", "Morgen") == null && ProfileManager.exists("Morgen") && !ProfileManager.exists("Abend 3")), "rename works and never overwrites");
		check(ctx.computeOnClient(mc -> ProfileManager.setCategory("Morgen", 3) && ProfileManager.list().size() == 3 && ProfileManager.category("Morgen") == 3), "category is stored");
		for (Presets.BuiltIn b : Presets.ALL) {
			ctx.runOnClient(mc -> Presets.apply(b));
			ctx.waitTicks(4);
			check(ctx.computeOnClient(mc -> VoidConfig.get().waypoints.size()) == waypoints, "preset " + b.name() + " keeps the waypoints");
		}
		check(ctx.computeOnClient(mc -> ProfileManager.load("Abend") && VoidConfig.get().isOn("fullbright")), "own preset comes back");
		page(ctx, "HOME");
		page(ctx, "PROFILES");
		ctx.takeScreenshot("v22_presets_loaded");

		// backup and restore
		int copies = Backups.list().size();
		cfg(ctx, c -> { c.theme = "aurora"; VoidConfig.save(); });
		Path b = ctx.computeOnClient(mc -> Backups.create("manual"));
		check(b != null && Backups.list().size() == copies + 1, "backup written");
		cfg(ctx, c -> { c.theme = "void_purple"; VoidConfig.save(); });
		check(ctx.computeOnClient(mc -> Backups.restore(Backups.list().stream().filter(e -> e.file().equals(b)).findFirst().orElseThrow()) && VoidConfig.get().theme.equals("aurora")), "backup restored");
		cfg(ctx, c -> { c.theme = "void_purple"; VoidConfig.save(); });

		// performance
		page(ctx, "PERFORMANCE");
		ctx.waitTicks(30);
		ctx.takeScreenshot("v22_performance");
		check(PerfStats.averageFps() > 0 && PerfStats.low() > 0 && PerfStats.low() <= PerfStats.averageFps() + 0.01 && PerfStats.history().length > 1, "frame statistics: average " + PerfStats.averageFps() + ", low " + PerfStats.low());
		boolean shadows = ctx.computeOnClient(mc -> mc.options.entityShadows().get());
		var clouds = ctx.computeOnClient(mc -> mc.options.cloudStatus().get());
		click(ctx, "perf_p0");
		ctx.waitTicks(3);
		check(ctx.computeOnClient(mc -> !mc.options.entityShadows().get() && mc.options.cloudStatus().get() == net.minecraft.client.CloudStatus.OFF && PerfStats.activeProfile() == 0), "low-end profile changes the game options");
		ctx.takeScreenshot("v22_performance_low");
		click(ctx, "perf_p1");
		ctx.waitTicks(3);
		check(ctx.computeOnClient(mc -> mc.options.entityShadows().get() == shadows && mc.options.cloudStatus().get() == clouds && VoidConfig.get().gameOptions.isEmpty() && PerfStats.activeProfile() == 1), "the old game options come back");

		// badges
		page(ctx, "BADGES");
		ctx.takeScreenshot("v22_badges_page");
		z = zone(ctx, "badge_save");
		move(ctx, z[2] - 60, z[1]);
		in.pressMouse(0);
		in.typeChars("Admin");
		ctx.waitTicks(2);
		int n = ctx.computeOnClient(mc -> VoidConfig.get().badges.size());
		click(ctx, "badge_save");
		check(ctx.computeOnClient(mc -> VoidConfig.get().badges.size()) == n, "Admin is refused as an own badge");
		ctx.takeScreenshot("v22_badge_refused");
		for (int i = 0; i < 5; i++) {
			move(ctx, z[2] - 60, z[1]);
		}
		in.pressMouse(0);
		for (int i = 0; i < 6; i++) {
			in.pressKey(GLFW.GLFW_KEY_BACKSPACE);
		}
		in.typeChars("Fuchs");
		click(ctx, "badge_icon_paw");
		click(ctx, "badge_save");
		check(ctx.computeOnClient(mc -> VoidConfig.get().badges.size()) == n + 1 && ctx.computeOnClient(mc -> Badges.of(mc.player.getUUID(), "x").name()).equals("Fuchs"), "own badge made and worn");
		click(ctx, "badge_none");
		check(ctx.computeOnClient(mc -> Badges.of(mc.player.getUUID(), "x")) == null, "no badge is possible too");

		// notifications
		check(Notify.log().stream().anyMatch(s -> s.startsWith("PRESET:Preset saved")) && Notify.log().stream().anyMatch(s -> s.startsWith("ERROR:")) , "notifications: " + Notify.log().size());
		page(ctx, "NOTIFY");
		click(ctx, "notify_test");
		ctx.waitTicks(8);
		ctx.takeScreenshot("v22_notify");
		page(ctx, "LINES");
		cfg(ctx, c -> VoidConfig.put("lines.anim", 2));
		ctx.waitTicks(4);
		ctx.takeScreenshot("v22_line_page");
		cfg(ctx, c -> VoidConfig.put("lines.anim", 0));
		page(ctx, "ABOUT");
		ctx.takeScreenshot("v22_about");
		ctx.runOnClient(mc -> Updates.take("{\"latest\":\"9.0.0\",\"minecraft\":\"~1.21.11\",\"loader\":\">=0.20.1\",\"java\":99,\"url\":\"https://github.com/schneidernina566-ops/voidvisuals2/releases\",\"history\":[{\"version\":\"9.0.0\",\"date\":\"2027-01-01\",\"en\":[\"Test\"],\"de\":[\"Test\"]}]}"));
		ctx.waitTicks(12);
		check(Updates.state() == Updates.State.NEW && Notify.log().stream().anyMatch(s -> s.startsWith("UPDATE:New version available")), "a new version is reported");
		ctx.takeScreenshot("v22_about_update");
		ctx.runOnClient(mc -> Updates.take("{\"latest\":\"" + VoidVisuals.VERSION + "\",\"minecraft\":\"~1.21.11\",\"loader\":\">=0.20.1\",\"java\":21,\"url\":\"\",\"history\":[]}"));
		check(Updates.state() == Updates.State.CURRENT, "the installed version is the newest one");
		ctx.setScreen(() -> null);
		ctx.waitTicks(4);
		// all module pages of new modules
		menu(ctx);
		for (String id : new String[] {"keystrokes", "aura_energy", "line_trail", "durability"}) {
			open(ctx, id);
			move(ctx, 3, 3);
			ctx.waitTicks(4);
			ctx.takeScreenshot("v22_detail_" + id);
		}
		ctx.setScreen(() -> null);
	}

	private static String read(Path p) {
		try {
			return Files.readString(p, StandardCharsets.UTF_8);
		} catch (java.io.IOException e) {
			return "";
		}
	}

	// ----- mixer -----------------------------------------------------------------------------------------

	static void mixer(ClientGameTestContext ctx) {
		Path dir = ResourcepackMixer.packDir();
		try {
			VoidVisualsGameTest.makePacks(dir);
			// B has an animation for a picture that A also has: it must not end up on the picture of A
			Files.writeString(dir.resolve("PackB/assets/minecraft/textures/block/stone.png.mcmeta"), "{\"animation\":{}}");
			Files.write(dir.resolve("PackB/assets/minecraft/textures/block/kaputt.png"), new byte[] {1, 2, 3});
			Files.writeString(dir.resolve("PackB/assets/minecraft/lang/de_de.json"), "{ kaputt");
		} catch (java.io.IOException e) {
			throw new IllegalStateException(e);
		}
		cfg(ctx, q -> { q.mixOrder.clear(); q.mixPrefs.clear(); q.mixFiles.clear(); q.mixProfiles.clear(); q.mixName = ""; });
		menu(ctx);
		page(ctx, "MIXER");
		click(ctx, "mxtab_0");
		click(ctx, "mxadd_PackA");
		click(ctx, "mxadd_PackB");
		ctx.waitFor(mc -> ResourcepackMixer.analysis() != null && ResourcepackMixer.analysis().problems != null, 400);
		int bad = ctx.computeOnClient(mc -> ResourcepackMixer.analysis().problems.size());
		check(bad == 2, "two damaged files are found: " + ctx.computeOnClient(mc -> ResourcepackMixer.analysis().problems.toString()));
		check(ctx.computeOnClient(mc -> ResourcepackMixer.analysis().formats.stream().allMatch(f -> f.fits() == 1)), "pack format fits: " + PackCheck.game());
		ctx.takeScreenshot("v22_mixer_packs");
		click(ctx, "mxtab_1");
		ctx.waitTicks(10);
		click(ctx, "mt_block/dirt");
		ctx.waitTicks(12);
		ctx.takeScreenshot("v22_mixer_textures");
		click(ctx, "ms_PackB");
		check("PackB".equals(ctx.computeOnClient(mc -> VoidConfig.get().mixFiles.get("assets/minecraft/textures/block/dirt.png"))), "single texture chosen by click");
		// own picture for the stone
		Path png = dir.resolve("PackA/assets/minecraft/textures/block/dirt.png");
		check(ctx.computeOnClient(mc -> ResourcepackMixer.importTexture("assets/minecraft/textures/block/stone.png", png)) == null, "own texture imported");
		check(ctx.computeOnClient(mc -> ResourcepackMixer.importTexture("assets/minecraft/textures/../../x.png", png)) != null && ctx.computeOnClient(mc -> ResourcepackMixer.importTexture("assets/minecraft/textures/block/x.png", dir.resolve("PackA/pack.mcmeta"))) != null,
			"wrong files and names are refused");
		ctx.runOnClient(mc -> ResourcepackMixer.analyzeAsync());
		ctx.waitTicks(20);
		click(ctx, "mxtab_2");
		ctx.waitTicks(20);
		ctx.takeScreenshot("v22_mixer_check");
		ctx.runOnClient(mc -> { ResourcepackMixer.saveProfile("Auswahl"); VoidConfig.get().mixFiles.clear(); VoidConfig.get().mixOrder.clear(); ResourcepackMixer.loadProfile("Auswahl"); });
		check(ctx.computeOnClient(mc -> VoidConfig.get().mixOrder.size() == 2 && VoidConfig.get().mixFiles.size() == 2), "saved selection comes back");
		ctx.runOnClient(mc -> ResourcepackMixer.buildAsync("Neu"));
		ctx.waitFor(mc -> !ResourcepackMixer.busy(), 400);
		Path out = dir.resolve("VoidMix_Neu.zip");
		try (var zip = new java.util.zip.ZipFile(out.toFile())) {
			byte[] dirt = zip.getInputStream(zip.getEntry("assets/minecraft/textures/block/dirt.png")).readAllBytes();
			byte[] stone = zip.getInputStream(zip.getEntry("assets/minecraft/textures/block/stone.png")).readAllBytes();
			check(java.util.Arrays.equals(dirt, Files.readAllBytes(dir.resolve("PackB/assets/minecraft/textures/block/dirt.png"))), "chosen texture is in the new pack");
			check(java.util.Arrays.equals(stone, Files.readAllBytes(png)), "own texture is in the new pack");
			check(zip.getEntry("assets/minecraft/textures/block/stone.png.mcmeta") == null, "no animation of another pack on this picture");
		} catch (java.io.IOException e) {
			check(false, "mixed pack could not be read: " + e);
		}
		check(ctx.computeOnClient(ResourcepackMixer::activate), "new pack is switched on");
		ctx.waitFor(mc -> mc.getOverlay() == null, 2400);
		ctx.waitTicks(10);
		check(ctx.computeOnClient(mc -> mc.getResourcePackRepository().getSelectedIds().contains("file/VoidMix_Neu.zip")), "the game uses the new pack");
		check(ctx.computeOnClient(mc -> Fonts.width("Test", "own_meine_schrift")) != ctx.computeOnClient(mc -> Fonts.width("Test", "")), "own font survives a reload of the resources");
		ctx.runOnClient(mc -> {
			mc.getResourcePackRepository().removePack("file/VoidMix_Neu.zip");
			mc.options.updateResourcePacks(mc.getResourcePackRepository());
			ResourcepackMixer.removeOwn("assets/minecraft/textures/block/stone.png");
		});
		ctx.waitFor(mc -> mc.getOverlay() == null, 2400);
		ctx.setScreen(() -> null);
	}
}
