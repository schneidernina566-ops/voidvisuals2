package de.voidvisuals.client.mixin;

import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.features.ShulkerTooltip;
import java.util.Optional;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shulker Tooltip module. */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
	@Inject(method = "getTooltipImage", at = @At("RETURN"), cancellable = true)
	private void voidvisuals$grid(CallbackInfoReturnable<Optional<TooltipComponent>> cir) {
		if (cir.getReturnValue().isPresent() || !VoidConfig.get().isOn("shulker")) {
			return;
		}
		ItemContainerContents c = ((ItemStack) (Object) this).get(DataComponents.CONTAINER);
		if (c != null && c.nonEmptyStream().findAny().isPresent()) {
			NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
			c.copyInto(items);
			cir.setReturnValue(Optional.of(new ShulkerTooltip(items)));
		}
	}
}
