package dev.voidvisuals.fx;

import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.feature.FloatSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Eine Klasse fuer alle Partikel-Features. Welches Ereignis die Partikel ausloest, bestimmt
 * der {@link Trigger}. Alles laeuft rein clientseitig ueber ClientLevel.addParticle.
 */
public final class ParticleFeature extends Feature {
    public enum Trigger { WALK, JUMP, LAND, SPLASH, HIT, CRIT_HIT, KILL, MINING, PLACE, SWING, TORCH, AMBIENT }

    private static final String[] TYPES = {"CRIT", "ENCHANTED_HIT", "FLAME", "SOUL_FIRE_FLAME", "END_ROD", "HEART",
            "HAPPY_VILLAGER", "CLOUD", "FIREWORK", "ELECTRIC_SPARK", "GLOW", "SNOWFLAKE", "SMOKE", "POOF"};

    private final Trigger trigger;
    private final ChoiceSetting type;
    private final FloatSetting amount = add(new FloatSetting("Menge", 6f, 1f, 40f));
    private final FloatSetting spread = add(new FloatSetting("Streuung", 0.3f, 0.05f, 1.5f));

    public ParticleFeature(String id, String name, String description, Category category,
                           Trigger trigger, String defaultType) {
        super(id, name, description, category);
        this.trigger = trigger;
        int idx = 0;
        for (int i = 0; i < TYPES.length; i++) {
            if (TYPES[i].equals(defaultType)) {
                idx = i;
            }
        }
        this.type = add(new ChoiceSetting("Partikel", idx, TYPES));
    }

    private static ParticleOptions resolve(String name) {
        return switch (name) {
            case "ENCHANTED_HIT" -> ParticleTypes.ENCHANTED_HIT;
            case "FLAME" -> ParticleTypes.FLAME;
            case "SOUL_FIRE_FLAME" -> ParticleTypes.SOUL_FIRE_FLAME;
            case "END_ROD" -> ParticleTypes.END_ROD;
            case "HEART" -> ParticleTypes.HEART;
            case "HAPPY_VILLAGER" -> ParticleTypes.HAPPY_VILLAGER;
            case "CLOUD" -> ParticleTypes.CLOUD;
            case "FIREWORK" -> ParticleTypes.FIREWORK;
            case "ELECTRIC_SPARK" -> ParticleTypes.ELECTRIC_SPARK;
            case "GLOW" -> ParticleTypes.GLOW;
            case "SNOWFLAKE" -> ParticleTypes.SNOWFLAKE;
            case "SMOKE" -> ParticleTypes.SMOKE;
            case "POOF" -> ParticleTypes.POOF;
            default -> ParticleTypes.CRIT;
        };
    }

    private void burst(Minecraft mc, Vec3 at, int count, double up) {
        if (mc.level == null) {
            return;
        }
        ParticleOptions particle = resolve(type.selected());
        double s = spread.get();
        var rnd = mc.level.random;
        for (int i = 0; i < count; i++) {
            mc.level.addParticle(particle,
                    at.x + (rnd.nextDouble() - 0.5) * s, at.y + rnd.nextDouble() * s * 0.5, at.z + (rnd.nextDouble() - 0.5) * s,
                    (rnd.nextDouble() - 0.5) * 0.15, up + rnd.nextDouble() * 0.1, (rnd.nextDouble() - 0.5) * 0.15);
        }
    }

    @Override
    protected void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            return;
        }
        PlayerState s = PlayerState.I;
        int n = (int) amount.get().floatValue();
        Vec3 feet = p.position();

        switch (trigger) {
            case WALK -> {
                if (s.onGround && s.speed > 1.0 && s.tick % 2 == 0) {
                    burst(mc, feet, Math.max(1, n / 3), 0.02);
                }
            }
            case JUMP -> {
                if (s.jumped) {
                    burst(mc, feet, n, 0.05);
                }
            }
            case LAND -> {
                if (s.landed) {
                    burst(mc, feet, n, 0.03);
                }
            }
            case SPLASH -> {
                if (s.enteredWater) {
                    burst(mc, feet.add(0, 0.6, 0), n, 0.15);
                }
            }
            case HIT -> {
                if (s.hitThisTick && s.hitEntity != null) {
                    burst(mc, s.hitEntity.position().add(0, s.hitEntity.getBbHeight() * 0.6, 0), n, 0.05);
                }
            }
            case CRIT_HIT -> {
                if (s.hitThisTick && s.targetWasFalling && s.hitEntity != null) {
                    burst(mc, s.hitEntity.position().add(0, s.hitEntity.getBbHeight() * 0.7, 0), n * 2, 0.1);
                }
            }
            case KILL -> {
                if (s.killThisTick) {
                    LivingEntity last = s.killed;
                    Vec3 at = last != null ? last.position() : p.position().add(p.getLookAngle().scale(2));
                    burst(mc, at.add(0, 0.8, 0), n * 3, 0.12);
                }
            }
            case MINING -> {
                if (s.attackPressed && mc.hitResult instanceof BlockHitResult bhr
                        && bhr.getType() == HitResult.Type.BLOCK && s.tick % 3 == 0) {
                    burst(mc, bhr.getLocation(), Math.max(1, n / 2), 0.03);
                }
            }
            case PLACE -> {
                if (s.usePressed && s.tick % 6 == 0 && mc.hitResult instanceof BlockHitResult bhr
                        && bhr.getType() == HitResult.Type.BLOCK && p.getMainHandItem().getItem() != Items.AIR) {
                    burst(mc, bhr.getLocation(), n, 0.04);
                }
            }
            case SWING -> {
                if (p.swinging) {
                    Vec3 look = p.getLookAngle();
                    Vec3 at = p.getEyePosition().add(look.scale(1.4)).add(0, -0.3, 0);
                    burst(mc, at, Math.max(1, n / 2), 0.0);
                }
            }
            case TORCH -> {
                if ((p.getMainHandItem().is(Items.TORCH) || p.getOffhandItem().is(Items.TORCH)
                        || p.getMainHandItem().is(Items.SOUL_TORCH)) && s.tick % 2 == 0) {
                    Vec3 look = p.getLookAngle();
                    Vec3 at = p.getEyePosition().add(look.scale(0.7)).add(0, -0.45, 0);
                    burst(mc, at, 1, 0.02);
                }
            }
            case AMBIENT -> {
                if (s.tick % 6 == 0) {
                    var rnd = mc.level.random;
                    Vec3 at = p.position().add((rnd.nextDouble() - 0.5) * 14, rnd.nextDouble() * 4, (rnd.nextDouble() - 0.5) * 14);
                    burst(mc, at, 1, 0.01);
                }
            }
        }
    }

    public Trigger getTrigger() {
        return trigger;
    }
}
