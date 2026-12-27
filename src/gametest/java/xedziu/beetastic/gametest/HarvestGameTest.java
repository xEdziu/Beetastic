package xedziu.beetastic.gametest;

import static xedziu.beetastic.honey.NectarProfile.CORNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.DANDELION;
import static xedziu.beetastic.honey.NectarProfile.WILDFLOWER;

import java.util.Arrays;
import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import xedziu.beetastic.attachment.BeetasticAttachments;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarBatch;
import xedziu.beetastic.honey.NectarProfile;

public class HarvestGameTest {
	private static final BlockPos DISPENSER_POS = new BlockPos(2, 2, 2);
	private static final BlockPos HIVE_POS = DISPENSER_POS.east();
	private static final int FULL = NectarBatch.MAX_CONTRIBUTIONS;
	private static final int DISPENSE_TICKS = 6;

	@GameTest
	public void dispenserBottleTakesDandelionHoney(GameTestHelper helper) {
		placeHive(helper, FULL, DANDELION, DANDELION, DANDELION, DANDELION, DANDELION);
		dispense(helper, new ItemStack(Items.GLASS_BOTTLE), dispenser -> {
			assertDispenserHolds(helper, dispenser, NectarProducts.honeyBottle(DANDELION));
			assertHarvested(helper);
		});
	}

	@GameTest
	public void dispenserShearsTakeCornflowerHoneycomb(GameTestHelper helper) {
		placeHive(helper, FULL, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER);
		dispense(helper, new ItemStack(Items.SHEARS), dispenser -> {
			assertDropped(helper, NectarProducts.honeycomb(CORNFLOWER, 3));
			assertShearsDamage(helper, dispenser, 1);
			assertHarvested(helper);
		});
	}

	@GameTest
	public void dispenserBottleTakesDominantHoney(GameTestHelper helper) {
		placeHive(helper, FULL, DANDELION, CORNFLOWER, DANDELION, CORNFLOWER, DANDELION);
		dispense(helper, new ItemStack(Items.GLASS_BOTTLE), dispenser -> {
			assertDispenserHolds(helper, dispenser, NectarProducts.honeyBottle(DANDELION));
			assertHarvested(helper);
		});
	}

	@GameTest
	public void dispenserBottleTakesPlainHoneyWithoutDominance(GameTestHelper helper) {
		placeHive(helper, FULL, DANDELION, DANDELION, CORNFLOWER, CORNFLOWER, WILDFLOWER);
		dispense(helper, new ItemStack(Items.GLASS_BOTTLE), dispenser -> {
			assertDispenserHolds(helper, dispenser, new ItemStack(Items.HONEY_BOTTLE));
			assertHarvested(helper);
		});
	}

	@GameTest
	public void dispenserShearsTakePlainHoneycombFromWildflowerHive(GameTestHelper helper) {
		placeHive(helper, FULL, WILDFLOWER, WILDFLOWER, WILDFLOWER, WILDFLOWER, WILDFLOWER);
		dispense(helper, new ItemStack(Items.SHEARS), dispenser -> {
			assertDropped(helper, new ItemStack(Items.HONEYCOMB, 3));
			assertHarvested(helper);
		});
	}

	@GameTest
	public void fullDispenserDropsVarietalBottle(GameTestHelper helper) {
		placeHive(helper, FULL, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER);
		DispenserBlockEntity dispenser = placeDispenser(helper);
		for (int slot = 0; slot < dispenser.getContainerSize(); slot++) {
			dispenser.setItem(slot, new ItemStack(Items.GLASS_BOTTLE, 64));
		}

		trigger(helper, () -> {
			assertDropped(helper, NectarProducts.honeyBottle(CORNFLOWER));
			assertHarvested(helper);
		});
	}

	@GameTest
	public void dispenserBottleIgnoresUnfilledHive(GameTestHelper helper) {
		placeHive(helper, FULL - 1, DANDELION, DANDELION, DANDELION, DANDELION);
		dispense(helper, new ItemStack(Items.GLASS_BOTTLE), dispenser -> {
			assertDropped(helper, new ItemStack(Items.GLASS_BOTTLE));
			helper.assertTrue(dispenser.isEmpty(), "dispenser should have ejected the bottle");
			assertUntouched(helper, FULL - 1, DANDELION, DANDELION, DANDELION, DANDELION);
		});
	}

	@GameTest
	public void dispenserShearsIgnoreUnfilledHive(GameTestHelper helper) {
		placeHive(helper, FULL - 1, DANDELION, DANDELION, DANDELION, DANDELION);
		dispense(helper, new ItemStack(Items.SHEARS), dispenser -> {
			helper.assertTrue(helper.getEntities(EntityTypes.ITEM, HIVE_POS, 3.0).isEmpty(), "nothing should drop");
			assertShearsDamage(helper, dispenser, 0);
			assertUntouched(helper, FULL - 1, DANDELION, DANDELION, DANDELION, DANDELION);
		});
	}

	@GameTest
	public void playerBottleTakesVarietalHoney(GameTestHelper helper) {
		placeHive(helper, FULL, DANDELION, DANDELION, DANDELION, CORNFLOWER, CORNFLOWER);
		ServerPlayer player = useOnHive(helper, new ItemStack(Items.GLASS_BOTTLE));

		assertStack(helper, player.getMainHandItem(), NectarProducts.honeyBottle(DANDELION));
		assertHarvested(helper);
		helper.succeed();
	}

	@GameTest
	public void playerShearsTakeVarietalHoneycomb(GameTestHelper helper) {
		placeHive(helper, FULL, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER);
		useOnHive(helper, new ItemStack(Items.SHEARS));

		assertDropped(helper, NectarProducts.honeycomb(CORNFLOWER, 3));
		assertHarvested(helper);
		helper.succeed();
	}

	@GameTest
	public void deliveryDiscardsOutdatedContributions(GameTestHelper helper) {
		BeehiveBlockEntity hive = placeHive(helper, 0, DANDELION, DANDELION, DANDELION, DANDELION, DANDELION);
		BlockPos flowerPos = new BlockPos(5, 2, 5);
		helper.setBlock(flowerPos.below(), Blocks.GRASS_BLOCK);
		helper.setBlock(flowerPos, Blocks.CORNFLOWER);

		Bee bee = helper.spawnWithNoFreeWill(EntityTypes.BEE, flowerPos.above());
		bee.setHivePos(helper.absolutePos(HIVE_POS));
		bee.setSavedFlowerPos(helper.absolutePos(flowerPos));
		bee.dropOffNectar();

		assertBatch(helper, hive, CORNFLOWER);
		helper.succeed();
	}

	@GameTest
	public void varietalProductsCraftVanillaRecipes(GameTestHelper helper) {
		ItemStack dandelionBottle = NectarProducts.honeyBottle(DANDELION);
		ItemStack cornflowerBottle = NectarProducts.honeyBottle(CORNFLOWER);
		ItemStack dandelionComb = NectarProducts.honeycomb(DANDELION, 1);
		ItemStack cornflowerComb = NectarProducts.honeycomb(CORNFLOWER, 1);

		assertCrafts(helper, Items.HONEY_BLOCK.getDefaultInstance(), 2, 2,
			dandelionBottle, dandelionBottle, cornflowerBottle, cornflowerBottle);
		assertCrafts(helper, Items.HONEYCOMB_BLOCK.getDefaultInstance(), 2, 2,
			dandelionComb, dandelionComb, cornflowerComb, cornflowerComb);
		assertCrafts(helper, Items.CANDLE.getDefaultInstance(), 1, 2,
			new ItemStack(Items.STRING), dandelionComb);
		helper.succeed();
	}

	private static BeehiveBlockEntity placeHive(GameTestHelper helper, int honeyLevel, NectarProfile... contributions) {
		helper.setBlock(HIVE_POS, Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, honeyLevel));
		BeehiveBlockEntity hive = helper.getBlockEntity(HIVE_POS, BeehiveBlockEntity.class);
		hive.setAttached(BeetasticAttachments.HIVE_NECTAR_BATCH, batch(contributions));
		return hive;
	}

	private static DispenserBlockEntity placeDispenser(GameTestHelper helper) {
		helper.setBlock(DISPENSER_POS, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
		return helper.getBlockEntity(DISPENSER_POS, DispenserBlockEntity.class);
	}

	private static void dispense(GameTestHelper helper, ItemStack stack, java.util.function.Consumer<DispenserBlockEntity> assertions) {
		DispenserBlockEntity dispenser = placeDispenser(helper);
		dispenser.setItem(0, stack);
		trigger(helper, () -> assertions.accept(dispenser));
	}

	private static void trigger(GameTestHelper helper, Runnable assertions) {
		helper.setBlock(DISPENSER_POS.west(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(DISPENSE_TICKS, () -> {
			assertions.run();
			helper.succeed();
		});
	}

	private static ServerPlayer useOnHive(GameTestHelper helper, ItemStack stack) {
		ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos pos = helper.absolutePos(HIVE_POS);
		// Goes through the game mode, like a real click, so that Fabric's UseBlockCallback fires.
		player.gameMode.useItemOn(
			player,
			helper.getLevel(),
			stack,
			InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false)
		);
		return player;
	}

	private static NectarBatch batch(NectarProfile... contributions) {
		return new NectarBatch(Arrays.stream(contributions).map(NectarProfile::id).toList());
	}

	private static void assertBatch(GameTestHelper helper, BeehiveBlockEntity hive, NectarProfile... expected) {
		helper.assertValueEqual(
			hive.getAttachedOrElse(BeetasticAttachments.HIVE_NECTAR_BATCH, NectarBatch.EMPTY),
			batch(expected),
			"nectar batch"
		);
	}

	private static void assertHarvested(GameTestHelper helper) {
		helper.assertBlockProperty(HIVE_POS, BeehiveBlock.HONEY_LEVEL, 0);
		assertBatch(helper, helper.getBlockEntity(HIVE_POS, BeehiveBlockEntity.class));
	}

	private static void assertUntouched(GameTestHelper helper, int honeyLevel, NectarProfile... contributions) {
		helper.assertBlockProperty(HIVE_POS, BeehiveBlock.HONEY_LEVEL, honeyLevel);
		assertBatch(helper, helper.getBlockEntity(HIVE_POS, BeehiveBlockEntity.class), contributions);
	}

	// Compares components too, so a plain stack never matches a varietal one and vice versa.
	private static void assertStack(GameTestHelper helper, ItemStack actual, ItemStack expected) {
		helper.assertTrue(ItemStack.matches(actual, expected), "expected " + describe(expected) + ", got " + describe(actual));
	}

	private static String describe(ItemStack stack) {
		return stack + " " + stack.getComponentsPatch();
	}

	private static void assertDispenserHolds(GameTestHelper helper, DispenserBlockEntity dispenser, ItemStack expected) {
		assertStack(helper, dispenser.getItem(0), expected);
	}

	private static void assertShearsDamage(GameTestHelper helper, DispenserBlockEntity dispenser, int damage) {
		helper.assertValueEqual(dispenser.getItem(0).getDamageValue(), damage, "shears damage");
	}

	private static void assertDropped(GameTestHelper helper, ItemStack expected) {
		List<ItemStack> dropped = helper.getEntities(EntityTypes.ITEM, HIVE_POS, 3.0).stream()
			.map(entity -> entity.getItem())
			.toList();
		helper.assertValueEqual(dropped.size(), 1, "dropped stack count");
		assertStack(helper, dropped.getFirst(), expected);
	}

	private static void assertCrafts(GameTestHelper helper, ItemStack expected, int width, int height, ItemStack... grid) {
		CraftingInput input = CraftingInput.of(width, height, List.of(grid));
		ItemStack result = helper.getLevel().recipeAccess()
			.getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
			.map(recipe -> recipe.value().assemble(input))
			.orElse(ItemStack.EMPTY);
		helper.assertValueEqual(result.getItem(), expected.getItem(), "crafting result");
	}
}
