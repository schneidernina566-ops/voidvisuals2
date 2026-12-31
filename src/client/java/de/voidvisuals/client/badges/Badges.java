package de.voidvisuals.client.badges;

import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.ui.Draw;
import de.voidvisuals.client.ui.Fx;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * Who has which badge. The creator badge belongs to one Minecraft account and is written into the code. All other
 * official badges come from a list that only the key of KINGPIGGY17 can sign, see {@link OfficialList}. Own badges
 * are free, but they can not use the names or symbols of official ones.
 */
public final class Badges {
	/** The Minecraft account of KINGPIGGY17. Online servers check accounts, so nobody else can join with this id. */
	public static final UUID CREATOR = UUID.fromString("ebe9ff6c-d798-4058-ae16-948790febbbf");
	/** Words that would look like an official badge. */
	private static final String[] RESERVED = {"creator", "developer", "entwickler", "admin", "owner", "inhaber", "premium", "supporter", "partner", "earlyaccess", "kingpiggy", "voidvisuals", "offiziell", "official",
		"staff", "moderator", "verified", "verifiziert", "ersteller", "gruender", "founder"};
	private static final Map<Integer, FontDescription> FONTS = new HashMap<>();
	private static final Map<String, Identifier> SHEETS = new HashMap<>();

	private Badges() {
	}

	/** An own badge as it is saved. */
	public static final class Custom {
		public String id = "";
		public String name = "";
		public String icon = "star";
		public int c1 = 0xC084FC;
		public int c2 = 0xF0ABFC;
		public int anim = 2;

		public Badge badge() {
			return new Badge("own:" + id, name, icon, c1, c2, anim, false);
		}

		/** False when the entry was edited into something that is not allowed. */
		public boolean valid() {
			boolean known = false;
			for (String i : Badge.ICONS) {
				known |= i.equals(icon);
			}
			c1 &= 0xFFFFFF;
			c2 &= 0xFFFFFF;
			anim = Math.max(0, Math.min(Badge.ANIMATIONS.length - 1, anim));
			return known && id != null && !id.isBlank() && problem(name) == null;
		}
	}

	/** Why a name is not possible for an own badge, null when it is fine. */
	public static String problem(String name) {
		if (name == null || name.isBlank()) {
			return "Enter a name first";
		}
		if (name.strip().length() > 20) {
			return "The name is too long";
		}
		String plain = Normalizer.normalize(name, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT).replace('0', 'o').replace('1', 'i').replace('!', 'i').replace('|', 'l').replace('3', 'e').replace('4', 'a')
			.replace('@', 'a').replace('5', 's').replace('$', 's').replace('7', 't').replaceAll("[^a-z]", "");
		String other = plain.replace('i', 'l');
		for (String r : RESERVED) {
			if (plain.contains(r) || other.contains(r.replace('i', 'l'))) {
				return "This name is reserved for official badges";
			}
		}
		return null;
	}

	// ----- who has what ---------------------------------------------------------------------------

	private static boolean self(UUID id) {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null ? mc.player.getUUID().equals(id) : mc.getUser().getProfileId().equals(id);
	}

	/** True only for the account of KINGPIGGY17. Decides about the creator badge and the creator page. */
	public static boolean isCreator(UUID id) {
		return CREATOR.equals(id);
	}

	/** Is the creator playing on this computer right now? */
	public static boolean creatorHere() {
		return isCreator(Minecraft.getInstance().getUser().getProfileId());
	}

	/** Official badges of an account, best first. */
	public static List<Badge> official(UUID id) {
		List<Badge> r = new ArrayList<>();
		if (isCreator(id)) {
			r.add(Badge.CREATOR);
		}
		for (Badge b : Badge.OFFICIAL) {
			if (!b.creator() && OfficialList.has(id, b.id())) {
				r.add(b);
			}
		}
		return r;
	}

	/** Everything this account may show: official badges and, for yourself, your own designs. */
	public static List<Badge> choices(UUID id) {
		List<Badge> r = official(id);
		if (self(id)) {
			VoidConfig.get().badges.forEach(c -> r.add(c.badge()));
		}
		return r;
	}

	/** The badge that is shown for a player, null for none. */
	public static Badge of(UUID id, String name) {
		if (!VoidConfig.flag("badges.on")) {
			return null;
		}
		VoidConfig cfg = VoidConfig.get();
		List<Badge> official = official(id);
		if (self(id)) {
			if (cfg.badgeOwn.equals("none")) {
				return null;
			}
			for (Badge b : choices(id)) {
				if (b.id().equals(cfg.badgeOwn)) {
					return b;
				}
			}
			return official.isEmpty() ? null : official.get(0);
		}
		if (!official.isEmpty()) {
			return official.get(0);
		}
		String own = name == null ? null : cfg.badgeFriends.get(name.toLowerCase(Locale.ROOT));
		return own == null ? null : custom(own);
	}

	public static Badge custom(String id) {
		for (Custom c : VoidConfig.get().badges) {
			if (c.id.equals(id)) {
				return c.badge();
			}
		}
		return null;
	}

	// ----- drawing ---------------------------------------------------------------------------------

	private static float time() {
		return VoidConfig.flag("badges.anim") ? Fx.time() * VoidConfig.f("badges.speed") : 0f;
	}

	/** Badge in a menu or the HUD, x and y are the middle. */
	public static void draw(GuiGraphics g, Badge b, float cx, float cy, float size, float alpha) {
		float t = time();
		int argb = Draw.c(b.tint(t), alpha);
		if ((argb >>> 24) < 3) {
			return;
		}
		Draw.orb(g, cx, cy, size * 0.95f, Draw.c(b.creator() ? 0xA855F7 : b.color(t), 0.38f * alpha));
		float s = size / 64f;
		g.pose().pushMatrix();
		g.pose().translate(cx - size / 2, cy - size / 2);
		g.pose().scale(s, s);
		Identifier sheet = SHEETS.computeIfAbsent(b.icon(), k -> Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, "textures/gui/badge/" + k + ".png"));
		g.blit(RenderPipelines.GUI_TEXTURED, sheet, 0, 0, 64f * b.frame(t), 0f, 64, 64, 64 * Badge.FRAMES, 64, argb);
		g.pose().popMatrix();
	}

	/** Badge as a letter, so it fits into every text of the game. */
	private static MutableComponent letter(Badge b, int size) {
		float t = time();
		FontDescription font = FONTS.computeIfAbsent(size, k -> new FontDescription.Resource(Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, "badge_" + k)));
		return Component.literal(b.letter(t) + " ").withStyle(Style.EMPTY.withFont(font).withColor(b.tint(t)));
	}

	private static Component before(Badge b, int size, Component name) {
		return Component.empty().append(letter(b, size)).append(name);
	}

	/** Name in the player list. A row is eight pixels high, bigger badges would touch the next one. */
	public static Component tab(UUID id, String player, Component name) {
		Badge b = VoidConfig.flag("badges.tab") ? of(id, player) : null;
		return b == null ? name : before(b, Math.min(8, VoidConfig.i("badges.size")), name);
	}

	/** Text above the head of a player. */
	public static Component nameTag(UUID id, String player, Component name) {
		Badge b = VoidConfig.flag("badges.name") ? of(id, player) : null;
		return b == null ? name : before(b, VoidConfig.i("badges.size"), name);
	}
}
