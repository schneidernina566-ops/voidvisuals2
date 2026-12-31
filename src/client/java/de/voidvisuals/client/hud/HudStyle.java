package de.voidvisuals.client.hud;

/** Look of one HUD element. Only what differs from the default is worth saving. */
public final class HudStyle {
	public static final HudStyle DEFAULT = new HudStyle();

	public float alpha = 1f;
	/** Colors as RGB, -1 = from the theme. */
	public int text = -1;
	public int accent = -1;
	public int back = -1;
	/** Id of a font, see Fonts. */
	public String font = "";
	public boolean shadow = true;
	/** Light around the letters, 0..1.5. */
	public float glow = 0f;
	/** 0 = like the module HUD Panels, 1 = always, 2 = never. */
	public int panel = 0;
	public boolean hidden = false;

	public HudStyle copy() {
		HudStyle s = new HudStyle();
		s.alpha = alpha;
		s.text = text;
		s.accent = accent;
		s.back = back;
		s.font = font;
		s.shadow = shadow;
		s.glow = glow;
		s.panel = panel;
		s.hidden = hidden;
		return s;
	}

	/** Repairs values from old or edited files. */
	public void normalize() {
		alpha = Float.isFinite(alpha) ? Math.max(0.1f, Math.min(1f, alpha)) : 1f;
		glow = Float.isFinite(glow) ? Math.max(0f, Math.min(1.5f, glow)) : 0f;
		text = text < 0 ? -1 : text & 0xFFFFFF;
		accent = accent < 0 ? -1 : accent & 0xFFFFFF;
		back = back < 0 ? -1 : back & 0xFFFFFF;
		panel = Math.max(0, Math.min(2, panel));
		font = font == null ? "" : font;
	}
}
