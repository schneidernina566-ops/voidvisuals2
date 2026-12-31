package de.voidvisuals.client.cosmetics;

import java.util.List;

/** Place on the body. One cosmetic per place can be worn at the same time. */
public enum Slot {
	CAPE("cape", "Capes", "Cape", "cape", Opt.WIDTH, Opt.LENGTH, Opt.SHAPE, Opt.MODE, Opt.GRAD, Opt.C1, Opt.C2, Opt.C3, Opt.FLOW, Opt.OPACITY, Opt.GLOW, Opt.SPEED, Opt.SOFT, Opt.WIND, Opt.FX),
	HAT("hat", "Hats", "Hat", "hat"),
	WINGS("wings", "Wings", "Wings", "wings", Opt.SIZE, Opt.FLAP, Opt.SPREAD, Opt.X, Opt.Y, Opt.Z, Opt.PITCH, Opt.MODE, Opt.GRAD, Opt.C1, Opt.C2, Opt.C3, Opt.FLOW, Opt.TINT, Opt.OPACITY, Opt.GLOW, Opt.SPEED, Opt.FX),
	BACK("back", "Back Accessories", "Back", "backpack"),
	PET("pet", "Shoulder Pets", "Pet", "paw", Opt.SIDE, Opt.SIZE, Opt.X, Opt.Y, Opt.Z, Opt.YAW, Opt.MODE, Opt.GRAD, Opt.C1, Opt.C2, Opt.C3, Opt.FLOW, Opt.TINT, Opt.OPACITY, Opt.GLOW, Opt.SPEED, Opt.SWAY, Opt.FX),
	HEAD("head", "Head Accessories", "Accessory", "glasses"),
	MASK("mask", "Masks", "Mask", "mask"),
	BANDANA("bandana", "Bandanas", "Bandana", "bandana"),
	TRAIL("trail", "Trails", "Trail", "trail", Opt.SIZE, Opt.DENSITY, Opt.LIFE, Opt.SPEED, Opt.MODE, Opt.C1, Opt.C2, Opt.C3, Opt.FLOW, Opt.OPACITY, Opt.GLOW),
	AURA("aura", "Auras", "Aura", "aura", Opt.STYLE, Opt.SIZE, Opt.INTENSITY, Opt.DENSITY, Opt.SPEED, Opt.OPACITY, Opt.GROUND, Opt.MODE, Opt.C1, Opt.C2, Opt.C3, Opt.FLOW);

	public final String id;
	public final String title;
	public final String one;
	public final String icon;
	public final List<Opt> opts;

	Slot(String id, String title, String one, String icon, Opt... opts) {
		this.id = id;
		this.title = title;
		this.one = one;
		this.icon = icon;
		this.opts = opts.length > 0 ? List.of(opts) : List.of(Opt.SIZE, Opt.X, Opt.Y, Opt.Z, Opt.PITCH, Opt.YAW, Opt.ROLL, Opt.MODE, Opt.GRAD, Opt.C1, Opt.C2, Opt.C3, Opt.FLOW, Opt.TINT, Opt.OPACITY, Opt.GLOW, Opt.SPEED, Opt.SWAY, Opt.FX);
	}

	public boolean onHead() {
		return this == HAT || this == HEAD || this == MASK || this == BANDANA;
	}

	/** Slots that are filled with 3D models. */
	public boolean model() {
		return this != CAPE && this != TRAIL && this != AURA;
	}

	public static Slot byId(String id) {
		for (Slot s : values()) {
			if (s.id.equals(id)) {
				return s;
			}
		}
		return null;
	}
}
