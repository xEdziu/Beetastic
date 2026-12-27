package xedziu.beetastic.honey;

import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

import xedziu.beetastic.attachment.BeetasticAttachments;

public final class NectarHarvest {
	private NectarHarvest() {
	}

	/**
	 * Consumes the hive's nectar batch and returns the profile of the honey it yields.
	 * Call only when a harvest actually happens.
	 */
	public static NectarProfile takeProfile(BlockEntity blockEntity) {
		if (!(blockEntity instanceof BeehiveBlockEntity hive)) {
			return NectarProfile.WILDFLOWER;
		}

		NectarProfile profile = hive.getAttachedOrCreate(BeetasticAttachments.HIVE_NECTAR_BATCH)
			.completeForHarvest()
			.dominantProfile();
		hive.setAttached(BeetasticAttachments.HIVE_NECTAR_BATCH, NectarBatch.EMPTY);
		hive.setChanged();
		return profile;
	}
}
