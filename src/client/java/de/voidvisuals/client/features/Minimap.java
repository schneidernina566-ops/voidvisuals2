package de.voidvisuals.client.features;

import de.voidvisuals.VoidVisuals;
import de.voidvisuals.client.VoidConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/** Surface map around the player, north is up. It shows blocks only, never players or mobs. */
public final class Minimap {
	public static final Identifier ID = Identifier.fromNamespaceAndPath(VoidVisuals.MOD_ID, "minimap");
	private static DynamicTexture texture;
	private static int size;
	private static int ticks;
	/** Block at the center of the current picture. */
	public static double centerX;
	public static double centerZ;

	private Minimap() {
	}

	public static boolean ready() {
		return texture != null;
	}

	public static int blocks() {
		return size;
	}

	public static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (!VoidConfig.get().isOn("minimap") || mc.level == null || p == null) {
			return;
		}
		int want = VoidConfig.i("minimap.zoom");
		if (texture == null || size != want) {
			size = want;
			texture = new DynamicTexture("voidvisuals minimap", size, size, false);
			mc.getTextureManager().register(ID, texture);
			ticks = 0;
		}
		if (ticks++ % 8 == 0) {
			paint(mc.level, p);
		}
	}

	private static void paint(ClientLevel level, LocalPlayer p) {
		int x0 = p.getBlockX() - size / 2;
		int z0 = p.getBlockZ() - size / 2;
		centerX = x0 + size / 2.0;
		centerZ = z0 + size / 2.0;
		boolean ceiling = level.dimensionType().hasCeiling();
		boolean round = VoidConfig.flag("minimap.round");
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = 0; x < size; x++) {
			int above = Integer.MIN_VALUE;
			for (int z = 0; z < size; z++) {
				double dx = (x + 0.5) / size - 0.5;
				double dz = (z + 0.5) / size - 0.5;
				int argb = 0;
				int wx = x0 + x;
				int wz = z0 + z;
				ChunkAccess chunk = level.getChunk(wx >> 4, wz >> 4, ChunkStatus.FULL, false);
				if (chunk != null) {
					int y = ceiling ? p.getBlockY() + 6 : chunk.getHeight(Heightmap.Types.WORLD_SURFACE, wx & 15, wz & 15);
					int min = Math.max(level.getMinY(), y - (ceiling ? 40 : 12));
					BlockState state = chunk.getBlockState(pos.set(wx, y, wz));
					MapColor color = state.getMapColor(level, pos);
					while (color == MapColor.NONE && y > min) {
						state = chunk.getBlockState(pos.set(wx, --y, wz));
						color = state.getMapColor(level, pos);
					}
					if (color != MapColor.NONE) {
						MapColor.Brightness b = above == Integer.MIN_VALUE || y == above ? MapColor.Brightness.NORMAL : y > above ? MapColor.Brightness.HIGH : MapColor.Brightness.LOW;
						argb = color.calculateARGBColor(b) | 0xFF000000;
					}
					above = y;
				}
				texture.getPixels().setPixel(x, z, round && dx * dx + dz * dz > 0.25 ? 0 : argb);
			}
		}
		texture.upload();
	}
}
