package de.voidvisuals.client.cosmetics;

import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The turnable player in the menu. It has the own skin and moves like in the world, including the cape physics. */
public final class Doll {
	public static final String[] ACTIONS = {"Stand", "Walk", "Run", "Jump", "Fly", "Sneak"};
	private static Supplier<PlayerSkin> lookup;

	/** Rotation in degrees, 0 = face to the viewer. */
	public float yaw = 20;
	public float pitch = -6;
	public float zoom = 1;
	public int action;
	private float shownYaw = 20;
	private float shownZoom = 1;
	private float walk;
	private float amount;
	private float time;
	private float height;
	private final Motion motion = new Motion();

	public static PlayerSkin skin() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			return mc.player.getSkin();
		}
		if (lookup == null) {
			lookup = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
		}
		return lookup.get();
	}

	static AvatarRenderState state(float ticks) {
		AvatarRenderState s = new AvatarRenderState();
		Minecraft mc = Minecraft.getInstance();
		s.entityType = EntityType.PLAYER;
		s.skin = skin();
		s.lightCoords = 0xF000F0;
		s.ageInTicks = ticks;
		s.scale = 1;
		s.ageScale = 1;
		s.pose = Pose.STANDING;
		s.boundingBoxWidth = 0.6f;
		s.boundingBoxHeight = 1.8f;
		s.eyeHeight = 1.62f;
		s.showHat = mc.options.isModelPartEnabled(PlayerModelPart.HAT);
		s.showJacket = mc.options.isModelPartEnabled(PlayerModelPart.JACKET);
		s.showLeftPants = mc.options.isModelPartEnabled(PlayerModelPart.LEFT_PANTS_LEG);
		s.showRightPants = mc.options.isModelPartEnabled(PlayerModelPart.RIGHT_PANTS_LEG);
		s.showLeftSleeve = mc.options.isModelPartEnabled(PlayerModelPart.LEFT_SLEEVE);
		s.showRightSleeve = mc.options.isModelPartEnabled(PlayerModelPart.RIGHT_SLEEVE);
		s.showCape = mc.options.isModelPartEnabled(PlayerModelPart.CAPE);
		return s;
	}

	/**
	 * Draws the player. focus: height in blocks above the ground that is in the middle of the picture,
	 * size: GUI pixels per block. mx, my: the head follows the mouse a little.
	 */
	public void draw(GuiGraphics g, Outfit outfit, int x0, int y0, int x1, int y1, float size, float focus, float mx, float my, float dt) {
		if (x1 - x0 < 4 || y1 - y0 < 4) {
			return;
		}
		dt = Math.max(0.0005f, Math.min(0.1f, dt));
		time += dt;
		shownYaw += (yaw - shownYaw) * Math.min(1, dt * 14);
		shownZoom += (zoom - shownZoom) * Math.min(1, dt * 12);
		float want = action == 1 ? 0.62f : action == 2 ? 1 : action == 5 ? 0.25f : 0;
		amount += (want - amount) * Math.min(1, dt * 8);
		walk += amount * dt * (action == 2 ? 21 : 17);
		AvatarRenderState s = state(time * 20);
		s.bodyRot = 180 + shownYaw;
		s.walkAnimationPos = walk;
		s.walkAnimationSpeed = amount;
		float lookX = Math.max(-1, Math.min(1, mx));
		float back = (float) Math.cos(Math.toRadians(shownYaw));
		s.yRot = -lookX * 28 * back;
		s.xRot = Math.max(-1, Math.min(1, my)) * 16;
		if (action == 5) {
			s.isCrouching = true;
			s.pose = Pose.CROUCHING;
		}
		Motion.Input in = new Motion.Input();
		float rise = 0;
		if (action == 3) {
			float t = time % 1.05f;
			rise = t < 0.62f ? 4 * 1.2f * (t / 0.62f) * (1 - t / 0.62f) : 0;
			in.ground = rise <= 0.001f;
		} else if (action == 4) {
			rise = 0.32f + 0.07f * Paint.sin(time * 1.9f);
			in.ground = false;
		}
		height += (rise - height) * Math.min(1, dt * 40);
		EntityRenderer<?, ? super AvatarRenderState> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(s);
		if (renderer instanceof LivingEntityRenderer<?, ?, ?> living) {
			Cosmetics.body(in, s, living);
			in.body.y = height;
			in.sneaking = action == 5;
			float speed = action == 1 ? 4.3f : action == 2 ? 5.9f : action == 4 ? 4.6f : action == 5 ? 1.3f : 0;
			in.forward = speed;
			Vector3f face = in.body.model.transformDirection(new Vector3f(0, 0, -1)).normalize();
			in.body.airX = -face.x * speed;
			in.body.airZ = -face.z * speed;
			Cosmetics.advance(motion, in, outfit, dt, true);
			s.setData(Worn.KEY, new Worn(outfit, motion.pose, true, 0));
		}
		Quaternionf tilt = new Quaternionf().rotateX((float) Math.toRadians(-pitch));
		Quaternionf turn = new Quaternionf().rotateZ((float) Math.PI).mul(tilt);
		float k = size * shownZoom;
		g.submitEntityRenderState(s, k, new Vector3f(0, focus - height, 0), turn, tilt, x0, y0, x1, y1);
	}

	/** How high the player is above the ground right now, for the shadow. */
	public float height() {
		return height;
	}

	public float shownZoom() {
		return shownZoom;
	}

	/** Points of the cape, for the tests. */
	public float[] cape() {
		return motion.pose == null ? null : motion.pose.cape;
	}

	public String wings() {
		return motion.wing;
	}
}
