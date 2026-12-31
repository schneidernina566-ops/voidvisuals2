package de.voidvisuals.client.gui;

import de.voidvisuals.client.Module;
import de.voidvisuals.client.Modules;
import de.voidvisuals.client.Perf;
import de.voidvisuals.client.PerfStats;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Performance Center: what the game does right now and how to make it faster. */
final class PerformancePage {
	private static final String[][] PROFILES = {{"Low-End", "gauge", "Fewer effects, no blur, lighter game options"}, {"Balanced", "layers", "The normal look"}, {"High Quality", "sparkles", "All effects, more particles"}};
	private final VoidScreen ui;
	private long textAt;
	private float fps;
	private float low;
	private float time;
	private String[][] render = {};

	PerformancePage(VoidScreen ui) {
		this.ui = ui;
	}

	/** Color from red to green. */
	static int rate(float fps) {
		return fps < 30 ? Theme.mix(0xFF4D6D, 0xFFB347, fps / 30f) : Theme.mix(0xFFB347, 0x86EFAC, Math.min(1f, (fps - 30) / 60f));
	}

	int draw(GuiGraphics g, int x, int y, int fullW) {
		Theme.Palette p = Ui.p();
		Minecraft mc = Minecraft.getInstance();
		int w = Math.min(fullW, 560);
		long now = net.minecraft.util.Util.getMillis();
		if (now - textAt > 400) {
			// numbers that change with every frame can not be read
			textAt = now;
			fps = PerfStats.averageFps();
			low = PerfStats.low();
			time = PerfStats.frameTime();
			render = PerfStats.render(mc);
		}
		y = ui.head(g, "gauge", "Performance Center", "Measured on your computer, right now", x, y, w);
		int cols = 4;
		float cw = (w - 5f * (cols - 1)) / cols;
		int live = mc.getFps();
		ui.stat(g, x, y, cw, 27, "gauge", "FPS", String.valueOf(live), rate(live));
		ui.stat(g, x + (cw + 5), y, cw, 27, "chart", "Average", String.valueOf(Math.round(fps)), rate(fps));
		ui.stat(g, x + 2 * (cw + 5), y, cw, 27, "down", "1% low", String.valueOf(Math.round(low)), rate(low));
		ui.stat(g, x + 3 * (cw + 5), y, cw, 27, "clock", "Frame time", String.format(Locale.ROOT, "%.1f ms", time), rate(1000f / Math.max(1f, time)));
		y += 33;

		float[] h = PerfStats.history();
		float max = 60;
		for (float v : h) {
			max = Math.max(max, v * 1.1f);
		}
		ui.graph(g, x, y, w, 70, h, max, p.accent(), p.accent2());
		Draw.text(g, tr("FPS of the last minute"), x + 7, y + 6, 0.8f, Draw.c(p.muted(), 1f));
		String top = String.valueOf(Math.round(max));
		Draw.text(g, top, x + w - 7 - Draw.width(top) * 0.8f, y + 6, 0.8f, Draw.c(p.muted(), 1f));
		y += 76;

		y = ui.section(g, "Render information", x, y, w);
		float hw = (w - 6) / 2f;
		for (int i = 0; i < render.length; i++) {
			float cx = x + (i % 2) * (hw + 6);
			float cy = y + (i / 2) * 14;
			Draw.round(g, cx, cy, hw, 12, 3, Draw.c(p.panel2(), 0.55f));
			String v = render[i][1];
			float k = Math.max(0.6f, Math.min(0.85f, (hw - 14 - Draw.width(v) * 0.85f) / Math.max(1, Draw.width(tr(render[i][0])))));
			Draw.text(g, tr(render[i][0]), cx + 5, cy + 2.7f, k, Draw.c(p.muted(), 1f));
			Draw.text(g, v, cx + hw - 5 - Draw.width(v) * 0.85f, cy + 2.7f, 0.85f, Draw.c(p.text(), 1f));
		}
		y += (render.length + 1) / 2 * 14 + 5;

		y = ui.section(g, "Profile", x, y, w);
		int active = PerfStats.activeProfile();
		float tw = (w - 12) / 3f;
		for (int i = 0; i < 3; i++) {
			int kind = i;
			float tx = x + i * (tw + 6);
			String id = "perf_p" + i;
			boolean on = active == i;
			float hv = Fx.hover(id, ui.hover(tx, y, tw, 51));
			ui.card(g, tx, y, tw, 51, hv, Fx.to(id + "on", on ? 1f : 0f, "anim.toggle", 10f));
			Fx.sweep(g, id, tx, y, tw, 51);
			Draw.icon(g, PROFILES[i][1], tx + tw / 2 - 7, y + 5, 14, Draw.c(on ? 0xFFFFFF : p.light(), 1f));
			ui.centeredFit(g, PROFILES[i][0], tx + tw / 2, y + 22, tw - 8, p.text());
			var lines = ui.getFont().split(net.minecraft.network.chat.Component.literal(tr(PROFILES[i][2])), Math.round((tw - 8) / 0.68f));
			for (int n = 0; n < Math.min(2, lines.size()); n++) {
				int c = Draw.c(p.muted(), 1f);
				if ((c >>> 24) >= 8) {
					g.pose().pushMatrix();
					g.pose().translate(tx + (tw - ui.getFont().width(lines.get(n)) * 0.68f) / 2, y + 33 + n * 7.5f);
					g.pose().scale(0.68f, 0.68f);
					g.drawString(ui.getFont(), lines.get(n), 0, 0, c, true);
					g.pose().popMatrix();
				}
			}
			ui.zone(id, tx, y, tw, 51, false, (mx, my) -> {
				PerfStats.profile(kind);
				Fx.burst((float) mx, (float) my, 10, "sparkle");
				ui.changed();
				ui.saveNow();
			}, null);
		}
		y += 58;

		y = ui.section(g, "Limits and quality", x, y, w);
		Module m = Modules.GROUPS.get("perf");
		y = ui.options(g, m, x, y, w);
		if (Perf.auto() < 1f) {
			ui.text(g, tr("Effects lowered to") + " " + Math.round(Perf.auto() * 100) + "%", x + 6, y + 2, 0xFFB347);
			y += 14;
		}
		y += ui.para(g, "Render optimization switches off entity shadows, clouds, fancy leaves and biome blending and draws entities only nearby. Your old game options come back when you switch it off.", x + 6, y + 2, w - 12, p.muted()) + 6;
		ui.button(g, "perf_reset", x, y, 150, 16, "Measure again", "reset", PerfStats::reset);
		return y + 24;
	}

	private static String tr(String s) {
		return Ui.tr(s);
	}
}
