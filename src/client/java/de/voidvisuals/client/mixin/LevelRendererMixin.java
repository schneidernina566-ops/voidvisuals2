package de.voidvisuals.client.mixin;

import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.features.WorldFx;
import de.voidvisuals.client.ui.Theme;
import de.voidvisuals.client.vfx.Lines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Block Outline module: color and width of the normal outline. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	private static final String OUTLINE = "Lnet/minecraft/client/renderer/LevelRenderer;renderHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;"
		+ "Lcom/mojang/blaze3d/vertex/VertexConsumer;DDDLnet/minecraft/client/renderer/state/BlockOutlineRenderState;IF)V";

	@ModifyArg(method = "renderBlockOutline", at = @At(value = "INVOKE", target = OUTLINE, ordinal = 1), index = 6)
	private int voidvisuals$color(int color) {
		return VoidConfig.get().isOn("block_outline") ? Theme.argb(WorldFx.outlineColor(), WorldFx.ownOutline() ? 0f : 1f) : color;
	}

	@ModifyArg(method = "renderBlockOutline", at = @At(value = "INVOKE", target = OUTLINE, ordinal = 1), index = 7)
	private float voidvisuals$width(float width) {
		return VoidConfig.get().isOn("block_outline") ? VoidConfig.f("block_outline.width") * VoidConfig.f("lines.width") * Lines.pixels(Minecraft.getInstance().getWindow().getHeight()) : width;
	}
}
