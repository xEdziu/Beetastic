package xedziu.beetastic.honey;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import xedziu.beetastic.attachment.BeetasticAttachments;

public final class NectarDelivery {
	private NectarDelivery() {
	}

	/** Call when a pollination gives the bee its nectar, so that changing the flower later changes nothing. */
	public static void rememberFlower(Bee bee) {
		bee.setAttached(BeetasticAttachments.BEE_NECTAR_PROFILE, savedFlowerProfile(bee).id());
	}

	public static void record(Bee bee) {
		if (!(bee.level() instanceof ServerLevel level)) {
			return;
		}

		// Removed before any return below: the bee drops its nectar off either way.
		Identifier remembered = bee.removeAttached(BeetasticAttachments.BEE_NECTAR_PROFILE);

		BlockPos hivePos = bee.getHivePos();
		if (hivePos == null || !(level.getBlockEntity(hivePos) instanceof BeehiveBlockEntity hive)) {
			return;
		}

		// Writing to a hive with a fire nearby makes vanilla empty it, here in the middle of releasing this bee.
		if (hive.isFireNearby()) {
			return;
		}

		BlockState hiveState = level.getBlockState(hivePos);
		if (!hiveState.hasProperty(BeehiveBlock.HONEY_LEVEL)) {
			return;
		}

		int honeyLevel = hiveState.getValue(BeehiveBlock.HONEY_LEVEL);
		if (honeyLevel >= NectarBatch.MAX_CONTRIBUTIONS) {
			return;
		}

		// A bee that got its nectar before the mod remembered flowers has only its saved flower.
		NectarProfile profile = remembered != null ? NectarProfile.fromId(remembered) : savedFlowerProfile(bee);

		NectarBatch current = hive.getAttachedOrElse(BeetasticAttachments.HIVE_NECTAR_BATCH, NectarBatch.EMPTY);
		hive.setAttached(BeetasticAttachments.HIVE_NECTAR_BATCH, current.recordDelivery(honeyLevel, profile));
	}

	private static NectarProfile savedFlowerProfile(Bee bee) {
		BlockPos flowerPos = bee.getSavedFlowerPos();
		return flowerPos != null && bee.level().isLoaded(flowerPos)
			? NectarProfile.fromFlower(bee.level().getBlockState(flowerPos))
			: NectarProfile.WILDFLOWER;
	}
}
