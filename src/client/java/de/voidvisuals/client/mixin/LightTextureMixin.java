package de.voidvisuals.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.voidvisuals.client.VoidConfig;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Fullbright module: a higher brightness value than the slider in the options allows. The option itself is not changed. */
@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
	@ModifyExpressionValue(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1))
	private float voidvisuals$gamma(float gamma) {
		return VoidConfig.get().isOn("fullbright") ? Math.max(gamma, 1f + 14f * VoidConfig.f("fullbright.power")) : gamma;
	}
}
