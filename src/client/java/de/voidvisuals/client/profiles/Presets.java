package de.voidvisuals.client.profiles;

import de.voidvisuals.client.PerfStats;
import de.voidvisuals.client.VoidConfig;
import java.util.List;
import java.util.function.Consumer;

/** Ready-made presets, one for every category. They are starting points and can be saved under an own name. */
public final class Presets {
	public record BuiltIn(String name, int category, String icon, String text, Consumer<VoidConfig> change) {
	}

	/** A HUD without other settings. */
	public record HudLook(String name, String text, Consumer<VoidConfig.HudPreset> change) {
	}

	private static final String[] HUD = {"fps", "cps", "ping", "biome", "network", "playtime", "server_info", "server", "coords", "compass", "clock", "memory", "widget", "armor_hud", "durability", "badge_hud",
		"totem_counter", "potions", "shield", "inv_counter", "keystrokes", "minimap", "hotbar", "combo", "reach", "totem_pops", "target_hud"};
	private static final String[] EFFECTS = {"vfx_hit", "hit_rings", "vfx_projectile", "kill_fx", "kill_text", "mace_fx", "pop_rings", "sky_fx", "world_dust", "vfx_trail", "vfx_aura", "aura_purple", "aura_energy", "aura_lightning",
		"aura_shadow", "aura_rainbow", "float_particles", "energy_rings", "anim_circles", "lightning_trail", "line_trail", "portal_fx", "jump_rings", "break_fx", "vfx_custom", "drop_effects", "cursor_trail"};

	public static final List<BuiltIn> ALL = List.of(
		new BuiltIn("PvP", 0, "sword", "Everything about fights: target, combo, reach, keys and clear hits.", c -> {
			only(c, HUD, "fps", "cps", "ping", "armor_hud", "totem_counter", "potions", "keystrokes", "hotbar", "combo", "reach", "target_hud", "inv_counter");
			only(c, EFFECTS, "vfx_hit", "hit_rings", "kill_fx", "pop_rings", "vfx_projectile", "mace_fx");
			on(c, "custom_crosshair", "damage_ind", "low_health", "hit_color");
			VoidConfig.put("keystrokes.cps", 1);
			VoidConfig.put("keystrokes.anim", 1);
		}),
		new BuiltIn("Performance", 1, "gauge", "As many frames as possible: hardly any effects, small limits.", c -> {
			only(c, HUD, "fps", "ping");
			only(c, EFFECTS);
			PerfStats.profile(0);
			VoidConfig.put("hud_panels.glow", 0);
			VoidConfig.put("lines.glow", 0);
			VoidConfig.put("anim.sweep", 0);
			VoidConfig.put("anim.burst", 0);
		}),
		new BuiltIn("Minimal", 2, "layout", "Only frame rate, armor and potions, without panels and light.", c -> {
			only(c, HUD, "fps", "armor_hud", "potions");
			only(c, EFFECTS);
			off(c, "hud_panels", "low_health", "damage_ind");
			VoidConfig.put("lines.glow", 0);
			VoidConfig.put("block_outline.width", 2);
		}),
		new BuiltIn("Cinematic", 3, "film", "For pictures and videos: no HUD, soft light, trails and sky.", c -> {
			only(c, HUD);
			only(c, EFFECTS, "sky_fx", "world_dust", "float_particles", "line_trail", "portal_fx", "jump_rings", "aura_purple", "kill_fx", "vfx_hit");
			off(c, "hud_panels", "hitboxes", "tnt_timer", "target_hud", "damage_ind", "block_outline", "totem_counter", "scoreboard");
			on(c, "scoreboard", "world_time", "clear_weather");
			VoidConfig.put("scoreboard.hide", 1);
			VoidConfig.put("world_time.preset", 2);
			VoidConfig.put("lines.anim", 2);
			VoidConfig.put("line_trail.length", 3);
			VoidConfig.put("perf.mode", 2);
		}),
		new BuiltIn("Purple", 4, "sparkles", "The full Void look with violet auras, circles and light.", c -> {
			c.theme = "neon_violet";
			on(c, "aura_purple", "anim_circles", "energy_rings", "vfx_trail", "world_dust", "keystrokes", "badge_hud", "hit_color", "custom_crosshair", "block_outline");
			VoidConfig.put("lines.glow", 1);
			VoidConfig.put("lines.anim", 2);
		}),
		new BuiltIn("Competitive", 5, "badge", "Clear picture for tournaments. Nothing that servers usually forbid.", c -> {
			only(c, HUD, "fps", "cps", "ping", "armor_hud", "totem_counter", "potions", "keystrokes", "network");
			only(c, EFFECTS, "kill_fx");
			off(c, "freelook", "fullbright", "minimap", "hitboxes", "target_hud", "damage_ind", "no_fog", "waypoints", "item_highlight", "item_labels", "clear_weather", "world_time");
			on(c, "custom_crosshair");
			VoidConfig.put("hud_panels.glow", 0);
		}));

	public static final List<HudLook> HUDS = List.of(
		new HudLook("Standard", "The places the elements have from the start.", h -> { }),
		new HudLook("Compact", "Small elements close to the edges.", h -> {
			for (String id : new String[] {"info", "armor", "totem", "potions", "keys", "target", "counter", "shield", "widget", "tool", "serverinfo", "badge"}) {
				h.places.put(id, new float[] {0, 0, 0.75f});
			}
		}),
		new HudLook("Big", "Everything larger, good for videos.", h -> {
			for (String id : new String[] {"info", "armor", "totem", "potions", "keys", "target", "counter", "tool", "serverinfo", "badge"}) {
				h.places.put(id, new float[] {0, 0, 1.35f});
			}
		}),
		new HudLook("Clean text", "No panels, only text with a shadow.", h -> {
			for (String id : new String[] {"info", "armor", "totem", "potions", "target", "counter", "shield", "widget", "tool", "serverinfo", "badge"}) {
				style(h, id).panel = 2;
			}
		}),
		new HudLook("Neon", "Futuristic letters with glow.", h -> {
			for (String id : new String[] {"info", "armor", "totem", "potions", "keys", "target", "counter", "shield", "widget", "tool", "serverinfo", "badge"}) {
				var s = style(h, id);
				s.font = "orbitron";
				s.glow = 0.8f;
				s.accent = 0xE879F9;
				s.text = 0xF5E9FF;
			}
		}));

	private Presets() {
	}

	private static de.voidvisuals.client.hud.HudStyle style(VoidConfig.HudPreset h, String id) {
		return h.styles.computeIfAbsent(id, k -> new de.voidvisuals.client.hud.HudStyle());
	}

	private static void on(VoidConfig c, String... ids) {
		for (String id : ids) {
			c.set(id, true);
		}
	}

	private static void off(VoidConfig c, String... ids) {
		for (String id : ids) {
			c.set(id, false);
		}
	}

	/** Switches everything of a group off except the named modules. */
	private static void only(VoidConfig c, String[] all, String... keep) {
		off(c, all);
		on(c, keep);
	}

	/** Starts from the defaults and applies a ready-made preset. Personal things and the HUD places stay. */
	public static void apply(BuiltIn b) {
		VoidConfig old = VoidConfig.get();
		ProfileManager.flush();
		VoidConfig fresh = new VoidConfig();
		fresh.hud = old.hud;
		fresh.hudStyles = old.hudStyles;
		fresh.theme = old.theme;
		ProfileManager.use(fresh, "");
		b.change.accept(VoidConfig.get());
		VoidConfig.save();
	}

	// ----- HUDs ------------------------------------------------------------------------------------

	private static boolean hudModule(String id) {
		for (String h : HUD) {
			if (h.equals(id)) {
				return true;
			}
		}
		return id.equals("hud_panels");
	}

	/** Saves places, looks and switches of the HUD under a name. */
	public static void saveHud(String name) {
		VoidConfig c = VoidConfig.get();
		VoidConfig.HudPreset h = new VoidConfig.HudPreset();
		c.hud.forEach((k, v) -> h.places.put(k, v.clone()));
		c.hudStyles.forEach((k, v) -> h.styles.put(k, v.copy()));
		for (String id : HUD) {
			h.modules.put(id, c.isOn(id));
		}
		h.modules.put("hud_panels", c.isOn("hud_panels"));
		c.hudPresets.put(name, h);
		VoidConfig.save();
	}

	public static void loadHud(VoidConfig.HudPreset h) {
		VoidConfig c = VoidConfig.get();
		c.hud.clear();
		h.places.forEach((k, v) -> c.hud.put(k, v.clone()));
		c.hudStyles.clear();
		h.styles.forEach((k, v) -> c.hudStyles.put(k, v.copy()));
		h.modules.forEach((k, v) -> {
			if (v != null && hudModule(k)) {
				c.set(k, v);
			}
		});
		VoidConfig.save();
	}

	public static void loadHud(HudLook look) {
		VoidConfig.HudPreset h = new VoidConfig.HudPreset();
		look.change.accept(h);
		loadHud(h);
	}
}
