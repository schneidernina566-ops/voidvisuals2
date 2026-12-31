package de.voidvisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The rotation of a player (standing, swimming, gliding, sleeping) for the cape physics. */
@Mixin(LivingEntityRenderer.class)
public interface EntityRotationsAccess {
	@Invoker("setupRotations")
	void voidvisuals$setupRotations(LivingEntityRenderState state, PoseStack pose, float bodyRot, float scale);
}
