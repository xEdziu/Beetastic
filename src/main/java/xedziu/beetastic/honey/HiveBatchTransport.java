package xedziu.beetastic.honey;

import java.util.List;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;

import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import xedziu.beetastic.attachment.BeetasticAttachments;
import xedziu.beetastic.component.BeetasticComponents;

/**
 * Moves the nectar batch between a placed hive and its item, the same way vanilla moves the bees.
 */
public final class HiveBatchTransport {
	private HiveBatchTransport() {
	}

	public static void initialize() {
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> addToDrops(context, drops));
	}

	public static void collect(BeehiveBlockEntity hive, DataComponentMap.Builder components) {
		NectarBatch batch = hive.getAttachedOrElse(BeetasticAttachments.HIVE_NECTAR_BATCH, NectarBatch.EMPTY)
			.trimmedTo(BeehiveBlockEntity.getHoneyLevel(hive.getBlockState()));
		// An empty batch adds nothing, so such hives still stack with vanilla ones.
		if (!batch.equals(NectarBatch.EMPTY)) {
			components.set(BeetasticComponents.NECTAR_BATCH, batch);
		}
	}

	public static void apply(BeehiveBlockEntity hive, DataComponentGetter components) {
		NectarBatch batch = components.get(BeetasticComponents.NECTAR_BATCH);
		if (batch != null) {
			hive.setAttached(BeetasticAttachments.HIVE_NECTAR_BATCH, batch);
		}
	}

	// Vanilla loot tables copy only the bees, so the batch is added to the hive they drop.
	private static void addToDrops(LootContext context, List<ItemStack> drops) {
		BlockEntity blockEntity = context.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
		if (!(blockEntity instanceof BeehiveBlockEntity hive)
			|| !(context.getOptionalParameter(LootContextParams.TOOL) instanceof ItemStack tool)
			|| !EnchantmentHelper.hasTag(tool, EnchantmentTags.PREVENTS_BEE_SPAWNS_WHEN_MINING)) {
			return;
		}

		NectarBatch batch = hive.collectComponents().get(BeetasticComponents.NECTAR_BATCH);
		if (batch == null) {
			return;
		}

		for (ItemStack drop : drops) {
			if (drop.is(hive.getBlockState().getBlock().asItem())) {
				drop.set(BeetasticComponents.NECTAR_BATCH, batch);
			}
		}
	}
}
