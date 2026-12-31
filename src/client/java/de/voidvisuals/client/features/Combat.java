package de.voidvisuals.client.features;

import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.vfx.Effects;
import de.voidvisuals.client.vfx.Vfx;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Watches your own hits. It only reads what the game already shows, it never attacks or aims. */
public final class Combat {
	private static int tick;
	private static int targetId = -1;
	private static int targetTick = -1000;
	private static int pendingId = -1;
	private static int pendingTick;
	private static double pendingReach;
	private static int targetHurt;
	private static int ownHurt;
	private static int combo;
	private static int comboTick;
	private static double reach = -1;
	private static final Map<Integer, Integer> HITS = new HashMap<>();
	private static final Map<Integer, Float> HEALTH = new HashMap<>();
	private static final Map<UUID, Integer> POPS = new HashMap<>();

	private Combat() {
	}

	public static void register() {
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && player == Minecraft.getInstance().player) {
				onAttack((LocalPlayer) player, entity);
			}
			return InteractionResult.PASS;
		});
	}

	private static void onAttack(LocalPlayer player, Entity entity) {
		if (!(entity instanceof LivingEntity target)) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		targetId = target.getId();
		targetTick = tick;
		HITS.put(targetId, tick);
		pendingId = targetId;
		pendingTick = tick;
		targetHurt = target.hurtTime;
		Vec3 at = mc.hitResult instanceof EntityHitResult e && e.getEntity() == entity ? e.getLocation() : target.getBoundingBox().getCenter();
		pendingReach = player.getEyePosition().distanceTo(at);

		VoidConfig cfg = VoidConfig.get();
		if (cfg.isOn("vfx_hit")) {
			Vfx.burst(new Vfx.Look("vfx_hit"), target.position().add(0, target.getBbHeight() * 0.6, 0), 14, 0.17, target.getBbWidth() * 0.6);
		}
		Effects.hit(target);
		if (cfg.isOn("mace_fx") && player.getMainHandItem().is(Items.MACE) && player.fallDistance > 1.5 && !player.isFallFlying()) {
			Vfx.Look l = new Vfx.Look("mace_fx");
			Vec3 ground = target.position().add(0, 0.15, 0);
			double power = Math.min(0.75, 0.35 + player.fallDistance * 0.02);
			Vfx.ring(l, ground, 34, power, 0.4);
			Vfx.ring(l, ground, 20, power * 0.55, 0.3);
			Vfx.burst(l, ground.add(0, 0.5, 0), 14, 0.3, 0.4);
		}
		WorldFx.custom(3, target.position());
	}

	/** Called for every entity event 35 (totem used). */
	public static void onTotem(Entity entity) {
		POPS.merge(entity.getUUID(), 1, Integer::sum);
		if (VoidConfig.get().isOn("pop_rings")) {
			WorldFx.popRings(entity);
		}
	}

	public static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		LocalPlayer player = mc.player;
		if (level == null || player == null) {
			HITS.clear();
			HEALTH.clear();
			POPS.clear();
			combo = 0;
			reach = -1;
			targetId = -1;
			return;
		}
		tick++;
		// confirmed hit = the server made the target flash red after our attack
		if (pendingId != -1) {
			if (level.getEntity(pendingId) instanceof LivingEntity t) {
				if (t.hurtTime > targetHurt || t.hurtTime >= 9 || t.isDeadOrDying()) {
					combo++;
					comboTick = tick;
					reach = pendingReach;
					pendingId = -1;
				} else {
					targetHurt = t.hurtTime;
				}
			}
			if (tick - pendingTick > 15) {
				pendingId = -1;
			}
		}
		if (player.hurtTime > ownHurt || tick - comboTick > 60) {
			combo = 0;
		}
		ownHurt = player.hurtTime;

		VoidConfig cfg = VoidConfig.get();
		boolean damage = cfg.isOn("damage_ind");
		boolean onlyMine = damage && VoidConfig.flag("damage_ind.mine");
		Set<Integer> seen = new HashSet<>();
		if (damage) {
			for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(32))) {
				if (e == player) {
					continue;
				}
				seen.add(e.getId());
				float now = Math.max(0f, e.getHealth()) + e.getAbsorptionAmount();
				Float old = HEALTH.put(e.getId(), now);
				Integer hit = HITS.get(e.getId());
				if (old != null && old - now >= 0.1f && (!onlyMine || hit != null && tick - hit < 25)) {
					RandomSource r = level.random;
					float d = old - now;
					String s = "-" + (d == Math.round(d) ? String.valueOf(Math.round(d)) : String.format(java.util.Locale.ROOT, "%.1f", d));
					WorldFx.text(s, e.position().add((r.nextDouble() - 0.5) * 0.7, e.getBbHeight() + 0.25, (r.nextDouble() - 0.5) * 0.7),
						VoidConfig.i("damage_ind.color"), VoidConfig.f("damage_ind.size"), 1100, 0.7f);
				}
			}
			HEALTH.keySet().retainAll(seen);
		}

		Iterator<Map.Entry<Integer, Integer>> it = HITS.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<Integer, Integer> e = it.next();
			if (level.getEntity(e.getKey()) instanceof LivingEntity t && t.isDeadOrDying()) {
				onKill(t);
				it.remove();
			} else if (tick - e.getValue() > 100) {
				it.remove();
			}
		}
	}

	private static void onKill(LivingEntity t) {
		VoidConfig cfg = VoidConfig.get();
		if (cfg.isOn("kill_fx")) {
			WorldFx.kill(t);
		}
		if (cfg.isOn("kill_text")) {
			WorldFx.text(VoidConfig.text("kill_text.text"), t.position().add(0, t.getBbHeight() + 0.6, 0), VoidConfig.i("kill_text.color"), VoidConfig.f("kill_text.size"), 2600, 0.5f);
		}
	}

	// ----- values for the HUD --------------------------------------------------------------------

	public static int combo() {
		return combo;
	}

	public static String reachText() {
		return reach < 0 ? "-" : String.format(java.util.Locale.ROOT, "%.2f m", reach);
	}

	public static String popsText() {
		Minecraft mc = Minecraft.getInstance();
		int own = mc.player == null ? 0 : POPS.getOrDefault(mc.player.getUUID(), 0);
		LivingEntity t = lastTarget();
		return own + (t == null ? "" : " | " + POPS.getOrDefault(t.getUUID(), 0));
	}

	private static LivingEntity lastTarget() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level != null && mc.level.getEntity(targetId) instanceof LivingEntity t ? t : null;
	}

	/** Target for the Target HUD or null. */
	public static LivingEntity target() {
		Minecraft mc = Minecraft.getInstance();
		if (VoidConfig.flag("target_hud.look") && mc.crosshairPickEntity instanceof LivingEntity e && !e.isInvisible()) {
			return e;
		}
		LivingEntity t = lastTarget();
		return t != null && tick - targetTick < VoidConfig.i("target_hud.time") * 20 ? t : null;
	}
}
