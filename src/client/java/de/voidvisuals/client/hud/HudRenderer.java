package de.voidvisuals.client.hud;

import de.voidvisuals.client.Keys;
import de.voidvisuals.client.Lang;
import de.voidvisuals.client.Notify;
import de.voidvisuals.client.PerfStats;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.badges.Badge;
import de.voidvisuals.client.badges.Badges;
import de.voidvisuals.client.features.Combat;
import de.voidvisuals.client.features.Minimap;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fonts;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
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
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Draws all HUD modules. */
public final class HudRenderer implements HudElement {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final String[] DIRECTIONS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	/** Order of the info lines: module id, short label. */
	private static final String[][] LINES = {{"fps", "FPS"}, {"cps", "CPS"}, {"ping", "PING"}, {"coords", "XYZ"}, {"compass", "DIR"}, {"clock", "TIME"},
		{"biome", "BIOME"}, {"server", "IP"}, {"network", "NET"}, {"playtime", "PLAY"}, {"memory", "MEM"}, {"combo", "COMBO"}, {"reach", "REACH"}, {"totem_pops", "POPS"}};

	private float shownHealth = 1f;
	private float hotbarX = -1;

	/** True while the HUD editor is open: elements without content show an example. */
	public static boolean editing;

	// ----- drawing with the look of the current element --------------------------------------------

	private static int c(int rgb, float a) {
		return Draw.c(rgb, a);
	}

	private static int width(String s) {
		return Fonts.width(s, HudLayout.style.font);
	}

	/** Main text color, own colors of an element come first. */
	private static int textColor() {
		return HudLayout.style.text >= 0 ? HudLayout.style.text : Theme.p().text();
	}

	private static int accent() {
		return HudLayout.style.accent >= 0 ? HudLayout.style.accent : Theme.p().accent();
	}

	private static int accent2() {
		return HudLayout.style.accent >= 0 ? Theme.mix(HudLayout.style.accent, 0xFFFFFF, 0.35f) : Theme.p().accent2();
	}

	private static int labelColor() {
		return HudLayout.style.accent >= 0 ? Theme.mix(HudLayout.style.accent, 0xFFFFFF, 0.25f) : Theme.p().light();
	}

	private static void text(GuiGraphics g, String s, float x, float y, int rgb) {
		text(g, s, x, y, rgb, 1f);
	}

	private static void text(GuiGraphics g, String s, float x, float y, int rgb, float a) {
		HudStyle st = HudLayout.style;
		if (st.glow > 0.02f && !s.isBlank()) {
			int w = width(s);
			Draw.glow(g, x, y + 1, w, 6, 5 + 3 * st.glow, c(rgb, 0.5f * st.glow * a));
		}
		Draw.text(g, Fonts.of(s, st.font), x, y, 1f, c(rgb, a), st.shadow);
	}

	@Override
	public void render(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		PerfStats.frame();
		if (player == null) {
			return;
		}
		Fx.hudFrame();
		Notify.draw(g, false);
		if (mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		Draw.alpha = 1f;
		VoidConfig cfg = VoidConfig.get();
		HudLayout.startFrame();
		if (cfg.isOn("low_health")) {
			lowHealth(g, player);
		}
		info(g, mc, player, cfg);
		if (cfg.isOn("armor_hud")) {
			armor(g, player);
		}
		if (cfg.isOn("durability")) {
			tool(g, player);
		}
		if (cfg.isOn("totem_counter")) {
			int n = count(player, new ItemStack(Items.TOTEM_OF_UNDYING));
			HudLayout.use("totem");
			itemLine(g, "totem", new ItemStack(Items.TOTEM_OF_UNDYING), "x" + n, n == 0 ? 0xFF5C7A : textColor());
		}
		if (cfg.isOn("keystrokes")) {
			Keystrokes.draw(g, mc);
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
		if (cfg.isOn("server_info")) {
			serverInfo(g, mc, player);
		}
		if (cfg.isOn("badge_hud")) {
			badge(g, player);
		}
		if (cfg.isOn("widget")) {
			String s = fill(mc, player, VoidConfig.text("widget.text"));
			if (!s.isBlank()) {
				HudStyle st = HudLayout.use("widget");
				int w = width(s) + 12;
				HudLayout.element(g, "widget", w, 15, q -> {
					panel(q, w, 15);
					text(q, s, 7, 4, st.text >= 0 ? st.text : VoidConfig.i("widget.color"));
				});
			}
		}
		if (cfg.isOn("minimap") && Minimap.ready()) {
			minimap(g, player, delta.getGameTimeDeltaPartialTick(false));
		}
		HudLayout.endFrame(g);
	}

	/** Glass panel in the colors of the theme or of the element. */
	static void panel(GuiGraphics g, float w, float h) {
		HudStyle st = HudLayout.style;
		if (st.panel == 2 || st.panel == 0 && !VoidConfig.get().isOn("hud_panels")) {
			return;
		}
		Theme.Palette p = Theme.p();
		float a = VoidConfig.f("hud_panels.alpha");
		if (VoidConfig.flag("hud_panels.glow")) {
			Draw.glow(g, 0, 0, w, h, 7, c(accent(), 0.28f * Fx.pulse(0)));
		}
		int top = st.back >= 0 ? Theme.mix(st.back, 0xFFFFFF, 0.06f) : p.panel2();
		int bottom = st.back >= 0 ? st.back : p.panel();
		Draw.gradV(g, 0, 0, w, h, 4, c(top, a), c(bottom, a));
		Draw.shine(g, 0, 0, w, Math.min(h, 12), 4, 0.05f);
		Draw.line(g, 0, 0, w, h, 4, c(Theme.mix(p.border(), accent(), 0.5f), Math.min(1f, a + 0.15f)));
		Draw.gradV(g, 2, 3, 1.5f, h - 6, 1, c(accent(), 1f), c(accent2(), 1f));
	}

	// ----- info lines ----------------------------------------------------------------------------

	private void info(GuiGraphics g, Minecraft mc, LocalPlayer p, VoidConfig cfg) {
		List<String[]> group = new ArrayList<>();
		for (String[] line : LINES) {
			if (!cfg.isOn(line[0]) || cfg.isOn("streamer") && (line[0].equals("coords") || line[0].equals("server"))) {
				continue;
			}
			String value = value(mc, p, line[0]);
			if (VoidConfig.flag(line[0] + ".own")) {
				HudLayout.use("line_" + line[0]);
				int at = 7 + width(line[1] + " ");
				int w = at + width(value) + 6;
				HudLayout.element(g, "line_" + line[0], w, 15, q -> {
					panel(q, w, 15);
					text(q, line[1], 7, 4, labelColor());
					text(q, value, at, 4, textColor());
				});
			} else {
				group.add(new String[] {line[1], value});
			}
		}
		if (group.isEmpty()) {
			return;
		}
		HudLayout.use("info");
		int widest = 0;
		for (String[] line : group) {
			widest = Math.max(widest, width(line[0] + " ") + width(line[1]));
		}
		int w = widest + 13;
		int h = group.size() * 11 + 5;
		HudLayout.element(g, "info", w, h, q -> {
			panel(q, w, h);
			for (int i = 0; i < group.size(); i++) {
				String[] line = group.get(i);
				text(q, line[0], 7, 4 + i * 11, labelColor());
				text(q, line[1], 7 + width(line[0] + " "), 4 + i * 11, textColor());
			}
		});
	}

	private String value(Minecraft mc, LocalPlayer p, String id) {
		return switch (id) {
			case "fps" -> String.valueOf(mc.getFps());
			case "cps" -> Keys.cps(mc.options.keyAttack) + " | " + Keys.cps(mc.options.keyUse);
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
			case "biome" -> biome(mc, p);
			case "network" -> NetStats.text(ping(mc, p));
			case "playtime" -> PlayTime.text();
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

	/** Name of the biome at the feet of the player in the language of the game. */
	private static String biome(Minecraft mc, LocalPlayer p) {
		return mc.level.getBiome(p.blockPosition()).unwrapKey().map(k -> Component.translatable(k.identifier().toLanguageKey("biome")).getString()).orElse("-");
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
		int w = 27 + width(text);
		HudLayout.element(g, id, w, 19, q -> {
			panel(q, w, 19);
			item(q, stack, 5, 1);
			text(q, text, 23, 6, color);
		});
	}

	/** Items can not be transparent, so they show up in the second half of a fade. */
	private static void item(GuiGraphics g, ItemStack s, int x, int y) {
		if (Draw.alpha > 0.45f * HudLayout.style.alpha || HudRenderer.editing) {
			g.renderItem(s, x, y);
		}
	}

	private static int wear(float f) {
		return Theme.mix(0xFF4D6D, 0xB8FFB0, f);
	}

	private void armor(GuiGraphics g, LocalPlayer p) {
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
		HudLayout.use("armor");
		int mode = VoidConfig.i("armor_hud.show");
		List<String> texts = new ArrayList<>();
		int widest = 0;
		for (ItemStack s : list) {
			int left = s.getMaxDamage() - s.getDamageValue();
			String t = mode == 2 ? "" : s.isDamageableItem() ? mode == 0 ? Math.round(left * 100f / s.getMaxDamage()) + "%" : String.valueOf(left) : s.getCount() > 1 ? "x" + s.getCount() : "";
			texts.add(t);
			widest = Math.max(widest, width(t));
		}
		int w = widest == 0 ? 25 : 28 + widest;
		int h = list.size() * 17 + 3;
		HudLayout.element(g, "armor", w, h, q -> {
			panel(q, w, h);
			for (int i = 0; i < list.size(); i++) {
				ItemStack s = list.get(i);
				int y = 2 + i * 17;
				item(q, s, 5, y);
				text(q, texts.get(i), 23, y + 5, s.isDamageableItem() ? wear(1f - s.getDamageValue() / (float) s.getMaxDamage()) : textColor());
			}
		});
	}

	/** Durability of the tool in the hand with a bar. */
	private void tool(GuiGraphics g, LocalPlayer p) {
		ItemStack held = p.getMainHandItem();
		if (!held.isDamageableItem()) {
			if (!editing) {
				return;
			}
			held = new ItemStack(Items.DIAMOND_PICKAXE);
			held.setDamageValue(500);
		}
		ItemStack s = held;
		int max = s.getMaxDamage();
		int left = max - s.getDamageValue();
		float f = left / (float) max;
		HudLayout.use("tool");
		String t = VoidConfig.i("durability.show") == 1 ? Math.round(f * 100) + "%" : left + " / " + max;
		boolean warn = f * 100 <= VoidConfig.f("durability.warn");
		int w = Math.max(82, 32 + width(t));
		HudLayout.element(g, "tool", w, 22, q -> {
			panel(q, w, 22);
			item(q, s, 5, 3);
			float blink = warn ? 0.6f + 0.4f * (float) Math.sin(Fx.time() * 9) : 1f;
			text(q, t, 25, 3, warn ? 0xFF5C7A : textColor(), blink);
			Draw.round(q, 25, 14, w - 31, 4, 2, c(0x000000, 0.5f));
			Draw.round(q, 25, 14, Math.max(4, (w - 31) * f), 4, 2, c(wear(f), blink));
		});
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
		HudLayout.use("counter");
		itemLine(g, "counter", s, "x" + count(p, s), textColor());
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
		HudLayout.use("shield");
		itemLine(g, "shield", s, text, wait > 0 ? 0xFF5C7A : p.isBlocking() ? 0x8AD8FF : 0xB8FFB0);
	}

	// ----- server --------------------------------------------------------------------------------

	private void serverInfo(GuiGraphics g, Minecraft mc, LocalPlayer p) {
		HudLayout.use("serverinfo");
		boolean hide = VoidConfig.get().isOn("streamer");
		List<String[]> rows = new ArrayList<>();
		String name = mc.getCurrentServer() == null ? Lang.tr("Singleplayer") : hide ? "***" : mc.getCurrentServer().name.isBlank() ? mc.getCurrentServer().ip : mc.getCurrentServer().name;
		int online = mc.getConnection() == null ? 1 : mc.getConnection().getOnlinePlayers().size();
		rows.add(new String[] {Lang.tr("Players"), String.valueOf(online)});
		rows.add(new String[] {"Ping", ping(mc, p) + " ms"});
		rows.add(new String[] {"TPS", NetStats.tpsText()});
		String brand = mc.getConnection() == null ? null : mc.getConnection().serverBrand();
		if (brand != null && !brand.isBlank() && VoidConfig.flag("server_info.brand")) {
			rows.add(new String[] {"Software", brand.length() > 24 ? brand.substring(0, 24) : brand});
		}
		int widest = width(name);
		for (String[] r : rows) {
			widest = Math.max(widest, width(r[0]) + width(r[1]) + 10);
		}
		int w = widest + 14;
		int h = 17 + rows.size() * 10;
		HudLayout.element(g, "serverinfo", w, h, q -> {
			panel(q, w, h);
			text(q, name, 7, 4, labelColor());
			for (int i = 0; i < rows.size(); i++) {
				String[] r = rows.get(i);
				text(q, r[0], 7, 15 + i * 10, Theme.p().muted());
				text(q, r[1], w - 6 - width(r[1]), 15 + i * 10, textColor());
			}
		});
	}

	/** Your own badge as a small card. */
	private void badge(GuiGraphics g, LocalPlayer p) {
		Badge b = Badges.of(p.getUUID(), p.getGameProfile().name());
		if (b == null) {
			if (!editing) {
				return;
			}
			b = Badge.EXAMPLE;
		}
		Badge own = b;
		HudLayout.use("badge");
		String name = p.getGameProfile().name();
		String title = Lang.tr(own.name());
		int w = Math.max(width(name), width(title)) + 34;
		HudLayout.element(g, "badge", w, 26, q -> {
			panel(q, w, 26);
			Badges.draw(q, own, 16, 13, 17, 1f);
			text(q, name, 28, 4, textColor());
			text(q, title, 28, 14, own.color(Fx.time()));
		});
	}

	// ----- potions -------------------------------------------------------------------------------

	private void potions(GuiGraphics g, Minecraft mc, LocalPlayer p) {
		HudLayout.use("potions");
		List<MobEffectInstance> list = new ArrayList<>(p.getActiveEffects());
		if (list.isEmpty()) {
			if (editing) {
				HudLayout.element(g, "potions", 84, 24, q -> {
					panel(q, 84, 24);
					text(q, Lang.tr("Potions"), 26, 8, textColor());
				});
			}
			return;
		}
		list.sort((a, b) -> Integer.compare(b.isInfiniteDuration() ? Integer.MAX_VALUE : b.getDuration(), a.isInfiniteDuration() ? Integer.MAX_VALUE : a.getDuration()));
		int widest = 34;
		List<String> names = new ArrayList<>();
		List<String> times = new ArrayList<>();
		for (MobEffectInstance e : list) {
			String n = e.getEffect().value().getDisplayName().getString() + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "");
			names.add(n);
			times.add(MobEffectUtil.formatDuration(e, 1f, mc.level.tickRateManager().tickrate()).getString());
			widest = Math.max(widest, width(n));
		}
		int w = widest + 34;
		int h = list.size() * 23 + 3;
		HudLayout.element(g, "potions", w, h, q -> {
			panel(q, w, h);
			for (int i = 0; i < list.size(); i++) {
				MobEffectInstance e = list.get(i);
				int y = 3 + i * 23;
				boolean ending = !e.isInfiniteDuration() && e.getDuration() < 200;
				float a = ending ? 0.55f + 0.45f * (float) Math.sin(Fx.time() * 9) : 1f;
				Draw.orb(q, 16, y + 9, 13, c(e.getEffect().value().getColor(), 0.35f));
				q.blitSprite(RenderPipelines.GUI_TEXTURED, Gui.getMobEffectSprite(e.getEffect()), 7, y, 18, 18, c(0xFFFFFF, a));
				text(q, names.get(i), 29, y, textColor());
				text(q, times.get(i), 29, y + 10, ending ? 0xFF5C7A : Theme.p().muted());
			}
		});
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
		HudLayout.use("target");
		float max = Math.max(1f, t.getMaxHealth());
		float now = Mth.clamp(t.getHealth() / max, 0f, 1f);
		shownHealth += (now - shownHealth) * Math.min(1f, Fx.dt * 7f);
		String name = Draw.fit(t.getName().getString(), 110);
		String hp = String.format(Locale.ROOT, "%.1f", t.getHealth() + t.getAbsorptionAmount());
		String dist = String.format(Locale.ROOT, "%.1f m", t.distanceTo(p));
		Badge badge = t instanceof Player o && VoidConfig.flag("badges.target") ? Badges.of(o.getUUID(), o.getGameProfile().name()) : null;
		int left = badge == null ? 8 : 20;
		int w = Math.max(116, width(name) + width(dist) + left + 16);
		HudLayout.element(g, "target", w, 31, q -> {
			panel(q, w, 31);
			if (badge != null) {
				Badges.draw(q, badge, 13, 9, 10, 1f);
			}
			text(q, name, left, 5, textColor());
			text(q, dist, w - 6 - width(dist), 5, Theme.p().muted());
			float bw = w - 14;
			Draw.round(q, 8, 17, bw, 9, 4, c(0x000000, 0.5f));
			if (shownHealth > now + 0.01f) {
				Draw.round(q, 8, 17, Math.max(8, bw * shownHealth), 9, 4, c(0xFFFFFF, 0.35f));
			}
			if (now > 0) {
				Draw.gradH(q, 8, 17, Math.max(8, bw * now), 9, 4, c(Theme.mix(0xC01848, accent(), now), 1f), c(Theme.mix(0xFF4D6D, accent2(), now), 1f));
			}
			text(q, hp, 8 + (bw - width(hp)) / 2f, 18, 0xFFFFFF);
		});
	}

	// ----- minimap -------------------------------------------------------------------------------

	private void minimap(GuiGraphics g, LocalPlayer p, float partial) {
		int s = VoidConfig.i("minimap.size");
		boolean round = VoidConfig.flag("minimap.round");
		Theme.Palette c = Theme.p();
		HudLayout.use("minimap");
		HudLayout.element(g, "minimap", s, s, q -> map(q, p, partial, s, round, c));
	}

	private static void map(GuiGraphics g, LocalPlayer p, float partial, int s, boolean round, Theme.Palette c) {
		if (round) {
			Draw.orb(g, s / 2f, s / 2f, s * 0.75f, c(accent(), 0.5f));
			Draw.tex(g, Draw.DISC, 0, 0, s, s, c(c.panel(), 0.9f));
		} else {
			Draw.glow(g, 0, 0, s, s, 9, c(accent(), 0.4f));
			g.fill(0, 0, s, s, c(c.panel(), 0.9f));
		}
		Draw.tex(g, Minimap.ID, 0, 0, s, s, c(0xFFFFFF, 1f));
		if (round) {
			Draw.tex(g, Draw.RING, -s * 0.045f, -s * 0.045f, s * 1.09f, s * 1.09f, c(accent(), 1f));
		} else {
			Draw.line(g, -1, -1, s + 2, s + 2, 2, c(accent(), 1f));
		}
		float k = s / (float) Minimap.blocks();
		float px = s / 2f + (float) (Mth.lerp(partial, p.xo, p.getX()) - Minimap.centerX) * k;
		float py = s / 2f + (float) (Mth.lerp(partial, p.zo, p.getZ()) - Minimap.centerZ) * k;
		float turn = (float) Math.toRadians(p.getViewYRot(partial) + 180f);
		Draw.orb(g, px, py, 8, c(0x000000, 0.55f));
		g.pose().pushMatrix();
		g.pose().translate(px, py);
		g.pose().rotate(turn);
		g.fill(0, -4, 1, 3, 0xFFFFFFFF);
		g.fill(-1, -2, 2, 3, 0xFFFFFFFF);
		g.fill(-2, 0, 3, 3, 0xFFFFFFFF);
		g.pose().popMatrix();
		Draw.text(g, "N", s / 2f - 2.5f, 2, c(0xFFFFFF, 1f));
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
		hotbarX = hotbarX < 0 || Math.abs(hotbarX - want) > 200 ? want : hotbarX + (want - hotbarX) * Math.min(1f, Fx.dt * 22f);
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
}
