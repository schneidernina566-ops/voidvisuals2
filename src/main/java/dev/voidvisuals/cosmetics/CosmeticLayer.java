package dev.voidvisuals.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.voidvisuals.VoidVisualsClient;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Zeichnet die gewaehlten Cosmetics am Spieler. Wird per Mixin an den Avatar-Renderer gehaengt. */
public final class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("voidvisuals", "textures/cosmetic/white.png");

    /** Welcher Spieler gehoert zu welchem Render-State (wird im Mixin beim Extrahieren gesetzt). */
    public static final Map<AvatarRenderState, UUID> OWNERS = Collections.synchronizedMap(new WeakHashMap<>());

    private static boolean broken;

    public CosmeticLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        if (broken || state.isInvisible) {
            return;
        }
        try {
            UUID owner = OWNERS.get(state);
            Map<CosmeticCatalog.Slot, String> chosen = CosmeticsFeature.forPlayer(owner);
            if (chosen.isEmpty()) {
                return;
            }
            PlayerModel pm = getParentModel();
            for (String id : chosen.values()) {
                for (CosmeticModels.Piece p : CosmeticModels.get(id)) {
                    poseStack.pushPose();
                    (p.attach() == CosmeticModels.Attach.HEAD ? pm.head : pm.body).translateAndRotate(poseStack);
                    p.anim().apply(p.model().root(), state.ageInTicks);
                    collector.submitModel(p.model(), state, poseStack, RenderTypes.entityCutoutNoCull(TEXTURE),
                            p.glow() ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY, p.color(), null,
                            state.outlineColor, null);
                    poseStack.popPose();
                }
            }
        } catch (RuntimeException | LinkageError e) {
            // Ein Fehler hier darf das Spiel nicht beenden: Cosmetics werden bis zum Neustart abgeschaltet.
            broken = true;
            VoidVisualsClient.LOGGER.error("Cosmetics abgeschaltet: {}", e.toString(), e);
        }
    }
}
