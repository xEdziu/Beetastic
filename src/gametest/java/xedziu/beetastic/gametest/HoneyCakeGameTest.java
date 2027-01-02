package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.assertStack;
import static xedziu.beetastic.gametest.HiveTestSupport.click;
import static xedziu.beetastic.gametest.HiveTestSupport.mockPlayer;
import static xedziu.beetastic.honey.NectarProfile.CORNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.POPPY;
import static xedziu.beetastic.honey.NectarProfile.WILDFLOWER;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.block.BeetasticBlocks;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;

/** The honey cake behaves like vanilla's cake, with its own food values, recipe and no candles. */
public class HoneyCakeGameTest {
	private static final BlockPos FLOOR = new BlockPos(2, 1, 2);
	private static final BlockPos CAKE = FLOOR.above();
	private static final int SLICES = 7;
	private static final float SLICE_SATURATION = 4.8F;

	@GameTest
	public void cakeIsTaggedLikeVanillaCake(GameTestHelper helper) {
		ItemStack cake = new ItemStack(BeetasticBlocks.HONEY_CAKE_ITEM);
		helper.assertTrue(cake.is(ConventionalItemTags.EDIBLE_WHEN_PLACED_FOODS), "not food to place");
		helper.assertTrue(cake.is(ItemTags.PANDA_EATS_FROM_GROUND), "pandas ignore it");
		helper.succeed();
	}

	@GameTest
	public void everySliceFeedsAHungryPlayer(GameTestHelper helper) {
		placeCake(helper, 0);
		ServerPlayer player = mockPlayer(helper, GameType.SURVIVAL, ItemStack.EMPTY);
		int eaten = player.getStats().getValue(Stats.CUSTOM.get(Stats.EAT_CAKE_SLICE));

		for (int slice = 0; slice < SLICES; slice++) {
			helper.assertBlockProperty(CAKE, CakeBlock.BITES, slice);
			// Low enough for neither value to be capped.
			setHunger(player, 10);
			click(helper, player, CAKE, Direction.UP);
			assertHunger(helper, player, 13, SLICE_SATURATION);
		}

		helper.assertBlockPresent(Blocks.AIR, CAKE);
		helper.assertValueEqual(
			player.getStats().getValue(Stats.CUSTOM.get(Stats.EAT_CAKE_SLICE)) - eaten, SLICES, "cake slices eaten");
		assertNoDrops(helper);
		helper.succeed();
	}

	@GameTest
	public void fullPlayerCannotEatButACreativeOneCan(GameTestHelper helper) {
		placeCake(helper, 0);
		ServerPlayer full = mockPlayer(helper, GameType.SURVIVAL, ItemStack.EMPTY);
		setHunger(full, 20);
		click(helper, full, CAKE, Direction.UP);
		helper.assertBlockProperty(CAKE, CakeBlock.BITES, 0);
		assertHunger(helper, full, 20, 0.0F);

		ServerPlayer creative = mockPlayer(helper, GameType.CREATIVE, ItemStack.EMPTY);
		setHunger(creative, 20);
		click(helper, creative, CAKE, Direction.UP);
		helper.assertBlockProperty(CAKE, CakeBlock.BITES, 1);
		helper.succeed();
	}

	@GameTest
	public void candleNeitherGoesOnTheCakeNorIsUsedUp(GameTestHelper helper) {
		placeCake(helper, 0);
		ServerPlayer player = mockPlayer(helper, GameType.SURVIVAL, new ItemStack(Items.CANDLE));
		setHunger(player, 20);
		click(helper, player, CAKE, Direction.UP);
		helper.assertBlockPresent(BeetasticBlocks.HONEY_CAKE, CAKE);
		helper.assertBlockProperty(CAKE, CakeBlock.BITES, 0);
		assertStack(helper, player.getMainHandItem(), new ItemStack(Items.CANDLE));

		// A hungry player just eats, as with a candle on a bitten vanilla cake.
		setHunger(player, 10);
		click(helper, player, CAKE, Direction.UP);
		helper.assertBlockPresent(BeetasticBlocks.HONEY_CAKE, CAKE);
		helper.assertBlockProperty(CAKE, CakeBlock.BITES, 1);
		assertStack(helper, player.getMainHandItem(), new ItemStack(Items.CANDLE));
		helper.succeed();
	}

	@GameTest
	public void comparatorSignalFallsWithEverySlice(GameTestHelper helper) {
		for (int bites = 0; bites < SLICES; bites++) {
			BlockState state = placeCake(helper, bites);
			helper.assertTrue(state.hasAnalogOutputSignal(), "cake should have a comparator signal");
			helper.assertValueEqual(
				state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(CAKE), Direction.NORTH),
				14 - 2 * bites,
				"signal after " + bites + " slices"
			);
		}
		helper.succeed();
	}

	@GameTest
	public void cakeIsPlacedFromASingleItem(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);
		ItemStack cake = new ItemStack(BeetasticBlocks.HONEY_CAKE_ITEM);
		helper.assertValueEqual(cake.getMaxStackSize(), 1, "stack size");
		helper.assertTrue(!cake.has(DataComponents.FOOD), "the item should not be food");
		helper.assertValueEqual(BeetasticBlocks.HONEY_CAKE.asItem(), BeetasticBlocks.HONEY_CAKE_ITEM, "item of the block");

		ServerPlayer player = mockPlayer(helper, GameType.SURVIVAL, cake);
		click(helper, player, FLOOR, Direction.UP);
		helper.assertBlockPresent(BeetasticBlocks.HONEY_CAKE, CAKE);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "placing should use up the cake");

		BlockState state = helper.getBlockState(CAKE);
		BlockState vanilla = Blocks.CAKE.defaultBlockState();
		helper.assertValueEqual(state.getSoundType(), vanilla.getSoundType(), "sound");
		helper.assertValueEqual(state.getPistonPushReaction(), vanilla.getPistonPushReaction(), "piston reaction");
		helper.assertValueEqual(
			state.getMapColor(helper.getLevel(), CAKE), vanilla.getMapColor(helper.getLevel(), CAKE), "map colour");
		helper.succeed();
	}

	@GameTest
	public void brokenOrUnsupportedCakeDropsNothing(GameTestHelper helper) {
		placeCake(helper, 0);
		helper.getLevel().destroyBlock(helper.absolutePos(CAKE), true);
		helper.assertBlockPresent(Blocks.AIR, CAKE);
		assertNoDrops(helper);

		placeCake(helper, 0);
		helper.setBlock(FLOOR, Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, CAKE);
		assertNoDrops(helper);
		helper.succeed();
	}

	@GameTest
	public void composterAlwaysTakesTheCake(GameTestHelper helper) {
		helper.assertValueEqual(
			ComposterBlock.COMPOSTABLES.getFloat(BeetasticBlocks.HONEY_CAKE_ITEM), 1.0F, "composting chance");
		helper.setBlock(CAKE, Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 1));
		ServerPlayer player = mockPlayer(helper, GameType.SURVIVAL, new ItemStack(BeetasticBlocks.HONEY_CAKE_ITEM));
		click(helper, player, CAKE, Direction.UP);
		helper.assertBlockProperty(CAKE, ComposterBlock.LEVEL, 2);
		helper.succeed();
	}

	// Any honey will do, and none of it shows in the cake.
	@GameTest
	public void anyHoneyBottlesBakeTheSameCake(GameTestHelper helper) {
		for (List<NectarProfile> bottles : List.of(
			List.of(WILDFLOWER, WILDFLOWER, WILDFLOWER, WILDFLOWER),
			List.of(CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER),
			List.of(WILDFLOWER, CORNFLOWER, POPPY, NectarProfile.SUNFLOWER)
		)) {
			CraftingInput input = CraftingInput.of(3, 3, grid(bottles, Items.EGG));
			CraftingRecipe recipe = recipe(helper, input);
			assertStack(helper, recipe.assemble(input), new ItemStack(BeetasticBlocks.HONEY_CAKE_ITEM));

			List<ItemStack> remainders = recipe.getRemainingItems(input).stream().filter(stack -> !stack.isEmpty()).toList();
			helper.assertValueEqual(
				remainders.stream().filter(stack -> stack.is(Items.GLASS_BOTTLE)).count(), 4L, "glass bottles");
			helper.assertValueEqual(remainders.stream().filter(stack -> stack.is(Items.BUCKET)).count(), 1L, "buckets");
			helper.assertValueEqual(remainders.size(), 5, "remainders");
		}

		// Any egg of the tag.
		CraftingInput blue = CraftingInput.of(3, 3, grid(List.of(POPPY, POPPY, POPPY, POPPY), Items.BLUE_EGG));
		assertStack(helper, recipe(helper, blue).assemble(blue), new ItemStack(BeetasticBlocks.HONEY_CAKE_ITEM));
		helper.succeed();
	}

	@GameTest
	public void crafterBakesTheCakeAndReturnsTheContainers(GameTestHelper helper) {
		BlockPos crafterPos = new BlockPos(3, 2, 3);
		helper.setBlock(crafterPos, Blocks.CRAFTER);
		CrafterBlockEntity crafter = helper.getBlockEntity(crafterPos, CrafterBlockEntity.class);
		List<ItemStack> grid = grid(List.of(WILDFLOWER, CORNFLOWER, POPPY, CORNFLOWER), Items.EGG);
		for (int slot = 0; slot < grid.size(); slot++) {
			crafter.setItem(slot, grid.get(slot));
		}
		helper.pulseRedstone(crafterPos.above(), 2);

		helper.succeedWhen(() -> {
			helper.assertItemEntityCountIs(BeetasticBlocks.HONEY_CAKE_ITEM, crafterPos, 3.0, 1);
			helper.assertItemEntityCountIs(Items.GLASS_BOTTLE, crafterPos, 3.0, 4);
			helper.assertItemEntityCountIs(Items.BUCKET, crafterPos, 3.0, 1);
		});
	}

	@GameTest
	public void aHoneyBottleUnlocksTheRecipe(GameTestHelper helper) {
		ServerPlayer player = HiveTestSupport.mockPlayerInLevel(helper, ItemStack.EMPTY);
		ResourceKey<Recipe<?>> key =
			ResourceKey.create(Registries.RECIPE, Beetastic.id("honey_cake"));
		helper.assertTrue(!player.getRecipeBook().contains(key), "the recipe should start locked");

		player.getInventory().add(NectarProducts.honeyBottle(CORNFLOWER));
		player.containerMenu.broadcastChanges();

		helper.assertTrue(player.getRecipeBook().contains(key), "a honey bottle should unlock the recipe");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	private static BlockState placeCake(GameTestHelper helper, int bites) {
		helper.setBlock(FLOOR, Blocks.STONE);
		BlockState state = BeetasticBlocks.HONEY_CAKE.defaultBlockState().setValue(CakeBlock.BITES, bites);
		helper.setBlock(CAKE, state);
		return state;
	}

	private static void setHunger(ServerPlayer player, int food) {
		player.getFoodData().setFoodLevel(food);
		player.getFoodData().setSaturation(0.0F);
	}

	private static void assertHunger(GameTestHelper helper, ServerPlayer player, int food, float saturation) {
		helper.assertValueEqual(player.getFoodData().getFoodLevel(), food, "food level");
		helper.assertTrue(
			Math.abs(player.getFoodData().getSaturationLevel() - saturation) < 0.001F,
			"expected saturation " + saturation + ", got " + player.getFoodData().getSaturationLevel()
		);
	}

	private static void assertNoDrops(GameTestHelper helper) {
		helper.assertValueEqual(helper.getEntities(EntityTypes.ITEM, CAKE, 3.0).size(), 0, "dropped stacks");
	}

	/** H M H / H E H / W W W, with the four honey bottles in reading order. */
	private static List<ItemStack> grid(List<NectarProfile> honey, Item egg) {
		List<ItemStack> bottles = honey.stream().map(NectarProducts::honeyBottle).toList();
		List<ItemStack> grid = new ArrayList<>(List.of(
			bottles.get(0), new ItemStack(Items.MILK_BUCKET), bottles.get(1),
			bottles.get(2), new ItemStack(egg), bottles.get(3)
		));
		for (int i = 0; i < 3; i++) {
			grid.add(new ItemStack(Items.WHEAT));
		}
		return grid;
	}

	private static CraftingRecipe recipe(GameTestHelper helper, CraftingInput input) {
		return helper.getLevel().recipeAccess()
			.getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
			.map(RecipeHolder::value)
			.orElseThrow(() -> helper.assertionException("no recipe for the honey cake grid"));
	}
}
