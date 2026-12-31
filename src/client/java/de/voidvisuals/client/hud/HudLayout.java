package de.voidvisuals.client.hud;

import de.voidvisuals.client.VoidConfig;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Position and size of every HUD element. An element has an anchor on the screen (0 = left/top,
 * 1 = right/bottom), so it stays in its corner when the window changes. The editor and the renderer
 * use the same maths.
 */
public final class HudLayout {
	/** Elements drawn in the last frame: id -> {width, height}. */
	private static final Map<String, float[]> SHOWN = new LinkedHashMap<>();
	private static final Map<String, float[]> COLLECT = new LinkedHashMap<>();

	private HudLayout() {
	}

	static void startFrame() {
		COLLECT.clear();
	}

	static void endFrame() {
		SHOWN.clear();
		SHOWN.putAll(COLLECT);
	}

	public static Iterable<String> shown() {
		return SHOWN.keySet();
	}

	public static boolean isShown(String id) {
		return SHOWN.containsKey(id);
	}

	/** {anchorX, anchorY, offsetX, offsetY}. */
	private static float[] home(String id) {
		VoidConfig cfg = VoidConfig.get();
		return switch (id) {
			case "info" -> new float[] {0, 0, 4, 4};
			case "minimap" -> new float[] {1, 0, -6, 6};
			case "potions" -> new float[] {1, 0, cfg.isOn("minimap") ? -VoidConfig.f("minimap.size") - 14 : -4, 4};
			case "armor" -> new float[] {1, 0.5f, -4, -8};
			case "totem" -> new float[] {1, 0.5f, -4, 52};
			case "keys" -> new float[] {0, 0.5f, 6, 8};
			case "target" -> new float[] {0.5f, 0.5f, 0, 44};
			case "counter" -> new float[] {0.5f, 1, 112, -4};
			case "shield" -> new float[] {0.5f, 1, -164, -4};
			case "widget" -> new float[] {0.5f, 0, 0, 3};
			default -> new float[] {0, 0, 4, 118 + 14 * Math.floorMod(id.hashCode(), 5)};
		};
	}

	/** Screen rectangle {x, y, w, h} including scale. */
	public static float[] bounds(String id, int sw, int sh) {
		float[] size = SHOWN.getOrDefault(id, new float[] {40, 14});
		return rect(id, size[0], size[1], sw, sh);
	}

	private static float[] rect(String id, float w, float h, int sw, int sh) {
		float[] pos = VoidConfig.get().hudPos(id);
		float[] a = home(id);
		float s = pos[2];
		float x = a[0] * (sw - w * s) + a[2] + pos[0];
		float y = a[1] * (sh - h * s) + a[3] + pos[1];
		return new float[] {Math.max(0, Math.min(sw - w * s, x)), Math.max(0, Math.min(sh - h * s, y)), w * s, h * s};
	}

	/** Starts drawing an element of this size. Everything until end() is drawn relative to its corner. */
	static void begin(GuiGraphics g, String id, float w, float h) {
		COLLECT.put(id, new float[] {w, h});
		float[] r = rect(id, w, h, g.guiWidth(), g.guiHeight());
		float s = VoidConfig.get().hudPos(id)[2];
		g.pose().pushMatrix();
		g.pose().translate(r[0], r[1]);
		g.pose().scale(s, s);
	}

	static void end(GuiGraphics g) {
		g.pose().popMatrix();
	}

	/** Moves the element so that its corner is at x/y, inside the screen. */
	public static void place(String id, float x, float y, int sw, int sh) {
		float[] size = SHOWN.getOrDefault(id, new float[] {40, 14});
		float[] pos = VoidConfig.get().hudPos(id);
		float[] a = home(id);
		float w = size[0] * pos[2];
		float h = size[1] * pos[2];
		x = Math.max(0, Math.min(sw - w, x));
		y = Math.max(0, Math.min(sh - h, y));
		pos[0] = x - a[0] * (sw - w) - a[2];
		pos[1] = y - a[1] * (sh - h) - a[3];
	}

	public static void setScale(String id, float scale) {
		VoidConfig.get().hudPos(id)[2] = Math.max(0.5f, Math.min(2.5f, scale));
	}

	public static void reset(String id) {
		VoidConfig.get().hud.remove(id);
	}

	public static String label(String id) {
		if (id.startsWith("line_")) {
			var m = de.voidvisuals.client.Modules.get(id.substring(5));
			return m == null ? id : m.name;
		}
		return switch (id) {
			case "info" -> "Info lines";
			case "minimap" -> "Minimap";
			case "potions" -> "Potions";
			case "armor" -> "Armor";
			case "totem" -> "Totems";
			case "keys" -> "Keystrokes";
			case "target" -> "Target HUD";
			case "counter" -> "Item Counter";
			case "shield" -> "Shield";
			default -> "Custom Text";
		};
	}
}
