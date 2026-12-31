package de.voidvisuals.client.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.voidvisuals.client.VoidConfig;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/** Draws all cosmetics on the player model, in the world, in the inventory and in the menu. */
public final class CosmeticsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public CosmeticsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState s, float yRot, float xRot) {
		Worn w = s.getData(Worn.KEY);
		if (w == null || s.isInvisible) {
			return;
		}
		boolean fit = Cosmetics.roomForArmor(s);
		boolean helmet = fit && armor(s.headEquipment);
		boolean plate = fit && armor(s.chestEquipment);
		boolean elytra = VoidConfig.flag("cosmetics.elytra") && s.chestEquipment != null && s.chestEquipment.has(DataComponents.GLIDER);
		ModelDraw.Sink sink = (p, type, writer) -> out.submitCustomGeometry(p, type, writer::write);
		float amount = Textures.Quality.amount() * (1 - 0.7f * w.far) * de.voidvisuals.client.Perf.auto();
		PlayerModel model = getParentModel();
		pose.pushPose();
		model.root().translateAndRotate(pose);

		if (w.shows(Slot.CAPE) && !elytra) {
			Outfit.Item i = w.outfit.get(Slot.CAPE);
			ModelDraw.cape(pose, sink, i.c(), i.o(), w.pose, light, w.menu);
			if (w.pose.cape != null && amount > 0.05f && i.o().f(Opt.FX) > 0.02f) {
				out.submitCustomGeometry(pose, RenderTypes.eyes(Sprites.SHEET), (p, vc) -> Auras.cape(new Sprites(p, vc), i.c(), i.o(), w.pose, amount));
			}
		}
		if (w.shows(Slot.AURA)) {
			Outfit.Item i = w.outfit.get(Slot.AURA);
			out.submitCustomGeometry(pose, RenderTypes.eyes(Sprites.SHEET), (p, vc) -> Auras.aura(new Sprites(p, vc), i.c().fx, i.o(), w.pose.time, w.pose.body[2], amount));
		}
		if (w.menu && w.shows(Slot.TRAIL)) {
			Outfit.Item i = w.outfit.get(Slot.TRAIL);
			out.submitCustomGeometry(pose, RenderTypes.eyes(Sprites.SHEET), (p, vc) -> Auras.trail(new Sprites(p, vc), i.c().fx, i.o(), w.pose.time, w.pose.speed, amount));
		}

		pose.pushPose();
		model.body.translateAndRotate(pose);
		if (w.shows(Slot.BACK)) {
			part(pose, sink, w, Slot.BACK, light, amount, 0, 0, plate ? 1 : 0, 1);
		}
		if (w.shows(Slot.WINGS) && !elytra) {
			part(pose, sink, w, Slot.WINGS, light, amount, 0, 0, plate ? 1 : 0, 1);
		}
		if (w.shows(Slot.PET)) {
			Options o = w.outfit.get(Slot.PET).o();
			Vector3f lag = w.pose.body[2];
			float t = w.pose.time;
			switch (o.i(Opt.SIDE)) {
				case 1 -> part(pose, sink, w, Slot.PET, light, amount, -6, plate ? -1 : 0, 0, 1);
				case 2 -> part(pose, sink, w, Slot.PET, light, amount, 12.5f + 0.8f * Paint.sin(t * 0.7f) + lag.x * 9, -3 + 1.1f * Paint.sin(t * 1.5f) + lag.y * 7, 2 + 0.8f * Paint.cos(t * 0.6f) + lag.z * 9, 1);
				default -> part(pose, sink, w, Slot.PET, light, amount, 6, plate ? -1 : 0, 0, 1);
			}
		}
		pose.popPose();

		pose.pushPose();
		model.head.translateAndRotate(pose);
		for (Slot slot : new Slot[] {Slot.HAT, Slot.HEAD, Slot.MASK, Slot.BANDANA}) {
			if (w.shows(slot)) {
				part(pose, sink, w, slot, light, amount, 0, 0, 0, helmet ? 1.13f : 1);
			}
		}
		pose.popPose();
		pose.popPose();
	}

	private static boolean armor(ItemStack stack) {
		return stack != null && !stack.isEmpty() && stack.has(DataComponents.EQUIPPABLE) && !stack.has(DataComponents.GLIDER);
	}

	/** One model with its own position, size and rotation. */
	private static void part(PoseStack pose, ModelDraw.Sink sink, Worn w, Slot slot, int light, float amount, float x, float y, float z, float grow) {
		Outfit.Item i = w.outfit.get(slot);
		ModelData m = i.c().model();
		if (m == null) {
			return;
		}
		pose.pushPose();
		place(pose, slot, i.o(), x, y, z, grow);
		ModelDraw.model(pose, sink, i.c(), m, i.o(), w.pose, slot.onHead(), light, w.menu);
		if (m.effects.length > 0 && amount > 0.05f && i.o().f(Opt.FX) > 0.02f) {
			sink.draw(pose, RenderTypes.eyes(Sprites.SHEET), (p, vc) -> Auras.item(new Sprites(p, vc), m, i.o(), w.pose.time, (slot.onHead() ? w.pose.head : w.pose.body)[2], amount));
		}
		pose.popPose();
	}

	/** Moves, turns and scales around the middle of the body part. */
	static void place(PoseStack pose, Slot slot, Options o, float x, float y, float z, float grow) {
		float py = slot.onHead() ? -4 : slot == Slot.BACK ? 6 : slot == Slot.WINGS ? 3 : 0;
		float pz = slot == Slot.BACK || slot == Slot.WINGS ? 2.5f : 0;
		pose.translate((x + o.f(Opt.X)) / 16f, (y - o.f(Opt.Y) + py) / 16f, (z + o.f(Opt.Z) + pz) / 16f);
		float yaw = o.f(Opt.YAW);
		float pitch = o.f(Opt.PITCH);
		float roll = o.f(Opt.ROLL);
		if (yaw != 0) {
			pose.mulPose(Axis.YP.rotationDegrees(yaw));
		}
		if (pitch != 0) {
			pose.mulPose(Axis.XP.rotationDegrees(pitch));
		}
		if (roll != 0) {
			pose.mulPose(Axis.ZP.rotationDegrees(roll));
		}
		float s = o.f(Opt.SIZE) * grow;
		if (s != 1) {
			pose.scale(s, s, s);
		}
		pose.translate(0, -py / 16f, -pz / 16f);
	}
}
