package de.voidvisuals.client.hud;

import de.voidvisuals.client.Lang;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the HUD elements where you want them. The mouse wheel changes the size. Snaps to edges and the middle. */
public final class HudEditorScreen extends Screen {
	private static final int BAR_H = 40;
	private final Screen parent;
	private String selected = "info";
	private String dragging;
	private float grabX;
	private float grabY;
	private float guideX = -1;
	private float guideY = -1;

	public HudEditorScreen(Screen parent) {
		super(Component.literal("HUD Editor"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		HudRenderer.editing = true;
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
		return Math.min(width - 20, Math.max(230, font.width(help()) + 20));
	}

	private static String help() {
		return Lang.tr("Drag = move   Wheel = size   Esc = done");
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partialTick) {
		Fx.frame();
		Draw.alpha = 1f;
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
		// help box behind the frames, so it never hides an element
		int bw = barW();
		int bx = (width - bw) / 2;
		int by = barY();
		Draw.glow(g, bx, by, bw, BAR_H, 10, Theme.argb(p.accent(), 0.3f));
		Draw.round(g, bx, by, bw, BAR_H, 6, Theme.argb(p.panel(), 0.92f));
		Draw.line(g, bx, by, bw, BAR_H, 6, Theme.argb(p.border(), 1f));
		Draw.text(g, help(), (width - font.width(help())) / 2f, by + 6, Theme.argb(p.text(), 1f));
		button(g, width / 2 - 106, by + 19, 104, Lang.tr("Reset selected"), mx, my);
		button(g, width / 2 + 2, by + 19, 104, Lang.tr("Reset all"), mx, my);

		boolean any = false;
		for (String id : ids()) {
			any = true;
			float[] b = HudLayout.bounds(id, width, height);
			boolean sel = id.equals(selected);
			float h = Fx.hover("hud:" + id, sel || inside(b, mx, my));
			if (h > 0.02f) {
				Draw.glow(g, b[0], b[1], b[2], b[3], 9, Theme.argb(p.accent(), 0.5f * h));
			}
			Draw.round(g, b[0], b[1], b[2], b[3], 4, Theme.argb(p.accent(), 0.10f + 0.12f * h));
			Draw.line(g, b[0], b[1], b[2], b[3], 4, Theme.argb(sel ? 0xFFFFFF : p.light(), 0.95f));
			if (sel) {
				String s = Lang.tr(HudLayout.label(id)) + String.format(Locale.ROOT, "  x%.2f", VoidConfig.get().hudPos(id)[2]);
				float lx = Math.max(2, Math.min(width - font.width(s) - 8, b[0]));
				float ly = b[1] > 14 ? b[1] - 13 : b[1] + b[3] + 2;
				Draw.round(g, lx, ly, font.width(s) + 6, 12, 3, Theme.argb(p.accent(), 0.95f));
				Draw.text(g, s, lx + 3, ly + 2, 0xFFFFFFFF);
			}
		}
		if (!any) {
			String s = Lang.tr("No HUD module is switched on.");
			Draw.text(g, s, (width - font.width(s)) / 2f, by - 16, 0xFFFFFFFF);
		}
	}

	private static List<String> ids() {
		List<String> r = new ArrayList<>();
		HudLayout.shown().forEach(r::add);
		return r;
	}

	private static boolean inside(float[] b, double mx, double my) {
		return mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3];
	}

	private void button(GuiGraphics g, int x, int y, int w, String label, int mx, int my) {
		Theme.Palette p = Theme.p();
		float h = Fx.hover("hudb:" + x, mx >= x && mx < x + w && my >= y && my < y + 16);
		Draw.gradH(g, x, y, w, 16, 4, Theme.argb(Theme.mix(p.panel2(), p.accent(), 0.25f + 0.5f * h), 1f), Theme.argb(Theme.mix(p.panel2(), p.accent2(), 0.15f + 0.4f * h), 1f));
		Draw.line(g, x, y, w, 16, 4, Theme.argb(p.accent(), 0.8f));
		Draw.text(g, label, x + (w - font.width(label)) / 2f, y + 4, 0xFFFFFFFF);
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
		if (event.button() != 0) {
			return super.mouseClicked(event, doubleClick);
		}
		double mx = event.x();
		double my = event.y();
		String hit = elementAt(mx, my);
		if (hit != null) {
			selected = hit;
			dragging = hit;
			float[] b = HudLayout.bounds(hit, width, height);
			grabX = (float) mx - b[0];
			grabY = (float) my - b[1];
			return true;
		}
		int y = barY() + 19;
		if (my >= y && my < y + 16) {
			if (mx >= width / 2 - 106 && mx < width / 2 - 2) {
				HudLayout.reset(selected);
				return true;
			}
			if (mx >= width / 2 + 2 && mx < width / 2 + 106) {
				VoidConfig.get().hud.clear();
				return true;
			}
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
		String hit = elementAt(x, y);
		if (hit != null) {
			selected = hit;
			HudLayout.setScale(hit, Math.round((VoidConfig.get().hudPos(hit)[2] + (float) Math.signum(scrollY) * 0.05f) * 20f) / 20f);
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}
}
