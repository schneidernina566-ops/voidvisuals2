package de.voidvisuals.client.mixin;

import de.voidvisuals.client.badges.Badges;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Badge in front of the name in the player list. */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void voidvisuals$badge(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
		cir.setReturnValue(Badges.tab(info.getProfile().id(), info.getProfile().name(), cir.getReturnValue()));
	}
}
