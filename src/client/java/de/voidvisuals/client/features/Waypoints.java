package de.voidvisuals.client.features;

import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.ui.Theme;
import de.voidvisuals.client.vfx.Lines;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.phys.Vec3;

/** Saved places, separate for every world or server and dimension. */
public final class Waypoints {
	private static final int[] COLORS = {0xA855F7, 0xE879F9, 0x67E8F9, 0x86EFAC, 0xFDE047, 0xFDA4AF};

	private Waypoints() {
	}

	/** Name of the current world or server address. */
	public static String world(Minecraft mc) {
		if (mc.getCurrentServer() != null) {
			return mc.getCurrentServer().ip;
		}
		return mc.getSingleplayerServer() != null ? "local:" + mc.getSingleplayerServer().getWorldData().getLevelName() : "";
	}

	private static String dimension(Minecraft mc) {
		return mc.level.dimension().identifier().toString();
	}

	public static List<VoidConfig.Waypoint> here(Minecraft mc) {
		List<VoidConfig.Waypoint> r = new ArrayList<>();
		if (mc.level != null) {
			for (VoidConfig.Waypoint w : VoidConfig.get().waypoints) {
				if (w.world.equals(world(mc)) && w.dimension.equals(dimension(mc))) {
					r.add(w);
				}
			}
		}
		return r;
	}

	public static VoidConfig.Waypoint add(Minecraft mc, String name) {
		VoidConfig.Waypoint w = new VoidConfig.Waypoint();
		int n = here(mc).size();
		w.name = name.isBlank() ? de.voidvisuals.client.Lang.tr("Point") + " " + (n + 1) : name.trim();
		w.world = world(mc);
		w.dimension = dimension(mc);
		w.x = mc.player.getBlockX();
		w.y = mc.player.getBlockY();
		w.z = mc.player.getBlockZ();
		w.color = COLORS[n % COLORS.length];
		VoidConfig.get().waypoints.add(w);
		VoidConfig.save();
		return w;
	}

	static void frame(Minecraft mc, LocalPlayer p, float partial) {
		Vec3 eye = p.getEyePosition(partial);
		for (VoidConfig.Waypoint w : here(mc)) {
			if (!w.visible) {
				continue;
			}
			Vec3 at = new Vec3(w.x + 0.5, w.y + 1.6, w.z + 0.5);
			Vec3 d = at.subtract(eye);
			double dist = d.length();
			if (dist < 1.5) {
				continue;
			}
			// far away points are drawn closer, so they are never cut off by the view distance
			double shown = Math.min(dist, 40);
			Vec3 pos = eye.add(d.scale(shown / dist));
			float scale = (float) Math.max(0.4, shown * 0.085) * VoidConfig.f("waypoints.size");
			Gizmos.billboardText(w.name + " " + Math.round(dist) + "m", pos, TextGizmo.Style.forColorAndCentered(Theme.argb(w.color, 1f)).withScale(scale)).setAlwaysOnTop();
			if (VoidConfig.flag("waypoints.beam")) {
				Lines.beam(pos.add(0, scale * 0.9, 0), pos.add(0, scale * 0.9 + 14, 0), w.color, 0.65f, 4f);
			}
		}
	}
}
