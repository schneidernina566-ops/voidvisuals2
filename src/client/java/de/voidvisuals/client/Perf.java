package de.voidvisuals.client;

import net.minecraft.client.Minecraft;

/** Quality level. Can lower the amount of effects by itself while the game is slow. */
public final class Perf {
	private static float auto = 1f;
	private static int ticks;

	private Perf() {
	}

	public static void tick(Minecraft mc) {
		if (++ticks % 20 != 0) {
			return;
		}
		if (!VoidConfig.flag("perf.auto") || mc.level == null) {
			auto = 1f;
			return;
		}
		int limit = mc.options.framerateLimit().get();
		int fps = mc.getFps();
		if (fps < Math.min(40, limit * 0.7)) {
			auto = Math.max(0.35f, auto - 0.15f);
		} else if (fps > Math.min(60, limit * 0.85)) {
			auto = Math.min(1f, auto + 0.1f);
		}
	}

	public static boolean low() {
		return VoidConfig.i("perf.mode") == 0;
	}

	/** Most particles of this mod that may exist at the same time. */
	public static int particleLimit() {
		return VoidConfig.i("perf.particles");
	}

	/** 0 = few and simple animations, 1 = normal. */
	public static float motion() {
		return switch (VoidConfig.i("perf.animation")) {
			case 0 -> 0.5f;
			default -> 1f;
		};
	}

	public static float auto() {
		return auto;
	}

	/** Multiplier for the number of particles. */
	public static float factor() {
		return auto * switch (VoidConfig.i("perf.mode")) {
			case 0 -> 0.4f;
			case 2 -> 1.6f;
			default -> 1f;
		};
	}
}
