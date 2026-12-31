package de.voidvisuals.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Knows which keys and mouse buttons are really held down. It listens to the same events as the game, so no
 * short click between two frames is lost. It only watches, it never presses anything.
 */
public final class Keys {
	private static final Set<InputConstants.Key> DOWN = new HashSet<>();
	private static final Map<InputConstants.Key, ArrayDeque<Long>> CLICKS = new HashMap<>();
	private static final Map<Integer, String> SHORT = new HashMap<>();

	static {
		Object[][] names = {{GLFW.GLFW_KEY_SPACE, "SPACE"}, {GLFW.GLFW_KEY_LEFT_SHIFT, "SHIFT"}, {GLFW.GLFW_KEY_RIGHT_SHIFT, "R-SHIFT"}, {GLFW.GLFW_KEY_LEFT_CONTROL, "CTRL"},
			{GLFW.GLFW_KEY_RIGHT_CONTROL, "R-CTRL"}, {GLFW.GLFW_KEY_LEFT_ALT, "ALT"}, {GLFW.GLFW_KEY_RIGHT_ALT, "ALT GR"}, {GLFW.GLFW_KEY_TAB, "TAB"}, {GLFW.GLFW_KEY_ENTER, "ENTER"},
			{GLFW.GLFW_KEY_BACKSPACE, "BACK"}, {GLFW.GLFW_KEY_CAPS_LOCK, "CAPS"}, {GLFW.GLFW_KEY_ESCAPE, "ESC"}, {GLFW.GLFW_KEY_INSERT, "INS"}, {GLFW.GLFW_KEY_DELETE, "DEL"},
			{GLFW.GLFW_KEY_HOME, "HOME"}, {GLFW.GLFW_KEY_END, "END"}, {GLFW.GLFW_KEY_PAGE_UP, "PG UP"}, {GLFW.GLFW_KEY_PAGE_DOWN, "PG DN"}, {GLFW.GLFW_KEY_UP, "\u2191"},
			{GLFW.GLFW_KEY_DOWN, "\u2193"}, {GLFW.GLFW_KEY_LEFT, "\u2190"}, {GLFW.GLFW_KEY_RIGHT, "\u2192"}, {GLFW.GLFW_KEY_KP_ENTER, "N ENT"}, {GLFW.GLFW_KEY_KP_ADD, "N +"},
			{GLFW.GLFW_KEY_KP_SUBTRACT, "N -"}, {GLFW.GLFW_KEY_KP_MULTIPLY, "N *"}, {GLFW.GLFW_KEY_KP_DIVIDE, "N /"}, {GLFW.GLFW_KEY_KP_DECIMAL, "N ."}, {GLFW.GLFW_KEY_NUM_LOCK, "NUM"},
			{GLFW.GLFW_KEY_SCROLL_LOCK, "SCROLL"}, {GLFW.GLFW_KEY_PAUSE, "PAUSE"}, {GLFW.GLFW_KEY_PRINT_SCREEN, "PRINT"}, {GLFW.GLFW_KEY_MENU, "MENU"}, {GLFW.GLFW_KEY_LEFT_SUPER, "WIN"},
			{GLFW.GLFW_KEY_RIGHT_SUPER, "R-WIN"}};
		for (Object[] n : names) {
			SHORT.put((Integer) n[0], (String) n[1]);
		}
		for (int i = 0; i <= 9; i++) {
			SHORT.put(GLFW.GLFW_KEY_KP_0 + i, "N" + i);
		}
		for (int i = 1; i <= 25; i++) {
			SHORT.put(GLFW.GLFW_KEY_F1 + i - 1, "F" + i);
		}
	}

	private Keys() {
	}

	/** Called for every key and mouse event of the game window. */
	public static void event(InputConstants.Key key, boolean pressed) {
		if (key == null || key.equals(InputConstants.UNKNOWN)) {
			return;
		}
		if (!pressed) {
			DOWN.remove(key);
		} else if (DOWN.add(key) && Minecraft.getInstance().screen == null) {
			ArrayDeque<Long> q = CLICKS.computeIfAbsent(key, k -> new ArrayDeque<>());
			q.addLast(System.currentTimeMillis());
			while (q.size() > 200) {
				q.pollFirst();
			}
		}
	}

	/** The key a function of the game is bound to right now. Changes in the controls count at once. */
	public static InputConstants.Key bound(KeyMapping m) {
		return KeyBindingHelper.getBoundKeyOf(m);
	}

	/** Is this function active: its key is held, or it is switched on in toggle mode. */
	public static boolean down(KeyMapping m) {
		return Minecraft.getInstance().screen == null && DOWN.contains(bound(m)) || m.isDown();
	}

	/** Presses per second. */
	public static int cps(KeyMapping m) {
		ArrayDeque<Long> q = CLICKS.get(bound(m));
		if (q == null) {
			return 0;
		}
		long cutoff = System.currentTimeMillis() - 1000L;
		while (!q.isEmpty() && q.peekFirst() < cutoff) {
			q.pollFirst();
		}
		return q.size();
	}

	/** Short name for a small key cap, always the current binding. "" when nothing is bound. */
	public static String label(KeyMapping m) {
		return label(bound(m));
	}

	public static String label(InputConstants.Key k) {
		if (k == null || k.equals(InputConstants.UNKNOWN)) {
			return "";
		}
		if (k.getType() == InputConstants.Type.MOUSE) {
			return switch (k.getValue()) {
				case 0 -> "LMB";
				case 1 -> "RMB";
				case 2 -> "MMB";
				default -> "M" + (k.getValue() + 1);
			};
		}
		String s = k.getType() == InputConstants.Type.KEYSYM ? SHORT.get(k.getValue()) : null;
		// letters follow the keyboard layout of the player
		return s != null ? s : k.getDisplayName().getString().toUpperCase(Locale.ROOT);
	}
}
