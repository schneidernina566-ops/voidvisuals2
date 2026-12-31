package de.voidvisuals.client.hud;

import de.voidvisuals.client.VoidConfig;
import java.util.Locale;
import net.minecraft.client.Minecraft;

/** Time spent in worlds, since the game was started and in total since this mod counts. */
public final class PlayTime {
	private static int session;
	private static int ticks;

	private PlayTime() {
	}

	public static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null || mc.isPaused()) {
			return;
		}
		if (++ticks % 20 == 0) {
			session++;
			VoidConfig cfg = VoidConfig.get();
			cfg.playedSeconds++;
			if (session % 300 == 0) {
				VoidConfig.save();
			}
		}
	}

	public static long session() {
		return session;
	}

	static String text() {
		long total = VoidConfig.get().playedSeconds;
		return switch (VoidConfig.i("playtime.mode")) {
			case 1 -> format(total);
			case 2 -> format(session) + " | " + format(total);
			default -> format(session);
		};
	}

	public static String format(long s) {
		return s >= 3600 ? String.format(Locale.ROOT, "%d:%02d h", s / 3600, s / 60 % 60) : String.format(Locale.ROOT, "%d:%02d min", s / 60, s % 60);
	}
}
