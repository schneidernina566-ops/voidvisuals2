package de.voidvisuals.client.badges;

import de.voidvisuals.client.ui.Theme;

/** One badge. official: only KINGPIGGY17 can give it to somebody. */
public record Badge(String id, String name, String icon, int c1, int c2, int anim, boolean official) {
	/** How a badge moves. */
	public static final String[] ANIMATIONS = {"Still", "Pulse", "Shine", "Color flow", "Rainbow"};
	/** Symbols players may use for their own badges. The symbols of official badges are not in this list. */
	public static final String[] ICONS = {"star", "bolt", "flame", "moon", "paw", "skull", "note", "leaf", "eye"};
	public static final String[] ICON_NAMES = {"Star", "Bolt", "Flame", "Moon", "Paw", "Skull", "Note", "Leaf", "Eye"};
	/** Order of the pictures in tools/make_badges.py. */
	private static final String[] ORDER = {"creator", "developer", "admin", "premium", "supporter", "partner", "early", "star", "bolt", "flame", "moon", "paw", "skull", "note", "leaf", "eye"};
	public static final int FRAMES = 8;

	public static final Badge CREATOR = new Badge("creator", "Creator", "creator", 0xFFFFFF, 0xFFD36B, 2, true);
	/** Shown in the HUD editor when the player has no badge yet. */
	public static final Badge EXAMPLE = new Badge("example", "Your badge", "star", 0xC084FC, 0xF0ABFC, 2, false);
	/** All official kinds, best first. */
	public static final java.util.List<Badge> OFFICIAL = java.util.List.of(CREATOR,
		new Badge("developer", "Developer", "developer", 0x38BDF8, 0x818CF8, 2, true), new Badge("admin", "Administrator", "admin", 0xF43F5E, 0xFB7185, 1, true),
		new Badge("partner", "Partner", "partner", 0x34D399, 0x22D3EE, 3, true), new Badge("premium", "Premium", "premium", 0xC084FC, 0xF472B6, 2, true),
		new Badge("supporter", "Supporter", "supporter", 0xF472B6, 0xFDA4AF, 1, true), new Badge("early", "Early Access", "early", 0xFBBF24, 0xFDE68A, 2, true));

	public static Badge official(String id) {
		for (Badge b : OFFICIAL) {
			if (b.id.equals(id)) {
				return b;
			}
		}
		return null;
	}

	public boolean creator() {
		return icon.equals("creator");
	}

	private int index() {
		for (int i = 0; i < ORDER.length; i++) {
			if (ORDER[i].equals(icon)) {
				return i;
			}
		}
		return 7;
	}

	/** Color for names and text at this moment. */
	public int color(float t) {
		return switch (anim) {
			case 1 -> Theme.mix(c1, 0xFFFFFF, 0.22f + 0.22f * (float) Math.sin(t * 3.2));
			case 3 -> Theme.mix(c1, c2, 0.5f + 0.5f * (float) Math.sin(t * 1.8));
			case 4 -> Theme.hsv(t * 0.15f, 0.55f, 1f);
			default -> creator() ? c2 : c1;
		};
	}

	/** Color the picture is multiplied with. The creator badge brings its own colors. */
	int tint(float t) {
		return creator() ? 0xFFFFFF : color(t);
	}

	/** Light runs over the badge once in a while. */
	int frame(float t) {
		if (anim != 2 && anim != 4) {
			return 0;
		}
		int step = (int) (t * 12f) % (creator() ? 26 : 38);
		return creator() ? step < 16 ? step / 2 : 0 : step < FRAMES ? step : 0;
	}

	/** Letter of this picture in the badge fonts. */
	char letter(float t) {
		return (char) (0xE000 + index() * 16 + frame(t));
	}
}
