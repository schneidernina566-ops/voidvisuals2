package de.voidvisuals.client.vfx;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import de.voidvisuals.VoidVisuals;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

/** Colored particle that fades from color 1 to color 2. It only exists on your own screen. */
final class VoidParticle extends SingleQuadParticle {
	private final Vfx.Look look;
	/** Place in the rainbow or the color transition. */
	private final float offset;
	private final boolean bright;
	private final float opacity;
	private final float size;
	private final float spin;

	VoidParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, TextureAtlasSprite sprite,
		Vfx.Look look, float offset, boolean bright, float opacity, float size, int life, float gravity, float drag, boolean spinning) {
		super(level, x, y, z, sprite);
		this.xd = vx;
		this.yd = vy;
		this.zd = vz;
		this.look = look;
		this.offset = offset;
		this.bright = bright;
		this.opacity = opacity;
		this.size = size;
		this.lifetime = Math.max(2, life);
		this.gravity = gravity;
		this.friction = drag;
		this.hasPhysics = false;
		this.spin = spinning ? (random.nextFloat() - 0.5f) * 0.25f : 0f;
		if (spinning) {
			this.roll = random.nextFloat() * 6.28f;
			this.oRoll = roll;
		}
		update();
	}

	private void update() {
		float t = age / (float) lifetime;
		int c = look.color(look.mode >= 3 ? t * 0.6f + offset : t);
		setColor(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f);
		float fade = Math.min(1f, t * 8f + 0.25f) * Math.min(1f, (1f - t) * 2.2f);
		float big = 0.55f + 0.45f * Math.min(1f, (1f - t) * 1.8f);
		switch (look.anim) {
			case 1 -> big *= 1f + 0.35f * (float) Math.sin(age * 0.9 + offset * 6);
			case 2 -> fade *= (age + (int) (offset * 7)) % 4 < 2 ? 1f : 0.35f;
			case 3 -> big = 0.25f + 1.35f * t;
			case 4 -> big = 1.35f * (1f - t) + 0.05f;
			default -> {
			}
		}
		setAlpha(Math.min(1f, opacity * fade));
		quadSize = size * big;
	}

	@Override
	public void tick() {
		oRoll = roll;
		roll += spin;
		super.tick();
		update();
	}

	@Override
	protected int getLightColor(float partialTick) {
		return bright ? 0xF000F0 : super.getLightColor(partialTick);
	}

	@Override
	protected Layer getLayer() {
		return SoftLayer.GET;
	}

	/** Own drawing step: soft edges stay soft and particles never cut into each other. */
	private static final class SoftLayer {
		static final Layer GET = make();

		private static Layer make() {
			// shader packs replace the drawing steps of the game, so nothing own is used together with Iris
			if (FabricLoader.getInstance().isModLoaded("iris")) {
				return Layer.TRANSLUCENT;
			}
			RenderPipeline game = RenderPipelines.TRANSLUCENT_PARTICLE;
			RenderPipeline.Builder b = RenderPipeline.builder().withLocation(Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, "pipeline/soft_particle")).withVertexShader(game.getVertexShader())
				.withFragmentShader(Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, "core/soft_particle")).withVertexFormat(game.getVertexFormat(), game.getVertexFormatMode()).withBlend(BlendFunction.TRANSLUCENT)
				.withDepthTestFunction(game.getDepthTestFunction()).withDepthWrite(false).withCull(game.isCull());
			game.getSamplers().forEach(b::withSampler);
			game.getUniforms().forEach(u -> b.withUniform(u.name(), u.type()));
			return new Layer(true, TextureAtlas.LOCATION_PARTICLES, b.build());
		}
	}
}
