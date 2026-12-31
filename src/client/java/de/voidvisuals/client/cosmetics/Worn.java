package de.voidvisuals.client.cosmetics;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

/** Attached to the render state of a player: what to draw and how it moves in this frame. */
public final class Worn {
	public static final RenderStateDataKey<Worn> KEY = RenderStateDataKey.create(() -> "Void Visuals cosmetics");

	final Outfit outfit;
	final Motion.Pose pose;
	/** The menu shows every part, even if it is switched off for the world. */
	final boolean menu;
	/** 0 near .. 1 at the edge of the visible range. */
	final float far;

	Worn(Outfit outfit, Motion.Pose pose, boolean menu, float far) {
		this.outfit = outfit;
		this.pose = pose;
		this.menu = menu;
		this.far = far;
	}

	/** True when this place is filled and visible. */
	public boolean shows(Slot s) {
		return outfit.get(s) != null && (menu || Cosmetics.visible(s));
	}
}
