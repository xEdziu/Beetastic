package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.HIVE_POS;
import static xedziu.beetastic.gametest.HiveTestSupport.assertBatch;
import static xedziu.beetastic.gametest.HiveTestSupport.assertStack;
import static xedziu.beetastic.gametest.HiveTestSupport.click;
import static xedziu.beetastic.gametest.HiveTestSupport.deliverNectar;
import static xedziu.beetastic.gametest.HiveTestSupport.mockPlayer;
import static xedziu.beetastic.gametest.HiveTestSupport.placeHive;
import static xedziu.beetastic.gametest.HiveTestSupport.useOnHive;
import static xedziu.beetastic.honey.NectarProfile.CORNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.DANDELION;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.phys.Vec3;

import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarBatch;
import xedziu.beetastic.honey.NectarProfile;

/** Moving a hive as an item must not change what it yields. */
public class HiveRelocationGameTest {
	private static final int FULL = NectarBatch.MAX_CONTRIBUTIONS;
	private static final NectarProfile[] FULL_CORNFLOWER = {CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER};
	private static final NectarProfile[] PARTIAL_DANDELION = {DANDELION, DANDELION, DANDELION};

	@GameTest
	public void silkTouchedBeehiveKeepsItsBatch(GameTestHelper helper) {
		assertFullBatchSurvivesSilkTouch(helper, Blocks.BEEHIVE);
	}

	@GameTest
	public void silkTouchedBeeNestKeepsItsBatch(GameTestHelper helper) {
		assertFullBatchSurvivesSilkTouch(helper, Blocks.BEE_NEST);
	}

	@GameTest
	public void silkTouchedPartialBatchCanBeContinued(GameTestHelper helper) {
		placeHive(helper, PARTIAL_DANDELION.length, PARTIAL_DANDELION);
		placeAgain(helper, breakAndTake(helper, GameType.SURVIVAL, silkTouchAxe(helper)));

		BeehiveBlockEntity hive = assertRestored(helper, PARTIAL_DANDELION.length, PARTIAL_DANDELION);
		deliverNectar(helper, Blocks.CORNFLOWER);
		assertBatch(helper, hive, DANDELION, DANDELION, DANDELION, CORNFLOWER);
		helper.succeed();
	}

	@GameTest
	public void silkTouchedHiveKeepsItsBees(GameTestHelper helper) {
		BeehiveBlockEntity hive = placeHive(helper, 0);
		hive.storeBee(BeehiveBlockEntity.Occupant.create(0));
		hive.storeBee(BeehiveBlockEntity.Occupant.create(0));
		placeAgain(helper, breakAndTake(helper, GameType.SURVIVAL, silkTouchAxe(helper)));

		BeehiveBlockEntity placed = helper.getBlockEntity(HIVE_POS, BeehiveBlockEntity.class);
		helper.assertValueEqual(placed.getOccupantCount(), 2, "bees in the hive");
		helper.succeed();
	}

	@GameTest
	public void silkTouchedEmptyHiveDropsVanillaStack(GameTestHelper helper) {
		placeHive(helper, 0);
		breakHive(helper, GameType.SURVIVAL, silkTouchAxe(helper));

		assertStack(helper, onlyDrop(helper).getItem(), vanillaHiveStack(0));
		helper.succeed();
	}

	@GameTest
	public void beehiveBrokenWithoutSilkTouchDropsPlainHive(GameTestHelper helper) {
		placeHive(helper, FULL, FULL_CORNFLOWER);
		breakHive(helper, GameType.SURVIVAL, new ItemStack(Items.DIAMOND_AXE));

		assertStack(helper, onlyDrop(helper).getItem(), new ItemStack(Items.BEEHIVE));
		helper.succeed();
	}

	@GameTest
	public void beeNestBrokenWithoutSilkTouchDropsNothing(GameTestHelper helper) {
		placeHive(helper, Blocks.BEE_NEST, FULL, FULL_CORNFLOWER);
		breakHive(helper, GameType.SURVIVAL, new ItemStack(Items.DIAMOND_AXE));

		helper.assertTrue(helper.getEntities(EntityTypes.ITEM, HIVE_POS, 3.0).isEmpty(), "nothing should drop");
		helper.succeed();
	}

	@GameTest
	public void creativeBreakDropKeepsBatch(GameTestHelper helper) {
		placeHive(helper, FULL, FULL_CORNFLOWER);
		placeAgain(helper, breakAndTake(helper, GameType.CREATIVE, ItemStack.EMPTY));

		assertRestored(helper, FULL, FULL_CORNFLOWER);
		helper.succeed();
	}

	@GameTest
	@SuppressWarnings("removal") // The only mock player with a connection, which picking a block needs.
	public void pickedBlockWithDataKeepsBatch(GameTestHelper helper) {
		placeHive(helper, FULL, FULL_CORNFLOWER);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getAbilities().instabuild = true;
		player.snapTo(helper.absoluteVec(Vec3.atCenterOf(HIVE_POS.above())));
		player.connection.handlePickItemFromBlock(new ServerboundPickItemFromBlockPacket(helper.absolutePos(HIVE_POS), true));
		ItemStack picked = player.getMainHandItem().copy();
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.assertTrue(picked.is(Items.BEEHIVE), "should have picked the beehive");

		helper.setBlock(HIVE_POS, Blocks.AIR);
		placeAgain(helper, picked);
		assertRestored(helper, FULL, FULL_CORNFLOWER);
		helper.succeed();
	}

	private static void assertFullBatchSurvivesSilkTouch(GameTestHelper helper, Block block) {
		placeHive(helper, block, FULL, FULL_CORNFLOWER);
		placeAgain(helper, breakAndTake(helper, GameType.SURVIVAL, silkTouchAxe(helper)));
		assertRestored(helper, FULL, FULL_CORNFLOWER);

		ServerPlayer player = useOnHive(helper, new ItemStack(Items.GLASS_BOTTLE));
		assertStack(helper, player.getMainHandItem(), NectarProducts.honeyBottle(CORNFLOWER));
		helper.succeed();
	}

	private static ItemStack silkTouchAxe(GameTestHelper helper) {
		ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
		axe.enchant(
			helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH),
			1
		);
		return axe;
	}

	private static void breakHive(GameTestHelper helper, GameType gameType, ItemStack tool) {
		ServerPlayer player = mockPlayer(helper, gameType, tool);
		helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(HIVE_POS)), "hive should break");
	}

	/** Breaks the hive and removes the dropped item from the world. */
	private static ItemStack breakAndTake(GameTestHelper helper, GameType gameType, ItemStack tool) {
		breakHive(helper, gameType, tool);
		ItemEntity drop = onlyDrop(helper);
		ItemStack stack = drop.getItem().copy();
		drop.discard();
		return stack;
	}

	private static ItemEntity onlyDrop(GameTestHelper helper) {
		List<ItemEntity> dropped = helper.getEntities(EntityTypes.ITEM, HIVE_POS, 3.0);
		helper.assertValueEqual(dropped.size(), 1, "dropped stack count");
		return dropped.getFirst();
	}

	private static void placeAgain(GameTestHelper helper, ItemStack stack) {
		helper.setBlock(HIVE_POS.below(), Blocks.STONE);
		ServerPlayer player = mockPlayer(helper, GameType.SURVIVAL, stack);
		click(helper, player, HIVE_POS.below(), Direction.UP);
	}

	private static BeehiveBlockEntity assertRestored(GameTestHelper helper, int honeyLevel, NectarProfile... contributions) {
		helper.assertBlockProperty(HIVE_POS, BeehiveBlock.HONEY_LEVEL, honeyLevel);
		BeehiveBlockEntity hive = helper.getBlockEntity(HIVE_POS, BeehiveBlockEntity.class);
		assertBatch(helper, hive, contributions);
		return hive;
	}

	private static ItemStack vanillaHiveStack(int honeyLevel) {
		ItemStack stack = new ItemStack(Items.BEEHIVE);
		stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(BeehiveBlock.HONEY_LEVEL, honeyLevel));
		return stack;
	}
}
