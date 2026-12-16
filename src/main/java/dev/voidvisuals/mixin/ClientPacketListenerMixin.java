package dev.voidvisuals.mixin;

import dev.voidvisuals.fx.CombatHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Erkennt Totem-Pops (Entity-Event 35) fuer den Totem-Pop-Zaehler. Liest nur, aendert nichts. */
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @Inject(method = "handleEntityEvent", at = @At("HEAD"), require = 0)
    private void voidvisuals$totemPop(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        // Das Paket wird erst auf dem Netzwerk-Thread und dann auf dem Hauptthread behandelt: nur einmal zaehlen.
        if (packet.getEventId() != 35 || mc.level == null || !mc.isSameThread()) {
            return;
        }
        Entity e = packet.getEntity(mc.level);
        if (e != null) {
            CombatHud.TotemPops.onPop(e);
        }
    }
}
