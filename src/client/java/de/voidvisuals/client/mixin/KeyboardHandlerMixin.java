package de.voidvisuals.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import de.voidvisuals.client.Keys;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the keystroke display which keys are held. */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
	@Inject(method = "keyPress", at = @At("HEAD"))
	private void voidvisuals$key(long window, int action, KeyEvent event, CallbackInfo ci) {
		if (window == Minecraft.getInstance().getWindow().handle() && action != GLFW.GLFW_REPEAT) {
			Keys.event(InputConstants.getKey(event), action == GLFW.GLFW_PRESS);
		}
	}
}
