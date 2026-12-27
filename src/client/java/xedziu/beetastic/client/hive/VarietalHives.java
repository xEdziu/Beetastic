package xedziu.beetastic.client.hive;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import xedziu.beetastic.attachment.BeetasticAttachments;

/** Makes full hives, placed and as items, show the honey of their variety. */
public final class VarietalHives {
	private VarietalHives() {
	}

	public static void initialize() {
		Set<Identifier> hiveItems = Stream.of(Items.BEEHIVE, Items.BEE_NEST)
			.map(BuiltInRegistries.ITEM::getKey)
			.collect(Collectors.toSet());

		ModelLoadingPlugin.register(plugin -> {
			plugin.modifyBlockModelAfterBake().register((model, context) -> {
				BlockState state = context.state();
				return state.getBlock() instanceof BeehiveBlock
					&& state.getValue(BeehiveBlock.HONEY_LEVEL) == BeehiveBlock.MAX_HONEY_LEVELS
					? VarietalHiveModel.wrap(model, context.baker())
					: model;
			});
			// Wraps whatever the item definition of the hive is, including one from a resource pack.
			plugin.modifyItemModelAfterBake().register((model, context) -> hiveItems.contains(context.itemId())
				? VarietalHiveItemModel.wrap(model, context.bakingContext().blockModelBaker())
				: model);
		});

		// The batch is synced apart from the block state and may arrive after the section was built.
		ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> {
			if (blockEntity instanceof BeehiveBlockEntity hive) {
				hive.onAttachedSet(BeetasticAttachments.HIVE_NECTAR_BATCH).register((oldBatch, newBatch) -> {
					if (!Objects.equals(oldBatch, newBatch)) {
						BlockState state = hive.getBlockState();
						level.sendBlockUpdated(hive.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
					}
				});
			}
		});
	}
}
