package de.voidvisuals.client.gui;

import de.voidvisuals.client.Notify;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.hud.HudLayout;
import de.voidvisuals.client.hud.HudRenderer;
import de.voidvisuals.client.hud.HudStyle;
import de.voidvisuals.client.profiles.Presets;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fonts;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Drag the HUD elements where you want them, change their size with the mouse wheel and their look in the panel.
 * Snaps to edges and the middle.
 */
public final class HudEditorScreen extends Ui {
	private static final int BAR_H = 40;
	private static final int PANEL_W = 178;
	private static final String[] PANELS = {"Like all", "Always", "Never"};
	private final Screen parent;
	private String selected = "info";
	private String dragging;
	private float grabX;
	private float grabY;
	private float guideX = -1;
	private float guideY = -1;
	/** 0 = closed, 1 = look of the element, 2 = saved HUDs. */
	private int side;
	private float scroll;
	private float target;
	private int maxScroll;
	private int[] panel = {0, 0, 0, 0};
	private String sure = "";

	public HudEditorScreen(Screen parent) {
		super("HUD Editor");
		this.parent = parent;
	}

	@Override
	protected void init() {
		HudRenderer.editing = true;
		boxes.clear();
	}

	@Override
	public void removed() {
		HudRenderer.editing = false;
		VoidConfig.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	private int barY() {
		return height / 2 - 24;
	}

	private int barW() {
		return Math.min(width - 20, Math.max(310, font.width(tr(help())) + 20));
	}

	private static String help() {
		return "Drag = move   Wheel = size   Right click = look   Esc = done";
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partialTick) {
		Fx.frame();
		Draw.alpha = 1f;
		mouseX = mx;
		mouseY = my;
		zones.clear();
		boxes.values().forEach(b -> {
			b.visible = false;
			b.active = false;
		});
		clipTop = 0;
		clipBottom = height;
		blocked = picker != null;
		Theme.Palette p = Theme.p();
		g.fill(0, 0, width, height, Theme.argb(p.top(), 0.30f));
		for (int x = 0; x < width; x += 20) {
			g.fill(x, 0, x + 1, height, Theme.argb(p.accent(), 0.06f));
		}
		for (int y = 0; y < height; y += 20) {
			g.fill(0, y, width, y + 1, Theme.argb(p.accent(), 0.06f));
		}
		if (dragging != null) {
			if (guideX >= 0) {
				g.fill((int) guideX, 0, (int) guideX + 1, height, Theme.argb(p.accent2(), 0.8f));
			}
			if (guideY >= 0) {
				g.fill(0, (int) guideY, width, (int) guideY + 1, Theme.argb(p.accent2(), 0.8f));
			}
		}
		if (side == 0) {
			bar(g);
		}
		boolean any = false;
		for (String id : ids()) {
			any = true;
			frame(g, id);
		}
		if (!any) {
			centered(g, "No HUD module is switched on.", width / 2f, barY() - 16, 0xFFFFFF);
		}
		if (side != 0) {
			g.nextStratum();
			panel(g);
		}
		Fx.draw(g, 0, height);
		if (picker != null) {
			g.nextStratum();
			blocked = false;
			picker.draw(g);
		}
		Notify.draw(g, true);
	}

	/** Help box behind the frames, so it never hides an element. */
	private void bar(GuiGraphics g) {
		Theme.Palette p = Theme.p();
		int bw = barW();
		int bx = (width - bw) / 2;
		int by = barY();
		Draw.glow(g, bx, by, bw, BAR_H, 10, Theme.argb(p.accent(), 0.3f));
		Draw.gradV(g, bx, by, bw, BAR_H, 7, Theme.argb(p.panel2(), 0.94f), Theme.argb(p.panel(), 0.94f));
		Draw.line(g, bx, by, bw, BAR_H, 7, Theme.argb(p.accent(), 0.8f));
		centeredFit(g, help(), width / 2f, by + 6, bw - 12, p.text());
		float w = (bw - 25) / 4f;
		button(g, "he_look", bx + 5, by + 19, w, 16, "Look", "brush", () -> open(1));
		button(g, "he_huds", bx + 10 + w, by + 19, w, 16, "Saved HUDs", "disk", () -> open(2));
		button(g, "he_reset", bx + 15 + 2 * w, by + 19, w, 16, "Reset selected", null, () -> HudLayout.reset(selected));
		button(g, "he_all", bx + 20 + 3 * w, by + 19, w, 16, sure.equals("all") ? "Sure?" : "Reset all", null, () -> {
			if (sure.equals("all")) {
				VoidConfig.get().hud.clear();
				VoidConfig.get().hudStyles.clear();
				sure = "";
			} else {
				sure = "all";
			}
		});
	}

	private void open(int what) {
		side = what;
		scroll = 0;
		target = 0;
		sure = "";
		openChoice = "";
	}

	private void frame(GuiGraphics g, String id) {
		Theme.Palette p = Theme.p();
		float[] b = HudLayout.bounds(id, width, height);
		boolean sel = id.equals(selected);
		float h = Fx.hover("hud:" + id, sel || inside(b, mouseX, mouseY) && !overPanel(mouseX, mouseY));
		if (h > 0.02f) {
			Draw.glow(g, b[0], b[1], b[2], b[3], 9, Theme.argb(p.accent(), 0.22f * h));
		}
		Draw.round(g, b[0], b[1], b[2], b[3], 4, Theme.argb(p.accent(), 0.05f + 0.05f * h));
		Draw.line(g, b[0], b[1], b[2], b[3], 4, Theme.argb(sel ? 0xFFFFFF : p.light(), 0.95f));
		if (sel) {
			String s = tr(HudLayout.label(id)) + String.format(Locale.ROOT, "  x%.2f", VoidConfig.get().hudPos(id)[2]);
			float lx = Math.max(2, Math.min(width - font.width(s) - 8, b[0]));
			float ly = b[1] > 14 ? b[1] - 13 : b[1] + b[3] + 2;
			Draw.round(g, lx, ly, font.width(s) + 6, 12, 3, Theme.argb(p.accent(), 0.95f));
			Draw.text(g, s, lx + 3, ly + 2, 0xFFFFFFFF);
		}
	}

	// ----- side panel --------------------------------------------------------------------------------

	private boolean overPanel(double mx, double my) {
		return side != 0 && mx >= panel[0] && mx < panel[0] + panel[2] && my >= panel[1] && my < panel[1] + panel[3];
	}

	private void panel(GuiGraphics g) {
		Theme.Palette p = Theme.p();
		float[] b = HudLayout.bounds(selected, width, height);
		// on the side where the element is not
		boolean left = b[0] + b[2] / 2 > width / 2f;
		int w = Math.min(PANEL_W, width - 20);
		int h = Math.min(height - 20, 268);
		float x0 = Fx.to("he:x", left ? 8 : width - w - 8, "anim.page", 14f);
		int x = Math.round(x0);
		int y = (height - h) / 2;
		panel = new int[] {x, y, w, h};
		Draw.glow(g, x, y + 2, w, h, 14, Theme.argb(0x000000, 0.5f));
		Draw.glow(g, x, y, w, h, 10, Theme.argb(p.accent(), 0.35f));
		Draw.gradV(g, x, y, w, h, 7, Theme.argb(p.panel2(), 0.97f), Theme.argb(p.panel(), 0.97f));
		Draw.shine(g, x, y, w, 20, 7, 0.06f);
		Draw.line(g, x, y, w, h, 7, Theme.argb(p.accent(), 0.85f));
		zone("-panel", x, y, w, h, false, (mx, my) -> { }, (mx, my) -> { });
		Draw.text(g, Draw.fit(tr(side == 1 ? HudLayout.label(selected) : "Saved HUDs"), w - 60), x + 9, y + 8, Draw.c(p.text(), 1f));
		iconButton(g, "he_swap", x + w - 38, y + 4, 15, side == 1 ? "disk" : "brush", false, () -> open(3 - side));
		iconButton(g, "he_close", x + w - 21, y + 4, 15, "close", false, () -> open(0));
		int top = y + 23;
		int bottom = y + h - 6;
		clipTop = top;
		clipBottom = bottom;
		scroll += (target - scroll) * Math.min(1f, Fx.dt * 16f);
		g.enableScissor(x + 2, top, x + w - 2, bottom);
		int start = top - Math.round(scroll);
		int end = side == 1 ? look(g, x + 5, start, w - 12) : huds(g, x + 5, start, w - 12);
		g.disableScissor();
		clipTop = 0;
		clipBottom = height;
		maxScroll = Math.max(0, end - start - (bottom - top));
		target = Math.max(0, Math.min(maxScroll, target));
		if (maxScroll > 0) {
			float track = bottom - top;
			float bar = Math.max(14, track * track / (track + maxScroll));
			Draw.round(g, x + w - 4, top + (track - bar) * scroll / maxScroll, 2, bar, 1, Draw.c(p.accent2(), 0.9f));
		}
	}

	private int look(GuiGraphics g, int x, int y, int w) {
		String id = selected;
		HudStyle s = HudLayout.styleOf(id);
		toggleRow(g, "hs_show", x, y, w, "Visible", !s.hidden, () -> s.hidden = !s.hidden);
		y += 20;
		float size = VoidConfig.get().hudPos(id)[2];
		slider(g, "hs_size", x, y, w, "Size", (size - 0.5f) / 2.5f, String.format(Locale.ROOT, "x%.2f", size), f -> HudLayout.setScale(id, Math.round((0.5f + f * 2.5f) * 20f) / 20f));
		y += 20;
		slider(g, "hs_alpha", x, y, w, "Opacity", (s.alpha - 0.1f) / 0.9f, Math.round(s.alpha * 100) + "%", f -> s.alpha = Math.round((0.1f + f * 0.9f) * 20f) / 20f);
		y += 20;
		slider(g, "hs_glow", x, y, w, "Glow", s.glow / 1.5f, Math.round(s.glow * 100) + "%", f -> s.glow = Math.round(f * 1.5f * 20f) / 20f);
		y += 20;
		toggleRow(g, "hs_shadow", x, y, w, "Text shadow", s.shadow, () -> s.shadow = !s.shadow);
		y += 20;
		List<Fonts.Face> faces = Fonts.all();
		String[] names = faces.stream().map(Fonts.Face::name).toArray(String[]::new);
		int now = Math.max(0, faces.indexOf(Fonts.get(s.font)));
		y += 2 + choice(g, "hs_font", x, y, w, "Font", names, now, i -> s.font = faces.get(i).id());
		y += 2 + choice(g, "hs_panel", x, y, w, "Panel", PANELS, s.panel, i -> s.panel = i);
		y = color(g, "hs_text", x, y, w, "Text", s.text, Theme.p().text(), c -> s.text = c);
		y = color(g, "hs_accent", x, y, w, "Accent", s.accent, Theme.p().accent(), c -> s.accent = c);
		y = color(g, "hs_back", x, y, w, "Background", s.back, Theme.p().panel(), c -> s.back = c);
		y += 3;
		button(g, "hs_all", x + 2, y, w - 4, 16, "Use this look for all", "copy", () -> {
			for (String other : ids()) {
				if (!other.equals(id)) {
					boolean hidden = HudLayout.styleOf(other).hidden;
					HudStyle c = s.copy();
					c.hidden = hidden;
					VoidConfig.get().hudStyles.put(other, c);
				}
			}
			Fx.burst(mouseX, mouseY, 12, "sparkle");
		});
		y += 20;
		button(g, "hs_reset", x + 2, y, w - 4, 16, "Reset selected", "reset", () -> HudLayout.reset(id));
		y += 20;
		return y + 6 + para(g, "Own fonts: put .ttf files into config/voidvisuals/fonts and open this editor again.", x + 4, y + 2, w - 8, p().muted());
	}

	/** Color row that can also follow the theme. */
	private int color(GuiGraphics g, String id, int x, int y, int w, String label, int value, int theme, IntConsumer set) {
		boolean own = value >= 0;
		colorRow(g, id, x, y, w - (own ? 16 : 0), own ? label : tr(label) + " (" + tr("Theme") + ")", own ? value : theme, set);
		if (own) {
			iconButton(g, id + "_r", x + w - 15, y + 2, 14, "reset", false, () -> set.accept(-1));
		}
		return y + 20;
	}

	private int huds(GuiGraphics g, int x, int y, int w) {
		VoidConfig cfg = VoidConfig.get();
		box(g, "hudname", x + 2, y + 1, w - 60, 24, "Name", "", t -> { });
		button(g, "hud_save", x + w - 54, y + 1, 52, 16, "Save", null, () -> {
			String n = de.voidvisuals.client.profiles.ProfileManager.clean(boxText("hudname"));
			if (n.isEmpty()) {
				Notify.error("Enter a name first");
				return;
			}
			Presets.saveHud(n);
			setBox("hudname", "");
			Notify.push(Notify.Kind.PRESET, "HUD saved", n);
		});
		y += 22;
		for (String n : new ArrayList<>(cfg.hudPresets.keySet())) {
			button(g, "hudl_" + n, x + 2, y, w - 22, 16, n, "layout", () -> {
				Presets.loadHud(cfg.hudPresets.get(n));
				Notify.push(Notify.Kind.PRESET, "HUD loaded", n);
			});
			iconButton(g, "hudd_" + n, x + w - 18, y, 16, sure.equals(n) ? "check" : "trash", sure.equals(n), () -> {
				if (sure.equals(n)) {
					cfg.hudPresets.remove(n);
					sure = "";
				} else {
					sure = n;
				}
			});
			y += 19;
		}
		y = section(g, "Ready-made", x + 2, y + 4, w - 4);
		for (Presets.HudLook l : Presets.HUDS) {
			button(g, "hudr_" + l.name(), x + 2, y, w - 4, 16, l.name(), "layout", () -> {
				Presets.loadHud(l);
				Notify.push(Notify.Kind.PRESET, "HUD loaded", l.name());
			});
			if (hover(x + 2, y, w - 4, 16)) {
				hint(g, l.text());
			}
			y += 19;
		}
		return y + 4;
	}

	// ----- mouse and keys ------------------------------------------------------------------------------

	private static List<String> ids() {
		List<String> r = new ArrayList<>();
		HudLayout.shown().forEach(r::add);
		return r;
	}

	private static boolean inside(float[] b, double mx, double my) {
		return mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3];
	}

	private String elementAt(double mx, double my) {
		List<String> ids = ids();
		for (int i = ids.size() - 1; i >= 0; i--) {
			if (inside(HudLayout.bounds(ids.get(i), width, height), mx, my)) {
				return ids.get(i);
			}
		}
		return null;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		if (picker != null || overPanel(mx, my)) {
			return super.mouseClicked(event, doubleClick);
		}
		String hit = elementAt(mx, my);
		if (hit != null && event.button() <= 1) {
			clearFocus();
			selected = hit;
			if (event.button() == 1) {
				open(1);
				return true;
			}
			dragging = hit;
			float[] b = HudLayout.bounds(hit, width, height);
			grabX = (float) mx - b[0];
			grabY = (float) my - b[1];
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (dragging == null) {
			return super.mouseDragged(event, dragX, dragY);
		}
		float[] b = HudLayout.bounds(dragging, width, height);
		float x = (float) event.x() - grabX;
		float y = (float) event.y() - grabY;
		guideX = -1;
		guideY = -1;
		if (!event.hasShiftDown()) {
			if (Math.abs(x + b[2] / 2 - width / 2f) < 4) {
				x = (width - b[2]) / 2;
				guideX = width / 2f;
			} else if (Math.abs(x - 4) < 4) {
				x = 4;
				guideX = 4;
			} else if (Math.abs(x + b[2] - width + 4) < 4) {
				x = width - 4 - b[2];
				guideX = width - 4;
			}
			if (Math.abs(y + b[3] / 2 - height / 2f) < 4) {
				y = (height - b[3]) / 2;
				guideY = height / 2f;
			} else if (Math.abs(y - 4) < 4) {
				y = 4;
				guideY = 4;
			} else if (Math.abs(y + b[3] - height + 4) < 4) {
				y = height - 4 - b[3];
				guideY = height - 4;
			}
		}
		HudLayout.place(dragging, x, y, width, height);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) {
			dragging = null;
			VoidConfig.save();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (picker != null) {
			return true;
		}
		if (overPanel(x, y)) {
			target = Math.max(0, Math.min(maxScroll, target - (float) scrollY * 22f));
			return true;
		}
		String hit = elementAt(x, y);
		if (hit != null) {
			selected = hit;
			HudLayout.setScale(hit, Math.round((VoidConfig.get().hudPos(hit)[2] + (float) Math.signum(scrollY) * 0.05f) * 20f) / 20f);
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == GLFW.GLFW_KEY_ESCAPE && (picker != null || side != 0)) {
			if (picker != null) {
				picker.close();
			} else {
				open(0);
			}
			return true;
		}
		if (!(getFocused() instanceof EditBox)) {
			// one pixel with the arrow keys
			int dx = event.key() == GLFW.GLFW_KEY_LEFT ? -1 : event.key() == GLFW.GLFW_KEY_RIGHT ? 1 : 0;
			int dy = event.key() == GLFW.GLFW_KEY_UP ? -1 : event.key() == GLFW.GLFW_KEY_DOWN ? 1 : 0;
			if (dx != 0 || dy != 0) {
				float[] b = HudLayout.bounds(selected, width, height);
				HudLayout.place(selected, b[0] + dx, b[1] + dy, width, height);
				return true;
			}
		}
		return super.keyPressed(event);
	}
}
