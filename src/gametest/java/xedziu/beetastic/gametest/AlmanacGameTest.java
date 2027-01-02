package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.assertStack;

import java.util.List;
import java.util.Optional;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.almanac.AlmanacItem;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;

/** The beekeeper's almanac as the server knows it; its pages are a matter of the client test. */
public class AlmanacGameTest {
	@GameTest
	public void aBookAndAnyHoneycombMakeAnAlmanac(GameTestHelper helper) {
		for (NectarProfile profile : NectarProfile.values()) {
			CraftingInput input = CraftingInput.of(
				2, 1, List.of(new ItemStack(Items.BOOK), NectarProducts.honeycomb(profile, 1)));
			assertStack(helper, recipe(helper, input).orElseThrow(
				() -> helper.assertionException("no almanac from the comb of " + profile)
			).assemble(input), new ItemStack(AlmanacItem.BEEKEEPERS_ALMANAC));
		}

		CraftingInput bottle = CraftingInput.of(
			2, 1, List.of(new ItemStack(Items.BOOK), new ItemStack(Items.HONEY_BOTTLE)));
		helper.assertTrue(recipe(helper, bottle).isEmpty(), "a honey bottle should not make anything with a book");
		helper.succeed();
	}

	@GameTest
	public void aHoneycombUnlocksTheRecipe(GameTestHelper helper) {
		assertUnlocks(helper, NectarProducts.honeycomb(NectarProfile.CORNFLOWER, 1));
	}

	@GameTest
	public void aHoneyBottleUnlocksTheAlmanacRecipe(GameTestHelper helper) {
		assertUnlocks(helper, new ItemStack(Items.HONEY_BOTTLE));
	}

	@GameTest
	public void almanacStacksAndShelvesLikeABook(GameTestHelper helper) {
		ItemStack almanac = new ItemStack(AlmanacItem.BEEKEEPERS_ALMANAC);
		helper.assertValueEqual(almanac.getMaxStackSize(), new ItemStack(Items.WRITTEN_BOOK).getMaxStackSize(), "stack size");
		helper.assertTrue(almanac.is(ItemTags.BOOKSHELF_BOOKS), "a chiseled bookshelf does not take it");
		helper.succeed();
	}

	// The screen belongs to the client, so on the server using it only counts.
	@GameTest
	public void usingTheAlmanacCountsInStatistics(GameTestHelper helper) {
		ServerPlayer player = HiveTestSupport.mockPlayerInLevel(helper, new ItemStack(AlmanacItem.BEEKEEPERS_ALMANAC));
		int used = player.getStats().getValue(Stats.ITEM_USED.get(AlmanacItem.BEEKEEPERS_ALMANAC));

		ItemStack held = player.getMainHandItem();
		helper.assertTrue(
			held.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction(), "using it did nothing");
		helper.assertValueEqual(
			player.getStats().getValue(Stats.ITEM_USED.get(AlmanacItem.BEEKEEPERS_ALMANAC)) - used, 1, "times used");
		assertStack(helper, player.getMainHandItem(), new ItemStack(AlmanacItem.BEEKEEPERS_ALMANAC));
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	private static void assertUnlocks(GameTestHelper helper, ItemStack found) {
		ServerPlayer player = HiveTestSupport.mockPlayerInLevel(helper, ItemStack.EMPTY);
		ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, Beetastic.id("beekeepers_almanac"));
		helper.assertTrue(!player.getRecipeBook().contains(key), "the recipe should start locked");

		player.getInventory().add(found);
		player.containerMenu.broadcastChanges();

		helper.assertTrue(player.getRecipeBook().contains(key), found + " should unlock the recipe");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	private static Optional<CraftingRecipe> recipe(GameTestHelper helper, CraftingInput input) {
		return helper.getLevel().recipeAccess()
			.getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
			.map(RecipeHolder::value);
	}
}
