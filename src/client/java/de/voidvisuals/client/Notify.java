package de.voidvisuals.client;

import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

/** Small cards that slide in when something happened. Every kind can be switched off. */
public final class Notify {
	public enum Kind {
		SAVED("saved", "disk", 0x86EFAC), PRESET("preset", "user", 0xC4A1FF), COSMETICS("cosmetics", "hanger", 0xF0ABFC), MODULE("module", "grid", 0xA5B4FC), ERROR("error", "warn", 0xFF7A93), UPDATE("update", "bell", 0xFDE68A);

		final String key;
		final String icon;
		final int color;

		Kind(String key, String icon, int color) {
			this.key = key;
			this.icon = icon;
			this.color = color;
		}
	}

	private static final class Note {
		Kind kind;
		String title;
		String text;
		long born;
		float y = -1;
		boolean good;
	}

	private static final int W = 158;
	private static final int H = 28;
	private static final List<Note> NOTES = new ArrayList<>();
	/** Everything that was shown, for the tests. */
	private static final List<String> LOG = new ArrayList<>();
	private static long drawnAt;
	private static long menuAt;

	private Notify() {
	}

	/** Shows a message. title and text may be English keys, they are translated here. */
	public static void push(Kind kind, String title, String text) {
		push(kind, title, text, true);
	}

	public static void module(String name, boolean on) {
		push(Kind.MODULE, name, on ? "Switched on" : "Switched off", on);
	}

	public static void error(String text) {
		push(Kind.ERROR, "Error", text, false);
	}

	private static void push(Kind kind, String title, String text, boolean good) {
		if (!VoidConfig.flag("notify.on") || !VoidConfig.flag("notify." + kind.key)) {
			return;
		}
		String t = Lang.tr(title);
		String s = Lang.tr(text);
		LOG.add(kind + ":" + title + ":" + text);
		if (LOG.size() > 100) {
			LOG.remove(0);
		}
		// the same subject again only refreshes its card
		for (Note n : NOTES) {
			if (n.kind == kind && n.title.equals(t)) {
				n.text = s;
				n.good = good;
				n.born = Math.max(Util.getMillis() - 250, n.born);
				return;
			}
		}
		Note n = new Note();
		n.kind = kind;
		n.title = t;
		n.text = s;
		n.good = good;
		n.born = Util.getMillis();
		NOTES.add(n);
		while (NOTES.size() > 5) {
			NOTES.remove(0);
		}
		if (VoidConfig.flag("notify.sound")) {
			Minecraft mc = Minecraft.getInstance();
			mc.getSoundManager().play(SimpleSoundInstance.forUI(kind == Kind.ERROR ? SoundEvents.NOTE_BLOCK_BASS.value() : SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.6f));
		}
	}

	public static List<String> log() {
		return LOG;
	}

	public static int showing() {
		return NOTES.size();
	}

	/** Draws all cards, on top of the menu while it is open, otherwise with the HUD. */
	public static void draw(GuiGraphics g, boolean menu) {
		long now = Util.getMillis();
		if (menu) {
			menuAt = now;
		}
		if (NOTES.isEmpty() || !menu && now - menuAt < 150) {
			return;
		}
		float life = VoidConfig.f("notify.time") * 1000f + 500f;
		NOTES.removeIf(n -> now - n.born > life);
		float s = VoidConfig.f("notify.size");
		// while the menu is open the cards stay at the bottom, so they never cover its buttons
		int place = menu ? VoidConfig.i("notify.place") | 2 : VoidConfig.i("notify.place");
		boolean right = place == 1 || place == 3;
		boolean bottom = place >= 2;
		float dt = Math.min(0.1f, (now - drawnAt) / 1000f);
		drawnAt = now;
		float keep = Draw.alpha;
		for (int i = 0; i < NOTES.size(); i++) {
			Note n = NOTES.get(i);
			int slot = NOTES.size() - 1 - i;
			float want = slot * (H + 5) * s;
			n.y = n.y < 0 ? want : n.y + (want - n.y) * (1f - (float) Math.exp(-dt * 14f));
			float age = now - n.born;
			float in = Fx.out(Math.min(1f, age / 260f)) * Fx.out(Math.min(1f, (life - age) / 300f));
			float w = W * s;
			float x = right ? g.guiWidth() - 6 - w + (1f - in) * (w + 12) : 6 - (1f - in) * (w + 12);
			float y = bottom ? g.guiHeight() - (menu ? 10 : 30) - H * s - n.y : 6 + n.y;
			Draw.alpha = in;
			g.pose().pushMatrix();
			g.pose().translate(x, y);
			g.pose().scale(s, s);
			card(g, n, 1f - Math.min(1f, age / life));
			g.pose().popMatrix();
		}
		Draw.alpha = keep;
	}

	private static void card(GuiGraphics g, Note n, float left) {
		Theme.Palette p = Theme.p();
		int c = n.kind == Kind.MODULE && !n.good ? p.muted() : n.kind.color;
		Draw.glow(g, 0, 1, W, H, 9, Draw.c(0x000000, 0.45f));
		Draw.glow(g, 0, 0, W, H, 8, Draw.c(c, 0.28f));
		Draw.gradV(g, 0, 0, W, H, 6, Draw.c(p.panel2(), 0.95f), Draw.c(p.panel(), 0.95f));
		Draw.fadeRight(g, 0, 0, W, H, 6, Draw.c(c, 0.12f));
		Draw.shine(g, 0, 0, W, 12, 6, 0.07f);
		Draw.line(g, 0, 0, W, H, 6, Draw.c(Theme.mix(p.border(), c, 0.55f), 0.95f));
		Draw.round(g, 5, 5, 18, 18, 5, Draw.c(c, 0.22f));
		Draw.icon(g, n.kind.icon, 8, 8, 12, Draw.c(Theme.mix(c, 0xFFFFFF, 0.35f), 1f));
		Draw.text(g, Draw.fit(n.title, W - 36), 28, 5, Draw.c(p.text(), 1f));
		float k = Math.max(0.75f, Math.min(0.9f, (W - 36f) / Math.max(1, Draw.width(n.text))));
		Draw.text(g, Draw.fit(n.text, (int) ((W - 36) / k)), 28, 15.5f, k, Draw.c(Theme.mix(p.muted(), c, 0.3f), 1f));
		Draw.round(g, 6, H - 2.5f, (W - 12) * left, 1.2f, 1, Draw.c(c, 0.85f));
	}
}
