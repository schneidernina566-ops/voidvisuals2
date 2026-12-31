package de.voidvisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.voidvisuals.client.VoidConfig;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scales dropped items (Floor Items module). */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
	private static final String SUBMIT =
		"submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;"
			+ "Lcom/mojang/blaze3d/vertex/PoseStack;"
			+ "Lnet/minecraft/client/renderer/SubmitNodeCollector;"
			+ "Lnet/minecraft/client/renderer/state/CameraRenderState;)V";

	@Inject(method = SUBMIT, at = @At("HEAD"))
	private void voidvisuals$scaleStart(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
		CameraRenderState camera, CallbackInfo ci) {
		poseStack.pushPose();
		float scale = VoidConfig.get().isOn("floor_items") ? VoidConfig.f("floor_items.scale") : 1.0f;
		if (scale != 1.0f) {
			// Vanilla lifts the item by this much. Keep that lift unscaled so big items stay near the ground.
			float lift = Mth.sin(state.ageInTicks / 10.0F + state.bobOffset) * 0.1F + 0.1F + 0.0625F;
			poseStack.translate(0.0F, lift * (1.0F - scale), 0.0F);
			poseStack.scale(scale, scale, scale);
		}
	}

	@Inject(method = SUBMIT, at = @At("RETURN"))
	private void voidvisuals$scaleEnd(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
		CameraRenderState camera, CallbackInfo ci) {
		poseStack.popPose();
	}
}
