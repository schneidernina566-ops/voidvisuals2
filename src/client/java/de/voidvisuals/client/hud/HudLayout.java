package de.voidvisuals.client.hud;

import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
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

	/** Draws an element relative to its upper left corner. */
	interface Painter {
		void paint(GuiGraphics g);
	}

	/** An element that is on the screen or just leaving it. */
	private static final class Live {
		Painter painter;
		float w;
		float h;
		float show;
		boolean seen;
	}

	private static final Map<String, Live> LIVE = new LinkedHashMap<>();
	/** Look of the element that is measured or drawn right now. */
	static HudStyle style = HudStyle.DEFAULT;

	static void startFrame() {
		COLLECT.clear();
		LIVE.values().forEach(l -> l.seen = false);
	}

	/** Elements that disappeared in this frame leave with the same animation they came with. */
	static void endFrame(GuiGraphics g) {
		var it = LIVE.entrySet().iterator();
		while (it.hasNext()) {
			var e = it.next();
			Live l = e.getValue();
			if (l.seen) {
				continue;
			}
			l.show -= step();
			if (l.show <= 0.02f) {
				it.remove();
				continue;
			}
			use(e.getKey());
			paint(g, e.getKey(), l);
		}
		style = HudStyle.DEFAULT;
		Draw.alpha = 1f;
		SHOWN.clear();
		SHOWN.putAll(COLLECT);
	}

	/** Forgets everything that is on the screen, for example when the world is left. */
	public static void clear() {
		LIVE.clear();
	}

	private static float step() {
		return VoidConfig.i("hud_panels.trans") == 3 ? 1f : Fx.dt * 6f * VoidConfig.f("hud_panels.tspeed");
	}

	/** Selects the look of an element. Call it before the text is measured. */
	static HudStyle use(String id) {
		style = VoidConfig.get().hudStyles.getOrDefault(id, HudStyle.DEFAULT);
		return style;
	}

	/** Shows an element of this size. It fades in when it was not there before. */
	static void element(GuiGraphics g, String id, float w, float h, Painter painter) {
		if (style.hidden && !HudRenderer.editing) {
			return;
		}
		COLLECT.put(id, new float[] {w, h});
		Live l = LIVE.computeIfAbsent(id, k -> new Live());
		l.painter = painter;
		l.w = w;
		l.h = h;
		l.seen = true;
		l.show = HudRenderer.editing ? 1f : Math.min(1f, l.show + step());
		paint(g, id, l);
	}

	private static void paint(GuiGraphics g, String id, Live l) {
		float in = Fx.out(l.show);
		float[] r = rect(id, l.w, l.h, g.guiWidth(), g.guiHeight());
		float s = VoidConfig.get().hudPos(id)[2];
		int kind = VoidConfig.i("hud_panels.trans");
		g.pose().pushMatrix();
		g.pose().translate(r[0], r[1]);
		if (in < 1f && kind == 1) {
			// slides in from the nearer side
			g.pose().translate((r[0] + r[2] / 2 < g.guiWidth() / 2f ? -1 : 1) * (1f - in) * 26f, 0);
		} else if (in < 1f && kind == 2) {
			float k = 0.6f + 0.4f * in;
			g.pose().translate(r[2] / 2 * (1 - k), r[3] / 2 * (1 - k));
			g.pose().scale(k, k);
		}
		g.pose().scale(s, s);
		Draw.alpha = in * style.alpha * (style.hidden ? 0.35f : 1f);
		l.painter.paint(g);
		Draw.alpha = 1f;
		g.pose().popMatrix();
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
			case "tool" -> new float[] {0.5f, 1, 0, -58};
			case "serverinfo" -> new float[] {1, 1, -4, -4};
			case "badge" -> new float[] {0, 1, 4, -4};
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
		if (id.equals("keys") && pos[0] == 0 && pos[1] == 0 && SHOWN.containsKey("info")) {
			// a long list of info lines reaches down to the keys: make room as long as nobody placed them by hand
			float[] i = SHOWN.get("info");
			float[] q = VoidConfig.get().hudPos("info");
			if (q[0] == 0 && q[1] == 0 && 4 + i[1] * q[2] > y - 3) {
				if (4 + i[1] * q[2] + 6 + h * s < sh - 34) {
					y = 4 + i[1] * q[2] + 6;
				} else {
					x = 4 + i[0] * q[2] + 6;
				}
			}
		}
		return new float[] {Math.max(0, Math.min(sw - w * s, x)), Math.max(0, Math.min(sh - h * s, y)), w * s, h * s};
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
		VoidConfig.get().hudPos(id)[2] = Math.max(0.5f, Math.min(3f, scale));
	}

	public static void reset(String id) {
		VoidConfig.get().hud.remove(id);
		VoidConfig.get().hudStyles.remove(id);
	}

	/** Own look of an element, created on first use. */
	public static HudStyle styleOf(String id) {
		return VoidConfig.get().hudStyles.computeIfAbsent(id, k -> new HudStyle());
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
			case "tool" -> "Durability";
			case "serverinfo" -> "Server Info";
			case "badge" -> "Badge";
			default -> "Custom Text";
		};
	}
}
