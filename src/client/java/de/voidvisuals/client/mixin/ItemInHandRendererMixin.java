package de.voidvisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.voidvisuals.client.features.HandAnimations;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hand Animations module: position, size and floating of the item in first person. */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
	@Inject(method = "renderArmWithItem", at = @At("HEAD"))
	private void voidvisuals$armStart(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
		float swing, ItemStack stack, float equip, PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		poseStack.pushPose();
		HandAnimations.applyPosition(poseStack, player, hand);
	}

	@Inject(method = "renderArmWithItem", at = @At("RETURN"))
	private void voidvisuals$armEnd(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
		float swing, ItemStack stack, float equip, PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		poseStack.popPose();
	}

	/** Fourth float parameter = how far the hand is lowered while switching items. */
	@ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
	private float voidvisuals$equip(float equip) {
		return HandAnimations.equip(equip);
	}

	@Inject(method = "renderItem", at = @At("HEAD"))
	private void voidvisuals$itemStart(LivingEntity entity, ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
		SubmitNodeCollector collector, int light, CallbackInfo ci) {
		poseStack.pushPose();
		HandAnimations.applyScale(poseStack, context);
	}

	@Inject(method = "renderItem", at = @At("RETURN"))
	private void voidvisuals$itemEnd(LivingEntity entity, ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
		SubmitNodeCollector collector, int light, CallbackInfo ci) {
		poseStack.popPose();
	}
}
