package xedziu.beetastic.honey;

import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

import xedziu.beetastic.attachment.BeetasticAttachments;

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

	/**
	 * Consumes the hive's nectar batch and returns the profile of the honey it yields.
	 * Call only when a harvest actually happens.
	 */
	public static NectarProfile takeProfile(BlockEntity blockEntity) {
		if (!(blockEntity instanceof BeehiveBlockEntity hive)) {
			return NectarProfile.WILDFLOWER;
		}

		NectarProfile profile = peekProfile(hive);
		hive.setAttached(BeetasticAttachments.HIVE_NECTAR_BATCH, NectarBatch.EMPTY);
		hive.setChanged();
		return profile;
	}
}
