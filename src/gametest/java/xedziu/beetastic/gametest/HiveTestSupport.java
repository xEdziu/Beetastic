package xedziu.beetastic.gametest;

import java.util.Arrays;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import xedziu.beetastic.attachment.BeetasticAttachments;
import xedziu.beetastic.honey.NectarBatch;
import xedziu.beetastic.honey.NectarProfile;

/** Arrangement and assertion helpers shared by the hive game tests. */
final class HiveTestSupport {
	static final BlockPos HIVE_POS = new BlockPos(3, 2, 2);

	private HiveTestSupport() {
	}

	static BeehiveBlockEntity placeHive(GameTestHelper helper, int honeyLevel, NectarProfile... contributions) {
		return placeHive(helper, Blocks.BEEHIVE, honeyLevel, contributions);
	}

	static BeehiveBlockEntity placeHive(GameTestHelper helper, Block block, int honeyLevel, NectarProfile... contributions) {
		helper.setBlock(HIVE_POS, block.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, honeyLevel));
		BeehiveBlockEntity hive = helper.getBlockEntity(HIVE_POS, BeehiveBlockEntity.class);
		hive.setAttached(BeetasticAttachments.HIVE_NECTAR_BATCH, batch(contributions));
		return hive;
	}

	/** Lets a bee that has just visited the given flower drop its nectar off at the hive. */
	static void deliverNectar(GameTestHelper helper, Block flower) {
		deliverNectar(helper, flower.defaultBlockState());
	}

	/** As above; for a tall flower the bee remembers the half given by the state. */
	static void deliverNectar(GameTestHelper helper, BlockState flower) {
		BlockPos flowerPos = placeFlower(helper, new BlockPos(5, 1, 5), flower);

		Bee bee = helper.spawnWithNoFreeWill(EntityTypes.BEE, flowerPos.above());
		bee.setHivePos(helper.absolutePos(HIVE_POS));
		bee.setSavedFlowerPos(helper.absolutePos(flowerPos));
		bee.dropOffNectar();
	}

	/**
	 * Plants the flower on grass at the given ground position and returns the position of the block given by the state,
	 * which for a tall flower is the half a bee would remember.
	 */
	static BlockPos placeFlower(GameTestHelper helper, BlockPos ground, BlockState flower) {
		helper.setBlock(ground, Blocks.GRASS_BLOCK);
		BlockPos flowerPos = ground.above();
		if (flower.getBlock() instanceof DoublePlantBlock) {
			helper.setBlock(flowerPos, flower.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
			helper.setBlock(flowerPos.above(), flower.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
			if (flower.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
				flowerPos = flowerPos.above();
			}
		} else {
			helper.setBlock(flowerPos, flower);
		}
		helper.assertValueEqual(helper.getBlockState(flowerPos), flower, "visited flower");
		return flowerPos;
	}

	/** Has the player use the held item and ticks them until they are done, at most one tick over the limit. */
	static int useHeldItemToTheEnd(GameTestHelper helper, ServerPlayer player, int limit) {
		player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
		int ticks = 0;
		while (player.isUsingItem() && ticks <= limit) {
			player.doTick();
			ticks++;
		}
		return ticks;
	}

	static ServerPlayer mockPlayer(GameTestHelper helper, GameType gameType, ItemStack stack) {
		ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(gameType);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return player;
	}

	/**
	 * A survival player with a connection, which drinking and advancements need. The caller removes it from the player
	 * list when done.
	 */
	@SuppressWarnings("removal") // The only mock player with a connection.
	static ServerPlayer mockPlayerInLevel(GameTestHelper helper, ItemStack stack) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return player;
	}

	static ItemStack silkTouchAxe(GameTestHelper helper) {
		ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
		axe.enchant(
			helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH),
			1
		);
		return axe;
	}

	static ServerPlayer useOnHive(GameTestHelper helper, ItemStack stack) {
		ServerPlayer player = mockPlayer(helper, GameType.SURVIVAL, stack);
		click(helper, player, HIVE_POS, Direction.NORTH);
		return player;
	}

	// Goes through the game mode, like a real click, so that sneaking and criteria apply.
	static void click(GameTestHelper helper, ServerPlayer player, BlockPos relativePos, Direction face) {
		click(helper, player, InteractionHand.MAIN_HAND, relativePos, face);
	}

	static void click(GameTestHelper helper, ServerPlayer player, InteractionHand hand, BlockPos relativePos, Direction face) {
		BlockPos pos = helper.absolutePos(relativePos);
		player.gameMode.useItemOn(
			player,
			helper.getLevel(),
			player.getItemInHand(hand),
			hand,
			new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false)
		);
	}

	static NectarBatch batch(NectarProfile... contributions) {
		return new NectarBatch(Arrays.stream(contributions).map(NectarProfile::id).toList());
	}

	static void assertBatch(GameTestHelper helper, BeehiveBlockEntity hive, NectarProfile... expected) {
		helper.assertValueEqual(
			hive.getAttachedOrElse(BeetasticAttachments.HIVE_NECTAR_BATCH, NectarBatch.EMPTY),
			batch(expected),
			"nectar batch"
		);
	}

	// Compares components too, so a plain stack never matches a varietal one and vice versa.
	static void assertStack(GameTestHelper helper, ItemStack actual, ItemStack expected) {
		helper.assertTrue(ItemStack.matches(actual, expected), "expected " + describe(expected) + ", got " + describe(actual));
	}

	static String describe(ItemStack stack) {
		return stack + " " + stack.getComponentsPatch();
	}
}
