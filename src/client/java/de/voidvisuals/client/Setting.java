package de.voidvisuals.client;

/** One option of a module. The value lives in {@link VoidConfig} under "module.key". */
public final class Setting {
	public enum Type { SLIDER, TOGGLE, CHOICE, COLOR, TEXT }

	public final Type type;
	public final String key;
	public final String label;
	public double min;
	public double max = 1;
	public double step = 1;
	public double def;
	public String unit = "";
	public String defText = "";
	public String[] choices = {};
	/** Full id "module.key", set when the module is registered. */
	public String id;

	private Setting(Type type, String key, String label) {
		this.type = type;
		this.key = key;
		this.label = label;
	}

	public static Setting slider(String key, String label, double min, double max, double step, double def, String unit) {
		Setting s = new Setting(Type.SLIDER, key, label);
		s.min = min;
		s.max = max;
		s.step = step;
		s.def = def;
		s.unit = unit;
		return s;
	}

	/** 0.0 - max, shown as percent. */
	public static Setting percent(String key, String label, double min, double max, double def) {
		return slider(key, label, min, max, 0.05, def, "%");
	}

	public static Setting toggle(String key, String label, boolean def) {
		Setting s = new Setting(Type.TOGGLE, key, label);
		s.def = def ? 1 : 0;
		return s;
	}

	public static Setting choice(String key, String label, int def, String... choices) {
		Setting s = new Setting(Type.CHOICE, key, label);
		s.choices = choices;
		s.max = choices.length - 1;
		s.def = def;
		return s;
	}

	public static Setting color(String key, String label, int def) {
		Setting s = new Setting(Type.COLOR, key, label);
		s.max = 0xFFFFFF;
		s.def = def;
		return s;
	}

	public static Setting text(String key, String label, String def) {
		Setting s = new Setting(Type.TEXT, key, label);
		s.defText = def;
		return s;
	}

	/** Forces a value into the allowed range and onto the step grid. */
	public double clean(double v) {
		if (Double.isNaN(v)) {
			return def;
		}
		if (type == Type.SLIDER && step > 0) {
			v = Math.round(v / step) * step;
		} else {
			v = Math.round(v);
		}
		return Math.max(min, Math.min(max, v));
	}

	public String format(double v) {
		if (unit.equals("%%")) {
			// the value itself is already a percentage
			return Math.round(v) + "%";
		}
		if (unit.equals("%")) {
			return Math.round(v * 100) + "%";
		}
		String n = step >= 1 ? String.valueOf(Math.round(v)) : String.format(java.util.Locale.ROOT, step >= 0.1 ? "%.1f" : "%.2f", v);
		return unit.equals("x") ? "x" + n : unit.isEmpty() ? n : n + " " + unit;
	}
}
