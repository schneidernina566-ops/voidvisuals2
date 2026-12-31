package de.voidvisuals.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import de.voidvisuals.client.Keys;
import de.voidvisuals.client.features.Tweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void voidvisuals$turn(LocalPlayer player, double dx, double dy, Operation<Void> original) {
		if (Tweaks.looking) {
			Tweaks.look(dx, dy);
		} else {
			original.call(player, dx, dy);
		}
	}

	@Inject(method = "onButton", at = @At("HEAD"))
	private void voidvisuals$button(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
		if (window == Minecraft.getInstance().getWindow().handle()) {
			Keys.event(InputConstants.Type.MOUSE.getOrCreate(button.button()), action == 1);
		}
	}
}
