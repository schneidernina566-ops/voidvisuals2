package de.voidvisuals.client.ui;

import de.voidvisuals.client.VoidConfig;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/** Color engine: every color of the menu and the HUD comes from the active palette. */
public final class Theme {
	public record Palette(String id, String name, int top, int bottom, int panel, int panel2, int border, int accent, int accent2, int light, int text, int muted) {
	}

	public static final List<Palette> ALL = List.of(
		new Palette("void_purple", "Void Purple", 0x0A0612, 0x301052, 0x140D20, 0x1D1230, 0x593080, 0x8B35FF, 0xE879F9, 0xC4A1FF, 0xFFFFFF, 0xB7A7C9),
		new Palette("dark_lilac", "Dark Lilac", 0x0D0A14, 0x2A2140, 0x17131F, 0x221C30, 0x54467A, 0x9D7BFF, 0xD8B4FE, 0xD5C7FF, 0xF8F5FF, 0xADA3C2),
		new Palette("neon_violet", "Neon Violet", 0x06020E, 0x24005A, 0x10061F, 0x1A0A33, 0x6A1FD0, 0xA855F7, 0xFF4DFF, 0xE0B0FF, 0xFFFFFF, 0xB59AD6),
		new Palette("amethyst", "Amethyst", 0x120A1C, 0x47226B, 0x1C1128, 0x2A1A3C, 0x7A4BA3, 0xB26CFF, 0xF0ABFC, 0xE3CCFF, 0xFFFFFF, 0xC2AED6),
		new Palette("purple_galaxy", "Purple Galaxy", 0x03030F, 0x1B0F4A, 0x0D0B1F, 0x161230, 0x3F3396, 0x7C5CFF, 0xF472D0, 0xB9B3FF, 0xFFFFFF, 0xA3A2CF),
		new Palette("lavender_dream", "Lavender Dream", 0x2A2140, 0x7A64A8, 0x33294A, 0x41365E, 0x9B86C9, 0xC4A1FF, 0xFBCFE8, 0xEDE4FF, 0xFFFFFF, 0xD6CAE8),
		new Palette("midnight_purple", "Midnight Purple", 0x020106, 0x0F0820, 0x0A0712, 0x120D1E, 0x33234F, 0x6D3FD6, 0x9B6BFF, 0xAE98E0, 0xF2EEFF, 0x8E82A6),
		new Palette("aurora", "Aurora", 0x050A18, 0x1E1C52, 0x0C1122, 0x141A33, 0x3A4C94, 0x8B6BFF, 0x4DE8D0, 0xA8D8FF, 0xFFFFFF, 0xA3B0CF),
		new Palette("pink_nebula", "Pink Nebula", 0x120512, 0x521048, 0x1E0C1E, 0x2D132C, 0x93388A, 0xE84FD0, 0xA855F7, 0xFFC1F3, 0xFFFFFF, 0xD0A6CB),
		new Palette("ultra_violet", "Ultra Violet", 0x08001C, 0x3B00A0, 0x11042B, 0x1B0842, 0x5B1FE0, 0x7C3AED, 0xC026FF, 0xBFA0FF, 0xFFFFFF, 0xAD9AD9));

	private static Palette current = ALL.get(0);
	private static long updated;

	private Theme() {
	}

	/** Active palette with the accent colors of the color engine applied. Rebuilt a few times per frame at most. */
	public static Palette p() {
		long now = Util.getMillis();
		if (now - updated > 8 || now < updated) {
			updated = now;
			Palette b = byId(VoidConfig.get().theme);
			int a1 = b.accent;
			int a2 = b.accent2;
			switch (VoidConfig.i("theme.mode")) {
				case 1 -> {
					a1 = VoidConfig.i("theme.c1");
					a2 = mix(a1, 0xFFFFFF, 0.35f);
				}
				case 2 -> {
					a1 = VoidConfig.i("theme.c1");
					a2 = VoidConfig.i("theme.c2");
				}
				case 3 -> {
					float h = (now % 100_000_000L) / 9000f * VoidConfig.f("anim.flow");
					a1 = hsv(h, 0.65f, 1f);
					a2 = hsv(h + 0.18f, 0.6f, 1f);
				}
				default -> {
				}
			}
			current = new Palette(b.id, b.name, b.top, b.bottom, b.panel, b.panel2, b.border, a1, a2, b.light, b.text, b.muted);
		}
		return current;
	}

	public static Palette byId(String id) {
		for (Palette p : ALL) {
			if (p.id.equals(id)) {
				return p;
			}
		}
		return ALL.get(0);
	}

	/** Makes the next p() call read the config again. */
	public static void refresh() {
		updated = 0;
	}

	public static int mix(int a, int b, float t) {
		float k = Mth.clamp(t, 0f, 1f);
		int r = Math.round(((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * k);
		int g = Math.round(((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * k);
		int l = Math.round((a & 255) + ((b & 255) - (a & 255)) * k);
		return r << 16 | g << 8 | l;
	}

	public static int argb(int rgb, float alpha) {
		return Math.round(Mth.clamp(alpha, 0f, 1f) * 255f) << 24 | rgb & 0xFFFFFF;
	}

	public static int hsv(float h, float s, float v) {
		return java.awt.Color.HSBtoRGB(h - (float) Math.floor(h), Mth.clamp(s, 0f, 1f), Mth.clamp(v, 0f, 1f)) & 0xFFFFFF;
	}

	public static float[] toHsv(int rgb) {
		return java.awt.Color.RGBtoHSB((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, null);
	}
}
