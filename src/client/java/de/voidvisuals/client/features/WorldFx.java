package de.voidvisuals.client.features;

import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.ui.Theme;
import de.voidvisuals.client.vfx.Effects;
import de.voidvisuals.client.vfx.Lines;
import de.voidvisuals.client.vfx.Vfx;
import de.voidvisuals.client.vfx.VfxPreview;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** All effects inside the world. Particles are spawned per tick, labels and boxes are drawn per frame. */
public final class WorldFx {
	private record FloatingText(String text, Vec3 pos, int color, float size, long born, int life, float rise) {
	}

	private record Bolt(List<Vec3> points, int color, long born) {
	}

	private record Ring(int entity, int step) {
	}

	private static final class Meteor {
		Vec3 pos;
		Vec3 dir;
		int left;
	}

	private static final List<FloatingText> TEXTS = new ArrayList<>();
	private static final List<Bolt> BOLTS = new ArrayList<>();
	private static final List<Ring> RINGS = new ArrayList<>();
	private static final List<Meteor> METEORS = new ArrayList<>();
	private static int ticks;
	private static boolean wasOnGround = true;
	private static boolean wasSneaking;
	private static boolean wasSprinting;

	private WorldFx() {
	}

	public static void text(String s, Vec3 pos, int color, float size, int life, float rise) {
		if (!s.isBlank() && TEXTS.size() < 60) {
			TEXTS.add(new FloatingText(s, pos, color, size, Util.getMillis(), life, rise));
		}
	}

	public static void popRings(Entity e) {
		for (int i = 0; i < 4; i++) {
			RINGS.add(new Ring(e.getId(), i * 3));
		}
	}

	public static void kill(LivingEntity t) {
		Vfx.Look l = new Vfx.Look("kill_fx");
		Vec3 mid = t.position().add(0, t.getBbHeight() * 0.5, 0);
		switch (VoidConfig.i("kill_fx.type")) {
			case 0 -> {
				RandomSource r = t.level().random;
				List<Vec3> pts = new ArrayList<>();
				Vec3 p = t.position().add((r.nextDouble() - 0.5) * 3, 14, (r.nextDouble() - 0.5) * 3);
				for (int i = 0; i < 12; i++) {
					pts.add(p);
					Vec3 to = t.position().subtract(p).scale(1.0 / (12 - i));
					p = p.add(to).add((r.nextDouble() - 0.5) * 1.1, 0, (r.nextDouble() - 0.5) * 1.1);
				}
				pts.add(t.position());
				BOLTS.add(new Bolt(pts, l.c1, Util.getMillis()));
				Vfx.ring(l, t.position().add(0, 0.1, 0), 22, 0.35, 0.2);
				Vfx.burst(l, t.position().add(0, 0.3, 0), 16, 0.25, 0.2);
			}
			case 1 -> Vfx.burst(l, mid, 40, 0.32, 0.2);
			case 2 -> {
				for (int i = 0; i < 3; i++) {
					Vfx.ring(l, t.position().add(0, 0.2 + i * t.getBbHeight() * 0.45, 0), 20, 0.24 + 0.06 * i, 0.3);
				}
			}
			default -> {
				RandomSource r = t.level().random;
				for (int i = l.count(26, r); i > 0; i--) {
					Vfx.spawn(l, t.getX() + (r.nextDouble() - 0.5) * t.getBbWidth(), t.getY() + r.nextDouble() * t.getBbHeight(), t.getZ() + (r.nextDouble() - 0.5) * t.getBbWidth(),
						0, 0.06 + r.nextDouble() * 0.08, 0, 34, 0f, 0.98f);
				}
			}
		}
	}

	public static void blockBroken(BlockPos pos) {
		if (VoidConfig.get().isOn("break_fx")) {
			Vfx.burst(new Vfx.Look("break_fx"), Vec3.atCenterOf(pos), 12, 0.12, 0.3);
		}
	}

	/** Custom effect. trigger: 0 sneak, 1 sprint, 2 jump, 3 hit, 4 timer. */
	public static void custom(int trigger, Vec3 at) {
		if (!VoidConfig.get().isOn("vfx_custom") || VoidConfig.i("vfx_custom.trigger") != trigger) {
			return;
		}
		Vfx.Look l = new Vfx.Look("vfx_custom");
		Minecraft mc = Minecraft.getInstance();
		RandomSource r = mc.level.random;
		Vec3 mid = at.add(0, 1.1, 0);
		double yaw = Math.toRadians(mc.player.getYRot());
		Vec3 right = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
		int n = l.count(30, r);
		switch (VoidConfig.i("vfx_custom.pattern")) {
			case 0 -> {
				for (int i = 0; i < n; i++) {
					Vfx.spawn(l, at.x, at.y + 0.2, at.z, r.nextGaussian() * 0.06, 0.28 + r.nextDouble() * 0.16, r.nextGaussian() * 0.06, 30, 0.7f, 0.98f);
				}
			}
			case 1 -> Vfx.ring(l, at.add(0, 0.15, 0), 30, 0.26, 0.3);
			case 2 -> {
				for (int i = 0; i < n; i++) {
					double u = i / (double) n;
					double a = u * Math.PI * 6;
					Vfx.spawn(l, at.x + Math.cos(a) * 0.9, at.y + u * 2.2, at.z + Math.sin(a) * 0.9, 0, 0.02, 0, 24, 0f, 0.95f);
				}
			}
			case 3, 4 -> {
				boolean heart = VoidConfig.i("vfx_custom.pattern") == 3;
				Vec3 front = mid.add(new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)).scale(1.8)).add(0, 0.3, 0);
				for (int i = 0; i < n; i++) {
					double a = Math.PI * 2 * i / n;
					double px;
					double py;
					if (heart) {
						px = 16 * Math.pow(Math.sin(a), 3) / 17.0;
						py = (13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) / 17.0;
					} else {
						float[] q = VfxPreview.star(i / (float) n);
						px = q[0];
						py = -q[1];
					}
					Vec3 d = right.scale(px * 0.7).add(0, py * 0.7, 0);
					Vfx.spawn(l, front.x + d.x, front.y + d.y, front.z + d.z, d.x * 0.02, d.y * 0.02, d.z * 0.02, 26, 0f, 0.98f);
				}
			}
			default -> Vfx.burst(l, mid, 34, 0.16, 0.9);
		}
	}

	// ----- per tick ------------------------------------------------------------------------------

	public static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		LocalPlayer p = mc.player;
		if (level == null || p == null) {
			Effects.tick(mc);
			TEXTS.clear();
			BOLTS.clear();
			RINGS.clear();
			METEORS.clear();
			return;
		}
		if (mc.isPaused()) {
			return;
		}
		ticks++;
		Effects.tick(mc);
		VoidConfig cfg = VoidConfig.get();
		RandomSource r = level.random;
		double dx = p.getX() - p.xo;
		double dz = p.getZ() - p.zo;
		boolean moving = dx * dx + dz * dz > 0.0004;

		if (wasOnGround && !p.onGround() && p.getDeltaMovement().y > 0.1) {
			if (cfg.isOn("jump_rings")) {
				Vfx.ring(new Vfx.Look("jump_rings"), new Vec3(p.getX(), p.getY() + 0.08, p.getZ()), 22, 0.15, 0.35);
			}
			custom(2, p.position());
		}
		wasOnGround = p.onGround();
		if (p.isShiftKeyDown() && !wasSneaking) {
			custom(0, p.position());
		}
		wasSneaking = p.isShiftKeyDown();
		if (p.isSprinting() && !wasSprinting) {
			custom(1, p.position());
		}
		wasSprinting = p.isSprinting();
		if (ticks % 20 == 0) {
			custom(4, p.position());
		}

		if (cfg.isOn("vfx_trail") && moving && p.onGround()) {
			Vfx.Look l = new Vfx.Look("vfx_trail");
			for (int i = l.count(2.5, r); i > 0; i--) {
				Vfx.spawn(l, p.getX() + (r.nextDouble() - 0.5) * 0.5, p.getY() + 0.08 + r.nextDouble() * 0.1, p.getZ() + (r.nextDouble() - 0.5) * 0.5, 0, 0.012, 0, 22, 0f, 0.95f);
			}
		}
		if (cfg.isOn("vfx_aura")) {
			aura(mc, p, r);
		}
		if (cfg.isOn("world_dust")) {
			Vfx.Look l = new Vfx.Look("world_dust");
			for (int i = l.count(1.6, r); i > 0; i--) {
				Vfx.spawn(l, p.getX() + (r.nextDouble() - 0.5) * 20, p.getY() + r.nextDouble() * 7 - 1, p.getZ() + (r.nextDouble() - 0.5) * 20,
					(r.nextDouble() - 0.5) * 0.03, 0.012, (r.nextDouble() - 0.5) * 0.03, 70, 0f, 0.99f);
			}
		}
		if (cfg.isOn("drop_effects")) {
			Vfx.Look l = new Vfx.Look("drop_effects");
			float scale = VoidConfig.get().isOn("floor_items") ? VoidConfig.f("floor_items.scale") : 1f;
			int left = 48;
			for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(VoidConfig.num("drop_effects.range")))) {
				if (left-- <= 0) {
					break;
				}
				for (int i = l.count(0.45, r); i > 0; i--) {
					double s = 0.6 * Math.max(0.6, scale);
					Vfx.spawn(l, e.getX() + (r.nextDouble() - 0.5) * s, e.getY() + 0.1 + r.nextDouble() * 0.5 * scale, e.getZ() + (r.nextDouble() - 0.5) * s, 0, 0.018, 0, 22, 0f, 0.97f);
				}
			}
		}
		if (cfg.isOn("vfx_projectile")) {
			Vfx.Look l = null;
			for (Entity e : level.entitiesForRendering()) {
				if (e instanceof Projectile q && q.getOwner() == p) {
					Vec3 now = e.position();
					Vec3 old = new Vec3(e.xo, e.yo, e.zo);
					double d = now.distanceTo(old);
					if (d < 0.05 || d > 12) {
						continue;
					}
					l = l == null ? new Vfx.Look("vfx_projectile") : l;
					int n = l.count(3 + d, r);
					for (int i = 0; i < n; i++) {
						Vec3 at = old.lerp(now, (i + r.nextDouble()) / n);
						Vfx.spawn(l, at.x, at.y + 0.1, at.z, 0, 0, 0, 16, 0f, 0.95f);
					}
				}
			}
		}
		if (cfg.isOn("sky_fx")) {
			sky(p, r);
		} else {
			METEORS.clear();
		}
		for (int i = RINGS.size() - 1; i >= 0; i--) {
			Ring q = RINGS.get(i);
			if (q.step > 0) {
				RINGS.set(i, new Ring(q.entity, q.step - 1));
				continue;
			}
			RINGS.remove(i);
			Entity e = level.getEntity(q.entity);
			if (e != null) {
				Vfx.ring(new Vfx.Look("pop_rings"), e.position().add(0, e.getBbHeight() * (0.15 + 0.25 * (i % 4)), 0), 26, 0.24, 0.35);
			}
		}
	}

	private static void aura(Minecraft mc, LocalPlayer p, RandomSource r) {
		Vfx.Look l = new Vfx.Look("vfx_aura");
		int type = VoidConfig.i("vfx_aura.type");
		if (type >= 2 && type != 3 && mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		double t = ticks * 0.22 * l.speed;
		double h = p.getBbHeight();
		switch (type) {
			case 0 -> {
				int n = l.count(3, r);
				for (int i = 0; i < n; i++) {
					double a = t + Math.PI * 2 * i / n;
					Vfx.spawn(l, p.getX() + Math.cos(a) * 0.95, p.getY() + h * (0.5 + 0.35 * Math.sin(t * 0.5 + i * 2)), p.getZ() + Math.sin(a) * 0.95, 0, 0, 0, 13, 0f, 0.9f);
				}
			}
			case 1 -> {
				int n = l.count(3, r);
				for (int i = 0; i < n; i++) {
					double u = (t * 0.12 + i / (double) n) % 1.0;
					double a = u * Math.PI * 4 + t * 0.5;
					Vfx.spawn(l, p.getX() + Math.cos(a) * 0.85, p.getY() + u * (h + 0.3), p.getZ() + Math.sin(a) * 0.85, 0, 0.01, 0, 15, 0f, 0.95f);
				}
			}
			case 2 -> {
				int n = l.count(4, r);
				for (int i = 0; i < n; i++) {
					double a = t * 1.3 + Math.PI * 2 * i / n;
					Vfx.spawn(l, p.getX() + Math.cos(a) * 0.38, p.getY() + h + 0.28, p.getZ() + Math.sin(a) * 0.38, 0, 0, 0, 9, 0f, 0.9f);
				}
			}
			case 3 -> {
				for (int i = l.count(4, r); i > 0; i--) {
					double a = r.nextDouble() * Math.PI * 2;
					Vfx.spawn(l, p.getX() + Math.cos(a) * 0.6, p.getY() + 0.05, p.getZ() + Math.sin(a) * 0.6, -Math.cos(a) * 0.012, 0.055 + r.nextDouble() * 0.03, -Math.sin(a) * 0.012, 20, 0f, 0.98f);
				}
			}
			default -> {
				double yaw = Math.toRadians(p.yBodyRot);
				Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw));
				Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
				double flap = 0.8 + 0.2 * Math.sin(ticks * 0.18 * l.speed);
				for (int i = l.count(14, r); i > 0; i--) {
					// five feathers on each side, fanned out from the shoulder
					int feather = r.nextInt(5);
					double u = Math.sqrt(r.nextDouble());
					double side = r.nextBoolean() ? 1 : -1;
					double angle = Math.toRadians(58 - feather * 24);
					double len = (1.55 - Math.abs(feather - 1) * 0.2) * u;
					double out = 0.1 + Math.cos(angle) * len * flap;
					double up = h * 0.70 + Math.sin(angle) * len;
					Vec3 at = p.position().add(back.scale(0.28 + u * 0.3)).add(right.scale(side * out)).add(0, up, 0);
					Vfx.spawn(l, at.x, at.y, at.z, 0, 0, 0, 5, 0f, 0.9f);
				}
			}
		}
	}

	private static void sky(LocalPlayer p, RandomSource r) {
		Vfx.Look l = new Vfx.Look("sky_fx");
		if (METEORS.size() < 6 && r.nextFloat() < 0.035f * l.amount) {
			Meteor m = new Meteor();
			double a = r.nextDouble() * Math.PI * 2;
			m.pos = p.position().add((r.nextDouble() - 0.5) * 90, 34 + r.nextDouble() * 18, (r.nextDouble() - 0.5) * 90);
			m.dir = new Vec3(Math.cos(a) * 1.5, -0.55, Math.sin(a) * 1.5).scale(l.speed);
			m.left = 26;
			METEORS.add(m);
		}
		METEORS.removeIf(m -> m.left-- <= 0);
		for (Meteor m : METEORS) {
			for (int i = 0; i < 4; i++) {
				Vec3 at = m.pos.add(m.dir.scale(i / 4.0));
				Vfx.spawn(big(l), at.x, at.y, at.z, 0, 0, 0, 16, 0f, 0.9f);
			}
			m.pos = m.pos.add(m.dir);
		}
	}

	private static Vfx.Look big(Vfx.Look l) {
		return new Vfx.Look(l, 5f);
	}

	// ----- per frame -----------------------------------------------------------------------------

	private static TextGizmo.Style style(int rgb, float alpha, float scale) {
		return TextGizmo.Style.forColorAndCentered(Theme.argb(rgb, alpha)).withScale(scale);
	}

	/** Runs while the world is prepared for drawing. Boxes are depth tested, so nothing shows through walls except waypoints. */
	public static void frame(Minecraft mc, float partial) {
		ClientLevel level = mc.level;
		LocalPlayer p = mc.player;
		if (level == null || p == null) {
			return;
		}
		VoidConfig cfg = VoidConfig.get();
		long now = Util.getMillis();
		try (Gizmos.TemporaryCollection ignored = mc.levelRenderer.collectPerFrameGizmos()) {
			Lines.frame(mc);
			Effects.frame(mc, partial);
			kills(now);
			if (mc.options.hideGui) {
				// F1 hides names, boxes and marks, the effects stay for pictures and videos
				return;
			}
			TEXTS.removeIf(t -> now - t.born > t.life);
			for (FloatingText t : TEXTS) {
				float u = (now - t.born) / (float) t.life;
				float pop = Math.min(1f, u * 9f);
				Gizmos.billboardText(t.text, t.pos.add(0, t.rise * (1 - (1 - u) * (1 - u)), 0), style(t.color, Math.min(1f, (1f - u) * 2.5f), 0.34f * t.size * pop)).setAlwaysOnTop();
			}
			AABB near = p.getBoundingBox().inflate(48);
			if (cfg.isOn("tnt_timer")) {
				for (PrimedTnt e : level.getEntitiesOfClass(PrimedTnt.class, near)) {
					float s = Math.max(0f, (e.getFuse() - partial) / 20f);
					Gizmos.billboardText(String.format(java.util.Locale.ROOT, "%.1f", s), e.getPosition(partial).add(0, e.getBbHeight() + 0.35, 0),
						style(Theme.mix(0xFF3B5C, 0x8CFF9E, s / 4f), 1f, 0.6f * VoidConfig.f("tnt_timer.size")));
				}
			}
			if (cfg.isOn("item_labels")) {
				int left = 40;
				float drop = cfg.isOn("floor_items") ? VoidConfig.f("floor_items.scale") : 1f;
				for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(VoidConfig.num("item_labels.range")))) {
					if (left-- <= 0) {
						break;
					}
					ItemStack s = e.getItem();
					Integer c = s.getRarity().color().getColor();
					Gizmos.billboardText(s.getHoverName().getString() + (s.getCount() > 1 ? " x" + s.getCount() : ""), e.getPosition(partial).add(0, 0.45 + 0.35 * drop, 0),
						style(c == null ? 0xFFFFFF : c, 1f, 0.32f * VoidConfig.f("item_labels.size")));
				}
			}
			if (cfg.isOn("item_highlight")) {
				int min = VoidConfig.i("item_highlight.min");
				for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(VoidConfig.num("item_highlight.range")))) {
					if (e.getItem().getRarity().ordinal() >= min) {
						Integer col = e.getItem().getRarity().color().getColor();
						int c = col == null ? 0xFFFFFF : col;
						Vec3 at = e.getPosition(partial);
						float k = 0.75f + 0.25f * (float) Math.sin(now * 0.005);
						// a little above the ground, otherwise fill and floor fight for the same place and flicker
						AABB q = new AABB(at.x - 0.3, at.y + 0.01, at.z - 0.3, at.x + 0.3, at.y + 0.63, at.z + 0.3);
						Gizmos.cuboid(q, GizmoStyle.fill(Theme.argb(c, 0.12f * k)));
						Lines.box(q, c, k, 2.5f);
						Lines.seg(at.add(0, 0.63, 0), at.add(0, 2.6, 0), c, 0.55f * k, 3f, 0);
					}
				}
			}
			if (cfg.isOn("hitboxes")) {
				int who = VoidConfig.i("hitboxes.who");
				double range = VoidConfig.num("hitboxes.range");
				for (Entity e : level.entitiesForRendering()) {
					boolean ok = who == 0 || who == 1 && e instanceof Player || who == 2 && e instanceof LivingEntity && !(e instanceof Player) || who == 3 && e instanceof ItemEntity;
					if (!ok || e.isInvisible() || e.distanceToSqr(p) > range * range || e == p && mc.options.getCameraType().isFirstPerson()) {
						continue;
					}
					Lines.box(e.getBoundingBox().move(e.getPosition(partial).subtract(e.position())), VoidConfig.i("hitboxes.color"), 1f, VoidConfig.f("hitboxes.width"));
				}
			}
			if (cfg.isOn("block_outline") && mc.hitResult instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK) {
				VoxelShape shape = level.getBlockState(b.getBlockPos()).getShape(level, b.getBlockPos());
				float fill = VoidConfig.f("block_outline.fill");
				if (!shape.isEmpty() && fill > 0.01f) {
					Gizmos.cuboid(shape.bounds().move(b.getBlockPos()).inflate(0.003), GizmoStyle.fill(Theme.argb(outlineColor(), fill)));
				}
				if (!shape.isEmpty() && ownOutline()) {
					BlockPos at = b.getBlockPos();
					double[] along = {0};
					shape.forAllEdges((x0, y0, z0, x1, y1, z1) -> {
						Vec3 mid = shape.bounds().getCenter();
						Vec3 from = new Vec3(x0, y0, z0);
						Vec3 to = new Vec3(x1, y1, z1);
						// slightly bigger than the block, so the line never sinks into it
						from = mid.add(from.subtract(mid).scale(1.004)).add(at.getX(), at.getY(), at.getZ());
						to = mid.add(to.subtract(mid).scale(1.004)).add(at.getX(), at.getY(), at.getZ());
						Lines.seg(from, to, outlineColor(), 1f, VoidConfig.f("block_outline.width"), along[0]);
						along[0] += from.distanceTo(to);
					});
				}
			}
			if (cfg.isOn("waypoints") && !cfg.isOn("streamer")) {
				Waypoints.frame(mc, p, partial);
			}
		}
	}

	/** Lightning of the kill effect. */
	private static void kills(long now) {
		BOLTS.removeIf(b -> now - b.born > 420);
		for (Bolt b : BOLTS) {
			float u = (now - b.born) / 420f;
			float a = (1f - u) * (0.65f + 0.35f * (float) Math.sin(now * 0.09));
			Lines.path(b.points, i -> b.color, i -> 0.4f * a, 13f);
			Lines.path(b.points, i -> Theme.mix(b.color, 0xFFFFFF, 0.7f), i -> a, 4f);
		}
	}

	/** Light and movement need own lines, a plain outline is still drawn by the game. */
	public static boolean ownOutline() {
		return VoidConfig.f("lines.glow") > 0.03f || VoidConfig.i("lines.anim") > 0 || VoidConfig.f("lines.opacity") < 0.99f;
	}

	public static int outlineColor() {
		return VoidConfig.flag("block_outline.rainbow") ? Theme.hsv((Util.getMillis() % 1_000_000L) / 5000f, 0.6f, 1f) : VoidConfig.i("block_outline.color");
	}
}
