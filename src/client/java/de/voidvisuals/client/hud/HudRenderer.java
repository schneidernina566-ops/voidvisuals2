package de.voidvisuals.client.hud;

import de.voidvisuals.client.Lang;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.features.Combat;
import de.voidvisuals.client.features.Minimap;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** Draws all HUD modules. */
public final class HudRenderer implements HudElement {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final String[] DIRECTIONS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	/** Order of the info lines: module id, short label. */
	private static final String[][] LINES = {{"fps", "FPS"}, {"cps", "CPS"}, {"ping", "PING"}, {"coords", "XYZ"}, {"compass", "DIR"}, {"clock", "TIME"},
		{"server", "IP"}, {"memory", "MEM"}, {"combo", "COMBO"}, {"reach", "REACH"}, {"totem_pops", "POPS"}};

	private final ArrayDeque<Long> leftClicks = new ArrayDeque<>();
	private final ArrayDeque<Long> rightClicks = new ArrayDeque<>();
	private boolean leftWasDown;
	private boolean rightWasDown;
	private float shownHealth = 1f;
	private float hotbarX = -1;

	/** True while the HUD editor is open: elements without content show an example. */
	public static boolean editing;

	@Override
	public void render(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		Draw.alpha = 1f;
		VoidConfig cfg = VoidConfig.get();
		pollClicks(mc);
		HudLayout.startFrame();
		if (cfg.isOn("low_health")) {
			lowHealth(g, player);
		}
		info(g, mc, player, cfg);
		if (cfg.isOn("armor_hud")) {
			armor(g, mc, player);
		}
		if (cfg.isOn("totem_counter")) {
			int n = count(player, new ItemStack(Items.TOTEM_OF_UNDYING));
			itemLine(g, "totem", new ItemStack(Items.TOTEM_OF_UNDYING), "x" + n, n == 0 ? 0xFF5C7A : Theme.p().text());
		}
		if (cfg.isOn("keystrokes")) {
			keystrokes(g, mc);
		}
		if (cfg.isOn("potions")) {
			potions(g, mc, player);
		}
		if (cfg.isOn("target_hud")) {
			target(g, mc, player);
		}
		if (cfg.isOn("shield")) {
			shield(g, player);
		}
		if (cfg.isOn("inv_counter")) {
			counter(g, player);
		}
		if (cfg.isOn("widget")) {
			String s = fill(mc, player, VoidConfig.text("widget.text"));
			if (!s.isBlank()) {
				HudLayout.begin(g, "widget", Draw.width(s) + 12, 15);
				panel(g, Draw.width(s) + 12, 15);
				Draw.text(g, s, 7, 4, Theme.argb(VoidConfig.i("widget.color"), 1f));
				HudLayout.end(g);
			}
		}
		if (cfg.isOn("minimap") && Minimap.ready()) {
			minimap(g, player, delta.getGameTimeDeltaPartialTick(false));
		}
		HudLayout.endFrame();
	}

	/** Glass panel in the colors of the theme. */
	private static void panel(GuiGraphics g, float w, float h) {
		if (!VoidConfig.get().isOn("hud_panels")) {
			return;
		}
		Theme.Palette p = Theme.p();
		float a = VoidConfig.f("hud_panels.alpha");
		if (VoidConfig.flag("hud_panels.glow")) {
			Draw.glow(g, 0, 0, w, h, 7, Theme.argb(p.accent(), 0.28f * Fx.pulse(0)));
		}
		Draw.gradV(g, 0, 0, w, h, 4, Theme.argb(p.panel2(), a), Theme.argb(p.panel(), a));
		Draw.line(g, 0, 0, w, h, 4, Theme.argb(Theme.mix(p.border(), p.accent(), 0.5f), Math.min(1f, a + 0.15f)));
		Draw.gradV(g, 2, 3, 1.5f, h - 6, 1, Theme.argb(p.accent(), 1f), Theme.argb(p.accent2(), 1f));
	}

	// ----- info lines ----------------------------------------------------------------------------

	private void info(GuiGraphics g, Minecraft mc, LocalPlayer p, VoidConfig cfg) {
		List<String[]> group = new ArrayList<>();
		Theme.Palette t = Theme.p();
		for (String[] line : LINES) {
			if (!cfg.isOn(line[0]) || cfg.isOn("streamer") && (line[0].equals("coords") || line[0].equals("server"))) {
				continue;
			}
			String value = value(mc, p, line[0]);
			if (VoidConfig.flag(line[0] + ".own")) {
				int w = Draw.width(line[1] + " " + value) + 13;
				HudLayout.begin(g, "line_" + line[0], w, 15);
				panel(g, w, 15);
				Draw.text(g, line[1], 7, 4, Theme.argb(t.light(), 1f));
				Draw.text(g, value, 7 + Draw.width(line[1] + " "), 4, Theme.argb(t.text(), 1f));
				HudLayout.end(g);
			} else {
				group.add(new String[] {line[1], value});
			}
		}
		if (group.isEmpty()) {
			return;
		}
		int w = 0;
		for (String[] line : group) {
			w = Math.max(w, Draw.width(line[0] + " " + line[1]));
		}
		w += 13;
		int h = group.size() * 11 + 5;
		HudLayout.begin(g, "info", w, h);
		panel(g, w, h);
		for (int i = 0; i < group.size(); i++) {
			String[] line = group.get(i);
			Draw.text(g, line[0], 7, 4 + i * 11, Theme.argb(t.light(), 1f));
			Draw.text(g, line[1], 7 + Draw.width(line[0] + " "), 4 + i * 11, Theme.argb(t.text(), 1f));
		}
		HudLayout.end(g);
	}

	private String value(Minecraft mc, LocalPlayer p, String id) {
		return switch (id) {
			case "fps" -> String.valueOf(mc.getFps());
			case "cps" -> recent(leftClicks) + " | " + recent(rightClicks);
			case "ping" -> ping(mc, p) + " ms";
			case "coords" -> String.format(Locale.ROOT, "%.1f / %.1f / %.1f", p.getX(), p.getY(), p.getZ());
			case "compass" -> {
				float yaw = (Mth.wrapDegrees(p.getYRot()) + 360f) % 360f;
				yield DIRECTIONS[Math.round(yaw / 45f) % 8] + " (" + Math.round(yaw) + "\u00b0)";
			}
			case "clock" -> {
				String real = LocalTime.now().format(TIME);
				String game = gameTime(mc.level.getDayTime());
				yield switch (VoidConfig.i("clock.mode")) {
					case 1 -> game;
					case 2 -> real + " | " + game;
					default -> real;
				};
			}
			case "server" -> server(mc);
			case "memory" -> {
				Runtime rt = Runtime.getRuntime();
				yield (rt.totalMemory() - rt.freeMemory()) / 1048576L + " / " + rt.maxMemory() / 1048576L + " MB";
			}
			case "combo" -> String.valueOf(Combat.combo());
			case "reach" -> Combat.reachText();
			default -> Combat.popsText();
		};
	}

	/** Game ticks (0 = 6:00) as a clock. */
	public static String gameTime(long ticks) {
		long minutes = Math.floorMod(ticks, 24000L) * 60 / 1000;
		return String.format(Locale.ROOT, "%02d:%02d", (6 + minutes / 60) % 24, minutes % 60);
	}

	private static String server(Minecraft mc) {
		return mc.getCurrentServer() != null ? mc.getCurrentServer().ip : Lang.tr("Singleplayer");
	}

	private static int ping(Minecraft mc, LocalPlayer p) {
		PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
		return info == null ? 0 : info.getLatency();
	}

	private static String fill(Minecraft mc, LocalPlayer p, String s) {
		boolean hide = VoidConfig.get().isOn("streamer");
		return s.replace("{fps}", String.valueOf(mc.getFps())).replace("{ping}", String.valueOf(ping(mc, p))).replace("{time}", LocalTime.now().format(TIME))
			.replace("{name}", p.getName().getString()).replace("{server}", hide ? "***" : server(mc)).replace("{x}", hide ? "***" : String.valueOf(p.getBlockX()))
			.replace("{y}", hide ? "***" : String.valueOf(p.getBlockY())).replace("{z}", hide ? "***" : String.valueOf(p.getBlockZ()));
	}

	// ----- items ---------------------------------------------------------------------------------

	private void itemLine(GuiGraphics g, String id, ItemStack stack, String text, int color) {
		int w = 27 + Draw.width(text);
		HudLayout.begin(g, id, w, 19);
		panel(g, w, 19);
		g.renderItem(stack, 5, 1);
		Draw.text(g, text, 23, 6, Theme.argb(color, 1f));
		HudLayout.end(g);
	}

	private void armor(GuiGraphics g, Minecraft mc, LocalPlayer p) {
		List<ItemStack> list = new ArrayList<>();
		for (EquipmentSlot slot : ARMOR) {
			list.add(p.getItemBySlot(slot));
		}
		if (VoidConfig.flag("armor_hud.hands")) {
			list.add(p.getMainHandItem());
			list.add(p.getOffhandItem());
		}
		list.removeIf(ItemStack::isEmpty);
		if (list.isEmpty()) {
			if (!editing) {
				return;
			}
			list.add(new ItemStack(Items.DIAMOND_HELMET));
			list.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
		}
		int mode = VoidConfig.i("armor_hud.show");
		int w = mode == 2 ? 25 : mode == 0 ? 50 : 48;
		int h = list.size() * 17 + 3;
		HudLayout.begin(g, "armor", w, h);
		panel(g, w, h);
		for (int i = 0; i < list.size(); i++) {
			ItemStack s = list.get(i);
			int y = 2 + i * 17;
			g.renderItem(s, 5, y);
			if (mode != 2) {
				if (s.isDamageableItem()) {
					int left = s.getMaxDamage() - s.getDamageValue();
					float f = left / (float) s.getMaxDamage();
					Draw.text(g, mode == 0 ? Math.round(f * 100) + "%" : String.valueOf(left), 23, y + 5, Theme.argb(Theme.mix(0xFF4D6D, 0xB8FFB0, f), 1f));
				} else if (s.getCount() > 1) {
					Draw.text(g, "x" + s.getCount(), 23, y + 5, Theme.argb(Theme.p().text(), 1f));
				}
			}
		}
		HudLayout.end(g);
	}

	private static int count(LocalPlayer p, ItemStack like) {
		Inventory inv = p.getInventory();
		int total = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(like.getItem())) {
				total += s.getCount();
			}
		}
		return total;
	}

	private void counter(GuiGraphics g, LocalPlayer p) {
		ItemStack s = p.getMainHandItem();
		if (s.is(Items.BOW) || s.is(Items.CROSSBOW)) {
			s = new ItemStack(Items.ARROW);
		}
		if (s.isEmpty()) {
			if (!editing) {
				return;
			}
			s = new ItemStack(Items.ENDER_PEARL);
		}
		itemLine(g, "counter", s, "x" + count(p, s), Theme.p().text());
	}

	private void shield(GuiGraphics g, LocalPlayer p) {
		ItemStack s = p.getOffhandItem().is(Items.SHIELD) ? p.getOffhandItem() : p.getMainHandItem().is(Items.SHIELD) ? p.getMainHandItem() : ItemStack.EMPTY;
		if (s.isEmpty()) {
			if (!editing) {
				return;
			}
			s = new ItemStack(Items.SHIELD);
		}
		float wait = p.getCooldowns().getCooldownPercent(s, 0f);
		String text = wait > 0 ? Lang.tr("Disabled") + " " + Math.round(wait * 100) + "%" : p.isBlocking() ? Lang.tr("Blocking") : Lang.tr("Ready");
		itemLine(g, "shield", s, text, wait > 0 ? 0xFF5C7A : p.isBlocking() ? 0x8AD8FF : 0xB8FFB0);
	}

	// ----- potions -------------------------------------------------------------------------------

	private void potions(GuiGraphics g, Minecraft mc, LocalPlayer p) {
		List<MobEffectInstance> list = new ArrayList<>(p.getActiveEffects());
		if (list.isEmpty()) {
			if (editing) {
				HudLayout.begin(g, "potions", 84, 24);
				panel(g, 84, 24);
				Draw.text(g, Lang.tr("Potions"), 26, 8, Theme.argb(Theme.p().text(), 1f));
				HudLayout.end(g);
			}
			return;
		}
		list.sort((a, b) -> Integer.compare(b.isInfiniteDuration() ? Integer.MAX_VALUE : b.getDuration(), a.isInfiniteDuration() ? Integer.MAX_VALUE : a.getDuration()));
		int w = 0;
		List<String> names = new ArrayList<>();
		for (MobEffectInstance e : list) {
			String n = e.getEffect().value().getDisplayName().getString() + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "");
			names.add(n);
			w = Math.max(w, Draw.width(n));
		}
		w = Math.max(w, 34) + 34;
		int h = list.size() * 23 + 3;
		HudLayout.begin(g, "potions", w, h);
		panel(g, w, h);
		for (int i = 0; i < list.size(); i++) {
			MobEffectInstance e = list.get(i);
			int y = 3 + i * 23;
			int c = e.getEffect().value().getColor();
			boolean ending = !e.isInfiniteDuration() && e.getDuration() < 200;
			float a = ending ? 0.55f + 0.45f * (float) Math.sin(Fx.time() * 9) : 1f;
			Draw.orb(g, 16, y + 9, 13, Theme.argb(c, 0.35f));
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Gui.getMobEffectSprite(e.getEffect()), 7, y, 18, 18, Theme.argb(0xFFFFFF, a));
			Draw.text(g, names.get(i), 29, y, Theme.argb(Theme.p().text(), 1f));
			Draw.text(g, MobEffectUtil.formatDuration(e, 1f, mc.level.tickRateManager().tickrate()).getString(), 29, y + 10, Theme.argb(ending ? 0xFF5C7A : Theme.p().muted(), 1f));
		}
		HudLayout.end(g);
	}

	// ----- target --------------------------------------------------------------------------------

	private void target(GuiGraphics g, Minecraft mc, LocalPlayer p) {
		LivingEntity t = Combat.target();
		if (t == null && editing) {
			t = p;
		}
		if (t == null) {
			shownHealth = 1f;
			return;
		}
		Theme.Palette c = Theme.p();
		float max = Math.max(1f, t.getMaxHealth());
		float now = Mth.clamp(t.getHealth() / max, 0f, 1f);
		shownHealth += (now - shownHealth) * 0.12f;
		String name = Draw.fit(t.getName().getString(), 110);
		String hp = String.format(Locale.ROOT, "%.1f", t.getHealth() + t.getAbsorptionAmount());
		String dist = String.format(Locale.ROOT, "%.1f m", t.distanceTo(p));
		int w = Math.max(116, Draw.width(name) + Draw.width(dist) + 24);
		HudLayout.begin(g, "target", w, 31);
		panel(g, w, 31);
		Draw.text(g, name, 8, 5, Theme.argb(c.text(), 1f));
		Draw.text(g, dist, w - 6 - Draw.width(dist), 5, Theme.argb(c.muted(), 1f));
		float bw = w - 14;
		Draw.round(g, 8, 17, bw, 9, 4, Theme.argb(0x000000, 0.5f));
		if (shownHealth > now + 0.01f) {
			Draw.round(g, 8, 17, Math.max(8, bw * shownHealth), 9, 4, Theme.argb(0xFFFFFF, 0.35f));
		}
		if (now > 0) {
			int end = Theme.mix(0xFF4D6D, c.accent2(), now);
			Draw.gradH(g, 8, 17, Math.max(8, bw * now), 9, 4, Theme.argb(Theme.mix(0xC01848, c.accent(), now), 1f), Theme.argb(end, 1f));
		}
		Draw.text(g, hp, 8 + (bw - Draw.width(hp)) / 2f, 18, Theme.argb(0xFFFFFF, 1f));
		HudLayout.end(g);
	}

	// ----- keys ----------------------------------------------------------------------------------

	private void keystrokes(GuiGraphics g, Minecraft mc) {
		HudLayout.begin(g, "keys", 64, 82);
		key(g, 22, 0, 20, 20, "W", mc.options.keyUp.isDown());
		key(g, 0, 22, 20, 20, "A", mc.options.keyLeft.isDown());
		key(g, 22, 22, 20, 20, "S", mc.options.keyDown.isDown());
		key(g, 44, 22, 20, 20, "D", mc.options.keyRight.isDown());
		key(g, 0, 44, 31, 20, "LMB", mc.options.keyAttack.isDown());
		key(g, 33, 44, 31, 20, "RMB", mc.options.keyUse.isDown());
		key(g, 0, 66, 64, 14, "SPACE", mc.options.keyJump.isDown());
		HudLayout.end(g);
	}

	private void key(GuiGraphics g, int x, int y, int w, int h, String label, boolean down) {
		Theme.Palette p = Theme.p();
		float d = Fx.to("key:" + label, down ? 1f : 0f, "anim.toggle", 22f);
		if (d > 0.02f) {
			Draw.glow(g, x, y, w, h, 8, Theme.argb(p.accent(), 0.7f * d));
		}
		Draw.round(g, x, y, w, h, 4, Theme.argb(p.panel(), 0.65f));
		Draw.gradV(g, x, y, w, h, 4, Theme.argb(p.accent2(), 0.9f * d), Theme.argb(p.accent(), 0.95f * d));
		Draw.line(g, x, y, w, h, 4, Theme.argb(Theme.mix(p.border(), p.light(), d), 0.9f));
		Draw.text(g, label, x + (w - Draw.width(label)) / 2f, y + (h - 8) / 2f, Theme.argb(p.text(), 1f));
	}

	// ----- minimap -------------------------------------------------------------------------------

	private void minimap(GuiGraphics g, LocalPlayer p, float partial) {
		int s = VoidConfig.i("minimap.size");
		boolean round = VoidConfig.flag("minimap.round");
		Theme.Palette c = Theme.p();
		HudLayout.begin(g, "minimap", s, s);
		if (round) {
			Draw.orb(g, s / 2f, s / 2f, s * 0.75f, Theme.argb(c.accent(), 0.5f));
			Draw.tex(g, Draw.DISC, 0, 0, s, s, Theme.argb(c.panel(), 0.9f));
		} else {
			Draw.glow(g, 0, 0, s, s, 9, Theme.argb(c.accent(), 0.4f));
			g.fill(0, 0, s, s, Theme.argb(c.panel(), 0.9f));
		}
		Draw.tex(g, Minimap.ID, 0, 0, s, s, 0xFFFFFFFF);
		if (round) {
			Draw.tex(g, Draw.RING, -s * 0.045f, -s * 0.045f, s * 1.09f, s * 1.09f, Theme.argb(c.accent(), 1f));
		} else {
			Draw.line(g, -1, -1, s + 2, s + 2, 2, Theme.argb(c.accent(), 1f));
		}
		float k = s / (float) Minimap.blocks();
		float px = s / 2f + (float) (Mth.lerp(partial, p.xo, p.getX()) - Minimap.centerX) * k;
		float py = s / 2f + (float) (Mth.lerp(partial, p.zo, p.getZ()) - Minimap.centerZ) * k;
		float turn = (float) Math.toRadians(p.getViewYRot(partial) + 180f);
		Draw.orb(g, px, py, 8, Theme.argb(0x000000, 0.55f));
		g.pose().pushMatrix();
		g.pose().translate(px, py);
		g.pose().rotate(turn);
		g.fill(0, -4, 1, 3, 0xFFFFFFFF);
		g.fill(-1, -2, 2, 3, 0xFFFFFFFF);
		g.fill(-2, 0, 3, 3, 0xFFFFFFFF);
		g.pose().popMatrix();
		Draw.text(g, "N", s / 2f - 2.5f, 2, Theme.argb(0xFFFFFF, 1f));
		HudLayout.end(g);
	}

	// ----- hotbar --------------------------------------------------------------------------------

	private static boolean noHotbar(Minecraft mc) {
		return !VoidConfig.get().isOn("hotbar") || mc.player == null || mc.player.isSpectator();
	}

	/** Light behind the hotbar, so the items keep their real colors. */
	public void hotbarGlow(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (noHotbar(mc)) {
			return;
		}
		Draw.alpha = 1f;
		Theme.Palette p = Theme.p();
		float x = g.guiWidth() / 2f - 91;
		float y = g.guiHeight() - 22;
		float glow = VoidConfig.f("hotbar.glow");
		float want = x + mc.player.getInventory().getSelectedSlot() * 20;
		hotbarX = hotbarX < 0 || Math.abs(hotbarX - want) > 200 ? want : hotbarX + (want - hotbarX) * 0.35f;
		Draw.glow(g, x, y, 182, 22, 9, Theme.argb(p.accent(), 0.45f * glow));
		Draw.glow(g, hotbarX, y - 1, 22, 23, 10, Theme.argb(p.accent2(), 0.9f * glow * Fx.pulse(1)));
	}

	/** Frame, drawn directly after the hotbar. */
	public void hotbar(GuiGraphics g, DeltaTracker delta) {
		if (noHotbar(Minecraft.getInstance())) {
			return;
		}
		Draw.alpha = 1f;
		Theme.Palette p = Theme.p();
		float x = g.guiWidth() / 2f - 91;
		float y = g.guiHeight() - 22;
		if (VoidConfig.flag("hotbar.frame")) {
			Draw.line(g, x - 1, y - 1, 184, 24, 3, Theme.argb(p.accent(), 0.9f));
		}
		Draw.fadeRight(g, hotbarX, y, 22, 22, 3, Theme.argb(p.accent2(), 0.18f));
		Draw.line(g, hotbarX - 1, y - 1, 24, 24, 3, Theme.argb(p.accent2(), 1f));
	}

	// ----- low health ----------------------------------------------------------------------------

	private void lowHealth(GuiGraphics g, LocalPlayer p) {
		if (!p.isAlive() || p.getHealth() > VoidConfig.f("low_health.hearts") * 2f || p.isCreative() || p.isSpectator()) {
			return;
		}
		int sw = g.guiWidth();
		int sh = g.guiHeight();
		int c = VoidConfig.i("low_health.color");
		float a = (0.35f + 0.25f * (float) Math.sin(Fx.time() * 5)) * VoidConfig.f("low_health.power");
		g.fillGradient(0, 0, sw, sh / 4, Theme.argb(c, a), Theme.argb(c, 0f));
		g.fillGradient(0, sh - sh / 4, sw, sh, Theme.argb(c, 0f), Theme.argb(c, a));
		Draw.tex(g, Draw.RAMP, 0, 0, sw / 6f, sh, Theme.argb(c, a));
		Draw.spin(g, Draw.RAMP, sw - sw / 12f, sh / 2f, sw / 6f, sh, (float) Math.PI, Theme.argb(c, a));
	}

	// ----- click counter: only real mouse buttons, nothing is ever clicked for you ---------------

	private void pollClicks(Minecraft mc) {
		long window = mc.getWindow().handle();
		boolean left = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		boolean right = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
		long now = System.currentTimeMillis();
		if (left && !leftWasDown) {
			leftClicks.addLast(now);
		}
		if (right && !rightWasDown) {
			rightClicks.addLast(now);
		}
		leftWasDown = left;
		rightWasDown = right;
	}

	private static int recent(ArrayDeque<Long> clicks) {
		long cutoff = System.currentTimeMillis() - 1000L;
		while (!clicks.isEmpty() && clicks.peekFirst() < cutoff) {
			clicks.pollFirst();
		}
		return clicks.size();
	}
}
