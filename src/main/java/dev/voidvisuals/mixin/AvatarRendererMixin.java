package dev.voidvisuals.mixin;

import dev.voidvisuals.cosmetics.CosmeticLayer;
import dev.voidvisuals.net.ModUsersFeature;
import dev.voidvisuals.net.NameBadge;
import dev.voidvisuals.net.NameBadgeFeature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Setzt das Logo vor den Nametag und zeigt in der 3. Person auch den eigenen Namen.
 * Alle Injects haben require = 0: passt ein Ziel nicht, passiert nichts statt eines Absturzes.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin extends LivingEntityRenderer<Avatar, AvatarRenderState, PlayerModel> {
    // Erbt von der Oberklasse des Ziels, damit addLayer ein normaler Methodenaufruf ist. Den uebersetzt
    // Loom beim Remappen selbst; ein @Shadow bräuchte einen Refmap-Eintrag fuer den Methodennamen.
    protected AvatarRendererMixin(EntityRendererProvider.Context context, PlayerModel model, float shadow) {
        super(context, model, shadow);
    }

    @SuppressWarnings("unchecked")
    @Inject(method = "<init>(Lnet/minecraft/client/renderer/entity/EntityRendererProvider$Context;Z)V",
            at = @At("TAIL"), require = 0)
    private void voidvisuals$addCosmeticLayer(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
        try {
            this.addLayer(new CosmeticLayer((RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) this));
        } catch (RuntimeException ignored) {
            // Cosmetics sind optional.
        }
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"), require = 0)
    private void voidvisuals$addBadge(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        CosmeticLayer.OWNERS.put(state, entity.getUUID());
        try {
            Minecraft self = Minecraft.getInstance();
            if (entity == self.player && dev.voidvisuals.cosmetics.CapeFeature.active() && state.skin != null) {
                state.skin = dev.voidvisuals.cosmetics.CapeFeature.apply(state.skin);
                state.showCape = true;
            }
        } catch (RuntimeException ignored) {
            // Umhang ist optional.
        }
        try {
            NameBadgeFeature f = NameBadgeFeature.instance;
            if (f == null || state.nameTag == null) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (NameBadge.shouldShow(entity.getUUID(), mc.player == null ? null : mc.player.getUUID(), f.isEnabled(),
                    ModUsersFeature.isModUser(entity.getUUID()))) {
                state.nameTag = NameBadge.decorate(state.nameTag, f.rainbow());
            }
        } catch (RuntimeException ignored) {
            // Kosmetik darf das Rendern nie abbrechen.
        }
    }

    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void voidvisuals$showOwnName(Avatar entity, double distanceSq, CallbackInfoReturnable<Boolean> cir) {
        try {
            NameBadgeFeature f = NameBadgeFeature.instance;
            Minecraft mc = Minecraft.getInstance();
            if (f != null && f.isEnabled() && f.showOwnName() && mc.player != null && entity == mc.player
                    && !mc.options.getCameraType().isFirstPerson()) {
                cir.setReturnValue(true);
            }
        } catch (RuntimeException ignored) {
            // siehe oben
        }
    }
}
