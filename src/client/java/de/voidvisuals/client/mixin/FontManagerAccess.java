package de.voidvisuals.client.mixin;

import com.mojang.blaze3d.font.GlyphProvider;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.font.FontManager;
import net.minecraft.client.gui.font.FontOption;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Needed to add the fonts of the player from config/voidvisuals/fonts. */
@Mixin(FontManager.class)
public interface FontManagerAccess {
	@Accessor("fontSets")
	Map<Identifier, FontSet> voidvisuals$sets();

	@Accessor("providersToClose")
	List<GlyphProvider> voidvisuals$providers();

	@Invoker("createFontSet")
	FontSet voidvisuals$create(Identifier id, List<GlyphProvider.Conditional> providers, Set<FontOption> options);
}
