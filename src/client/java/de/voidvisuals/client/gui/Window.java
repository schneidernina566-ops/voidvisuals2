package de.voidvisuals.client.gui;

import de.voidvisuals.client.Notify;
import de.voidvisuals.client.Perf;
import de.voidvisuals.client.PerfStats;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.ui.Backdrop;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.util.ArrayDeque;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Util;

/** The glass window with header, sidebar, scrolling content and footer that all pages of the menu share. */
abstract class Window extends Ui {
	static final int HEAD = 28;
	static final int FOOT = 18;

	final Screen parent;
	private final ArrayDeque<float[]> trail = new ArrayDeque<>();
	long openAt = Util.getMillis();
	long pageAt = openAt;
	float scroll;
	float target;
	int maxScroll;
	private int listTop;
	private int listBottom;
	float sideScroll;
	float sideTarget;
	int sideMax;
	String confirm = "";
	String status = "";
	boolean statusBad;
	long statusAt;

	int winX;
	int winY;
	int winW;
	int winH;
	int sideW;

	/** instant: the window is already open and only its content changes. */
	Window(String title, Screen parent, boolean instant) {
		super(title);
		this.parent = parent;
		if (instant) {
			openAt = 0;
		} else {
			Fx.clear();
		}
	}

	abstract int sidebarWidth();

	abstract void header(GuiGraphics g);

	abstract void sidebar(GuiGraphics g);

	abstract void footer(GuiGraphics g);

	abstract void content(GuiGraphics g);

	/** Moves the page smoothly to the wanted position. height: what the content needs. */
	void scrolled(int height, int top, int bottom) {
		maxScroll = Math.max(0, height - (bottom - top));
		target = Math.max(0, Math.min(maxScroll, target));
		float speed = VoidConfig.f("anim.page");
		scroll = speed <= 0 ? target : scroll + (target - scroll) * (1f - (float) Math.exp(-Fx.dt * 16f * speed));
		listTop = top;
		listBottom = bottom;
	}

	/** Position of the scroll bar. */
	float barX() {
		return winX + winW - 6;
	}

	/** 0..1 while a page slides in. */
	float pageIn() {
		return Fx.out(VoidConfig.f("anim.page") <= 0 ? 1f : (Util.getMillis() - pageAt) / 260f * VoidConfig.f("anim.page"));
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public void removed() {
		saveNow();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	void say(String s, boolean bad) {
		status = s;
		statusBad = bad;
		statusAt = Util.getMillis();
	}

	float openAmount() {
		float speed = VoidConfig.f("anim.open_speed");
		int style = VoidConfig.i("anim.open");
		return speed <= 0 || style == 4 ? 1f : Math.min(1f, (Util.getMillis() - openAt) / 330f * speed);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
		boolean world = minecraft.level != null;
		if (world && VoidConfig.flag("theme.blur") && !Perf.low()) {
			g.blurBeforeThisStratum();
		}
		Backdrop.draw(g, 0, 0, width, height, Fx.out(openAmount()) * (world ? 0.86f : 1f));
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partialTick) {
		Fx.frame();
		if (minecraft.level == null) {
			PerfStats.frame();
		}
		mouseX = mx;
		mouseY = my;
		zones.clear();
		for (EditBox b : boxes.values()) {
			b.visible = false;
			b.active = false;
		}
		blocked = picker != null;
		Theme.Palette p = p();
		float open = openAmount();
		Draw.alpha = Fx.out(open);

		float size = VoidConfig.f("theme.size");
		winW = Math.max(Math.min(width - 14, 330), Math.round(Math.min(width - 14, 740) * size));
		winH = Math.max(Math.min(height - 12, 200), Math.round(Math.min(height - 12, 430) * size));
		winX = (width - winW) / 2;
		winY = (height - winH) / 2;
		sideW = sidebarWidth();
		clipTop = 0;
		clipBottom = height;

		g.pose().pushMatrix();
		int style = VoidConfig.i("anim.open");
		if (open < 1f && style != 3) {
			if (style == 1) {
				g.pose().translate(0, (1f - Fx.out(open)) * 26f);
			} else {
				float s = style == 2 ? 0.75f + 0.25f * Fx.bounce(open) : 0.88f + 0.12f * Fx.elastic(open);
				g.pose().translate(width / 2f, height / 2f);
				g.pose().scale(s, s);
				g.pose().translate(-width / 2f, -height / 2f);
			}
		}

		float glass = VoidConfig.f("theme.glass");
		Draw.glow(g, winX, winY + 3, winW, winH, 16, Draw.c(0x000000, 0.55f));
		Draw.glow(g, winX, winY, winW, winH, 13, Draw.c(p.accent(), 0.42f * Fx.pulse(0)));
		Draw.gradV(g, winX, winY, winW, winH, 8, Draw.c(p.panel2(), glass), Draw.c(p.panel(), glass));
		Draw.shine(g, winX, winY, winW, 40, 8, 0.05f);
		Draw.line(g, winX, winY, winW, winH, 8, Draw.c(Theme.mix(p.accent(), p.accent2(), 0.5f + 0.5f * (float) Math.sin(Fx.time() * 0.7f * VoidConfig.f("anim.flow"))), 0.85f));

		// the sidebar is a darker pane of glass inside the window
		Draw.gradH(g, winX + 3, winY + HEAD, sideW - 3, winH - HEAD - FOOT, 7, Draw.c(0x000000, 0.22f), Draw.c(p.accent(), 0.05f));

		header(g);
		sidebar(g);
		footer(g);
		content(g);
		scrollbar(g, barX(), listTop, listBottom - listTop, maxScroll, scroll, 0.9f);
		Fx.draw(g, 0, height);
		g.pose().popMatrix();

		if (VoidConfig.get().isOn("cursor_trail")) {
			cursorTrail(g);
		}
		if (picker != null) {
			g.nextStratum();
			blocked = false;
			clipTop = 0;
			clipBottom = height;
			picker.draw(g);
		}
		Draw.alpha = 1f;
		Notify.draw(g, true);
	}

	void scrollbar(GuiGraphics g, float x, int top, int track, int max, float at, float a) {
		if (max <= 0) {
			return;
		}
		float bar = Math.max(18, track * track / (float) (track + max));
		Draw.round(g, x, top, 2, track, 1, Draw.c(0x000000, 0.3f));
		float y = top + (track - bar) * Math.max(0, Math.min(1, at / max));
		Draw.gradV(g, x, y, 2, bar, 1, Draw.c(p().accent2(), a), Draw.c(p().accent(), a));
	}

	int statusLine(GuiGraphics g, int x, int y) {
		if (!status.isEmpty() && Util.getMillis() - statusAt < 5000) {
			y += para(g, status, x + 4, y, winW - sideW - 30, statusBad ? 0xFF8FA6 : 0xB8FFB0) + 2;
		}
		return y;
	}

	private void cursorTrail(GuiGraphics g) {
		long now = Util.getMillis();
		float[] last = trail.peekLast();
		if (last == null || last[0] != mouseX || last[1] != mouseY) {
			trail.addLast(new float[] {mouseX, mouseY, now % 10_000_000L});
		}
		float t = now % 10_000_000L;
		trail.removeIf(q -> t - q[2] > 380 || t < q[2]);
		float[] old = null;
		for (float[] q : trail) {
			float a = 1f - (t - q[2]) / 380f;
			if (old != null) {
				Draw.segment(g, old[0], old[1], q[0], q[1], 5 * a, Draw.c(Theme.mix(p().accent2(), p().accent(), a), 0.75f * a));
			}
			old = q;
		}
	}
}
