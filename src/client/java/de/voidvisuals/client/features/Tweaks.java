package de.voidvisuals.client.features;

import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.Lang;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.mixin.GameRendererAccess;
import de.voidvisuals.client.mixin.OverlayTextureAccess;
import de.voidvisuals.client.ui.Theme;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Small helpers: time, hurt color, color filter, freelook, item guard, disconnect and reconnect. */
public final class Tweaks {
	private static final int[] TIMES = {1000, 6000, 12500, 14000, 18000};
	private static final String[] FILTERS = {"vivid", "vivid_plus", "soft", "mono", "purple", "warm", "cold"};
	private static final int VANILLA_HURT = 0xB2FF0000;

	private static int hurtColor = VANILLA_HURT;
	private static ServerData lastServer;
	private static int tries;
	private static long reconnectAt;

	public static boolean looking;
	public static float lookYaw;
	public static float lookPitch;
	private static CameraType cameraBefore;

	private Tweaks() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof PauseScreen) {
				confirmQuit(mc, screen);
			}
			if (screen instanceof DisconnectedScreen) {
				reconnectAt = 0;
				ScreenEvents.afterRender(screen).register((s, g, mx, my, dt) -> {
					if (reconnectAt > 0) {
						long left = Math.max(0, (reconnectAt - System.currentTimeMillis() + 999) / 1000);
						g.drawCenteredString(mc.font, Lang.tr("Reconnecting in") + " " + left + " s  (" + (tries + 1) + "/" + VoidConfig.i("auto_reconnect.tries") + ")", s.width / 2, s.height - 24, 0xFFD8B4FE);
					}
				});
			}
		});
	}

	// ----- disconnect / reconnect ----------------------------------------------------------------

	private static void confirmQuit(Minecraft mc, Screen screen) {
		if (!VoidConfig.get().isOn("confirm_quit")) {
			return;
		}
		String label = CommonComponents.disconnectButtonLabel(mc.isLocalServer()).getString();
		List<AbstractWidget> buttons = Screens.getButtons(screen);
		for (int i = 0; i < buttons.size(); i++) {
			if (buttons.get(i) instanceof Button old && old.getMessage().getString().equals(label)) {
				Button guard = Button.builder(old.getMessage(), b -> mc.setScreen(new ConfirmScreen(yes -> {
					if (yes) {
						mc.setScreen(screen);
						old.onPress(null);
					} else {
						mc.setScreen(screen);
					}
				}, Component.literal(Lang.tr("Really leave?")), Component.literal(Lang.tr("You will leave this world or server."))))).bounds(old.getX(), old.getY(), old.getWidth(), old.getHeight()).build();
				buttons.set(i, guard);
				return;
			}
		}
	}

	private static void reconnect(Minecraft mc) {
		if (mc.level != null) {
			lastServer = mc.getCurrentServer();
			if (mc.player != null && mc.player.tickCount > 200) {
				tries = 0;
			}
			reconnectAt = 0;
			return;
		}
		if (!(mc.screen instanceof DisconnectedScreen)) {
			if (mc.screen instanceof TitleScreen || mc.screen instanceof JoinMultiplayerScreen) {
				tries = 0;
			}
			reconnectAt = 0;
			return;
		}
		if (!VoidConfig.get().isOn("auto_reconnect") || lastServer == null || tries >= VoidConfig.i("auto_reconnect.tries")) {
			reconnectAt = 0;
			return;
		}
		long now = System.currentTimeMillis();
		if (reconnectAt == 0) {
			reconnectAt = now + VoidConfig.i("auto_reconnect.delay") * 1000L;
		} else if (now >= reconnectAt) {
			reconnectAt = 0;
			tries++;
			ConnectScreen.startConnecting(new JoinMultiplayerScreen(new TitleScreen()), mc, ServerAddress.parseString(lastServer.ip), lastServer, false, null);
		}
	}

	// ----- item guard ----------------------------------------------------------------------------

	public static String itemId(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/** True when this item must not be dropped. Shows a short message. */
	public static boolean guards(ItemStack stack) {
		VoidConfig cfg = VoidConfig.get();
		if (stack.isEmpty() || !cfg.isOn("item_guard") || !cfg.guarded.contains(itemId(stack))) {
			return false;
		}
		LocalPlayer p = Minecraft.getInstance().player;
		if (p != null) {
			p.displayClientMessage(Component.literal("\u2605 ").append(stack.getHoverName()).append(" " + Lang.tr("is protected")).withColor(0xD8B4FE), true);
		}
		return true;
	}

	// ----- freelook ------------------------------------------------------------------------------

	public static void look(double dx, double dy) {
		lookYaw += (float) dx * 0.15f;
		lookPitch = Math.max(-90f, Math.min(90f, lookPitch + (float) dy * 0.15f));
	}

	private static void freelook(Minecraft mc, boolean key) {
		boolean want = key && VoidConfig.get().isOn("freelook") && mc.player != null && mc.screen == null;
		if (want && !looking) {
			lookYaw = mc.player.getYRot();
			lookPitch = mc.player.getXRot();
			cameraBefore = mc.options.getCameraType();
			if (VoidConfig.flag("freelook.third")) {
				mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			}
			looking = true;
		} else if (!want && looking) {
			looking = false;
			mc.options.setCameraType(cameraBefore);
		}
	}

	// ----- every tick ----------------------------------------------------------------------------

	public static int lockedTime() {
		int preset = VoidConfig.i("world_time.preset");
		return preset < TIMES.length ? TIMES[preset] : VoidConfig.i("world_time.time");
	}

	public static void tick(Minecraft mc, boolean freelookKey) {
		VoidConfig cfg = VoidConfig.get();
		reconnect(mc);
		freelook(mc, freelookKey);
		if (mc.level != null && cfg.isOn("world_time")) {
			long current = mc.level.getLevelData().getDayTime();
			mc.level.getLevelData().setDayTime(Math.floorDiv(current, 24000L) * 24000L + lockedTime());
		}

		int want = VANILLA_HURT;
		if (cfg.isOn("hit_color")) {
			// in this texture a LOW alpha means a strong color
			want = Theme.argb(VoidConfig.i("hit_color.color"), 1f - VoidConfig.f("hit_color.power"));
		}
		if (want != hurtColor && mc.gameRenderer != null) {
			hurtColor = want;
			var texture = ((OverlayTextureAccess) mc.gameRenderer.overlayTexture()).voidvisuals$texture();
			for (int y = 0; y < 8; y++) {
				for (int x = 0; x < 16; x++) {
					texture.getPixels().setPixel(x, y, want);
				}
			}
			texture.upload();
		}

		if (mc.level != null) {
			Identifier now = mc.gameRenderer.currentPostEffect();
			boolean ours = now != null && now.getNamespace().equals(VoidVisuals.MOD_ID);
			if (cfg.isOn("color_filter")) {
				Identifier id = Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, FILTERS[VoidConfig.i("color_filter.type")]);
				if (now == null || ours && !now.equals(id)) {
					((GameRendererAccess) mc.gameRenderer).voidvisuals$setPostEffect(id);
				}
			} else if (ours) {
				mc.gameRenderer.clearPostEffect();
			}
		}
	}
}
