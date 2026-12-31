package de.voidvisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.voidvisuals.client.VoidConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hide Armor module (picture only). */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin {
	@Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
		at = @At("HEAD"), cancellable = true)
	private void voidvisuals$hide(PoseStack pose, SubmitNodeCollector collector, int light, HumanoidRenderState state, float yaw, float pitch, CallbackInfo ci) {
		if (!VoidConfig.get().isOn("hide_armor")) {
			return;
		}
		int who = VoidConfig.i("hide_armor.who");
		Minecraft mc = Minecraft.getInstance();
		boolean player = state instanceof AvatarRenderState;
		boolean me = player && mc.player != null && ((AvatarRenderState) state).id == mc.player.getId();
		if (who == 2 || who == 1 && player || me) {
			ci.cancel();
		}
	}
}
