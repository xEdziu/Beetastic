package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.HIVE_POS;
import static xedziu.beetastic.gametest.HiveTestSupport.assertBatch;
import static xedziu.beetastic.gametest.HiveTestSupport.placeHive;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;

/** Bees with nectar leaving a hive the way vanilla lets them out. */
public class NectarDeliveryGameTest {
	private static final String DAY = "beetastic-gametest:day";
	// Vanilla keeps a bee with nectar in the hive for this long.
	private static final int OCCUPATION_TICKS = 2400;
	private static final int RELEASE_TICKS = 10;

	// Writing to a hive with a fire nearby empties it, which must not happen while vanilla walks its occupants.
	@GameTest(environment = DAY)
	public void deliveryNextToFireDoesNotEmptyTheHiveAgain(GameTestHelper helper) {
		BeehiveBlockEntity hive = placeHive(helper, 0);
		// Diagonal, so that the fire cannot burn the hive.
		helper.setBlock(HIVE_POS.offset(1, -1, 1), Blocks.NETHERRACK);
		helper.setBlock(HIVE_POS.offset(1, 0, 1), Blocks.FIRE);
		CompoundTag bee = new CompoundTag();
		bee.putBoolean("HasNectar", true);
		storeReadyBee(hive, bee);

		helper.runAfterDelay(RELEASE_TICKS, () -> {
			helper.assertBlockPresent(Blocks.FIRE, HIVE_POS.offset(1, 0, 1));
			helper.assertValueEqual(hive.getOccupantCount(), 0, "bees left in the hive");
			helper.assertValueEqual(helper.getEntities(EntityTypes.BEE).size(), 1, "bees outside the hive");
			helper.assertTrue(helper.getBlockState(HIVE_POS).getValue(BeehiveBlock.HONEY_LEVEL) > 0, "no honey delivered");
			assertBatch(helper, hive);
			helper.succeed();
		});
	}

	/** Puts a bee into the hive that is due to leave on the next tick. */
	private static void storeReadyBee(BeehiveBlockEntity hive, CompoundTag bee) {
		hive.storeBee(new BeehiveBlockEntity.Occupant(
			TypedEntityData.of(EntityTypes.BEE, bee), OCCUPATION_TICKS, OCCUPATION_TICKS));
	}
}
