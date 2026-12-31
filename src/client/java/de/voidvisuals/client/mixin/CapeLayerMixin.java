package de.voidvisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.voidvisuals.client.cosmetics.Cosmetics;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The normal cape disappears while a cosmetic cape is worn. */
@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin {
	@Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V", at = @At("HEAD"), cancellable = true)
	private void voidvisuals$hide(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yaw, float pitch, CallbackInfo ci) {
		if (Cosmetics.hideVanillaCape(state)) {
			ci.cancel();
		}
	}
}
