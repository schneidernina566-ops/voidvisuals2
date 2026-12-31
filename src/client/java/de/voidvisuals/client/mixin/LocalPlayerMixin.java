package de.voidvisuals.client.mixin;

import de.voidvisuals.client.features.Tweaks;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Item Guard module: the drop key does nothing for protected items. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
	@Inject(method = "drop(Z)Z", at = @At("HEAD"), cancellable = true)
	private void voidvisuals$guard(boolean all, CallbackInfoReturnable<Boolean> cir) {
		if (Tweaks.guards(((LocalPlayer) (Object) this).getInventory().getSelectedItem())) {
			cir.setReturnValue(false);
		}
	}
}
