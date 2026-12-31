package de.voidvisuals.client.cosmetics;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.voidvisuals.client.Setting;
import de.voidvisuals.client.ui.Theme;
import java.util.Map;

/** The options of one cosmetic. Values that were never changed follow the default of the cosmetic. */
public final class Options {
	private static final Opt[] ALL = Opt.values();

	public final Cosmetic of;
	private final double[] v = new double[ALL.length];
	private final boolean[] own = new boolean[ALL.length];

	public Options(Cosmetic of) {
		this.of = of;
		for (Opt o : ALL) {
			v[o.ordinal()] = of.def(o);
		}
	}

	public double get(Opt o) {
		return v[o.ordinal()];
	}

	public float f(Opt o) {
		return (float) v[o.ordinal()];
	}

	public int i(Opt o) {
		return (int) v[o.ordinal()];
	}

	public boolean on(Opt o) {
		return v[o.ordinal()] > 0.5;
	}

	public void put(Opt o, double value) {
		double c = o.set.clean(value);
		v[o.ordinal()] = c;
		own[o.ordinal()] = Math.abs(c - of.def(o)) > 1e-6;
	}

	public boolean changed() {
		for (boolean b : own) {
			if (b) {
				return true;
			}
		}
		return false;
	}

	public void reset() {
		for (Opt o : ALL) {
			v[o.ordinal()] = of.def(o);
			own[o.ordinal()] = false;
		}
	}

	public Options copy() {
		Options c = new Options(of);
		System.arraycopy(v, 0, c.v, 0, v.length);
		System.arraycopy(own, 0, c.own, 0, own.length);
		return c;
	}

	/** First color after the color mode is applied. */
	public int c1(float time) {
		return switch (i(Opt.MODE)) {
			case 1 -> i(Opt.C1);
			case 2 -> Theme.p().accent();
			case 3 -> Paint.rainbow(time * 0.12f);
			default -> (int) of.def(Opt.C1);
		};
	}

	public int c2(float time) {
		return switch (i(Opt.MODE)) {
			case 1 -> i(Opt.C2);
			case 2 -> Theme.p().accent2();
			case 3 -> Paint.rainbow(time * 0.12f + 0.22f);
			default -> (int) of.def(Opt.C2);
		};
	}

	/** Two cosmetics with the same number can share one texture. */
	public int look() {
		int mode = i(Opt.MODE);
		int h = mode;
		if (mode == 1) {
			h = h * 31 + i(Opt.C1);
			h = h * 31 + i(Opt.C2);
		} else if (mode == 2) {
			h = h * 31 + Theme.p().accent();
			h = h * 31 + Theme.p().accent2();
		}
		return mode == 0 ? i(Opt.SHAPE) * 97 : (h * 31 + (int) (get(Opt.TINT) * 100)) * 31 + i(Opt.SHAPE) * 97;
	}

	public JsonObject save() {
		JsonObject json = new JsonObject();
		for (Opt o : ALL) {
			if (own[o.ordinal()]) {
				json.addProperty(o.set.key, v[o.ordinal()]);
			}
		}
		return json;
	}

	/** Reads saved values. Unknown or broken entries are skipped. */
	public Options load(JsonObject json) {
		for (Map.Entry<String, JsonElement> e : json.entrySet()) {
			Opt o = Opt.byKey(e.getKey());
			if (o != null && e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber()) {
				put(o, e.getValue().getAsDouble());
			}
		}
		return this;
	}

	public String format(Opt o) {
		Setting s = o.set;
		return s.type == Setting.Type.SLIDER ? s.format(get(o)) : "";
	}
}
