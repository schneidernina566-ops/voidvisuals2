package de.voidvisuals.client;

import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** One entry in the module grid. */
public final class Module {
	public enum Category {
		PVP("PvP"), HUD("HUD & Interface"), WORLD("World"), ITEMS("Items & Style"), TOOLS("Tools"), HIDDEN("");

		public final String label;

		Category(String label) {
			this.label = label;
		}
	}

	public final String id;
	public final String name;
	public final Category category;
	public final ItemStack icon;
	public final String description;
	public final boolean defaultOn;
	public final List<Setting> settings;
	/** Not null: the card is a shortcut that opens this page instead of being switched on and off. */
	public String link;
	/** Not null: also shown in the VFX Studio in this group. */
	public String vfxGroup;

	Module(String id, String name, Category category, Item icon, String description, boolean defaultOn, Setting... settings) {
		this.id = id;
		this.name = name;
		this.category = category;
		this.icon = new ItemStack(icon);
		this.description = description;
		this.defaultOn = defaultOn;
		this.settings = List.of(settings);
		for (Setting s : settings) {
			s.id = id + "." + s.key;
		}
	}

	Module link(String page) {
		this.link = page;
		return this;
	}

	Module vfx(String group) {
		this.vfxGroup = group;
		return this;
	}

	public boolean isLink() {
		return link != null;
	}

	public boolean on() {
		return VoidConfig.get().isOn(id);
	}
}
