package de.voidvisuals.client.cosmetics;

import com.google.gson.JsonObject;
import de.voidvisuals.VoidVisuals;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import net.minecraft.util.Util;

/** One entry of the wardrobe: built in, made in the creator or imported. */
public final class Cosmetic {
	/** For example "hat/crown" or "custom/hat/my_hat". */
	public final String id;
	public final Slot slot;
	public String name;
	public final boolean animated;
	public final boolean custom;

	/** Only for capes that are painted by code. */
	CapeArt.Design cape;
	/** Only for capes made of pictures. */
	CapeImage image;
	/** Only for auras and trails. */
	Auras.Def fx;
	/** Came with version 2.2. */
	public boolean fresh;
	/** Folder or file of an own cosmetic, null for built in ones. */
	public Path file;
	/** Recipe of the creator, so that it can be opened and changed again. */
	public JsonObject recipe;

	private Callable<ModelData> loader;
	private CompletableFuture<ModelData> model;

	Cosmetic(String id, Slot slot, String name, boolean animated, boolean custom) {
		this.id = id;
		this.slot = slot;
		this.name = name;
		this.animated = animated;
		this.custom = custom;
	}

	Cosmetic model(Callable<ModelData> loader) {
		this.loader = loader;
		return this;
	}

	/** Uses a model that is already there. */
	Cosmetic ready(ModelData m) {
		loader = () -> m;
		model = CompletableFuture.completedFuture(m);
		return this;
	}

	/** The 3D model. It is read in the background, so this is null for a moment after the first call. */
	public ModelData model() {
		if (loader == null) {
			return null;
		}
		if (model == null) {
			model = CompletableFuture.supplyAsync(() -> {
				try {
					return loader.call();
				} catch (Exception | OutOfMemoryError e) {
					VoidVisuals.LOGGER.error("Cosmetic {} could not be loaded: {}", id, e.toString());
					return null;
				}
			}, Util.backgroundExecutor());
		}
		return model.isDone() ? model.getNow(null) : null;
	}

	/** Waits for the model. Only used by the tests and the importer. */
	public ModelData modelNow() {
		model();
		return model == null ? null : model.join();
	}

	/** True while the model is still being read. */
	public boolean loading() {
		return loader != null && (model == null || !model.isDone());
	}

	public double def(Opt o) {
		return switch (o) {
			case C1 -> cape != null ? cape.c1() : fx != null ? fx.c1() : o.set.def;
			case C2 -> cape != null ? cape.c2() : fx != null ? fx.c2() : o.set.def;
			case GLOW -> cape != null ? cape.glow() ? 1 : 0 : image != null ? 0 : o.set.def;
			case STYLE -> fx != null ? fx.style() : o.set.def;
			default -> o.set.def;
		};
	}

	/** Does this option change anything for this cosmetic? */
	public boolean uses(Opt o, Options now) {
		int mode = now.i(Opt.MODE);
		ModelData m = slot.model() ? model() : null;
		return switch (o) {
			case MODE -> colors();
			case C1, C2 -> colors() && (mode == 1 || mode == 4);
			case C3, GRAD, FLOW -> colors() && mode == 4;
			case TINT -> colors() && mode != 0;
			case FX -> m == null || m.effects.length > 0;
			case SPEED -> slot != Slot.CAPE || animated;
			case SWAY -> m == null || m.swings();
			case GLOW -> m == null || m.vanilla == null;
			default -> true;
		};
	}

	/** Capes made in the creator and hats with a recipe can be changed again. */
	public boolean editable() {
		return custom && file != null && (recipe != null || image != null && image.frames.length == 1);
	}

	public CapeImage image() {
		return image;
	}

	/** Capes, trails and auras can always be recolored, vanilla models can't. */
	public boolean colors() {
		return image == null && !id.equals("pet/mini_enderman");
	}

	@Override
	public String toString() {
		return id;
	}
}
