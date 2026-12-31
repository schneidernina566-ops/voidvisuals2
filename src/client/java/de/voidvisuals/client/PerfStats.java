package de.voidvisuals.client;

import de.voidvisuals.client.vfx.Lines;
import de.voidvisuals.client.vfx.Vfx;
import java.util.Arrays;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;

/** Measures every frame for the Performance Center and changes game options for "Render optimization". */
public final class PerfStats {
	private static final int SIZE = 1200;
	/** Length of the last frames in nanoseconds. */
	private static final long[] FRAMES = new long[SIZE];
	private static int count;
	private static int at;
	private static long lastFrame;

	/** Frames per second, one value for every half second of the last minute. */
	private static final float[] HISTORY = new float[120];
	private static int historyAt;
	private static int historyCount;
	private static long bucketStart;
	private static int bucket;

	private PerfStats() {
	}

	/** Called once per drawn frame. */
	public static void frame() {
		long now = System.nanoTime();
		long d = now - lastFrame;
		if (lastFrame != 0 && d < 200_000) {
			// menu and HUD report the same frame
			return;
		}
		if (lastFrame != 0 && d < 2_000_000_000L) {
			FRAMES[at] = d;
			at = (at + 1) % SIZE;
			count = Math.min(SIZE, count + 1);
		}
		lastFrame = now;
		bucket++;
		if (bucketStart == 0) {
			bucketStart = now;
			bucket = 0;
		} else if (now - bucketStart >= 500_000_000L) {
			HISTORY[historyAt] = bucket * 1e9f / (now - bucketStart);
			historyAt = (historyAt + 1) % HISTORY.length;
			historyCount = Math.min(HISTORY.length, historyCount + 1);
			bucketStart = now;
			bucket = 0;
		}
	}

	/** Average length of the last frames in milliseconds. */
	public static float frameTime() {
		int n = Math.min(count, 60);
		long sum = 0;
		for (int i = 1; i <= n; i++) {
			sum += FRAMES[Math.floorMod(at - i, SIZE)];
		}
		return n == 0 ? 0 : sum / (float) n / 1e6f;
	}

	public static float averageFps() {
		long sum = 0;
		for (int i = 0; i < count; i++) {
			sum += FRAMES[i];
		}
		return sum == 0 ? 0 : count * 1e9f / sum;
	}

	/** Frame rate of the slowest hundredth of all frames. Shows stutter that the average hides. */
	public static float low() {
		if (count < 20) {
			return 0;
		}
		long[] s = Arrays.copyOf(FRAMES, count);
		Arrays.sort(s);
		int n = Math.max(1, count / 100);
		long sum = 0;
		for (int i = 0; i < n; i++) {
			sum += s[count - 1 - i];
		}
		return n * 1e9f / sum;
	}

	/** Frame rate over time, oldest first. */
	public static float[] history() {
		float[] r = new float[historyCount];
		for (int i = 0; i < historyCount; i++) {
			r[i] = HISTORY[Math.floorMod(historyAt - historyCount + i, HISTORY.length)];
		}
		return r;
	}

	public static void reset() {
		count = 0;
		at = 0;
		historyCount = 0;
		historyAt = 0;
		lastFrame = 0;
		bucketStart = 0;
		bucket = 0;
	}

	/** Label and value of everything the renderer reports. */
	public static String[][] render(Minecraft mc) {
		Runtime rt = Runtime.getRuntime();
		var w = mc.getWindow();
		boolean world = mc.level != null;
		return new String[][] {
			{"Resolution", w.getWidth() + " x " + w.getHeight()},
			{"Memory", (rt.totalMemory() - rt.freeMemory()) / 1048576L + " / " + rt.maxMemory() / 1048576L + " MB"},
			{"View distance", mc.options.getEffectiveRenderDistance() + " Chunks"},
			{"Drawn chunk parts", world ? String.valueOf(mc.levelRenderer.countRenderedSections()) : "-"},
			{"Entities", world ? String.valueOf(mc.level.getEntityCount()) : "-"},
			{"Particles in the game", world ? mc.particleEngine.countParticles() : "-"},
			{"Particles of Void Visuals", String.valueOf(Vfx.alive())},
			{"Lines of Void Visuals", String.valueOf(Lines.count())}};
	}

	// ----- profiles --------------------------------------------------------------------------------

	/** 0 = low end, 1 = balanced, 2 = high quality. */
	public static void profile(int kind) {
		VoidConfig.put("perf.mode", kind);
		VoidConfig.put("perf.particles", kind == 0 ? 800 : kind == 1 ? 3000 : 6000);
		VoidConfig.put("perf.animation", kind == 0 ? 0 : 1);
		VoidConfig.put("perf.background", kind == 0 ? 2 : 0);
		VoidConfig.put("theme.blur", kind == 0 ? 0 : 1);
		VoidConfig.put("lines.fast", kind == 0 ? 1 : 0);
		VoidConfig.put("cosmetics.fast", kind == 0 ? 1 : 0);
		VoidConfig.put("cosmetics.particles", kind == 0 ? 0 : kind == 1 ? 2 : 3);
		VoidConfig.put("cosmetics.animation", kind == 0 ? 0 : kind == 1 ? 2 : 3);
		VoidConfig.put("perf.render", kind == 0 ? 1 : 0);
	}

	/** The profile the present settings belong to, -1 when they were changed by hand. */
	public static int activeProfile() {
		int mode = VoidConfig.i("perf.mode");
		int particles = VoidConfig.i("perf.particles");
		boolean render = VoidConfig.flag("perf.render");
		int back = VoidConfig.i("perf.background");
		return mode == 0 && particles == 800 && render && back == 2 ? 0 : mode == 1 && particles == 3000 && !render && back == 0 ? 1 : mode == 2 && particles == 6000 && !render && back == 0 ? 2 : -1;
	}

	// ----- game options ----------------------------------------------------------------------------

	/**
	 * Lowers expensive options of the game while "Render optimization" is on. The old values are written into the
	 * settings file first, so they come back even after a crash.
	 */
	public static void tick(Minecraft mc) {
		var saved = VoidConfig.get().gameOptions;
		boolean want = VoidConfig.flag("perf.render");
		if (want == !saved.isEmpty()) {
			return;
		}
		Options o = mc.options;
		if (want) {
			saved.put("shadows", String.valueOf(o.entityShadows().get()));
			saved.put("clouds", o.cloudStatus().get().name());
			saved.put("blend", String.valueOf(o.biomeBlendRadius().get()));
			saved.put("particles", o.particles().get().name());
			saved.put("entities", String.valueOf(o.entityDistanceScaling().get()));
			saved.put("leaves", String.valueOf(o.cutoutLeaves().get()));
			o.entityShadows().set(false);
			o.cloudStatus().set(CloudStatus.OFF);
			o.biomeBlendRadius().set(0);
			o.particles().set(ParticleStatus.DECREASED);
			o.entityDistanceScaling().set(Math.min(0.75, o.entityDistanceScaling().get()));
			o.cutoutLeaves().set(false);
		} else {
			try {
				back(o.entityShadows(), Boolean.valueOf(saved.get("shadows")));
				back(o.cloudStatus(), CloudStatus.valueOf(saved.get("clouds")));
				back(o.biomeBlendRadius(), Integer.valueOf(saved.get("blend")));
				back(o.particles(), ParticleStatus.valueOf(saved.get("particles")));
				back(o.entityDistanceScaling(), Double.valueOf(saved.get("entities")));
				back(o.cutoutLeaves(), Boolean.valueOf(saved.get("leaves")));
			} catch (RuntimeException e) {
				de.voidvisuals.VoidVisuals.LOGGER.warn("Some game options could not be restored: {}", e.toString());
			}
			saved.clear();
		}
		o.save();
		VoidConfig.save();
	}

	private static <T> void back(OptionInstance<T> option, T value) {
		option.set(value);
	}

}
