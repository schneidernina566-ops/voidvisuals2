package de.voidvisuals.client.mixin;

import de.voidvisuals.client.features.Combat;
import de.voidvisuals.client.hud.NetStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	@Inject(method = "handleEntityEvent", at = @At("TAIL"))
	private void voidvisuals$event(ClientboundEntityEventPacket packet, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (packet.getEventId() == 35 && mc.level != null) {
			Entity e = packet.getEntity(mc.level);
			if (e != null) {
				Combat.onTotem(e);
			}
		}
	}

	/** The time signal of the server shows how fast it runs and whether it still answers. */
	@Inject(method = "handleSetTime", at = @At("TAIL"))
	private void voidvisuals$time(ClientboundSetTimePacket packet, CallbackInfo ci) {
		NetStats.timeSignal(packet.gameTime());
	}
}
