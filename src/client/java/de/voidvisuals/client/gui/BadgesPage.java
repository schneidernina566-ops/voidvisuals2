package de.voidvisuals.client.gui;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.Modules;
import de.voidvisuals.client.Notify;
import de.voidvisuals.client.Setting;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.badges.Badge;
import de.voidvisuals.client.badges.Badges;
import de.voidvisuals.client.badges.OfficialList;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import de.voidvisuals.client.ui.Theme;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Choose a badge, design own ones and decide where badges are shown. */
final class BadgesPage {
	private final Window ui;
	private final Badges.Custom draft = new Badges.Custom();
	/** Id of the own badge that is changed, "" = a new one. */
	private String editing = "";
	private String grant = "supporter";

	BadgesPage(Window ui) {
		this.ui = ui;
	}

	private static String tr(String s) {
		return Ui.tr(s);
	}

	private static UUID me() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null ? mc.player.getUUID() : mc.getUser().getProfileId();
	}

	private void save() {
		ui.changed();
		ui.saveNow();
	}

	int draw(GuiGraphics g, int x, int y, int fullW) {
		Theme.Palette p = Ui.p();
		VoidConfig cfg = VoidConfig.get();
		int w = Math.min(fullW, 560);
		String name = Minecraft.getInstance().getUser().getName();
		y = ui.head(g, "badge", "Badges", "A sign next to your name, only on your own screen", x, y, w);

		// what it looks like next to the name
		Badge now = Badges.of(me(), name);
		ui.card(g, x, y, w, 40, 0f, now == null ? 0f : 0.8f);
		if (now == null) {
			Draw.text(g, name, x + 14, y + 12, 1.4f, Draw.c(p.muted(), 1f));
			Draw.text(g, tr("No badge"), x + 14, y + 27, 0.8f, Draw.c(p.muted(), 1f));
		} else {
			Badges.draw(g, now, x + 22, y + 20, 26, 1f);
			Draw.text(g, name, x + 42, y + 9, 1.4f, Draw.c(p.text(), 1f));
			Draw.text(g, tr(now.name()) + (now.official() ? "  -  " + tr("official") : ""), x + 42, y + 25, Draw.c(now.color(Fx.time()), 1f));
		}
		y += 46;

		y = ui.section(g, "Your badges", x, y, w);
		List<Badge> mine = Badges.choices(me());
		int cols = Math.max(2, Math.min(4, w / 132));
		float cw = (w - 5f * (cols - 1)) / cols;
		int n = 0;
		tile(g, null, x, y, cw, cfg.badgeOwn.equals("none"));
		n++;
		for (Badge b : mine) {
			tile(g, b, x + (n % cols) * (cw + 5), y + (n / cols) * 31, cw, now != null && now.id().equals(b.id()));
			n++;
		}
		y += (n + cols - 1) / cols * 31 + 4;

		y = designer(g, x, y, w);
		y = friends(g, x, y, w);

		y = ui.section(g, "Where badges appear", x, y + 4, w);
		for (Setting set : Modules.GROUPS.get("badges").settings) {
			y += ui.setting(g, set, x, y, w);
		}
		y += 2;
		ui.toggleRow(g, "badge_hud_row", x, y, w, "As a card in the HUD", cfg.isOn("badge_hud"), () -> cfg.set("badge_hud", !cfg.isOn("badge_hud")));
		y += 24;

		y = ui.section(g, "Official badges", x, y, w);
		int per = w < 330 ? 4 : Badge.OFFICIAL.size();
		float bw = (w - 5f * (per - 1)) / per;
		for (int i = 0; i < Badge.OFFICIAL.size(); i++) {
			Badge b = Badge.OFFICIAL.get(i);
			float bx = x + i % per * (bw + 5);
			float by = y + i / per * 45;
			boolean have = b.creator() ? Badges.isCreator(me()) : mine.contains(b);
			ui.card(g, bx, by, bw, 40, 0f, have ? 0.8f : 0f);
			Badges.draw(g, b, bx + bw / 2, by + 15, 20, have ? 1f : 0.55f);
			ui.centeredFit(g, b.name(), bx + bw / 2, by + 28, bw - 4, have ? p.text() : p.muted());
			if (!have) {
				Draw.icon(g, "lock", bx + bw - 11, by + 3, 8, Draw.c(p.muted(), 1f));
			}
		}
		y += (Badge.OFFICIAL.size() + per - 1) / per * 45;
		y += ui.para(g, "Only KINGPIGGY17 gives official badges. They are in a list with a digital signature, so nobody can add himself. The creator badge belongs to one account and can not be given away.", x + 4, y, w - 8, p.muted()) + 6;
		return Badges.creatorHere() ? creator(g, x, y, w) : y;
	}

	private void tile(GuiGraphics g, Badge b, float x, float y, float w, boolean on) {
		Theme.Palette p = Ui.p();
		String id = "badge_" + (b == null ? "none" : b.id());
		float hv = Fx.hover(id, ui.hover(x, y, w, 26));
		ui.card(g, x, y, w, 26, hv, Fx.to(id + "on", on ? 1f : 0f, "anim.toggle", 10f));
		boolean own = b != null && !b.official();
		if (b == null) {
			Draw.icon(g, "close", x + 8, y + 7, 12, Draw.c(p.muted(), 1f));
		} else {
			Badges.draw(g, b, x + 14, y + 13, 16, 1f);
		}
		Draw.text(g, Draw.fit(tr(b == null ? "No badge" : b.name()), (int) w - (own ? 60 : 32)), x + 27, y + 9, Draw.c(on ? p.text() : Theme.mix(p.muted(), p.text(), hv), 1f));
		ui.zone(id, x, y, w, 26, false, (mx, my) -> {
			VoidConfig.get().badgeOwn = b == null ? "none" : b.id();
			Fx.burst((float) mx, (float) my, 9, "sparkle");
			save();
		}, null);
		if (own) {
			String key = b.id().substring(4);
			ui.iconButton(g, id + "_e", x + w - 32, y + 6, 14, "pencil", editing.equals(key), () -> {
				for (Badges.Custom c : VoidConfig.get().badges) {
					if (c.id.equals(key)) {
						editing = key;
						draft.name = c.name;
						draft.icon = c.icon;
						draft.c1 = c.c1;
						draft.c2 = c.c2;
						draft.anim = c.anim;
						ui.setBox("badge_name", c.name);
					}
				}
			});
			boolean sure = id.equals(ui.confirm);
			ui.iconButton(g, id + "_d", x + w - 17, y + 6, 14, sure ? "check" : "trash", sure, () -> {
				if (!sure) {
					ui.confirm = id;
					return;
				}
				ui.confirm = "";
				VoidConfig cfg = VoidConfig.get();
				cfg.badges.removeIf(c -> c.id.equals(key));
				cfg.badgeFriends.values().removeIf(key::equals);
				if (cfg.badgeOwn.equals(b.id())) {
					cfg.badgeOwn = "";
				}
				if (editing.equals(key)) {
					editing = "";
				}
				save();
			});
		}
	}

	private int designer(GuiGraphics g, int x, int y, int w) {
		Theme.Palette p = Ui.p();
		VoidConfig cfg = VoidConfig.get();
		y = ui.section(g, editing.isEmpty() ? "Design a badge" : "Change a badge", x, y, w);
		ui.card(g, x, y, 54, 54, 0f, 0.6f);
		draft.name = ui.boxText("badge_name");
		Badge shown = new Badge("draft", draft.name, draft.icon, draft.c1, draft.c2, draft.anim, false);
		Badges.draw(g, shown, x + 27, y + 27, 36, 1f);
		int rx = x + 60;
		int rw = w - 60;
		ui.box(g, "badge_name", rx, y, rw - 100, 20, "Name of the badge", "", t -> { });
		String problem = draft.name.isBlank() ? null : Badges.problem(draft.name);
		ui.button(g, "badge_save", rx + rw - 95, y, 95, 16, editing.isEmpty() ? "Create" : "Save", "check", () -> {
			String bad = Badges.problem(draft.name);
			if (bad != null) {
				Notify.error(bad);
				return;
			}
			Badges.Custom c = null;
			for (Badges.Custom q : cfg.badges) {
				if (q.id.equals(editing)) {
					c = q;
				}
			}
			if (c == null) {
				if (cfg.badges.size() >= 24) {
					Notify.error("There is no more room");
					return;
				}
				c = new Badges.Custom();
				c.id = Long.toString(System.currentTimeMillis(), 36);
				cfg.badges.add(c);
				cfg.badgeOwn = "own:" + c.id;
			}
			c.name = draft.name.strip();
			c.icon = draft.icon;
			c.c1 = draft.c1;
			c.c2 = draft.c2;
			c.anim = draft.anim;
			editing = "";
			ui.setBox("badge_name", "");
			Notify.push(Notify.Kind.SAVED, "Badge saved", c.name);
			save();
		});
		float iw = Math.min(26, (rw - 3f * (Badge.ICONS.length - 1)) / Badge.ICONS.length);
		for (int i = 0; i < Badge.ICONS.length; i++) {
			String icon = Badge.ICONS[i];
			float ix = rx + i * (iw + 3);
			boolean on = icon.equals(draft.icon);
			float hv = Fx.hover("bi_" + i, ui.hover(ix, y + 21, iw, iw));
			Draw.round(g, ix, y + 21, iw, iw, 5, Draw.c(Theme.mix(p.panel2(), p.accent(), on ? 0.7f : 0.3f * hv), 0.9f));
			Draw.line(g, ix, y + 21, iw, iw, 5, Draw.c(on ? 0xFFFFFF : p.border(), 0.8f));
			Badges.draw(g, new Badge("i", "", icon, on ? draft.c1 : p.muted(), on ? draft.c2 : p.muted(), 0, false), ix + iw / 2, y + 21 + iw / 2, iw * 0.72f, 1f);
			if (ui.hover(ix, y + 21, iw, iw)) {
				ui.hint(g, Badge.ICON_NAMES[i]);
			}
			ui.zone("badge_icon_" + icon, ix, y + 21, iw, iw, false, (mx, my) -> draft.icon = icon, null);
		}
		y += 58;
		if (problem != null) {
			y += ui.para(g, problem, x + 4, y, w - 8, 0xFF8FA6) + 3;
		}
		ui.colorRow(g, "badge_c1", x, y, w, "Color 1", draft.c1, c -> draft.c1 = c);
		y += 20;
		ui.colorRow(g, "badge_c2", x, y, w, "Color 2", draft.c2, c -> draft.c2 = c);
		y += 20;
		y += 2 + ui.choice(g, "badge_anim", x, y, w, "Animation", Badge.ANIMATIONS, draft.anim, i -> draft.anim = i);
		if (!editing.isEmpty()) {
			ui.button(g, "badge_cancel", x, y, 120, 16, "Cancel", "close", () -> {
				editing = "";
				ui.setBox("badge_name", "");
			});
			y += 20;
		}
		return y + 3;
	}

	private int friends(GuiGraphics g, int x, int y, int w) {
		Theme.Palette p = Ui.p();
		VoidConfig cfg = VoidConfig.get();
		if (cfg.badges.isEmpty()) {
			return y;
		}
		y = ui.section(g, "Own badges for friends", x, y, w);
		y += ui.para(g, "Only you see these. Official badges always win.", x + 4, y, w - 8, p.muted()) + 3;
		ui.box(g, "badge_friend", x + 2, y, w - 104, 16, "Player name", "", t -> { });
		ui.button(g, "badge_friend_add", x + w - 96, y, 94, 16, "Add", "plus", () -> {
			String n = ui.boxText("badge_friend").strip();
			if (!n.matches("\\w{2,16}")) {
				Notify.error("This is not a player name");
				return;
			}
			cfg.badgeFriends.put(n.toLowerCase(Locale.ROOT), cfg.badges.get(0).id);
			ui.setBox("badge_friend", "");
			save();
		});
		y += 21;
		for (Map.Entry<String, String> e : new ArrayList<>(cfg.badgeFriends.entrySet())) {
			Badge b = Badges.custom(e.getValue());
			ui.card(g, x + 2, y, w - 4, 20, 0f, 0.2f);
			if (b != null) {
				Badges.draw(g, b, x + 14, y + 10, 13, 1f);
			}
			Draw.text(g, e.getKey(), x + 26, y + 6, Draw.c(p.text(), 1f));
			ui.button(g, "bf_" + e.getKey(), x + w - 134, y + 2, 108, 16, b == null ? "-" : b.name(), null, () -> {
				int at = 0;
				for (int i = 0; i < cfg.badges.size(); i++) {
					if (cfg.badges.get(i).id.equals(e.getValue())) {
						at = i + 1;
					}
				}
				cfg.badgeFriends.put(e.getKey(), cfg.badges.get(at % cfg.badges.size()).id);
				save();
			});
			ui.iconButton(g, "bfd_" + e.getKey(), x + w - 23, y + 2, 16, "trash", false, () -> {
				cfg.badgeFriends.remove(e.getKey());
				save();
			});
			y += 23;
		}
		return y;
	}

	// ----- only for the creator ------------------------------------------------------------------------

	private static Path list() {
		return FabricLoader.getInstance().getConfigDir().resolve("voidvisuals").resolve("creator").resolve("badges.json");
	}

	/** Prepares the next list of official badges. It counts only after it was signed with the private key. */
	private int creator(GuiGraphics g, int x, int y, int w) {
		Theme.Palette p = Ui.p();
		Minecraft mc = Minecraft.getInstance();
		y = ui.section(g, "Creator tools", x, y + 3, w);
		y += ui.para(g, "Only your account sees this. Give a badge to a player on this server, then sign the file with tools/badges/BadgeTool.java and upload it.", x + 4, y, w - 8, p.muted()) + 4;
		String[] names = Badge.OFFICIAL.stream().filter(b -> !b.creator()).map(Badge::name).toArray(String[]::new);
		String[] ids = Badge.OFFICIAL.stream().filter(b -> !b.creator()).map(Badge::id).toArray(String[]::new);
		int at = List.of(ids).indexOf(grant);
		y += 2 + ui.choice(g, "cr_kind", x, y, w, "Badge", names, Math.max(0, at), i -> grant = ids[i]);
		ui.box(g, "cr_name", x + 2, y, w - 104, 16, "Player name", "", t -> { });
		ui.button(g, "cr_add", x + w - 96, y, 94, 16, "Add to the list", "plus", () -> {
			var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(ui.boxText("cr_name").strip());
			if (info == null || info.getProfile().id().version() != 4) {
				Notify.error("This player is not on this server");
				return;
			}
			if (grant(info.getProfile().id(), grant)) {
				Notify.push(Notify.Kind.SAVED, "Added to the list", info.getProfile().name());
			} else {
				Notify.error("Could not do that");
			}
		});
		y += 21;
		ui.button(g, "cr_folder", x, y, 170, 16, "Open folder", "folder", () -> ui.folder(list().getParent()));
		Draw.text(g, tr("Active list") + ": " + OfficialList.serial() + " (" + OfficialList.size() + ")", x + 180, y + 4, Draw.c(p.muted(), 1f));
		return y + 24;
	}

	private static boolean grant(UUID id, String badge) {
		try {
			Files.createDirectories(list().getParent());
			JsonObject o = Files.exists(list()) ? JsonParser.parseString(Files.readString(list(), StandardCharsets.UTF_8)).getAsJsonObject() : new JsonObject();
			o.addProperty("serial", Math.max(OfficialList.serial() + 1, o.has("serial") ? o.get("serial").getAsLong() : 0));
			JsonObject players = o.has("players") ? o.getAsJsonObject("players") : new JsonObject();
			JsonArray a = players.has(id.toString()) ? players.getAsJsonArray(id.toString()) : new JsonArray();
			boolean there = false;
			for (var e : a) {
				there |= e.getAsString().equals(badge);
			}
			if (!there) {
				a.add(badge);
			}
			players.add(id.toString(), a);
			o.add("players", players);
			Files.writeString(list(), new GsonBuilder().setPrettyPrinting().create().toJson(o), StandardCharsets.UTF_8);
			return true;
		} catch (IOException | RuntimeException e) {
			VoidVisuals.LOGGER.error("The badge list could not be written", e);
			return false;
		}
	}
}
