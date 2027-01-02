package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.RecipeViewerTestSupport.assertBrewing;
import static xedziu.beetastic.gametest.RecipeViewerTestSupport.assertListedOnce;
import static xedziu.beetastic.gametest.RecipeViewerTestSupport.assertNoPluginErrors;
import static xedziu.beetastic.gametest.RecipeViewerTestSupport.check;
import static xedziu.beetastic.gametest.RecipeViewerTestSupport.line;

import java.util.List;
import java.util.stream.Stream;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.recipe.vanilla.IJeiBrewingRecipe;
import mezz.jei.api.runtime.IJeiRuntime;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadStrength;

/** What JEI shows of the mod: the brewing recipes, the varieties and the lookups. Runs only with -Pjei. */
public class JeiClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			context.waitFor(client -> JeiRuntimeProbe.runtime() != null);

			context.runOnClient(client -> {
				IJeiRuntime jei = JeiRuntimeProbe.runtime();
				assertBrewingRecipes(jei);
				assertIngredientList(jei);
				assertLookups(jei);
			});
			takeScreenshots(context);
		}
		assertNoPluginErrors(context, "Starting JEI took", "xedziu.beetastic.client.jei", "mod plugin");
	}

	private static void assertBrewingRecipes(IJeiRuntime jei) {
		// Every brewing recipe of any plugin that touches honey or mead, so that none is shown besides the mod's.
		List<IJeiBrewingRecipe> recipes = jei.getRecipeManager().createRecipeLookup(RecipeTypes.BREWING).get()
			.filter(recipe -> recipe.getUid().getNamespace().equals(Beetastic.MOD_ID)
				|| Stream.concat(recipe.getPotionInputs().stream(), Stream.of(recipe.getPotionOutput()))
					.anyMatch(stack -> stack.is(Items.HONEY_BOTTLE) || stack.getHoverName().getString().contains("Mead")))
			.toList();
		List<String> actual = recipes.stream()
			.map(recipe -> {
				check(recipe.getPotionInputs().size() == 1 && recipe.getIngredients().size() == 1,
					"more than one input or ingredient in " + recipe.getUid());
				return line(recipe.getPotionInputs().getFirst(), recipe.getIngredients().getFirst(), recipe.getPotionOutput());
			})
			.toList();

		assertBrewing(actual);
		check(recipes.stream().map(IJeiBrewingRecipe::getUid).distinct().count() == 19, "recipe uids are not unique");
		check(recipes.stream().allMatch(recipe -> recipe.getUid().getNamespace().equals(Beetastic.MOD_ID)),
			"a recipe uid is outside the mod's namespace");
		recipes.forEach(recipe -> Beetastic.LOGGER.info("JEI brewing recipe {}: {} steps", recipe.getUid(),
			recipe.getBrewingSteps() == Integer.MAX_VALUE ? "?" : recipe.getBrewingSteps()));
	}

	private static void assertIngredientList(IJeiRuntime jei) {
		assertListedOnce(List.copyOf(jei.getIngredientManager().getAllItemStacks()), "JEI");
	}

	private static void assertLookups(IJeiRuntime jei) {
		IFocus<ItemStack> uses = focus(jei, RecipeIngredientRole.INPUT, NectarProducts.honeyBottle(NectarProfile.DANDELION));
		List<String> crafting = jei.getRecipeManager().createRecipeLookup(RecipeTypes.CRAFTING)
			.limitFocus(List.of(uses))
			.get()
			.map(recipe -> recipe.id().identifier().toString())
			.toList();
		Beetastic.LOGGER.info("JEI crafting uses of dandelion honey: {}", crafting);
		check(crafting.contains("minecraft:honey_block") && crafting.contains("minecraft:sugar_from_honey_bottle"),
			"vanilla recipes are missing from the uses of dandelion honey: " + crafting);

		ItemStack dandelionMead = NectarProducts.mead(NectarProfile.DANDELION, MeadStrength.BASE);
		List<IJeiBrewingRecipe> brewing = brewing(jei, uses);
		Beetastic.LOGGER.info("JEI brewing uses of dandelion honey: {}", brewing.stream().map(IJeiBrewingRecipe::getUid).toList());
		check(brewing.stream().anyMatch(recipe -> ItemStack.matches(recipe.getPotionOutput(), dandelionMead)),
			"the uses of dandelion honey have no dandelion mead");

		IFocus<ItemStack> longMead = focus(jei, RecipeIngredientRole.OUTPUT,
			NectarProducts.mead(NectarProfile.CORNFLOWER, MeadStrength.LONG));
		List<String> making = brewing(jei, longMead).stream().map(recipe -> recipe.getUid().toString()).toList();
		check(making.equals(List.of("beetastic:brewing/cornflower_mead_long")),
			"recipes of long cornflower mead: " + making);
		long categories = jei.getRecipeManager().createRecipeCategoryLookup().limitFocus(List.of(longMead)).get().count();
		check(categories == 1, "long cornflower mead is made in " + categories + " categories");
	}

	private static IFocus<ItemStack> focus(IJeiRuntime jei, RecipeIngredientRole role, ItemStack stack) {
		return jei.getJeiHelpers().getFocusFactory().createFocus(role, VanillaTypes.ITEM_STACK, stack);
	}

	private static List<IJeiBrewingRecipe> brewing(IJeiRuntime jei, IFocus<ItemStack> focus) {
		return jei.getRecipeManager().createRecipeLookup(RecipeTypes.BREWING).limitFocus(List.of(focus)).get().toList();
	}

	private static void takeScreenshots(ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
		// The names of the varieties contain one of the two words.
		context.runOnClient(client -> JeiRuntimeProbe.runtime().getIngredientFilter().setFilterText("honey|mead"));
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(10);
		context.takeScreenshot("jei-ingredient-list");
		context.runOnClient(client -> JeiRuntimeProbe.runtime().getIngredientFilter().setFilterText(""));

		showRecipe(context, "brewing/cornflower_mead_base", "jei-base-mead-recipe");
		showRecipe(context, "brewing/cornflower_mead_long", "jei-upgrade-recipe");
	}

	private static void showRecipe(ClientGameTestContext context, String path, String screenshot) {
		context.runOnClient(client -> {
			IJeiRuntime jei = JeiRuntimeProbe.runtime();
			IRecipeType<IJeiBrewingRecipe> type = RecipeTypes.BREWING;
			IJeiBrewingRecipe recipe = jei.getRecipeManager().createRecipeLookup(type).get()
				.filter(other -> other.getUid().equals(Beetastic.id(path)))
				.findFirst()
				.orElseThrow();
			jei.getRecipesGui().showRecipes(jei.getRecipeManager().getRecipeCategory(type), List.of(recipe), List.of());
		});
		context.waitTicks(10);
		context.takeScreenshot(screenshot);
	}
}
