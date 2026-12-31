package de.voidvisuals.client.hud;

import de.voidvisuals.client.Lang;
import java.util.ArrayDeque;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/** Quality of the connection, measured from the time signal every server sends once per second. */
public final class NetStats {
	private static final ArrayDeque<Long> SIGNALS = new ArrayDeque<>();
	private static long lastTime = Long.MIN_VALUE;
	private static long lastAt;
	private static final ArrayDeque<Double> TPS = new ArrayDeque<>();

	private NetStats() {
	}

	/** gameTime: age of the world in ticks. */
	public static void timeSignal(long gameTime) {
		long now = Util.getMillis();
		if (lastTime != Long.MIN_VALUE && gameTime > lastTime && now > lastAt) {
			double tps = (gameTime - lastTime) * 1000.0 / (now - lastAt);
			if (gameTime - lastTime <= 200) {
				TPS.addLast(Math.min(20.0, tps));
			}
			while (TPS.size() > 8) {
				TPS.pollFirst();
			}
		}
		lastTime = gameTime;
		lastAt = now;
		SIGNALS.addLast(now);
		while (SIGNALS.size() > 8) {
			SIGNALS.pollFirst();
		}
	}

	public static void reset() {
		SIGNALS.clear();
		TPS.clear();
		lastTime = Long.MIN_VALUE;
		lastAt = 0;
	}

	/** Ticks per second of the server, -1 while it is not known. */
	public static double tps() {
		return TPS.size() < 2 ? -1 : TPS.stream().mapToDouble(d -> d).average().orElse(-1);
	}

	static String tpsText() {
		double t = tps();
		return t < 0 ? "..." : String.format(Locale.ROOT, "%.1f", t);
	}

	/** Seconds without any sign of the server. */
	public static double silence() {
		return lastAt == 0 || Minecraft.getInstance().isPaused() ? 0 : (Util.getMillis() - lastAt) / 1000.0;
	}

	static String text(int ping) {
		double silent = silence();
		if (silent > 3) {
			return Lang.tr("No answer") + " " + String.format(Locale.ROOT, "%.0f s", silent);
		}
		String q = ping > 250 || tps() >= 0 && tps() < 12 ? "Bad" : ping > 110 || tps() >= 0 && tps() < 17.5 ? "Medium quality" : "Good";
		return Lang.tr(q) + " | " + tpsText() + " TPS";
	}
}
