package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.HIVE_POS;
import static xedziu.beetastic.gametest.HiveTestSupport.assertBatch;
import static xedziu.beetastic.gametest.HiveTestSupport.assertStack;
import static xedziu.beetastic.gametest.HiveTestSupport.click;
import static xedziu.beetastic.gametest.HiveTestSupport.deliverNectar;
import static xedziu.beetastic.gametest.HiveTestSupport.describe;
import static xedziu.beetastic.gametest.HiveTestSupport.mockPlayer;
import static xedziu.beetastic.gametest.HiveTestSupport.placeHive;
import static xedziu.beetastic.gametest.HiveTestSupport.useOnHive;
import static xedziu.beetastic.honey.NectarProfile.CORNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.DANDELION;
import static xedziu.beetastic.honey.NectarProfile.POPPY;
import static xedziu.beetastic.honey.NectarProfile.WILDFLOWER;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.advancements.AdvancementHolder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.Vec3;

import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarBatch;
import xedziu.beetastic.honey.NectarProfile;

public class HarvestGameTest {
	private static final BlockPos DISPENSER_POS = HIVE_POS.west();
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

	// The test data pack adds drops to the harvest loot table for marked shears only.
	@GameTest
	public void playerShearsKeepTheChangedLootTable(GameTestHelper helper) {
		placeHive(helper, FULL, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER);
		useOnHive(helper, markedShears());

		assertChangedDrops(helper, CORNFLOWER);
		assertHarvested(helper);
		helper.succeed();
	}

	@GameTest
	public void dispenserShearsKeepTheChangedLootTable(GameTestHelper helper) {
		placeHive(helper, FULL, DANDELION, DANDELION, DANDELION, DANDELION, DANDELION);
		dispense(helper, markedShears(), dispenser -> {
			assertChangedDrops(helper, DANDELION);
			assertHarvested(helper);
		});
	}

	@GameTest
	public void changedLootTableDropsPlainFromWildflowerHive(GameTestHelper helper) {
		placeHive(helper, FULL, WILDFLOWER, WILDFLOWER, WILDFLOWER, WILDFLOWER, WILDFLOWER);
		useOnHive(helper, markedShears());

		assertChangedDrops(helper, WILDFLOWER);
		assertHarvested(helper);
		helper.succeed();
	}

	@GameTest
	public void bottlingSmokedWildflowerHiveGrantsAdvancement(GameTestHelper helper) {
		assertSafeHarvest(helper, true, WILDFLOWER);
	}

	@GameTest
	public void bottlingSmokedVarietalHiveGrantsAdvancement(GameTestHelper helper) {
		assertSafeHarvest(helper, true, CORNFLOWER);
	}

	@GameTest
	public void bottlingUnsmokedHiveGrantsNoAdvancement(GameTestHelper helper) {
		assertSafeHarvest(helper, false, CORNFLOWER);
	}

	@GameTest
	public void sneakingWithBottleLeavesFullHive(GameTestHelper helper) {
		assertSneakingLeavesHive(helper, InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
	}

	@GameTest
	public void sneakingWithShearsLeavesFullHive(GameTestHelper helper) {
		assertSneakingLeavesHive(helper, InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
	}

	// The main hand is empty here: an item in either hand suppresses the block use.
	@GameTest
	public void sneakingWithOffHandBottleLeavesFullHive(GameTestHelper helper) {
		assertSneakingLeavesHive(helper, InteractionHand.OFF_HAND, new ItemStack(Items.GLASS_BOTTLE));
	}

	@GameTest
	public void playerWithFullInventoryDropsVarietalBottle(GameTestHelper helper) {
		placeHive(helper, FULL, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER);
		ServerPlayer player = mockPlayer(helper, GameType.SURVIVAL, new ItemStack(Items.GLASS_BOTTLE, 2));
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			if (player.getInventory().getItem(slot).isEmpty()) {
				player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
			}
		}
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(HIVE_POS.north(2))));
		click(helper, player, HIVE_POS, Direction.NORTH);

		assertDropped(helper, NectarProducts.honeyBottle(CORNFLOWER));
		assertHarvested(helper);
		helper.succeed();
	}

	@GameTest
	public void deliveryDiscardsOutdatedContributions(GameTestHelper helper) {
		BeehiveBlockEntity hive = placeHive(helper, 0, DANDELION, DANDELION, DANDELION, DANDELION, DANDELION);
		deliverNectar(helper, Blocks.CORNFLOWER);

		assertBatch(helper, hive, CORNFLOWER);
		helper.succeed();
	}

	// Vanilla sometimes adds two honey levels for one delivery.
	@GameTest
	public void deliveryFillsASkippedLevelWithTheLastContribution(GameTestHelper helper) {
		BeehiveBlockEntity hive = placeHive(helper, 3, DANDELION, CORNFLOWER);
		deliverNectar(helper, Blocks.POPPY);

		assertBatch(helper, hive, DANDELION, CORNFLOWER, CORNFLOWER, POPPY);
		helper.succeed();
	}

	@GameTest
	public void deliveryFillsUnknownLevelsWithWildflower(GameTestHelper helper) {
		BeehiveBlockEntity hive = placeHive(helper, 2);
		deliverNectar(helper, Blocks.CORNFLOWER);

		assertBatch(helper, hive, WILDFLOWER, WILDFLOWER, CORNFLOWER);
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

	private static void assertSafeHarvest(GameTestHelper helper, boolean smoked, NectarProfile profile) {
		if (smoked) {
			helper.setBlock(HIVE_POS.below(), Blocks.CAMPFIRE);
		}
		placeHive(helper, FULL, profile, profile, profile, profile, profile);
		ServerPlayer player = useOnHive(helper, new ItemStack(Items.GLASS_BOTTLE));

		AdvancementHolder advancement = helper.getLevel().getServer().getAdvancements()
			.get(Identifier.withDefaultNamespace("husbandry/safely_harvest_honey"));
		helper.assertValueEqual(player.getAdvancements().getOrStartProgress(advancement).isDone(), smoked, "safely_harvest_honey");
		assertHarvested(helper);
		helper.succeed();
	}

	private static void assertSneakingLeavesHive(GameTestHelper helper, InteractionHand hand, ItemStack stack) {
		placeHive(helper, FULL, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER);
		ServerPlayer player = mockPlayer(helper, GameType.SURVIVAL, ItemStack.EMPTY);
		player.setItemInHand(hand, stack.copy());
		player.setShiftKeyDown(true);
		click(helper, player, hand, HIVE_POS, Direction.NORTH);

		assertStack(helper, player.getItemInHand(hand), stack);
		helper.assertTrue(helper.getEntities(EntityTypes.ITEM, HIVE_POS, 3.0).isEmpty(), "nothing should drop");
		assertUntouched(helper, FULL, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER);
		helper.succeed();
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

	private static void assertHarvested(GameTestHelper helper) {
		helper.assertBlockProperty(HIVE_POS, BeehiveBlock.HONEY_LEVEL, 0);
		assertBatch(helper, helper.getBlockEntity(HIVE_POS, BeehiveBlockEntity.class));
	}

	private static void assertUntouched(GameTestHelper helper, int honeyLevel, NectarProfile... contributions) {
		helper.assertBlockProperty(HIVE_POS, BeehiveBlock.HONEY_LEVEL, honeyLevel);
		assertBatch(helper, helper.getBlockEntity(HIVE_POS, BeehiveBlockEntity.class), contributions);
	}

	private static void assertDispenserHolds(GameTestHelper helper, DispenserBlockEntity dispenser, ItemStack expected) {
		assertStack(helper, dispenser.getItem(0), expected);
	}

	private static void assertShearsDamage(GameTestHelper helper, DispenserBlockEntity dispenser, int damage) {
		helper.assertValueEqual(dispenser.getItem(0).getDamageValue(), damage, "shears damage");
	}

	private static ItemStack markedShears() {
		ItemStack shears = new ItemStack(Items.SHEARS);
		shears.set(DataComponents.CUSTOM_DATA, customData("beetastic_gametest_drops"));
		return shears;
	}

	private static CustomData customData(String flag) {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean(flag, true);
		return CustomData.of(tag);
	}

	private static void assertChangedDrops(GameTestHelper helper, NectarProfile profile) {
		ItemStack extraComb = NectarProducts.honeycomb(profile, 2);
		extraComb.set(DataComponents.CUSTOM_DATA, customData("beetastic_gametest_extra"));
		assertDropped(helper, NectarProducts.honeycomb(profile, 3), extraComb, new ItemStack(Items.STICK));
	}

	// The drops have no particular order.
	private static void assertDropped(GameTestHelper helper, ItemStack... expected) {
		List<ItemStack> dropped = helper.getEntities(EntityTypes.ITEM, HIVE_POS, 3.0).stream()
			.map(entity -> entity.getItem())
			.toList();
		helper.assertValueEqual(dropped.size(), expected.length, "dropped stack count");
		for (ItemStack stack : expected) {
			helper.assertTrue(dropped.stream().anyMatch(drop -> ItemStack.matches(drop, stack)),
				"expected " + describe(stack) + " among " + dropped.stream().map(HiveTestSupport::describe).toList());
		}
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
