package de.voidvisuals.client.features;

import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.ui.Theme;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;

/** The custom crosshair. The same drawing code is used in game and in the preview. */
public final class Crosshair {
	private static float spread;

	private Crosshair() {
	}

	/** Wraps the vanilla crosshair: draws ours when the module is on, otherwise the original. */
	public static HudElement wrap(HudElement original) {
		return (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!VoidConfig.get().isOn("custom_crosshair")) {
				original.render(g, delta);
				return;
			}
			if (mc.player == null || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) {
				return;
			}
			float target = 0f;
			LocalPlayer p = mc.player;
			if (VoidConfig.flag("custom_crosshair.dynamic")) {
				double dx = p.getX() - p.xo;
				double dz = p.getZ() - p.zo;
				target = (float) Math.min(6.0, Math.sqrt(dx * dx + dz * dz) * 24.0);
				if (!p.onGround()) {
					target = Math.max(target, 4f);
				}
			}
			spread += (target - spread) * 0.2f;
			int cx = g.guiWidth() / 2;
			int cy = g.guiHeight() / 2;
			draw(g, cx, cy, spread);
			float ready = p.getAttackStrengthScale(0f);
			if (VoidConfig.flag("custom_crosshair.cooldown") && ready < 1f) {
				int y = cy + 6 + VoidConfig.i("custom_crosshair.size") + VoidConfig.i("custom_crosshair.gap");
				g.fill(cx - 9, y, cx + 10, y + 3, 0x90000000);
				g.fill(cx - 8, y + 1, cx - 8 + Math.round(17 * ready), y + 2, Theme.argb(VoidConfig.i("custom_crosshair.color"), 1f));
			}
		};
	}

	/** Pieces {x1, y1, x2, y2} relative to the center. */
	private static List<int[]> shape(int style, int size, int thick, int gap) {
		List<int[]> r = new ArrayList<>();
		int lo = -(thick / 2);
		int hi = lo + thick;
		switch (style) {
			case 1 -> {
				int len = size + gap;
				r.add(new int[] {-len, lo, len + 1, hi});
				r.add(new int[] {lo, -len, hi, lo});
				r.add(new int[] {lo, hi, hi, len + 1});
			}
			case 2 -> {
				int side = Math.max(2, size / 2);
				int a = -(side / 2);
				r.add(new int[] {a, a, a + side, a + side});
			}
			case 3 -> {
				int radius = Math.max(3, size / 2 + gap / 2 + 2);
				int inner = radius - Math.max(1, thick);
				for (int dy = -radius; dy <= radius; dy++) {
					int xo = (int) Math.round(Math.sqrt(Math.max(0, radius * radius - dy * dy)));
					int xi = Math.abs(dy) < inner ? (int) Math.round(Math.sqrt(Math.max(0, inner * inner - dy * dy))) : 0;
					if (xi <= 0) {
						r.add(new int[] {-xo, dy, xo + 1, dy + 1});
					} else {
						r.add(new int[] {-xo, dy, -xi + 1, dy + 1});
						r.add(new int[] {xi, dy, xo + 1, dy + 1});
					}
				}
			}
			case 4 -> {
				int half = Math.max(3, size / 2 + gap / 2 + 2);
				r.add(new int[] {-half, -half, half + 1, -half + thick});
				r.add(new int[] {-half, half + 1 - thick, half + 1, half + 1});
				r.add(new int[] {-half, -half + thick, -half + thick, half + 1 - thick});
				r.add(new int[] {half + 1 - thick, -half + thick, half + 1, half + 1 - thick});
			}
			default -> {
				r.add(new int[] {lo, -(gap + size), hi, -gap});
				r.add(new int[] {lo, gap + 1, hi, gap + 1 + size});
				r.add(new int[] {-(gap + size), lo, -gap, hi});
				r.add(new int[] {gap + 1, lo, gap + 1 + size, hi});
			}
		}
		return r;
	}

	public static void draw(GuiGraphics g, int cx, int cy, float extraGap) {
		float alpha = VoidConfig.f("custom_crosshair.alpha");
		List<int[]> parts = shape(VoidConfig.i("custom_crosshair.style"), VoidConfig.i("custom_crosshair.size"), VoidConfig.i("custom_crosshair.thick"),
			VoidConfig.i("custom_crosshair.gap") + Math.round(extraGap));
		if (VoidConfig.flag("custom_crosshair.outline")) {
			for (int[] p : parts) {
				g.fill(cx + p[0] - 1, cy + p[1] - 1, cx + p[2] + 1, cy + p[3] + 1, Theme.argb(0x000000, alpha * 0.8f));
			}
		}
		for (int[] p : parts) {
			g.fill(cx + p[0], cy + p[1], cx + p[2], cy + p[3], Theme.argb(VoidConfig.i("custom_crosshair.color"), alpha));
		}
	}
}
