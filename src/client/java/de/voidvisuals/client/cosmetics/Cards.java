package de.voidvisuals.client.cosmetics;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.voidvisuals.client.mixin.GuiGraphicsAccess;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix3x2f;
import org.joml.Vector3f;

/** Draws the 3D pictures of all visible cards into one texture, which is much cheaper than one picture per card. */
public final class Cards extends PictureInPictureRenderer<Cards.State> {
	/** x, y, w, h: place of the picture on the screen. yaw and pitch in degrees. */
	public record Card(Cosmetic c, Options o, float x, float y, float w, float h, float yaw, float pitch, float zoom) {
	}

	public record State(List<Card> cards, int x0, int y0, int x1, int y1, ScreenRectangle scissorArea, ScreenRectangle bounds, Matrix3x2f pose, float time) implements PictureInPictureRenderState {
		@Override
		public float scale() {
			return 1;
		}
	}

	private static final Motion IDLE = new Motion();
	private static final Motion RUN = new Motion();
	private static float clock;
	private PlayerModel wide;
	private PlayerModel slim;

	public Cards(MultiBufferSource.BufferSource buffers) {
		super(buffers);
	}

	/** Adds the pictures to the menu. The area is cut off at its edges. */
	public static void draw(GuiGraphics g, List<Card> cards, int x0, int y0, int x1, int y1, float dt) {
		if (cards.isEmpty() || x1 - x0 < 4 || y1 - y0 < 4) {
			return;
		}
		dt = Math.max(0.0005f, Math.min(0.1f, dt));
		clock += dt;
		Outfit cape = new Outfit("");
		Cosmetic first = Catalog.get("cape/void");
		if (first != null) {
			cape.items.put(Slot.CAPE, new Outfit.Item(first, new Options(first)));
		}
		Motion.Input in = new Motion.Input();
		in.body.model.scale(-0.9375f, -0.9375f, 0.9375f).translate(0, -1.501f, 0);
		in.head.set(in.body.model);
		in.body.gap = 0.25f;
		// a light breeze from the front, so that capes don't hang still
		in.body.airZ = 1.7f + 0.8f * Paint.sin(clock * 0.8f);
		in.body.airX = 0.5f * Paint.sin(clock * 0.53f);
		Cosmetics.advance(IDLE, in, cape, dt, true);
		in.forward = 5;
		Cosmetics.advance(RUN, in, new Outfit(""), dt, true);
		Matrix3x2f pose = new Matrix3x2f(g.pose());
		ScreenRectangle area = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0).transformMaxBounds(pose);
		((GuiGraphicsAccess) g).voidvisuals$state().submitPicturesInPictureState(new State(List.copyOf(cards), x0, y0, x1, y1, null, area, pose, clock));
	}

	@Override
	public Class<State> getRenderStateClass() {
		return State.class;
	}

	@Override
	protected String getTextureLabel() {
		return "void visuals cosmetics";
	}

	@Override
	protected float getTranslateY(int height, int guiScale) {
		return height / 2f;
	}

	@Override
	protected void renderToTexture(State s, PoseStack pose) {
		Minecraft.getInstance().gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
		ModelDraw.Sink sink = (p, type, writer) -> writer.write(p.last(), bufferSource.getBuffer(type));
		float mx = (s.x0 + s.x1) / 2f;
		float my = (s.y0 + s.y1) / 2f;
		for (Card c : s.cards) {
			pose.pushPose();
			pose.translate(c.x + c.w / 2 - mx, c.y + c.h / 2 - my, 0);
			try {
				card(pose, sink, c);
			} catch (RuntimeException e) {
				// one broken model must not take the whole menu down
				de.voidvisuals.VoidVisuals.LOGGER.error("Card of {} could not be drawn", c.c.id, e);
			}
			pose.popPose();
			// every card starts with a clean depth order
			bufferSource.endBatch();
		}
	}

	private void card(PoseStack pose, ModelDraw.Sink sink, Card c) {
		Slot slot = c.c.slot;
		if (slot == Slot.CAPE) {
			Motion.Pose p = IDLE.pose;
			turn(pose, c, c.h / 18.5f, c.w / 11.5f, 0, 8, 3.5f);
			ModelDraw.cape(pose, sink, c.c, c.o, p, LightTexture.FULL_BRIGHT, true);
			if (c.o.f(Opt.FX) > 0.02f) {
				sink.draw(pose, RenderTypes.eyes(Sprites.SHEET), (at, vc) -> Auras.cape(new Sprites(at, vc), c.c, c.o, p, 0.7f));
			}
		} else if (slot == Slot.AURA) {
			turn(pose, c, c.h / 43f, c.w / 34f, 0, 8, 0);
			body(pose, sink, false);
			sink.draw(pose, RenderTypes.eyes(Sprites.SHEET), (at, vc) -> Auras.aura(new Sprites(at, vc), c.c.fx, c.o, IDLE.pose.time, new Vector3f(), 0.9f));
		} else if (slot == Slot.TRAIL) {
			turn(pose, c, c.h / 40f, c.w / 40f, 0, 9, 12.5f);
			body(pose, sink, true);
			sink.draw(pose, RenderTypes.eyes(Sprites.SHEET), (at, vc) -> Auras.trail(new Sprites(at, vc), c.c.fx, c.o, IDLE.pose.time, 2.7f, 0.9f));
		} else {
			ModelData m = c.c.model();
			if (m == null) {
				return;
			}
			float[] b = m.bounds;
			float wide = (float) Math.hypot(b[3] - b[0], (b[5] - b[2]) * 0.75f);
			turn(pose, c, c.h / (b[4] - b[1] + 1.5f), c.w / (wide + 1), (b[0] + b[3]) / 2, (b[1] + b[4]) / 2, (b[2] + b[5]) / 2);
			ModelDraw.model(pose, sink, c.c, m, c.o, IDLE.pose, slot.onHead(), LightTexture.FULL_BRIGHT, true);
			if (m.effects.length > 0 && c.o.f(Opt.FX) > 0.02f) {
				sink.draw(pose, RenderTypes.eyes(Sprites.SHEET), (at, vc) -> Auras.item(new Sprites(at, vc), m, c.o, IDLE.pose.time, new Vector3f(), 0.7f));
			}
		}
	}

	/** Same steps as for a player in the inventory, so that light and faces are right. */
	private static void turn(PoseStack pose, Card c, float byHeight, float byWidth, float x, float y, float z) {
		float k = Math.min(byHeight, byWidth) * 16 * c.zoom;
		pose.scale(k, k, k);
		pose.mulPose(Axis.ZP.rotationDegrees(180));
		pose.mulPose(Axis.XP.rotationDegrees(-c.pitch));
		pose.mulPose(Axis.YP.rotationDegrees(-c.yaw));
		pose.scale(-1, -1, 1);
		pose.translate(-x / 16f, -y / 16f, -z / 16f);
	}

	/** The player behind auras and trails. */
	private void body(PoseStack pose, ModelDraw.Sink sink, boolean running) {
		PlayerSkin skin = Doll.skin();
		if (wide == null) {
			wide = new PlayerModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
			slim = new PlayerModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
		}
		PlayerModel m = skin.model() == PlayerModelType.SLIM ? slim : wide;
		AvatarRenderState s = Doll.state(clock * 20);
		if (running) {
			s.walkAnimationPos = clock * 17;
			s.walkAnimationSpeed = 0.9f;
		}
		m.setupAnim(s);
		m.root().render(pose, bufferSource.getBuffer(RenderTypes.entityTranslucent(skin.body().texturePath())), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
	}
}
