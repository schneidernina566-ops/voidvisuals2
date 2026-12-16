package dev.voidvisuals.mixin;

import dev.voidvisuals.fx.Clarity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blendet Kuerbis- und Pulverschnee-Overlay aus, wenn gewuenscht. */
@Mixin(Gui.class)
public class GuiOverlayMixin {
    @Inject(method = "renderTextureOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void voidvisuals$noOverlay(GuiGraphics g, Identifier texture, float alpha, CallbackInfo ci) {
        if (Clarity.hidesOverlay(texture.getPath())) {
            ci.cancel();
        }
    }
}
