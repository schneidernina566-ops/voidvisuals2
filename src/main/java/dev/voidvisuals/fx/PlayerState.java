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

    public int cpsLeft() {
        return leftClicks.size();
    }

    public int cpsRight() {
        return rightClicks.size();
    }

    public void update(Minecraft mc) {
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
