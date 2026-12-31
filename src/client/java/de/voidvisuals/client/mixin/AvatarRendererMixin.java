package de.voidvisuals.client.mixin;

import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.badges.Badges;
import de.voidvisuals.client.cosmetics.Cosmetics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityAttachment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the cosmetics to the data that is collected for drawing a player. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void voidvisuals$cosmetics(Avatar avatar, AvatarRenderState state, float partial, CallbackInfo ci) {
		if (avatar instanceof AbstractClientPlayer p) {
			String name = p.getGameProfile().name();
			if (state.nameTag != null) {
				state.nameTag = Badges.nameTag(p.getUUID(), name, state.nameTag);
			} else if (p == Minecraft.getInstance().player && VoidConfig.flag("badges.self") && !Minecraft.getInstance().options.hideGui && !p.isInvisible() && Minecraft.getInstance().screen == null) {
				// the game never shows your own name, this option does in third person
				state.nameTag = Badges.nameTag(p.getUUID(), name, p.getDisplayName());
				state.nameTagAttachment = p.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, p.getYRot(partial));
			}
		}
		Cosmetics.extract(avatar, state, (LivingEntityRenderer<?, ?, ?>) (Object) this, partial);
	}
}
