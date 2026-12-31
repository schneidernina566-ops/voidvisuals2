package de.voidvisuals.client.features;

import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

/** Grid with the content of a shulker box inside its tooltip. */
public record ShulkerTooltip(NonNullList<ItemStack> items) implements TooltipComponent {
	public static final class View implements ClientTooltipComponent {
		private final NonNullList<ItemStack> items;

		public View(ShulkerTooltip t) {
			this.items = t.items();
		}

		@Override
		public int getHeight(Font font) {
			return 3 * 18 + 6;
		}

		@Override
		public int getWidth(Font font) {
			return 9 * 18 + 2;
		}

		@Override
		public void renderImage(Font font, int x, int y, int w, int h, GuiGraphics g) {
			Theme.Palette p = Theme.p();
			Draw.round(g, x, y, 9 * 18 + 2, 3 * 18 + 2, 3, Theme.argb(p.panel2(), 0.95f));
			Draw.line(g, x, y, 9 * 18 + 2, 3 * 18 + 2, 3, Theme.argb(p.accent(), 0.8f));
			for (int i = 0; i < 27; i++) {
				int sx = x + 1 + (i % 9) * 18;
				int sy = y + 1 + (i / 9) * 18;
				Draw.round(g, sx + 0.5f, sy + 0.5f, 17, 17, 2, Theme.argb(0x000000, 0.28f));
				ItemStack s = i < items.size() ? items.get(i) : ItemStack.EMPTY;
				if (!s.isEmpty()) {
					g.renderItem(s, sx + 1, sy + 1);
					g.renderItemDecorations(font, s, sx + 1, sy + 1);
				}
			}
		}
	}
}
