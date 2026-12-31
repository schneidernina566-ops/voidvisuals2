package de.voidvisuals.client.features;

import java.util.Locale;

/** Small calculator: + - * / ^ ( ) and % for percent. */
public final class Calculator {
	private final String s;
	private int i;

	private Calculator(String s) {
		this.s = s.replace(" ", "").replace(',', '.').replace('x', '*').replace(':', '/');
	}

	/** Result as text, or null when the input is not a complete calculation. */
	public static String solve(String input) {
		if (input.isBlank() || input.length() > 100) {
			return null;
		}
		try {
			Calculator c = new Calculator(input);
			double v = c.sum();
			if (c.i != c.s.length() || Double.isNaN(v) || Double.isInfinite(v)) {
				return null;
			}
			return v == Math.rint(v) && Math.abs(v) < 1e15 ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.4f", v).replaceAll("0+$", "");
		} catch (RuntimeException e) {
			return null;
		}
	}

	/** "3 x 64 + 12" for whole numbers bigger than one stack, otherwise "". */
	public static String stacks(String result) {
		if (result == null || !result.matches("\\d{2,12}")) {
			return "";
		}
		long v = Long.parseLong(result);
		return v <= 64 ? "" : v / 64 + " x 64" + (v % 64 == 0 ? "" : " + " + v % 64);
	}

	private boolean eat(char c) {
		if (i < s.length() && s.charAt(i) == c) {
			i++;
			return true;
		}
		return false;
	}

	private double sum() {
		double v = product();
		while (true) {
			if (eat('+')) {
				v += product();
			} else if (eat('-')) {
				v -= product();
			} else {
				return v;
			}
		}
	}

	private double product() {
		double v = power();
		while (true) {
			if (eat('*')) {
				v *= power();
			} else if (eat('/')) {
				v /= power();
			} else {
				return v;
			}
		}
	}

	private double power() {
		double v = unary();
		return eat('^') ? Math.pow(v, power()) : v;
	}

	private double unary() {
		if (eat('-')) {
			return -unary();
		}
		double v;
		if (eat('(')) {
			v = sum();
			if (!eat(')')) {
				throw new IllegalArgumentException();
			}
		} else {
			int from = i;
			while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) {
				i++;
			}
			v = Double.parseDouble(s.substring(from, i));
		}
		return eat('%') ? v / 100 : v;
	}
}
