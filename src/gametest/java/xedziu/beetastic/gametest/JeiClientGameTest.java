package xedziu.beetastic.gametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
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
import xedziu.beetastic.mead.MeadEffects;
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
		assertNoPluginErrors(context);
	}

	private static void assertBrewingRecipes(IJeiRuntime jei) {
		List<String> expected = new ArrayList<>();
		for (NectarProfile profile : NectarProfile.values()) {
			ItemStack honey = NectarProducts.honeyBottle(profile);
			ItemStack base = NectarProducts.mead(profile, MeadStrength.BASE);
			expected.add(line(honey, new ItemStack(Items.WHEAT), base));
			for (MeadStrength strength : MeadEffects.strengths(profile)) {
				if (strength != MeadStrength.BASE) {
					ItemStack ingredient = new ItemStack(strength == MeadStrength.LONG ? Items.REDSTONE : Items.GLOWSTONE_DUST);
					expected.add(line(base, ingredient, NectarProducts.mead(profile, strength)));
				}
			}
		}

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

		check(expected.size() == 19, "expected 19 recipes, the test lists " + expected.size());
		check(actual.stream().sorted().toList().equals(expected.stream().sorted().toList()),
			"brewing recipes: expected " + expected + ", got " + actual);
		check(recipes.stream().map(IJeiBrewingRecipe::getUid).distinct().count() == 19, "recipe uids are not unique");
		check(recipes.stream().allMatch(recipe -> recipe.getUid().getNamespace().equals(Beetastic.MOD_ID)),
			"a recipe uid is outside the mod's namespace");
		recipes.forEach(recipe -> Beetastic.LOGGER.info("JEI brewing recipe {}: {} steps", recipe.getUid(),
			recipe.getBrewingSteps() == Integer.MAX_VALUE ? "?" : recipe.getBrewingSteps()));
	}

	private static String line(ItemStack input, ItemStack ingredient, ItemStack output) {
		return HiveTestSupport.describe(input) + " + " + HiveTestSupport.describe(ingredient)
			+ " = " + HiveTestSupport.describe(output);
	}

	private static void assertIngredientList(IJeiRuntime jei) {
		List<ItemStack> listed = List.copyOf(jei.getIngredientManager().getAllItemStacks());
		// Wildflower honey and honeycomb are the vanilla items.
		List<ItemStack> expected = Arrays.stream(NectarProfile.values())
			.flatMap(profile -> Stream.concat(
				Stream.of(NectarProducts.honeyBottle(profile), NectarProducts.honeycomb(profile, 1)),
				MeadEffects.strengths(profile).stream().map(strength -> NectarProducts.mead(profile, strength))
			))
			.toList();
		for (ItemStack stack : expected) {
			long matches = listed.stream().filter(other -> ItemStack.matches(other, stack)).count();
			check(matches == 1, HiveTestSupport.describe(stack) + " is listed " + matches + " times");
		}
		long total = listed.stream()
			.filter(stack -> expected.stream().anyMatch(other -> stack.is(other.getItem())))
			.count();
		check(total == expected.size(), "expected " + expected.size() + " honey, comb and mead entries, got " + total);
		Beetastic.LOGGER.info("JEI lists {} honey bottle, honeycomb and mead entries", total);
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

	/** JEI catches what a plugin throws and drops what it cannot show, and only says so in the log. */
	private static void assertNoPluginErrors(ClientGameTestContext context) {
		List<String> log;
		try {
			log = Files.readAllLines(
				context.computeOnClient(client -> client.gameDirectory.toPath()).resolve("logs/latest.log"),
				StandardCharsets.UTF_8
			);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		// Guards against passing only because this is not the log JEI writes to.
		check(log.stream().anyMatch(line -> line.contains("Starting JEI took")), "the log does not have JEI's start");
		List<String> errors = log.stream()
			.filter(line -> line.contains("xedziu.beetastic.client.jei")
				|| (line.contains("/ERROR]") || line.contains("/WARN]"))
					&& (line.contains("beetastic") || line.contains("Beetastic") || line.contains("mod plugin")))
			.toList();
		check(errors.isEmpty(), "JEI reported errors: " + errors);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
