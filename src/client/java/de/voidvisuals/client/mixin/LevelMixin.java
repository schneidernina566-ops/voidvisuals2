package de.voidvisuals.client.mixin;

import de.voidvisuals.client.VoidConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Clear Weather module: only the value used for drawing is hidden. The real rain level stays stored,
 * so rain is back at once when the module is switched off, and isRaining() keeps telling the truth
 * (riptide tridents need it).
 */
@Mixin(Level.class)
public abstract class LevelMixin {
	@Shadow
	protected float rainLevel;

	private boolean voidvisuals$hide() {
		return (Object) this instanceof ClientLevel && VoidConfig.get().isOn("clear_weather");
	}

	@Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
	private void voidvisuals$rain(float partialTick, CallbackInfoReturnable<Float> cir) {
		if (voidvisuals$hide()) {
			cir.setReturnValue(0f);
		}
	}

	@Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
	private void voidvisuals$thunder(float partialTick, CallbackInfoReturnable<Float> cir) {
		if (voidvisuals$hide()) {
			cir.setReturnValue(0f);
		}
	}

	@Redirect(method = "isRaining", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getRainLevel(F)F"))
	private float voidvisuals$realRain(Level self, float partialTick) {
		return voidvisuals$hide() ? rainLevel : self.getRainLevel(partialTick);
	}
}
