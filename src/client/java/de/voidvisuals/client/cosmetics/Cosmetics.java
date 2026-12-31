package de.voidvisuals.client.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import de.voidvisuals.client.VoidConfig;
import de.voidvisuals.client.mixin.EntityRotationsAccess;
import de.voidvisuals.client.vfx.Vfx;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Connects the wardrobe with the game. Everything here only changes the picture on this computer. */
public final class Cosmetics {
	private static final Map<Integer, Motion> MOTIONS = new HashMap<>();
	private static final Map<Integer, Vec3> STEPS = new HashMap<>();
	/** Players that may move their cosmetics in one frame, the rest is left out. */
	private static final int MAX_PLAYERS = 40;
	private static long frame;
	private static boolean world;
	private static int count;
	private static int ticks;
	/** Client ticks without pauses. The movement follows the time of the game, not of the computer. */
	private static long played;

	private Cosmetics() {
	}

	public static void register() {
		Catalog.load();
		Creations.load();
		Wardrobe.load();
		SpecialGuiElementRegistry.register(context -> new Cards(context.vertexConsumers()));
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatar) {
				helper.register(new CosmeticsLayer(avatar));
			}
		});
	}

	/** Reads all cosmetics and outfits again, after a backup was brought back. */
	public static void reload() {
		Catalog.load();
		Creations.load();
		Wardrobe.load();
		MOTIONS.clear();
	}

	/** Called when the camera is placed, before the players of the new frame are collected. */
	public static void frameStart() {
		frame++;
		world = true;
		count = 0;
	}

	/** After the world was collected. Pictures in menus reuse the movement of the world. */
	public static void worldDone() {
		world = false;
	}

	/** Is this kind of cosmetic switched on in the settings? */
	static boolean visible(Slot s) {
		return VoidConfig.flag(switch (s) {
			case CAPE -> "cosmetics.show_capes";
			case HAT -> "cosmetics.show_hats";
			case WINGS -> "cosmetics.show_wings";
			case BACK -> "cosmetics.show_back";
			case PET -> "cosmetics.show_pets";
			case HEAD, MASK, BANDANA -> "cosmetics.show_face";
			case TRAIL -> "cosmetics.show_trails";
			case AURA -> "cosmetics.show_auras";
		});
	}

	private static boolean self(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && e.getId() == mc.player.getId();
	}

	/** Reads what a player wears and moves it. */
	public static void extract(Entity entity, AvatarRenderState s, LivingEntityRenderer<?, ?, ?> renderer, float partial) {
		s.setData(Worn.KEY, null);
		if (!(entity instanceof AbstractClientPlayer player) || s.isInvisible || s.isSpectator || s.isInvisibleToPlayer) {
			return;
		}
		boolean me = self(player);
		Outfit outfit = Wardrobe.of(player.getGameProfile().name(), me);
		if (outfit == null || outfit.empty()) {
			return;
		}
		float range = VoidConfig.f("cosmetics.range");
		double distance = Math.sqrt(s.distanceToCameraSq);
		if (!me && (distance > range || ++count > MAX_PLAYERS)) {
			return;
		}
		Motion m = MOTIONS.computeIfAbsent(player.getId(), id -> new Motion());
		if (m.pose == null || world && m.frame != frame) {
			double now = (played + partial) / 20.0;
			float dt = m.clock < 0 ? 1 / 60f : (float) (now - m.clock);
			if (m.pose == null || dt > 0.0005f) {
				m.clock = now;
				advance(m, input(player, s, renderer), outfit, Math.max(0.0005f, dt), false);
			}
			m.frame = frame;
		}
		s.setData(Worn.KEY, new Worn(outfit, m.pose, false, me ? 0 : (float) Math.min(1, distance / range)));
	}

	/** Moves wings, swinging parts and cape one step forward. */
	static void advance(Motion m, Motion.Input in, Outfit outfit, float dt, boolean menu) {
		m.update(in, dt);
		Outfit.Item cape = outfit.get(Slot.CAPE);
		if (cape != null && (menu || visible(Slot.CAPE))) {
			int q = Textures.Quality.animation();
			int cols = q == 0 ? 4 : q == 1 ? 5 : 6;
			int rows = q == 0 ? 7 : q == 1 ? 9 : 11;
			if (m.cloth == null || m.cloth.cols != cols || m.cloth.rows != rows) {
				m.cloth = new Cloth(cols, rows);
			}
			m.cloth.step(in.body, dt, 10 * cape.o().f(Opt.WIDTH), 16 * cape.o().f(Opt.LENGTH), cape.o().f(Opt.SOFT), cape.o().f(Opt.WIND));
		} else {
			m.cloth = null;
		}
		m.pose = m.snapshot(in);
	}

	private static Motion.Input input(AbstractClientPlayer p, AvatarRenderState s, LivingEntityRenderer<?, ?, ?> renderer) {
		Motion.Input in = new Motion.Input();
		body(in, s, renderer);
		in.body.x = s.x;
		in.body.y = s.y;
		in.body.z = s.z;
		in.body.water = p.isInWater();
		in.ground = p.onGround() || p.onClimbable();
		in.gliding = s.isFallFlying;
		in.swimming = p.isInWater();
		in.sneaking = s.isCrouching;
		in.sitting = s.isPassenger;
		return in;
	}

	/** Places body, head and legs exactly like the game does when it draws the player. */
	static void body(Motion.Input in, AvatarRenderState s, LivingEntityRenderer<?, ?, ?> renderer) {
		PoseStack pose = new PoseStack();
		pose.scale(s.scale, s.scale, s.scale);
		((EntityRotationsAccess) renderer).voidvisuals$setupRotations(s, pose, s.bodyRot, s.scale);
		pose.scale(-0.9375f, -0.9375f, 0.9375f);
		pose.translate(0, -1.501f, 0);
		Cloth.Body b = in.body;
		b.model.set(pose.last().pose());
		b.chest.identity();
		in.head.set(b.model);
		if (s.isCrouching) {
			b.chest.translate(0, 0.2f, 0).rotateX(0.5f);
			in.head.translate(0, 0.2625f, 0);
		}
		in.head.rotateY((float) Math.toRadians(s.yRot)).rotateX((float) Math.toRadians(s.xRot));
		b.legs = s.isCrouching ? 4 : 0;
		float swing = s.isPassenger ? 0 : 1.4f * s.walkAnimationSpeed / Math.max(1, s.speedValue);
		b.right = (float) Math.cos(s.walkAnimationPos * 0.6662f) * swing;
		b.left = (float) Math.cos(s.walkAnimationPos * 0.6662f + Math.PI) * swing;
		boolean plate = s.chestEquipment != null && !s.chestEquipment.isEmpty() && s.chestEquipment.has(DataComponents.EQUIPPABLE) && !s.chestEquipment.has(DataComponents.GLIDER) && roomForArmor(s);
		b.gap = plate ? 1.1f : 0.25f;
	}

	/** Hats and capes keep some distance from armor, but only when the armor is really drawn. */
	static boolean roomForArmor(AvatarRenderState s) {
		if (!VoidConfig.flag("cosmetics.armor")) {
			return false;
		}
		if (!VoidConfig.get().isOn("hide_armor")) {
			return true;
		}
		Minecraft mc = Minecraft.getInstance();
		return VoidConfig.i("hide_armor.who") == 0 && mc.player != null && s.id != mc.player.getId();
	}

	/** Should the cape of the game be left out? */
	public static boolean hideVanillaCape(AvatarRenderState s) {
		if (!VoidConfig.flag("cosmetics.on")) {
			return false;
		}
		Worn w = s.getData(Worn.KEY);
		if (w != null && w.shows(Slot.CAPE)) {
			return true;
		}
		Minecraft mc = Minecraft.getInstance();
		return !VoidConfig.flag("cosmetics.other_capes") && mc.player != null && s.id != mc.player.getId() && s.id != 0;
	}

	/** Trails are real particles, so they stay in the world while the player moves on. */
	public static void tick(Minecraft mc) {
		if (!mc.isPaused()) {
			played++;
		}
		if (++ticks % 20 == 0) {
			Textures.clean();
			if (mc.level == null) {
				MOTIONS.clear();
				STEPS.clear();
			} else {
				MOTIONS.keySet().removeIf(id -> mc.level.getEntity(id) == null);
				STEPS.keySet().removeIf(id -> mc.level.getEntity(id) == null);
			}
		}
		if (mc.level == null || mc.player == null || mc.isPaused() || !visible(Slot.TRAIL)) {
			return;
		}
		float range = VoidConfig.f("cosmetics.range");
		for (AbstractClientPlayer p : mc.level.players()) {
			boolean me = p == mc.player;
			Outfit o = Wardrobe.of(p.getGameProfile().name(), me);
			Outfit.Item trail = o == null ? null : o.get(Slot.TRAIL);
			Vec3 at = p.position();
			Vec3 old = STEPS.put(p.getId(), at);
			if (trail == null || old == null || p.isInvisible() || p.isSpectator() || !me && p.distanceToSqr(mc.player) > range * range) {
				continue;
			}
			Vec3 way = at.subtract(old);
			double length = way.length();
			if (length > 0.045 && length < 8) {
				trail(mc, trail, old, way, length);
			}
		}
	}

	private static void trail(Minecraft mc, Outfit.Item item, Vec3 from, Vec3 way, double length) {
		Auras.Def d = item.c().fx;
		Options o = item.o();
		float t = ticks / 20f;
		boolean rainbow = d.colorful() && o.i(Opt.MODE) == 0 || o.i(Opt.MODE) == 3;
		double exact = Math.min(6, 0.7 + length * 3.4) * o.f(Opt.DENSITY) * Textures.Quality.amount();
		int n = (int) exact + (mc.level.random.nextDouble() < exact - (int) exact ? 1 : 0);
		for (int i = 0; i < n; i++) {
			int cell = d.cells()[mc.level.random.nextInt(d.cells().length)];
			boolean smoke = cell == Sprites.SMOKE;
			int c = o.between(o.c1(t), o.c2(t), mc.level.random.nextFloat(), t * o.f(Opt.SPEED));
			Vfx.Look look = new Vfx.Look(name(cell), rainbow ? 3 : 2, c, Paint.mix(c, o.c2(t), 0.6f), 1, 1, (smoke ? 2.2f : cell == Sprites.EMBER || cell == Sprites.SQUARE || cell == Sprites.DOT ? 0.7f : 1.15f) * o.f(Opt.SIZE), smoke ? 0 : o.f(Opt.GLOW), o.f(Opt.OPACITY) * (smoke ? 0.55f : 1), 1);
			Vec3 at = from.add(way.scale(mc.level.random.nextDouble()));
			double rx = (mc.level.random.nextDouble() - 0.5) * 0.45;
			double rz = (mc.level.random.nextDouble() - 0.5) * 0.45;
			double up = switch (d.kind()) {
				case "up" -> 0.028;
				case "fall" -> -0.004;
				case "spark" -> 0.09;
				case "still" -> 0;
				default -> 0.008;
			};
			float gravity = d.kind().equals("fall") ? 0.03f : d.kind().equals("spark") ? 0.35f : 0;
			double y = 0.08 + mc.level.random.nextDouble() * (d.kind().equals("fall") ? 0.9 : 0.3);
			Vfx.spawn(look, at.x + rx, at.y + y, at.z + rz, rx * 0.06, up * o.f(Opt.SPEED), rz * 0.06, Math.round(20 * o.f(Opt.LIFE)), gravity, 0.93f);
		}
	}

	private static String name(int cell) {
		return switch (cell) {
			case Sprites.STAR -> "star";
			case Sprites.HEART -> "heart";
			case Sprites.FLAME -> "flame";
			case Sprites.EMBER -> "orb";
			case Sprites.SNOW -> "snow";
			case Sprites.PETAL -> "petal";
			case Sprites.SMOKE -> "smoke";
			case Sprites.BOLT -> "bolt";
			case Sprites.NOTE -> "note";
			case Sprites.SHARD -> "diamond";
			case Sprites.BUBBLE -> "bubble";
			case Sprites.LEAF -> "leaf";
			case Sprites.FEATHER -> "feather";
			case Sprites.SQUARE -> "square";
			case Sprites.DOT -> "dot";
			case Sprites.MOON -> "moon";
			case Sprites.COMET -> "comet";
			case Sprites.BUTTERFLY -> "butterfly";
			case Sprites.COIN -> "coin";
			case Sprites.CLOVER -> "clover";
			case Sprites.PAW -> "paw";
			case Sprites.PLANET -> "planet";
			case Sprites.RUNE -> "rune";
			default -> "sparkle";
		};
	}

	// ----- for the tests -----------------------------------------------------------------------------

	/** Points of the cape of a player in model pixels, null without a cape. */
	public static float[] capeOf(int entity) {
		Motion m = MOTIONS.get(entity);
		return m == null || m.pose == null ? null : m.pose.cape;
	}

	public static String wingsOf(int entity) {
		Motion m = MOTIONS.get(entity);
		return m == null ? "" : m.wing;
	}

	/** How long the cosmetics of all visible players take: movement and writing all faces, without the graphics card. */
	public static String measure(Minecraft mc) {
		Motion.Input in = new Motion.Input();
		in.body.model.scale(-0.9375f, -0.9375f, 0.9375f).translate(0, -1.501f, 0);
		in.head.set(in.body.model);
		in.forward = 5;
		in.body.airZ = 5;
		Motion m = new Motion();
		long[] corners = {0};
		com.mojang.blaze3d.vertex.VertexConsumer vc = new Count(corners);
		PoseStack pose = new PoseStack();
		ModelDraw.Sink sink = (p, type, w) -> w.write(p.last(), vc);
		int n = 31;
		long move = 0;
		long draw = 0;
		int rounds = 30;
		for (int k = 0; k < rounds; k++) {
			for (int i = 0; i < n; i++) {
				long a = System.nanoTime();
				advance(m, in, Wardrobe.now(), 1 / 60f, false);
				long b = System.nanoTime();
				for (Outfit.Item it : Wardrobe.now().items.values()) {
					if (it.c().slot == Slot.CAPE) {
						ModelDraw.cape(pose, sink, it.c(), it.o(), m.pose, 0xF000F0, false);
					} else if (it.c().slot == Slot.AURA) {
						Auras.aura(new Sprites(pose.last(), vc), it.c().fx, it.o(), m.pose.time, m.pose.body[2], Textures.Quality.amount());
					} else if (it.c().model() != null) {
						ModelDraw.model(pose, sink, it.c(), it.c().model(), it.o(), m.pose, it.c().slot.onHead(), 0xF000F0, false);
						Auras.item(new Sprites(pose.last(), vc), it.c().model(), it.o(), m.pose.time, m.pose.body[2], Textures.Quality.amount());
					}
				}
				if (k >= rounds / 2) {
					move += b - a;
					draw += System.nanoTime() - b;
				}
			}
		}
		return String.format(java.util.Locale.ROOT, "movement %.2f ms, faces %.2f ms, %d corners, %d textures", move / 1e6 / (rounds / 2f), draw / 1e6 / (rounds / 2f), corners[0] / rounds, Textures.size());
	}

	/** Throws everything away and only counts the corners. */
	private record Count(long[] n) implements com.mojang.blaze3d.vertex.VertexConsumer {
		@Override
		public com.mojang.blaze3d.vertex.VertexConsumer addVertex(float x, float y, float z) {
			n[0]++;
			return this;
		}

		@Override
		public com.mojang.blaze3d.vertex.VertexConsumer setColor(int r, int g, int b, int a) {
			return this;
		}

		@Override
		public com.mojang.blaze3d.vertex.VertexConsumer setColor(int c) {
			return this;
		}

		@Override
		public com.mojang.blaze3d.vertex.VertexConsumer setUv(float u, float v) {
			return this;
		}

		@Override
		public com.mojang.blaze3d.vertex.VertexConsumer setUv1(int u, int v) {
			return this;
		}

		@Override
		public com.mojang.blaze3d.vertex.VertexConsumer setUv2(int u, int v) {
			return this;
		}

		@Override
		public com.mojang.blaze3d.vertex.VertexConsumer setNormal(float x, float y, float z) {
			return this;
		}

		@Override
		public com.mojang.blaze3d.vertex.VertexConsumer setLineWidth(float w) {
			return this;
		}
	}
}
