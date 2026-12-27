package xedziu.beetastic.client.hive;

import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBakedItemModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.BeehiveBlock;

import xedziu.beetastic.client.mixin.ItemStackRenderStateAccessor;
import xedziu.beetastic.component.BeetasticComponents;
import xedziu.beetastic.honey.NectarBatch;
import xedziu.beetastic.honey.NectarHarvest;
import xedziu.beetastic.honey.NectarProfile;

/** A full hive item that shows the honey of its variety. */
final class VarietalHiveItemModel extends WrapperBakedItemModel {
	private final Map<NectarProfile, VarietalHoney> varieties;

	private VarietalHiveItemModel(ItemModel wrapped, Map<NectarProfile, VarietalHoney> varieties) {
		super(wrapped);
		this.varieties = varieties;
	}

	static ItemModel wrap(ItemModel model, ModelBaker baker) {
		return new VarietalHiveItemModel(model, VarietalHoney.load(baker));
	}

	@Override
	public void update(
		ItemStackRenderState output,
		ItemStack item,
		ItemModelResolver resolver,
		ItemDisplayContext displayContext,
		ClientLevel level,
		ItemOwner owner,
		int seed
	) {
		NectarProfile profile = fullHiveProfile(item);
		VarietalHoney variety = profile == null ? null : this.varieties.get(profile);
		if (variety == null) {
			super.update(output, item, resolver, displayContext, level, owner, seed);
			return;
		}

		// Items are cached by identity in the GUI, so varieties must not share one.
		output.appendModelIdentityElement(profile);
		ItemStackRenderStateAccessor layers = (ItemStackRenderStateAccessor) output;
		int first = layers.beetastic$getActiveLayerCount();
		super.update(output, item, resolver, displayContext, level, owner, seed);
		for (int index = first; index < layers.beetastic$getActiveLayerCount(); index++) {
			recolour(layers.beetastic$getLayers()[index], variety);
		}
	}

	/** Null when the item is not a full hive with a nectar batch. */
	private static NectarProfile fullHiveProfile(ItemStack item) {
		NectarBatch batch = item.get(BeetasticComponents.NECTAR_BATCH);
		Integer honeyLevel = item.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
			.get(BeehiveBlock.HONEY_LEVEL);
		return batch != null && honeyLevel != null && honeyLevel == BeehiveBlock.MAX_HONEY_LEVELS
			? NectarHarvest.profileOf(batch)
			: null;
	}

	// Baked quads are immutable, so they are re-emitted into the layer's mesh, which Fabric renders as well.
	private static void recolour(ItemStackRenderState.LayerRenderState layer, VarietalHoney variety) {
		List<BakedQuad> quads = layer.prepareQuadList();
		QuadEmitter emitter = layer.emitter();
		for (BakedQuad quad : quads) {
			emitter.fromBakedQuad(quad);
			variety.transform(emitter);
			emitter.emit();
		}

		quads.clear();
	}
}
