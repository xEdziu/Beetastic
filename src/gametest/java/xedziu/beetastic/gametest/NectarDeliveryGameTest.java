package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.HIVE_POS;
import static xedziu.beetastic.gametest.HiveTestSupport.assertBatch;
import static xedziu.beetastic.gametest.HiveTestSupport.placeHive;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.attachment.BeetasticAttachments;
import xedziu.beetastic.honey.NectarProfile;

/** What a bee with nectar brings to its hive. */
public class NectarDeliveryGameTest {
	private static final String DAY = "beetastic-gametest:day";
	// Vanilla keeps a bee with nectar in the hive for this long.
	private static final int OCCUPATION_TICKS = 2400;
	private static final int RELEASE_TICKS = 10;
	// Finding the flower and over 400 ticks of hovering at it.
	private static final int POLLINATION_TICKS = 4000;
	private static final BlockPos FLOWER_POS = new BlockPos(5, 2, 5);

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

	@GameTest(environment = DAY, maxTicks = POLLINATION_TICKS)
	public void swappingTheFlowerAfterPollinationKeepsTheVariety(GameTestHelper helper) {
		assertVarietyKept(helper, Blocks.CORNFLOWER.defaultBlockState());
	}

	@GameTest(environment = DAY, maxTicks = POLLINATION_TICKS)
	public void breakingTheFlowerAfterPollinationKeepsTheVariety(GameTestHelper helper) {
		assertVarietyKept(helper, Blocks.AIR.defaultBlockState());
	}

	// A data pack or an older mod version may leave an id that is no longer a profile.
	@GameTest(environment = DAY)
	public void unknownRememberedProfileGivesWildflowerHoney(GameTestHelper helper) {
		BeehiveBlockEntity hive = placeHive(helper, 0);
		Bee bee = helper.spawnWithNoFreeWill(EntityTypes.BEE, FLOWER_POS);
		helper.setBlock(FLOWER_POS, Blocks.POPPY);
		bee.setSavedFlowerPos(helper.absolutePos(FLOWER_POS));
		bee.setHivePos(helper.absolutePos(HIVE_POS));
		bee.setAttached(BeetasticAttachments.BEE_NECTAR_PROFILE, Beetastic.id("no_such_profile"));
		bee.dropOffNectar();

		assertBatch(helper, hive, NectarProfile.WILDFLOWER);
		helper.succeed();
	}

	/**
	 * Lets a vanilla bee pollinate a dandelion in a closed room, replaces the dandelion, and takes the bee through the
	 * hive: saved as an occupant, loaded again and released by the hive's tick.
	 */
	private static void assertVarietyKept(GameTestHelper helper, BlockState replacement) {
		// The hive stands outside the room, so the bee cannot go into it on its own.
		BeehiveBlockEntity hive = placeHive(helper, 0);
		for (int x = 3; x <= 7; x++) {
			for (int z = 3; z <= 7; z++) {
				boolean wall = x == 3 || x == 7 || z == 3 || z == 7;
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
				for (int y = 2; y <= 3; y++) {
					helper.setBlock(x, y, z, wall ? Blocks.GLASS : Blocks.AIR);
				}
				helper.setBlock(x, 4, z, Blocks.GLASS);
			}
		}
		helper.setBlock(FLOWER_POS, Blocks.DANDELION);
		Bee bee = helper.spawn(EntityTypes.BEE, FLOWER_POS.west().above());

		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(bee.hasNectar(), "waiting for the bee to pollinate"))
			.thenExecute(() -> {
				helper.assertValueEqual(bee.getAttached(BeetasticAttachments.BEE_NECTAR_PROFILE),
					NectarProfile.DANDELION.id(), "remembered profile");
				helper.setBlock(FLOWER_POS, replacement);
				bee.setHivePos(helper.absolutePos(HIVE_POS));
				// Occupant.of saves the bee to NBT as a world save does.
				storeReadyBee(hive, BeehiveBlockEntity.Occupant.of(bee).entityData().copyTagWithoutId());
				bee.discard();
			})
			.thenExecuteAfter(RELEASE_TICKS, () -> {
				assertBatch(helper, hive, NectarProfile.DANDELION);
				Bee released = helper.getEntities(EntityTypes.BEE).getFirst();
				helper.assertTrue(!released.hasAttached(BeetasticAttachments.BEE_NECTAR_PROFILE),
					"the profile should be gone with the nectar");
			})
			.thenSucceed();
	}

	/** Puts a bee into the hive that is due to leave on the next tick. */
	private static void storeReadyBee(BeehiveBlockEntity hive, CompoundTag bee) {
		hive.storeBee(new BeehiveBlockEntity.Occupant(
			TypedEntityData.of(EntityTypes.BEE, bee), OCCUPATION_TICKS, OCCUPATION_TICKS));
	}
}
