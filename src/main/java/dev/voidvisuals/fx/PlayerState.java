package dev.voidvisuals.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;

/**
 * Wird jeden Tick einmal aktualisiert (vor den Features) und liefert den Features
 * fertige Ereignisse: Sprung, Landung, Schaden, Treffer, Kill, CPS.
 */
public final class PlayerState {
    public static final PlayerState I = new PlayerState();

    public long tick;
    public float health;
    public float damageTaken;
    public Vec3 damageSource;
    public boolean onGround;
    public boolean jumped;
    public boolean landed;
    public boolean inWater;
    public boolean enteredWater;
    public double speed;
    public boolean attackPressed;
    public boolean usePressed;

    public LivingEntity target;
    public float lastDealt;
    public boolean hitThisTick;
    public boolean killThisTick;
    public boolean targetWasFalling;
    /** Das Ziel, das in diesem Tick getroffen wurde (auch wenn der Treffer toedlich war). */
    public LivingEntity hitEntity;
    /** Das Ziel, das in diesem Tick getoetet wurde. */
    public LivingEntity killed;
    /** Multi-Kill-Stufe des Kills in diesem Tick (1 = einzelner Kill). */
    public int killMulti;
    public boolean respawned;
    public boolean leveledUp;
    public final KillStreak kills = new KillStreak();

    // ---- Simulierte Ereignisse fuer die Vorschau im Spiel ----
    public static final int SIM_HIT = 1;
    public static final int SIM_KILL = 2;
    public static final int SIM_DAMAGE = 4;
    public static final int SIM_JUMP = 8;
    public static final int SIM_LAND = 16;
    public static final int SIM_SPLASH = 32;
    public static final int SIM_LEVEL = 64;
    public static final int SIM_RESPAWN = 128;
    /** true in dem Tick, in dem ein simuliertes Ereignis laeuft (Statistiken ignorieren ihn). */
    public boolean simulated;
    public boolean simMove;
    public Vec3 eventPos;
    public String eventName = "";
    private int simMask;
    private int simMulti = 1;

    public final ArrayDeque<Long> leftClicks = new ArrayDeque<>();
    public final ArrayDeque<Long> rightClicks = new ArrayDeque<>();

    private float lastHealth;
    private boolean wasOnGround;
    private boolean wasInWater;
    private boolean wasAttack;
    private boolean wasUse;
    private double lastX;
    private double lastZ;
    private float targetLastHealth;
    private int level;

    private PlayerState() {
    }

    /** Merkt ein simuliertes Ereignis fuer das naechste Update vor. */
    public void simulate(int mask, Vec3 pos, String name, int multi) {
        simMask |= mask;
        eventPos = pos;
        eventName = name == null ? "" : name;
        simMulti = Math.max(1, multi);
    }

    /** Trefferpunkt: am echten Ziel oder, in der Vorschau, am simulierten Ort. null, wenn es keinen gibt. */
    public Vec3 hitPoint(double heightFactor) {
        if (hitEntity != null) {
            return hitEntity.position().add(0, hitEntity.getBbHeight() * heightFactor, 0);
        }
        return simulated && eventPos != null ? eventPos.add(0, 1.8 * heightFactor, 0) : null;
    }

    public Vec3 killPos() {
        if (killed != null) {
            return killed.position();
        }
        return simulated ? eventPos : null;
    }

    public String killName() {
        if (killed != null) {
            return killed.getName().getString();
        }
        return simulated ? eventName : "";
    }

    private void applySimulation(LocalPlayer p) {
        if (simMove) {
            speed = 6.0;
        }
        int m = simMask;
        simMask = 0;
        if (m == 0) {
            return;
        }
        simulated = true;
        if ((m & (SIM_HIT | SIM_KILL)) != 0) {
            hitThisTick = true;
            lastDealt = 7.5f;
            targetWasFalling = true;
        }
        if ((m & SIM_KILL) != 0) {
            killThisTick = true;
            killMulti = simMulti;
        }
        if ((m & SIM_DAMAGE) != 0) {
            damageTaken = 4f;
            damageSource = p.position().subtract(p.getLookAngle().multiply(3, 0, 3));
        }
        jumped |= (m & SIM_JUMP) != 0;
        landed |= (m & SIM_LAND) != 0;
        enteredWater |= (m & SIM_SPLASH) != 0;
        leveledUp |= (m & SIM_LEVEL) != 0;
        respawned |= (m & SIM_RESPAWN) != 0;
    }

    public int cpsLeft() {
        return leftClicks.size();
    }

    public int cpsRight() {
        return rightClicks.size();
    }

    public void update(Minecraft mc) {
        simulated = false;
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            tick = 0;
            target = null;
            leftClicks.clear();
            rightClicks.clear();
            respawned = false;
            leveledUp = false;
            hitEntity = null;
            killed = null;
            return;
        }
        boolean first = tick == 0;
        tick++;

        lastHealth = first ? p.getHealth() : health;
        health = p.getHealth();
        damageTaken = Math.max(0f, lastHealth - health);
        respawned = !first && lastHealth <= 0f && health > 0f;
        if (health <= 0f && lastHealth > 0f) {
            kills.onDeath();
        }
        int lvl = p.experienceLevel;
        leveledUp = !first && lvl > level;
        level = lvl;
        if (damageTaken > 0f) {
            DamageSource src = p.getLastDamageSource();
            damageSource = src == null ? null : src.getSourcePosition();
        }

        wasOnGround = first ? p.onGround() : onGround;
        onGround = p.onGround();
        jumped = wasOnGround && !onGround && p.getDeltaMovement().y > 0.2;
        landed = !wasOnGround && onGround;

        wasInWater = first ? p.isInWater() : inWater;
        inWater = p.isInWater();
        enteredWater = !wasInWater && inWater;

        double dx = p.getX() - (first ? p.getX() : lastX);
        double dz = p.getZ() - (first ? p.getZ() : lastZ);
        speed = Math.sqrt(dx * dx + dz * dz) * 20.0;
        lastX = p.getX();
        lastZ = p.getZ();

        long now = System.currentTimeMillis();
        wasAttack = attackPressed;
        wasUse = usePressed;
        attackPressed = mc.options.keyAttack.isDown();
        usePressed = mc.options.keyUse.isDown();
        if (attackPressed && !wasAttack) {
            leftClicks.add(now);
        }
        if (usePressed && !wasUse) {
            rightClicks.add(now);
        }
        while (!leftClicks.isEmpty() && now - leftClicks.peekFirst() > 1000) {
            leftClicks.pollFirst();
        }
        while (!rightClicks.isEmpty() && now - rightClicks.peekFirst() > 1000) {
            rightClicks.pollFirst();
        }

        updateTarget(mc, p);
        applySimulation(p);
    }

    private void updateTarget(Minecraft mc, LocalPlayer p) {
        hitThisTick = false;
        killThisTick = false;
        hitEntity = null;
        killed = null;
        lastDealt = 0f;

        if (target != null) {
            float h = target.getHealth();
            if (h < targetLastHealth) {
                lastDealt = targetLastHealth - h;
                hitThisTick = true;
                hitEntity = target;
                targetWasFalling = p.fallDistance > 0f && !p.onGround();
            }
            if (h <= 0f || !target.isAlive()) {
                killThisTick = hitThisTick;
                if (killThisTick) {
                    killed = target;
                    killMulti = kills.onKill(System.currentTimeMillis());
                }
                target = null;
            } else {
                targetLastHealth = h;
            }
        }

        Entity looked = mc.crosshairPickEntity;
        if (looked instanceof LivingEntity living && living != target) {
            target = living;
            targetLastHealth = living.getHealth();
        } else if (target != null && (p.distanceTo(target) > 8f)) {
            target = null;
        }
    }
}
