package dev.voidvisuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.voidvisuals.fx.Clarity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blendet Totem-Animation sowie Feuer- und Wasser-Overlay aus, wenn die CPvP-Klarheit es verlangt. */
@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
    @Inject(method = "renderItemActivationAnimation", at = @At("HEAD"), cancellable = true, require = 0)
    private void voidvisuals$noTotemAnim(PoseStack pose, float partial, SubmitNodeCollector collector, CallbackInfo ci) {
        if (Clarity.hideTotemAnimation) {
            ci.cancel();
        }
    }

    @Inject(method = "renderFire", at = @At("HEAD"), cancellable = true, require = 0)
    private static void voidvisuals$noFire(PoseStack pose, MultiBufferSource buffer, TextureAtlasSprite sprite, CallbackInfo ci) {
        if (Clarity.hideFireOverlay) {
            ci.cancel();
        }
    }

    @Inject(method = "renderWater", at = @At("HEAD"), cancellable = true, require = 0)
    private static void voidvisuals$noWater(Minecraft mc, PoseStack pose, MultiBufferSource buffer, CallbackInfo ci) {
        if (Clarity.hideWaterOverlay) {
            ci.cancel();
        }
    }
}
