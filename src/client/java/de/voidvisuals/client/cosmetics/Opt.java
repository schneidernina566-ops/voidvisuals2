package de.voidvisuals.client.cosmetics;

import static de.voidvisuals.client.Setting.choice;
import static de.voidvisuals.client.Setting.color;
import static de.voidvisuals.client.Setting.percent;
import static de.voidvisuals.client.Setting.slider;
import static de.voidvisuals.client.Setting.toggle;

import de.voidvisuals.client.Setting;

/** Everything that can be changed on a single cosmetic. */
public enum Opt {
	SIZE(slider("size", "Size", 0.4, 2.5, 0.05, 1, "x")),
	WIDTH(slider("width", "Width", 0.6, 1.5, 0.05, 1, "x")),
	LENGTH(slider("length", "Length", 0.5, 1.4, 0.05, 1, "x")),
	SHAPE(choice("shape", "Shape", 0, "Straight", "Rounded", "Swallowtail", "Pointed", "Torn", "Wavy")),
	SIDE(choice("side", "Position", 0, "Left shoulder", "Right shoulder", "Floating beside you")),
	STYLE(choice("style", "Animation style", 0, "Classic", "Orbit", "Spiral", "Rising", "Pulse")),
	X(slider("x", "Left / right", -10, 10, 0.25, 0, "px")),
	Y(slider("y", "Up / down", -10, 10, 0.25, 0, "px")),
	Z(slider("z", "Front / back", -10, 10, 0.25, 0, "px")),
	PITCH(slider("pitch", "Tilt forward", -180, 180, 5, 0, "°")),
	YAW(slider("yaw", "Turn", -180, 180, 5, 0, "°")),
	ROLL(slider("roll", "Tilt sideways", -180, 180, 5, 0, "°")),
	MODE(choice("mode", "Colors", 0, "Original", "Own colors", "Theme", "Rainbow", "Own gradient")),
	GRAD(choice("grad", "Direction of the gradient", 0, "Top to bottom", "Left to right", "Diagonal", "From the middle")),
	C1(color("c1", "Color 1", 0x8B35FF)),
	C2(color("c2", "Color 2", 0xE879F9)),
	C3(color("c3", "Color 3", 0x38BDF8)),
	FLOW(toggle("flow", "Moving gradient", true)),
	TINT(percent("tint", "Color strength", 0, 1, 1)),
	OPACITY(percent("opacity", "Opacity", 0.1, 1, 1)),
	GLOW(percent("glow", "Glow", 0, 2, 1)),
	SPEED(slider("speed", "Animation speed", 0, 3, 0.1, 1, "x")),
	FLAP(percent("flap", "Wing beat", 0, 2, 1)),
	SPREAD(percent("spread", "Opening of the wings", 0.2, 1.4, 1)),
	SWAY(percent("sway", "Swinging parts", 0, 2, 1)),
	SOFT(percent("soft", "Softness of the cloth", 0, 1, 0.5)),
	WIND(percent("wind", "Wind", 0, 2, 0.6)),
	FX(percent("fx", "Effects", 0, 2, 1)),
	DENSITY(percent("density", "Particle density", 0, 2, 1)),
	INTENSITY(percent("intensity", "Intensity", 0.1, 2, 1)),
	LIFE(slider("life", "Length of the trail", 0.3, 3, 0.1, 1.2, "s")),
	GROUND(toggle("ground", "Circle on the ground", true));

	public final Setting set;

	Opt(Setting set) {
		this.set = set;
		set.id = "cosmetic." + set.key;
	}

	public static Opt byKey(String key) {
		for (Opt o : values()) {
			if (o.set.key.equals(key)) {
				return o;
			}
		}
		return null;
	}
}
