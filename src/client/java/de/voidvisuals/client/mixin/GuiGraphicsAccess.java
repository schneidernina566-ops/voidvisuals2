package de.voidvisuals.client.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Needed to add own 3D pictures to a menu. */
@Mixin(GuiGraphics.class)
public interface GuiGraphicsAccess {
	@Accessor("guiRenderState")
	GuiRenderState voidvisuals$state();
}
