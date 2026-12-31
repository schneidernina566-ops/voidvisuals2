package de.voidvisuals.client;

import com.mojang.blaze3d.platform.InputConstants;
import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.badges.OfficialList;
import de.voidvisuals.client.cosmetics.Cosmetics;
import de.voidvisuals.client.features.Combat;
import de.voidvisuals.client.features.Crosshair;
import de.voidvisuals.client.features.Minimap;
import de.voidvisuals.client.features.ShulkerTooltip;
import de.voidvisuals.client.features.Tweaks;
import de.voidvisuals.client.features.Waypoints;
import de.voidvisuals.client.features.WorldFx;
import de.voidvisuals.client.gui.VoidScreen;
import de.voidvisuals.client.gui.HudEditorScreen;
import de.voidvisuals.client.hud.HudLayout;
import de.voidvisuals.client.hud.NetStats;
import de.voidvisuals.client.hud.PlayTime;
import de.voidvisuals.client.hud.HudRenderer;
import de.voidvisuals.client.profiles.Backups;
import de.voidvisuals.client.profiles.ProfileManager;
import de.voidvisuals.client.ui.Fonts;
import de.voidvisuals.client.vfx.Vfx;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class VoidVisualsClient implements ClientModInitializer {
	private static final KeyMapping.Category KEYS = KeyMapping.Category.register(id("keys"));
	public static KeyMapping openKey;

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, path);
	}

	private static KeyMapping key(String name, int code) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.voidvisuals." + name, InputConstants.Type.KEYSYM, code, KEYS));
	}

	@Override
	public void onInitializeClient() {
		VoidConfig.load();
		Backups.daily();
		OfficialList.load();
		Fonts.scan();
		Combat.register();
		Tweaks.register();
		Cosmetics.register();

		openKey = key("open", GLFW.GLFW_KEY_K);
		KeyMapping freelook = key("freelook", GLFW.GLFW_KEY_LEFT_ALT);
		KeyMapping waypoint = key("waypoint", GLFW.GLFW_KEY_UNKNOWN);
		KeyMapping hud = key("hud", GLFW.GLFW_KEY_UNKNOWN);
		KeyMapping fullbright = key("fullbright", GLFW.GLFW_KEY_UNKNOWN);

		ClientTickEvents.START_CLIENT_TICK.register(mc -> Vfx.tick());
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (openKey.consumeClick()) {
				if (!(mc.screen instanceof VoidScreen)) {
					mc.setScreen(new VoidScreen(mc.screen));
				}
			}
			while (waypoint.consumeClick()) {
				if (mc.player != null) {
					message(mc, Lang.tr("Waypoint saved") + ": " + Waypoints.add(mc, "").name);
				}
			}
			while (hud.consumeClick()) {
				mc.setScreen(new HudEditorScreen(null));
			}
			while (fullbright.consumeClick()) {
				VoidConfig cfg = VoidConfig.get();
				cfg.set("fullbright", !cfg.isOn("fullbright"));
				VoidConfig.save();
				if (VoidConfig.flag("notify.on") && VoidConfig.flag("notify.module")) {
					Notify.module("Fullbright", cfg.isOn("fullbright"));
				} else {
					message(mc, "Fullbright: " + Lang.tr(cfg.isOn("fullbright") ? "On" : "Off"));
				}
			}
			if (mc.level == null) {
				HudLayout.clear();
				NetStats.reset();
			}
			PlayTime.tick(mc);
			PerfStats.tick(mc);
			ProfileManager.tick();
			Updates.tick(mc);
			Perf.tick(mc);
			Combat.tick(mc);
			WorldFx.tick(mc);
			Cosmetics.tick(mc);
			Minimap.tick(mc);
			Tweaks.tick(mc, freelook.isDown());
		});

		WorldRenderEvents.END_EXTRACTION.register(context -> {
			Cosmetics.worldDone();
			Minecraft mc = Minecraft.getInstance();
			WorldFx.frame(mc, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
		});
		ClientPlayerBlockBreakEvents.AFTER.register((level, player, pos, state) -> WorldFx.blockBroken(pos));
		TooltipComponentCallback.EVENT.register(data -> data instanceof ShulkerTooltip t ? new ShulkerTooltip.View(t) : null);

		HudRenderer renderer = new HudRenderer();
		HudElementRegistry.attachElementAfter(VanillaHudElements.SUBTITLES, id("hud"), renderer);
		HudElementRegistry.attachElementBefore(VanillaHudElements.HOTBAR, id("hotbar_glow"), renderer::hotbarGlow);
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, id("hotbar"), renderer::hotbar);
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, Crosshair::wrap);
		// the Potion Status module replaces the small icons in the corner
		HudElementRegistry.replaceElement(VanillaHudElements.STATUS_EFFECTS, original -> (g, delta) -> {
			if (!VoidConfig.get().isOn("potions")) {
				original.render(g, delta);
			}
		});

		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
			VoidConfig.save();
			ProfileManager.flush();
		});
		VoidVisuals.LOGGER.info("Void Visuals {} loaded with {} modules", VoidVisuals.VERSION, Modules.ALL.size());
	}

	private static void message(Minecraft mc, String text) {
		if (mc.player != null) {
			mc.player.displayClientMessage(Component.literal(text).withColor(0xD8B4FE), true);
		}
	}
}
