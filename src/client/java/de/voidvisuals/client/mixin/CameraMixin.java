package de.voidvisuals.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.voidvisuals.client.cosmetics.Cosmetics;
import de.voidvisuals.client.features.Tweaks;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Freelook module: the camera uses its own angles, the player keeps looking where he looked. */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@ModifyExpressionValue(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
	private float voidvisuals$yaw(float yaw) {
		return Tweaks.looking ? Tweaks.lookYaw : yaw;
	}

	@ModifyExpressionValue(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
	private float voidvisuals$pitch(float pitch) {
		return Tweaks.looking ? Tweaks.lookPitch : pitch;
	}

	/** The camera is placed once per frame, before the players are collected. */
	@Inject(method = "setup", at = @At("TAIL"))
	private void voidvisuals$frame(CallbackInfo ci) {
		Cosmetics.frameStart();
	}
}
