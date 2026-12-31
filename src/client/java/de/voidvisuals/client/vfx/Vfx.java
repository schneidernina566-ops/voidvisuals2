package de.voidvisuals.client.vfx;

import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.Modules;
import de.voidvisuals.client.Perf;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Spawns the colored particles of all effects and keeps their number limited. */
public final class Vfx {
	/** The look of one effect, read once per use. */
	public static final class Look {
		public final String shape;
		public final int mode;
		public final int c1;
		public final int c2;
		public final float amount;
		public final float speed;
		public final float size;
		public final float glow;
		public final float opacity;
		public final int quality;

		public Look(String id) {
			shape = Modules.SHAPE_FILES[VoidConfig.i(id + ".shape")];
			mode = VoidConfig.i(id + ".mode");
			Theme.Palette p = Theme.p();
			c1 = mode == 0 ? p.accent() : VoidConfig.i(id + ".c1");
			c2 = mode == 0 ? p.accent2() : mode == 1 ? c1 : VoidConfig.i(id + ".c2");
			amount = VoidConfig.f(id + ".amount");
			speed = VoidConfig.f(id + ".speed");
			size = VoidConfig.f(id + ".size");
			glow = VoidConfig.f(id + ".glow");
			opacity = VoidConfig.f(id + ".opacity");
			quality = VoidConfig.i(id + ".quality");
		}

		/** Same look with bigger particles, for effects far away. */
		public Look(Look o, float bigger) {
			shape = o.shape;
			mode = o.mode;
			c1 = o.c1;
			c2 = o.c2;
			amount = o.amount;
			speed = o.speed;
			size = o.size * bigger;
			glow = o.glow;
			opacity = o.opacity;
			quality = o.quality;
		}

		/** Look without settings, used by the trails of the cosmetics. */
		public Look(String shape, int mode, int c1, int c2, float amount, float speed, float size, float glow, float opacity, int quality) {
			this.shape = shape;
			this.mode = mode;
			this.c1 = c1;
			this.c2 = c2;
			this.amount = amount;
			this.speed = speed;
			this.size = size;
			this.glow = glow;
			this.opacity = opacity;
			this.quality = quality;
		}

		public int color(float t) {
			return mode == 3 ? Theme.hsv(t, 0.6f, 1f) : Theme.mix(c1, c2, t);
		}

		/** Number of particles for a base value, with amount, quality and performance applied. */
		public int count(double base, RandomSource random) {
			double exact = base * amount * Perf.factor() * (quality == 0 ? 0.5 : quality == 2 ? 1.6 : 1.0);
			int whole = (int) exact;
			return whole + (random.nextDouble() < exact - whole ? 1 : 0);
		}
	}

	/** Pictures that must not turn around. */
	private static final java.util.Set<String> UPRIGHT = java.util.Set.of("heart", "bolt", "flame", "note");
	private static int budget;
	private static int spawnedTotal;

	private Vfx() {
	}

	/** Limits how many particles can appear per tick. */
	public static void tick() {
		budget = Math.round(140 * Perf.factor());
	}

	/** For tests: number of particles spawned since the game started. */
	public static int spawnedTotal() {
		return spawnedTotal;
	}

	public static void spawn(Look look, double x, double y, double z, double vx, double vy, double vz, int life, float gravity, float drag) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || budget <= 0) {
			return;
		}
		budget--;
		spawnedTotal++;
		RandomSource r = mc.level.random;
		boolean rainbow = look.mode == 3;
		int from = rainbow ? r.nextInt(256) : look.c1;
		TextureAtlas atlas = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
		int ticks = Math.max(3, Math.round(life * (0.75f + 0.5f * r.nextFloat())));
		float size = 0.11f * look.size * (0.75f + 0.5f * r.nextFloat());
		double s = look.speed;
		if (look.glow > 0.05f && look.quality > 0 && !Perf.low()) {
			mc.particleEngine.add(new VoidParticle(mc.level, x, y, z, vx * s, vy * s, vz * s, atlas.getSprite(id("soft")),
				from, look.c2, rainbow, true, 0.42f * look.glow * look.opacity, size * 3.4f, ticks, gravity, drag, false));
		}
		boolean spinning = !UPRIGHT.contains(look.shape);
		mc.particleEngine.add(new VoidParticle(mc.level, x, y, z, vx * s, vy * s, vz * s, atlas.getSprite(id(look.shape)),
			from, look.c2, rainbow, look.glow > 0.05f, look.opacity, size, ticks, gravity, drag, spinning));
	}

	private static Identifier id(String name) {
		return Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, name);
	}

	// ----- patterns ------------------------------------------------------------------------------

	public static void burst(Look l, Vec3 at, double base, double power, double radius) {
		RandomSource r = Minecraft.getInstance().level.random;
		for (int i = l.count(base, r); i > 0; i--) {
			Vec3 d = new Vec3(r.nextGaussian(), r.nextGaussian() * 0.8 + 0.25, r.nextGaussian()).normalize();
			double v = power * (0.5 + r.nextDouble() * 0.7);
			spawn(l, at.x + d.x * radius, at.y + d.y * radius, at.z + d.z * radius, d.x * v, d.y * v, d.z * v, 18, 0.15f, 0.9f);
		}
	}

	/** Flat ring that grows outwards. */
	public static void ring(Look l, Vec3 at, double base, double power, double radius) {
		RandomSource r = Minecraft.getInstance().level.random;
		int n = l.count(base, r);
		double turn = r.nextDouble() * Math.PI * 2;
		for (int i = 0; i < n; i++) {
			double a = turn + Math.PI * 2 * i / n;
			double cx = Math.cos(a);
			double cz = Math.sin(a);
			spawn(l, at.x + cx * radius, at.y, at.z + cz * radius, cx * power, 0.004, cz * power, 16, 0f, 0.9f);
		}
	}
}
