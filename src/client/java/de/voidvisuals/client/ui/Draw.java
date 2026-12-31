package de.voidvisuals.client.ui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import de.voidvisuals.VoidVisuals;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Drawing helpers. Rounded shapes are drawn at the real screen resolution (not in GUI pixels), so
 * corners stay smooth at every GUI scale. Everything is a textured quad, which the game batches.
 */
public final class Draw {
	private static final RenderPipeline P = RenderPipelines.GUI_TEXTURED;
	private static final int[] RADII = {4, 6, 8, 10, 12, 16, 18, 20, 24, 32};
	private static final Map<String, Identifier> IDS = new HashMap<>();

	public static final Identifier ORB = id("textures/gui/orb.png");
	public static final Identifier DISC = id("textures/gui/disc.png");
	public static final Identifier RING = id("textures/gui/ring.png");
	public static final Identifier BAND = id("textures/gui/band.png");
	public static final Identifier BEAM = id("textures/gui/beam.png");
	public static final Identifier RAMP = id("textures/gui/ramph.png");
	private static final Identifier GLOW = id("glow");

	/** Multiplies every alpha value, used to fade the whole menu in. */
	public static float alpha = 1f;

	private Draw() {
	}

	private static Identifier id(String path) {
		return IDS.computeIfAbsent(path, p -> Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, p));
	}

	public static int c(int rgb, float a) {
		return Theme.argb(rgb, a * alpha);
	}

	private static boolean invisible(int argb) {
		return (argb >>> 24) < 3;
	}

	private static void nine(GuiGraphics g, String kind, float x, float y, float w, float h, float radius, int argb) {
		if (invisible(argb) || w <= 0 || h <= 0) {
			return;
		}
		int s = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
		int pw = Math.round(w * s);
		int ph = Math.round(h * s);
		float want = Math.min(radius * s, Math.min(pw, ph) / 2f);
		int r = RADII[0];
		for (int k : RADII) {
			if (k <= want + 0.5f) {
				r = k;
			}
		}
		g.pose().pushMatrix();
		g.pose().scale(1f / s, 1f / s);
		g.blitSprite(P, id(kind + r), Math.round(x * s), Math.round(y * s), pw, ph, argb);
		g.pose().popMatrix();
	}

	public static void round(GuiGraphics g, float x, float y, float w, float h, float r, int argb) {
		nine(g, "fill_", x, y, w, h, r, argb);
	}

	public static void line(GuiGraphics g, float x, float y, float w, float h, float r, int argb) {
		nine(g, Minecraft.getInstance().getWindow().getGuiScale() >= 3 ? "line2_" : "line1_", x, y, w, h, r, argb);
	}

	/** Rounded box, top color fading into the bottom color. */
	public static void gradV(GuiGraphics g, float x, float y, float w, float h, float r, int top, int bottom) {
		round(g, x, y, w, h, r, bottom);
		nine(g, "fadev_", x, y, w, h, r, top);
	}

	/** Rounded box, left color fading into the right color. */
	public static void gradH(GuiGraphics g, float x, float y, float w, float h, float r, int left, int right) {
		round(g, x, y, w, h, r, left);
		nine(g, "fadeh_", x, y, w, h, r, right);
	}

	/** Only the light coming from the right edge. */
	public static void fadeRight(GuiGraphics g, float x, float y, float w, float h, float r, int argb) {
		nine(g, "fadeh_", x, y, w, h, r, argb);
	}

	/** Light reflection on the upper edge of a glass panel. */
	public static void shine(GuiGraphics g, float x, float y, float w, float h, float r, float a) {
		nine(g, "fadev_", x, y, w, h, r, c(0xFFFFFF, a));
	}

	/** Soft light (or shadow with a dark color) around a box. */
	public static void glow(GuiGraphics g, float x, float y, float w, float h, float spread, int argb) {
		if (invisible(argb) || spread <= 0) {
			return;
		}
		float k = spread / 24f;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(k, k);
		g.blitSprite(P, GLOW, -32, -32, Math.round(w / k) + 64, Math.round(h / k) + 64, argb);
		g.pose().popMatrix();
	}

	/** Any texture stretched to a rectangle. */
	public static void tex(GuiGraphics g, Identifier texture, float x, float y, float w, float h, int argb) {
		if (invisible(argb)) {
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(w / 64f, h / 64f);
		g.blit(P, texture, 0, 0, 0f, 0f, 64, 64, 64, 64, argb);
		g.pose().popMatrix();
	}

	public static void orb(GuiGraphics g, float cx, float cy, float r, int argb) {
		tex(g, ORB, cx - r, cy - r, r * 2, r * 2, argb);
	}

	/** Texture around a center point, turned by an angle. */
	public static void spin(GuiGraphics g, Identifier texture, float cx, float cy, float w, float h, float angle, int argb) {
		if (invisible(argb)) {
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate(angle);
		g.pose().scale(w / 64f, h / 64f);
		g.blit(P, texture, -32, -32, 0f, 0f, 64, 64, 64, 64, argb);
		g.pose().popMatrix();
	}

	/** Soft line between two points. */
	public static void segment(GuiGraphics g, float x1, float y1, float x2, float y2, float thick, int argb) {
		float dx = x2 - x1;
		float dy = y2 - y1;
		spin(g, BAND, (x1 + x2) / 2, (y1 + y2) / 2, thick, (float) Math.sqrt(dx * dx + dy * dy) + 0.6f, (float) Math.atan2(-dx, dy), argb);
	}

	public static void icon(GuiGraphics g, String name, float x, float y, float size, int argb) {
		tex(g, id("textures/gui/icon/" + name + ".png"), x, y, size, size, argb);
	}

	public static void shape(GuiGraphics g, String name, float cx, float cy, float size, float angle, int argb) {
		spin(g, id("textures/particle/" + name + ".png"), cx, cy, size, size, angle, argb);
	}

	public static void text(GuiGraphics g, String s, float x, float y, int argb) {
		text(g, s, x, y, 1f, argb);
	}

	public static void text(GuiGraphics g, String s, float x, float y, float scale, int argb) {
		if ((argb >>> 24) < 8) {
			return;
		}
		Font font = Minecraft.getInstance().font;
		if (scale == 1f && x == (int) x && y == (int) y) {
			g.drawString(font, s, (int) x, (int) y, argb, true);
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.drawString(font, s, 0, 0, argb, true);
		g.pose().popMatrix();
	}

	/** Text in any font. */
	public static void text(GuiGraphics g, net.minecraft.network.chat.Component s, float x, float y, float scale, int argb, boolean shadow) {
		if ((argb >>> 24) < 8) {
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.drawString(Minecraft.getInstance().font, s, 0, 0, argb, shadow);
		g.pose().popMatrix();
	}

	public static int width(String s) {
		return Minecraft.getInstance().font.width(s);
	}

	public static String fit(String s, int max) {
		if (width(s) <= max) {
			return s;
		}
		return Minecraft.getInstance().font.plainSubstrByWidth(s, Math.max(0, max - width(".."))) + "..";
	}
}
