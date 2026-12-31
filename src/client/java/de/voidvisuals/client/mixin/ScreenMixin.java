package de.voidvisuals.client.mixin;

import de.voidvisuals.client.ui.Backdrop;
import de.voidvisuals.client.VoidConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces the background of every menu with the Void Visuals theme (Custom Backgrounds module). */
@Mixin(Screen.class)
public abstract class ScreenMixin {
	/** The title screen draws its panorama directly instead of calling renderBackground. */
	@Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true)
	private void voidvisuals$panorama(GuiGraphics graphics, float partialTick, CallbackInfo ci) {
		if (VoidConfig.get().isOn("custom_bg")) {
			Backdrop.draw(graphics, 0, 0, graphics.guiWidth(), graphics.guiHeight(), 1.0f);
			ci.cancel();
		}
	}

	@Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
	private void voidvisuals$background(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		if (!VoidConfig.get().isOn("custom_bg")) {
			return;
		}

		Screen self = (Screen) (Object) this;
		Minecraft mc = Minecraft.getInstance();
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();

		// Inventories and similar in-game screens stay see-through so you still see the world.
		float alpha = self.isInGameUi() ? 0.55f : (mc.level != null ? 0.88f : 1.0f);
		Backdrop.draw(graphics, 0, 0, w, h, alpha);

		mc.gui.renderDeferredSubtitles();
		ci.cancel();
	}
}
