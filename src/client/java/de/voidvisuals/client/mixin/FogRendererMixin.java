package de.voidvisuals.client.mixin;

import de.voidvisuals.client.VoidConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** No Fog module. Water, lava, powder snow, blindness and darkness stay untouched. */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
	private static final String UPDATE = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V";

	private static float voidvisuals$far(float value) {
		Minecraft mc = Minecraft.getInstance();
		if (!VoidConfig.get().isOn("no_fog") || mc.player == null || mc.gameRenderer.getMainCamera().getFluidInCamera() != FogType.NONE
			|| mc.player.hasEffect(MobEffects.BLINDNESS) || mc.player.hasEffect(MobEffects.DARKNESS)) {
			return value;
		}
		return value + 100000f;
	}

	@ModifyArg(method = "setupFog", at = @At(value = "INVOKE", target = UPDATE), index = 3)
	private float voidvisuals$envStart(float v) {
		return voidvisuals$far(v);
	}

	@ModifyArg(method = "setupFog", at = @At(value = "INVOKE", target = UPDATE), index = 4)
	private float voidvisuals$envEnd(float v) {
		return voidvisuals$far(v);
	}

	@ModifyArg(method = "setupFog", at = @At(value = "INVOKE", target = UPDATE), index = 5)
	private float voidvisuals$distStart(float v) {
		return voidvisuals$far(v);
	}

	@ModifyArg(method = "setupFog", at = @At(value = "INVOKE", target = UPDATE), index = 6)
	private float voidvisuals$distEnd(float v) {
		return voidvisuals$far(v);
	}
}
