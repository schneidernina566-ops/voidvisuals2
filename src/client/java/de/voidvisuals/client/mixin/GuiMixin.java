package de.voidvisuals.client.mixin;

import de.voidvisuals.client.VoidConfig;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scoreboard Style module. */
@Mixin(Gui.class)
public abstract class GuiMixin {
	@Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
	private void voidvisuals$start(GuiGraphics g, Objective objective, CallbackInfo ci) {
		boolean on = VoidConfig.get().isOn("scoreboard");
		if (on && VoidConfig.flag("scoreboard.hide")) {
			ci.cancel();
			return;
		}
		g.pose().pushMatrix();
		if (on) {
			float s = VoidConfig.f("scoreboard.size");
			g.pose().translate(g.guiWidth(), g.guiHeight() / 2f + VoidConfig.f("scoreboard.y"));
			g.pose().scale(s, s);
			g.pose().translate(-g.guiWidth(), -g.guiHeight() / 2f);
		}
	}

	@Inject(method = "displayScoreboardSidebar", at = @At("RETURN"))
	private void voidvisuals$end(GuiGraphics g, Objective objective, CallbackInfo ci) {
		if (!ci.isCancelled()) {
			g.pose().popMatrix();
		}
	}
}
