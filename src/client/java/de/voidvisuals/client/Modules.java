package de.voidvisuals.client;

import static de.voidvisuals.client.Setting.choice;
import static de.voidvisuals.client.Setting.color;
import static de.voidvisuals.client.Setting.percent;
import static de.voidvisuals.client.Setting.slider;
import static de.voidvisuals.client.Setting.text;
import static de.voidvisuals.client.Setting.toggle;

import de.voidvisuals.client.Module.Category;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Registry of all modules and their options. Every module listed here really does something. */
public final class Modules {
	public static final List<Module> ALL = new ArrayList<>();
	/** Option groups that are not modules: menu background, menu animations, colors, performance. */
	public static final Map<String, Module> GROUPS = new HashMap<>();
	public static final Map<String, Setting> SETTINGS = new HashMap<>();
	private static final Map<String, Module> BY_ID = new HashMap<>();

	public static final String[] SHAPES = {"Sparkle", "Star", "Orb", "Heart", "Diamond", "Bolt", "Petal", "Snow", "Moon", "Circle"};
	public static final String[] SHAPE_FILES = {"sparkle", "star", "orb", "heart", "diamond", "bolt", "petal", "snow", "moon", "circle"};
	public static final String[] VFX_GROUPS = {"Particles", "Aura", "Lightning", "Energy", "Trails", "Environment", "Sky", "Glow", "Custom"};

	static {
		Category p = Category.PVP;
		add("combo", "Combo Counter", p, Items.HONEYCOMB, "Counts your hits in a row. Getting hit or a pause ends the combo.", false, own());
		add("reach", "Reach Display", p, Items.BOW, "Shows the distance of your last hit.", false, own());
		add("target_hud", "Target HUD", p, Items.TARGET, "Shows name, health and distance of your target.", true,
			slider("time", "Stays visible", 1, 10, 1, 4, "s"), toggle("look", "Also when only looking at it", true));
		add("damage_ind", "Damage Indicator", p, Items.IRON_AXE, "Shows lost health as a floating number.", true,
			color("color", "Color", 0xE879F9), percent("size", "Size", 0.5, 2.5, 1), toggle("mine", "Only targets you hit", true));
		add("low_health", "Low Health Warning", p, Items.REDSTONE, "Pulses a glow around the screen when your health is low.", true,
			slider("hearts", "Below hearts", 1, 9, 0.5, 3, ""), color("color", "Color", 0xE0207B), percent("power", "Strength", 0.2, 1.5, 1));
		add("totem_pops", "Totem Pop Counter", p, Items.GOLD_NUGGET, "Counts used totems of you and your target.", false, own());
		add("pop_rings", "Totem Pop Rings", p, Items.TOTEM_OF_UNDYING, "Rings of light when a totem is used near you.", true,
			vfx(0, 0, 0xFFE066, 0xA855F7, 1, 1, 1, 0.8, 1)).vfx("Energy");
		add("vfx_hit", "Hit Effects", p, Items.TRIDENT, "Particles burst out of an enemy when you hit it.", true,
			vfx(0, 0, 0xA855F7, 0xE879F9, 1, 1, 1, 0.6, 1)).vfx("Particles");
		add("vfx_projectile", "Projectile Trail", p, Items.SPECTRAL_ARROW, "A trail behind your arrows, pearls and other projectiles.", true,
			vfx(2, 2, 0xC4A1FF, 0x7C3AED, 1, 1, 0.8, 0.7, 0.9)).vfx("Trails");
		add("kill_fx", "Kill Effects", p, Items.WITHER_SKELETON_SKULL, "An effect where your target dies.", true,
			join(new Setting[] {choice("type", "Effect", 0, "Lightning", "Burst", "Rings", "Rising souls")}, vfx(1, 2, 0xA855F7, 0xE879F9, 1, 1, 1, 0.8, 1))).vfx("Lightning");
		add("kill_text", "Kill Hologram", p, Items.ARMOR_STAND, "A floating text where your target dies.", false,
			text("text", "Text", "VOIDED"), color("color", "Color", 0xC4A1FF), percent("size", "Size", 0.5, 3, 1.4));
		add("mace_fx", "Mace Effects", p, Items.MACE, "Shock wave when you hit with a mace while falling.", true,
			vfx(4, 2, 0x8B35FF, 0xE879F9, 1.2, 1.2, 1.1, 0.8, 1)).vfx("Energy");
		add("hit_color", "Hit Color", p, Items.RED_DYE, "Changes the red color of hurt mobs and players.", false,
			color("color", "Color", 0x8B35FF), percent("power", "Strength", 0.1, 1, 0.45)).vfx("Glow");
		add("hitboxes", "Hitboxes", p, Items.LIME_STAINED_GLASS, "Shows the normal hitboxes (like F3+B) in your color.", false,
			color("color", "Color", 0xA855F7), choice("who", "Show for", 0, "Everything", "Players", "Mobs", "Items"), slider("width", "Line width", 1, 6, 0.5, 2, ""),
			slider("range", "Range", 8, 64, 4, 24, "m"));
		add("hand_anim", "Hand & Items", p, Items.IRON_SWORD, "Position, size, floating and swing speed of the item in your hand.", false,
			slider("x", "Sideways", -1, 1, 0.05, 0, ""), slider("y", "Height", -1, 1, 0.05, 0, ""), slider("z", "Distance", -1, 1, 0.05, 0, ""),
			slider("scale", "Item size", 0.3, 2, 0.05, 1, "x"), percent("float", "Floating", 0, 2, 0.5), slider("swing", "Swing speed (picture only)", 0.3, 2, 0.1, 1, "x"),
			toggle("nodip", "No dip when switching items", false));

		Category h = Category.HUD;
		add("fps", "FPS HUD", h, Items.CLOCK, "Shows your frames per second.", true, own());
		add("cps", "CPS Counter", h, Items.LEVER, "Shows your real left and right clicks per second.", true, own());
		add("ping", "Ping Display", h, Items.ENDER_CHEST, "Shows your latency to the server.", false, own());
		add("server", "Server Address", h, Items.REDSTONE_TORCH, "Shows the server address.", false, own());
		add("coords", "Coords HUD", h, Items.MAP, "Shows your X, Y and Z position.", false, own());
		add("compass", "Direction Compass", h, Items.COMPASS, "Shows the direction you are facing.", false, own());
		add("clock", "Clock", h, Items.DAYLIGHT_DETECTOR, "Shows the real time or the game time.", false,
			choice("mode", "Time", 0, "Real time", "Game time", "Both"), own()[0]);
		add("memory", "Memory Usage", h, Items.CHISELED_BOOKSHELF, "Shows used and maximum game memory.", false, own());
		add("widget", "Custom Text", h, Items.OAK_SIGN, "Your own text. Use {fps} {ping} {time} {name} {server} {x} {y} {z}.", false,
			text("text", "Text", "Void Visuals - {fps} FPS"), color("color", "Color", 0xD8B4FE));
		add("armor_hud", "Armor HUD", h, Items.DIAMOND_CHESTPLATE, "Shows your armor and its durability.", true,
			choice("show", "Durability", 0, "Percent", "Points", "Off"), toggle("hands", "Also held items", false));
		add("totem_counter", "Totem Counter", h, Items.TOTEM_OF_UNDYING, "Shows how many totems you carry.", true);
		add("potions", "Potion Status", h, Items.POTION, "Shows active effects with their remaining time.", true);
		add("shield", "Shield Status", h, Items.SHIELD, "Shows if your shield is ready, blocking or disabled.", false);
		add("inv_counter", "Item Counter", h, Items.CHEST, "Counts the held item in your whole inventory, and arrows for bows.", false);
		add("keystrokes", "Keystrokes", h, Items.STONE_BUTTON, "Shows movement keys and mouse buttons while you press them.", false);
		add("minimap", "Minimap", h, Items.FILLED_MAP, "Small map of the surface around you. Shows no players or mobs.", false,
			slider("size", "Size", 48, 112, 8, 72, ""), slider("zoom", "Blocks per side", 32, 128, 16, 64, ""), toggle("round", "Round frame", false));
		add("hotbar", "Hotbar Style", h, Items.GILDED_BLACKSTONE, "Glowing frame around the hotbar and the selected slot.", true,
			percent("glow", "Glow", 0, 1.5, 0.8), toggle("frame", "Frame", true));
		add("scoreboard", "Scoreboard Style", h, Items.BIRCH_SIGN, "Size and position of the scoreboard on the right, or hide it.", false,
			toggle("hide", "Hide it", false), percent("size", "Size", 0.4, 1.5, 0.85), slider("y", "Up / down", -100, 100, 5, 0, ""));
		add("custom_crosshair", "Crosshair", h, Items.ARROW, "Replaces the crosshair with your own design. It does not change aiming.", false,
			choice("style", "Shape", 0, "Cross", "Plus", "Dot", "Circle", "Square"), slider("size", "Size", 1, 24, 1, 6, ""), slider("thick", "Thickness", 1, 6, 1, 1, ""),
			slider("gap", "Gap", 0, 16, 1, 2, ""), percent("alpha", "Opacity", 0.1, 1, 1), color("color", "Color", 0xD8B4FE), toggle("outline", "Dark outline", true),
			toggle("dynamic", "Grows while moving or jumping", false), toggle("cooldown", "Show attack cooldown", true));
		add("streamer", "Streamer Mode", h, Items.CARVED_PUMPKIN, "Hides coordinates, server address and waypoints of this mod.", false);
		add("hud_panels", "HUD Panels", h, Items.GLASS_PANE, "Glass panels behind the HUD.", true,
			percent("alpha", "Opacity", 0.1, 1, 0.65), toggle("glow", "Glow", true));

		Category w = Category.WORLD;
		add("world_time", "Time Control", w, Items.CLOCK, "Locks the time of day on your screen only.", false,
			choice("preset", "Time of day", 1, "Morning", "Noon", "Sunset", "Night", "Midnight", "Slider"), slider("time", "Slider", 0, 23900, 100, 6000, ""));
		add("clear_weather", "Clear Weather", w, Items.SNOWBALL, "Hides rain and thunder on your screen.", false);
		add("fullbright", "Fullbright", w, Items.CANDLE, "Makes dark places bright.", false, percent("power", "Brightness", 0.1, 1, 1));
		add("no_fog", "No Fog", w, Items.WHITE_STAINED_GLASS, "Removes fog in the air. Water, lava and blindness stay.", false);
		add("color_filter", "Color Filter", w, Items.PRISMARINE_CRYSTALS, "Changes the colors of the whole picture.", false,
			choice("type", "Filter", 0, "Vivid", "Extra vivid", "Soft", "Black & white", "Void purple", "Warm", "Cold"));
		add("sky_fx", "Sky Effects", w, Items.FIREWORK_STAR, "Shooting stars high above you.", false,
			vfx(0, 2, 0xFFFFFF, 0xA855F7, 1, 1, 1.4, 1, 1)).vfx("Sky");
		add("world_dust", "Void Dust", w, Items.GLOWSTONE_DUST, "Floating lights in the air around you.", false,
			vfx(2, 2, 0xD8B4FE, 0x7C3AED, 1, 0.6, 0.7, 0.7, 0.8)).vfx("Environment");
		add("vfx_trail", "Walk Trail", w, Items.LEATHER_BOOTS, "Particles behind your feet while you walk.", false,
			vfx(2, 0, 0xA855F7, 0xE879F9, 1, 1, 0.8, 0.7, 0.9)).vfx("Trails");
		add("vfx_aura", "Void Aura", w, Items.ENDER_EYE, "Lights circle around you. Best seen in third person (F5).", false,
			join(new Setting[] {choice("type", "Aura", 0, "Orbit", "Spiral", "Halo", "Flames", "Wings")}, vfx(2, 2, 0xA855F7, 0xE879F9, 1, 1, 0.9, 0.9, 1))).vfx("Aura");
		add("jump_rings", "Jump Rings", w, Items.HEART_OF_THE_SEA, "A ring of light at your feet when you jump.", true,
			vfx(2, 0, 0xA855F7, 0xE879F9, 1, 1, 0.8, 0.7, 0.9)).vfx("Energy");
		add("break_fx", "Block Break Effects", w, Items.DIAMOND_PICKAXE, "Extra particles when you break a block.", true,
			vfx(4, 0, 0xA855F7, 0xE879F9, 1, 1, 0.8, 0.5, 1)).vfx("Particles");
		add("vfx_custom", "Custom Effect", w, Items.NETHER_STAR, "Build your own effect: choose when it starts and what it looks like.", false,
			join(new Setting[] {choice("trigger", "Starts when", 0, "Sneaking", "Sprinting", "Jumping", "Hitting", "Every second"), choice("pattern", "Pattern", 0, "Fountain", "Ring", "Spiral", "Heart", "Star", "Sphere")},
				vfx(0, 3, 0xA855F7, 0xE879F9, 1, 1, 1, 0.8, 1))).vfx("Custom");
		add("tnt_timer", "TNT Timer", w, Items.TNT, "Shows the seconds until TNT explodes.", true, percent("size", "Size", 0.5, 2.5, 1));
		add("block_outline", "Block Outline", w, Items.CYAN_STAINED_GLASS, "Colors the outline of the block you look at.", true,
			color("color", "Color", 0xA855F7), slider("width", "Line width", 1, 8, 0.5, 3, ""), toggle("rainbow", "Rainbow", false), percent("fill", "Fill", 0, 0.6, 0)).vfx("Glow");
		add("waypoints", "Waypoints", w, Items.LODESTONE, "Marks places in the world. Add them below.", true,
			toggle("beam", "Light beam", true), percent("size", "Text size", 0.5, 2, 1));

		Category i = Category.ITEMS;
		add("floor_items", "Floor Items", i, Items.DIAMOND, "Makes dropped items bigger or smaller.", true, slider("scale", "Drop size", 0.25, 3, 0.05, 1, "x"));
		add("drop_effects", "Drop Particles", i, Items.AMETHYST_SHARD, "Particles around items on the ground.", true,
			join(vfx(0, 0, 0xA855F7, 0xE879F9, 0.6, 1, 0.8, 0.6, 1), slider("range", "Range", 8, 48, 4, 24, "m"))).vfx("Particles");
		add("item_labels", "Item Labels", i, Items.NAME_TAG, "Shows name and amount above dropped items.", false,
			slider("range", "Range", 4, 32, 2, 12, "m"), percent("size", "Size", 0.5, 2, 1));
		add("item_highlight", "Item Highlighter", i, Items.EMERALD, "Colored box around rare items on the ground.", false,
			choice("min", "From rarity", 1, "All items", "Uncommon", "Rare", "Epic"), slider("range", "Range", 8, 48, 4, 24, "m")).vfx("Glow");
		add("shulker", "Shulker Tooltip", i, Items.SHULKER_BOX, "Shows the content of a shulker box as a grid.", true);
		add("item_guard", "Item Guard", i, Items.TRIPWIRE_HOOK, "Protects chosen items from being dropped by accident.", false);
		add("hide_armor", "Hide Armor", i, Items.LEATHER_CHESTPLATE, "Hides armor on your screen. It still protects.", false,
			choice("who", "Hide for", 0, "Only me", "All players", "Everyone"));

		Category t = Category.TOOLS;
		add("custom_bg", "Menu Theme", t, Items.PAINTING, "Uses your background in every menu of the game.", true);
		add("cursor_trail", "Cursor Trail", t, Items.BLAZE_POWDER, "A trail behind the mouse in this menu.", true);
		add("confirm_quit", "Confirm Disconnect", t, Items.IRON_DOOR, "Asks before you leave a world or server.", false);
		add("auto_reconnect", "Auto Reconnect", t, Items.ENDER_PEARL, "Joins the last server again after a lost connection.", false,
			slider("delay", "Wait", 3, 60, 1, 10, "s"), slider("tries", "Attempts", 1, 10, 1, 3, ""));
		add("freelook", "Freelook", t, Items.SPYGLASS, "Hold the key to look around without turning. Some servers forbid this.", false,
			toggle("third", "Third person while holding", true));
		add("calculator", "Calculator", t, Items.CRAFTER, "Type a calculation, for example 27*64+12.", false).link("module");
		add("fight_presets", "Presets", t, Items.DECORATED_POT, "Save and load all settings as a profile.", false).link("PROFILES");
		add("pack_mixer", "Pack Mixer", t, Items.BOOKSHELF, "Mixes several resource packs into one new pack.", false).link("MIXER");
		add("hud_editor", "Move HUD", t, Items.ITEM_FRAME, "Drag every HUD element where you want it.", false).link("HUD_EDITOR");
		add("fps_profile", "FPS Profile", t, Items.SUGAR, "Low, balanced or ultra effects.", false).link("SETTINGS");
		add("reload", "Resource Reload", t, Items.RECOVERY_COMPASS, "Loads all resource packs again (like F3+T).", false).link("reload");

		group("theme", choice("mode", "Accent color", 0, "Theme", "Own color", "Two colors", "Rainbow"), color("c1", "Color 1", 0x8B35FF), color("c2", "Color 2", 0xE879F9),
			percent("size", "Window size", 0.6, 1, 1), percent("glass", "Panel opacity", 0.3, 1, 0.78), toggle("blur", "Blur behind the menu", true));
		group("backdrop", choice("bg", "Colors", 0, "Theme", "Own gradient"), color("top", "Top", 0x0A0612), color("bottom", "Bottom", 0x301052),
			choice("nebula", "Nebula", 2, "Off", "Soft", "Two-tone", "Galaxy"), percent("power", "Nebula strength", 0.1, 1.5, 0.8), percent("glow", "Glow", 0, 1.5, 0.8),
			slider("speed", "Speed", 0, 3, 0.1, 1, "x"), percent("density", "Density", 0.1, 2, 1), percent("bright", "Brightness", 0.4, 1.4, 1),
			toggle("stars", "Stars", true), toggle("particles", "Floating particles", true), toggle("dust", "Dust", true), toggle("orbs", "Lilac lights", true),
			toggle("sparkles", "Sparkles", true), toggle("beams", "Light beams", true), toggle("waves", "Energy waves", true), toggle("shooting", "Shooting stars", true));
		group("anim", choice("open", "Menu opens with", 0, "Fade + scale", "Slide", "Bounce", "Fade", "Off"),
			sp("open_speed", "Menu opening"), sp("page", "Page change"), sp("hover", "Hover"), sp("toggle", "Switches"), sp("ripple", "Click ripple"), sp("sweep", "Light sweep"),
			sp("pulse", "Glow pulse"), sp("flow", "Color flow"), sp("floating", "Floating"), sp("burst", "Particle burst"));
		group("cosmetics", toggle("on", "Cosmetics on", true), toggle("hide_own", "Hide own cosmetics", false), choice("others", "On other players", 0, "Off", "My look on everyone", "Chosen players"),
			toggle("other_capes", "Show capes of others", true), toggle("show_capes", "Show capes", true), toggle("show_hats", "Show hats", true), toggle("show_wings", "Show wings", true), toggle("show_back", "Show back accessories", true),
			toggle("show_pets", "Show pets", true), toggle("show_face", "Show glasses, masks and bandanas", true), toggle("show_trails", "Show trails", true), toggle("show_auras", "Show auras", true),
			choice("particles", "Particle quality", 2, "Low", "Medium", "High", "Ultra"), choice("animation", "Animation quality", 2, "Low", "Medium", "High", "Ultra"), slider("range", "Visible up to", 8, 128, 4, 48, "blocks"),
			toggle("fast", "Performance mode", false), toggle("auto", "Lower quality automatically at low FPS", true), toggle("elytra", "Hide cape and wings with an elytra", true), toggle("armor", "Make room for armor", true));
		group("perf", choice("mode", "Quality", 1, "Low", "Balanced", "Ultra"), toggle("auto", "Lower effects automatically at low FPS", true));
	}

	private Modules() {
	}

	private static Setting sp(String key, String label) {
		return slider(key, label, 0, 3, 0.1, 1, "x");
	}

	private static Setting[] own() {
		return new Setting[] {toggle("own", "Own position in the HUD editor", false)};
	}

	private static Setting[] join(Setting[] a, Setting... b) {
		Setting[] r = java.util.Arrays.copyOf(a, a.length + b.length);
		System.arraycopy(b, 0, r, a.length, b.length);
		return r;
	}

	/** The same set of options for every particle effect. */
	private static Setting[] vfx(int shape, int mode, int c1, int c2, double amount, double speed, double size, double glow, double opacity) {
		return new Setting[] {
			choice("shape", "Shape", shape, SHAPES), choice("mode", "Colors", mode, "Theme", "One color", "Two colors", "Rainbow"),
			color("c1", "Color 1", c1), color("c2", "Color 2", c2), percent("amount", "Amount", 0.1, 3, amount), percent("speed", "Speed", 0.2, 3, speed),
			percent("size", "Particle size", 0.3, 3, size), percent("glow", "Glow", 0, 1.5, glow), percent("opacity", "Opacity", 0.1, 1, opacity),
			choice("quality", "Render quality", 1, "Low", "Normal", "High")};
	}

	private static Module add(String id, String name, Category cat, Item icon, String desc, boolean on, Setting... settings) {
		Module m = new Module(id, name, cat, icon, desc, on, settings);
		ALL.add(m);
		index(m);
		return m;
	}

	private static void group(String id, Setting... settings) {
		Module m = new Module(id, id, Category.HIDDEN, Items.STONE, "", true, settings);
		GROUPS.put(id, m);
		index(m);
	}

	private static void index(Module m) {
		BY_ID.put(m.id, m);
		for (Setting s : m.settings) {
			SETTINGS.put(s.id, s);
		}
	}

	public static Module get(String id) {
		return BY_ID.get(id);
	}

	public static boolean defaultOn(String id) {
		Module m = BY_ID.get(id);
		return m != null && m.defaultOn;
	}

	public static int activeCount() {
		int n = 0;
		for (Module m : ALL) {
			if (!m.isLink() && m.on()) {
				n++;
			}
		}
		return n;
	}

	public static int count(Category c) {
		int n = 0;
		for (Module m : ALL) {
			if (c == null || m.category == c) {
				n++;
			}
		}
		return n;
	}
}
