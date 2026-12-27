package xedziu.beetastic.honey;

import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

import xedziu.beetastic.attachment.BeetasticAttachments;
import xedziu.beetastic.component.BeetasticComponents;

public final class NectarHarvest {
	private NectarHarvest() {
	}

	/** The profile of the honey a full hive would yield now, without consuming anything. */
	public static NectarProfile peekProfile(BeehiveBlockEntity hive) {
		return profileOf(hive.getAttachedOrElse(BeetasticAttachments.HIVE_NECTAR_BATCH, NectarBatch.EMPTY));
	}

	/** The profile of the honey a full hive with this batch yields. */
	public static NectarProfile profileOf(NectarBatch batch) {
		return batch.completeForHarvest().dominantProfile();
	}

	/** The profile of the honey in a full hive item, null when it is not a full hive with a nectar batch. */
	public static NectarProfile fullHiveProfile(DataComponentGetter item) {
		NectarBatch batch = item.get(BeetasticComponents.NECTAR_BATCH);
		Integer honeyLevel = item.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
			.get(BeehiveBlock.HONEY_LEVEL);
		return batch != null && honeyLevel != null && honeyLevel == BeehiveBlock.MAX_HONEY_LEVELS
			? profileOf(batch)
			: null;
	}

	/**
	 * Consumes the hive's nectar batch and returns the profile of the honey it yields.
	 * Call only when a harvest actually happens. A client predicting a harvest leaves the batch to the server.
	 */
	public static NectarProfile takeProfile(BlockEntity blockEntity) {
		if (!(blockEntity instanceof BeehiveBlockEntity hive)) {
			return NectarProfile.WILDFLOWER;
		}

		NectarProfile profile = peekProfile(hive);
		if (!hive.getLevel().isClientSide()) {
			hive.setAttached(BeetasticAttachments.HIVE_NECTAR_BATCH, NectarBatch.EMPTY);
			hive.setChanged();
		}
		return profile;
	}
}
