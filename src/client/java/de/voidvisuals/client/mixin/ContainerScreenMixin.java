package de.voidvisuals.client.mixin;

import de.voidvisuals.client.features.Tweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item Guard module inside inventories: throwing with Q or by clicking outside. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin {
	@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
	private void voidvisuals$guard(Slot slot, int slotId, int button, ClickType type, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (type == ClickType.THROW && slot != null && Tweaks.guards(slot.getItem())) {
			ci.cancel();
		} else if (type == ClickType.PICKUP && slotId == -999 && mc.player != null && Tweaks.guards(mc.player.containerMenu.getCarried())) {
			ci.cancel();
		}
	}
}
