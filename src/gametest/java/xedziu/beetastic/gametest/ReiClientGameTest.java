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

import me.shedaniel.rei.api.client.REIRuntime;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.client.view.ViewSearchBuilder;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import me.shedaniel.rei.api.common.plugins.PluginManager;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.impl.display.DisplaySpec;
import me.shedaniel.rei.plugin.common.BuiltinPlugin;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadContent;
import xedziu.beetastic.mead.MeadStrength;

/** What REI shows of the mod: the brewing recipes, the varieties and the lookups. Runs only with -Prei. */
public class ReiClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			waitForRei(context);

			context.runOnClient(client -> {
				assertBrewingRecipes();
				assertEntryList();
				assertLookups();
			});
			takeScreenshots(context);
		}
		assertNoPluginErrors(context, "REIClientPlugin finished post-reload", "xedziu.beetastic.", "plugin failed to");
	}

	// REI loads on its own thread, and the server's recipes reach it after that.
	private static void waitForRei(ClientGameTestContext context) {
		context.waitFor(client -> !PluginManager.areAnyReloading()
			&& !DisplayRegistry.getInstance().get(BuiltinPlugin.CRAFTING).isEmpty()
			&& !DisplayRegistry.getInstance().get(BuiltinPlugin.BREWING).isEmpty(), 1200);
		context.waitTicks(40);
		context.waitFor(client -> !PluginManager.areAnyReloading(), 1200);
	}

	private static void assertBrewingRecipes() {
		// Every brewing recipe of any plugin that touches honey or mead, so that none is shown besides the mod's.
		List<String> actual = DisplayRegistry.getInstance().get(BuiltinPlugin.BREWING).stream()
			.filter(display -> Stream.concat(display.getInputEntries().stream(), display.getOutputEntries().stream())
				.flatMap(EntryIngredient::stream)
				.anyMatch(entry -> isHoneyOrMead(entry.castValue())))
			.map(display -> {
				check(display.getInputEntries().size() == 2 && display.getOutputEntries().size() == 1,
					"not one input, ingredient and output: " + display.getInputEntries());
				return line(
					onlyStack(display.getInputEntries().getFirst()),
					onlyStack(display.getInputEntries().getLast()),
					onlyStack(display.getOutputEntries().getFirst())
				);
			})
			.toList();
		assertBrewing(actual);
		actual.forEach(recipe -> Beetastic.LOGGER.info("REI brewing recipe {}", recipe));
	}

	private static boolean isHoneyOrMead(ItemStack stack) {
		return stack.is(Items.HONEY_BOTTLE) || stack.is(MeadContent.MEAD);
	}

	private static ItemStack onlyStack(EntryIngredient ingredient) {
		check(ingredient.size() == 1, "more than one stack in a slot: " + ingredient);
		return ingredient.getFirst().castValue();
	}

	private static void assertEntryList() {
		List<ItemStack> listed = EntryRegistry.getInstance().getPreFilteredList().stream()
			.filter(entry -> entry.getType().equals(VanillaEntryTypes.ITEM))
			.map(entry -> entry.<ItemStack>castValue())
			.toList();
		assertListedOnce(listed, "REI");
	}

	private static void assertLookups() {
		List<Display> uses = lookup(ViewSearchBuilder.builder()
			.addUsagesFor(EntryStacks.of(NectarProducts.honeyBottle(NectarProfile.DANDELION))));
		List<ItemStack> crafted = outputs(uses, BuiltinPlugin.CRAFTING.getIdentifier().toString());
		Beetastic.LOGGER.info("REI crafting uses of dandelion honey: {}", crafted);
		check(Stream.of(Items.HONEY_BLOCK, Items.SUGAR)
				.allMatch(item -> crafted.stream().anyMatch(stack -> stack.is(item))),
			"vanilla recipes are missing from the uses of dandelion honey: " + crafted);

		ItemStack dandelionMead = NectarProducts.mead(NectarProfile.DANDELION, MeadStrength.BASE);
		List<ItemStack> brewed = outputs(uses, BuiltinPlugin.BREWING.getIdentifier().toString());
		Beetastic.LOGGER.info("REI brewing uses of dandelion honey: {}", brewed);
		check(brewed.stream().anyMatch(stack -> ItemStack.matches(stack, dandelionMead)),
			"the uses of dandelion honey have no dandelion mead");

		ItemStack longMead = NectarProducts.mead(NectarProfile.CORNFLOWER, MeadStrength.LONG);
		List<Display> making = lookup(ViewSearchBuilder.builder().addRecipesFor(EntryStacks.of(longMead)));
		check(making.size() == 1
				&& making.getFirst().getCategoryIdentifier().equals(BuiltinPlugin.BREWING)
				&& ItemStack.matches(onlyStack(making.getFirst().getInputEntries().getLast()), new ItemStack(Items.REDSTONE))
				&& ItemStack.matches(onlyStack(making.getFirst().getOutputEntries().getFirst()), longMead),
			"recipes of long cornflower mead: " + making.stream().map(Display::getInputEntries).toList());
	}

	// Without merging, so that a recipe registered twice shows up twice.
	private static List<Display> lookup(ViewSearchBuilder search) {
		return search.mergingDisplays(false).streamDisplays().map(DisplaySpec::provideInternalDisplay).toList();
	}

	private static List<ItemStack> outputs(List<Display> displays, String category) {
		return displays.stream()
			.filter(display -> display.getCategoryIdentifier().toString().equals(category))
			.flatMap(display -> display.getOutputEntries().stream())
			.flatMap(EntryIngredient::stream)
			.map(entry -> entry.<ItemStack>castValue())
			.toList();
	}

	private static void takeScreenshots(ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
		// The names of the varieties contain one of the two words.
		context.runOnClient(client -> REIRuntime.getInstance().getSearchTextField().setText("honey|mead"));
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(20);
		context.takeScreenshot("rei-entry-list");
		context.runOnClient(client -> REIRuntime.getInstance().getSearchTextField().setText(""));

		showRecipes(context, MeadStrength.BASE, "rei-base-mead-recipe");
		showRecipes(context, MeadStrength.LONG, "rei-upgrade-recipe");
	}

	private static void showRecipes(ClientGameTestContext context, MeadStrength strength, String screenshot) {
		context.runOnClient(client -> {
			EntryStack<ItemStack> mead = EntryStacks.of(NectarProducts.mead(NectarProfile.CORNFLOWER, strength));
			check(ViewSearchBuilder.builder().addRecipesFor(mead).open(), "REI did not open the recipes of the mead");
		});
		context.waitTicks(10);
		context.takeScreenshot(screenshot);
	}
}
