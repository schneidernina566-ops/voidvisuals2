package de.voidvisuals.client.features;

import com.mojang.blaze3d.vertex.PoseStack;
import de.voidvisuals.client.VoidConfig;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;

/** Maths of the Hand & Items module. Does nothing while the module is off. */
public final class HandAnimations {
	private HandAnimations() {
	}

	private static boolean on() {
		return VoidConfig.get().isOn("hand_anim");
	}

	public static void applyPosition(PoseStack pose, AbstractClientPlayer player, InteractionHand hand) {
		if (!on()) {
			return;
		}
		HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
		float side = arm == HumanoidArm.RIGHT ? 1f : -1f;
		float amount = VoidConfig.f("hand_anim.float");
		double t = (Util.getMillis() % 3_600_000L) / 1000.0;
		float bob = amount <= 0f ? 0f : (float) Math.sin(t * 2.0 + (side < 0 ? 1.5 : 0.0)) * 0.04f * amount;
		pose.translate(VoidConfig.f("hand_anim.x") * side, VoidConfig.f("hand_anim.y") + bob, -VoidConfig.f("hand_anim.z"));
	}

	public static void applyScale(PoseStack pose, ItemDisplayContext context) {
		if (on() && context.firstPerson()) {
			float s = VoidConfig.f("hand_anim.scale");
			pose.scale(s, s, s);
		}
	}

	public static float equip(float equip) {
		return on() && VoidConfig.flag("hand_anim.nodip") ? 0f : equip;
	}

	public static int swingDuration(int ticks) {
		return on() ? Math.max(1, Math.round(ticks / VoidConfig.f("hand_anim.swing"))) : ticks;
	}
}
