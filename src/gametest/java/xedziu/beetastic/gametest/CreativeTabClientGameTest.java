package xedziu.beetastic.gametest;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.component.BeetasticComponents;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;

public class CreativeTabClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode creative @a");
			context.waitFor(client -> client.player.hasInfiniteMaterials());
			fillHotbarForComparison(world);
			context.waitFor(client -> !client.player.getInventory().getItem(1).isEmpty());

			context.getInput().pressKey(options -> options.keyInventory);
			context.waitForScreen(CreativeModeInventoryScreen.class);
			context.runOnClient(client -> {
				FabricCreativeModeInventoryScreen screen = (FabricCreativeModeInventoryScreen) client.gui.screen();
				CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Beetastic.id(Beetastic.MOD_ID));
				screen.switchToPage(screen.getPage(tab));
				screen.setSelectedTab(tab);

				assertBeetasticTab(tab.getDisplayItems());
				assertNoVarieties(CreativeModeTabs.FOOD_AND_DRINKS, Items.HONEY_BOTTLE);
				assertNoVarieties(CreativeModeTabs.INGREDIENTS, Items.HONEYCOMB);
			});
			context.waitTicks(2);
			context.takeScreenshot("beetastic-creative-tab");

			verifyBottleTooltips(context);
		}
	}

	/** Only the poppy bottle says what it does, in both languages; the Polish line is also shown on screen. */
	private static void verifyBottleTooltips(ClientGameTestContext context) {
		String language = context.computeOnClient(client -> client.getLanguageManager().getSelected());
		context.runOnClient(client -> assertBottleTooltips(client, "Like a night's sleep: 3 days without phantoms"));
		HiveItemScene.setLanguage(context, "pl_pl");
		context.runOnClient(client -> assertBottleTooltips(client, "Jak przespana noc: 3 dni bez fantomów"));
		// The tab lists the bottles in the order of the profiles; the creative inventory is 195 by 136.
		HiveItemScene.hoverSlot(context, NectarProfile.POPPY.ordinal() - 1, 195, 136);
		context.takeScreenshot("poppy-tooltip-polish");
		HiveItemScene.setLanguage(context, language);
	}

	private static void assertBottleTooltips(Minecraft client, String poppyLine) {
		for (NectarProfile profile : NectarProfile.values()) {
			ItemStack bottle = NectarProducts.honeyBottle(profile);
			assertLine(client, bottle, poppyLine, profile == NectarProfile.POPPY);
			assertLine(client, NectarProducts.honeycomb(profile, 1), poppyLine, false);
			bottle.set(
				DataComponents.TOOLTIP_DISPLAY,
				TooltipDisplay.DEFAULT.withHidden(BeetasticComponents.NECTAR_PROFILE, true)
			);
			assertLine(client, bottle, poppyLine, false);
		}
	}

	private static void assertLine(Minecraft client, ItemStack stack, String line, boolean expected) {
		List<String> tooltip = HiveItemScene.tooltip(client, stack);
		if (tooltip.contains(line) != expected) {
			throw new AssertionError(HiveTestSupport.describe(stack) + ": unexpected tooltip " + tooltip);
		}
	}

	/** Vanilla products in the hotbar under the varietal ones, so the screenshot shows the colours together. */
	private static void fillHotbarForComparison(TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			Inventory inventory = server.getPlayerList().getPlayers().getFirst().getInventory();
			inventory.setItem(0, new ItemStack(Items.HONEY_BOTTLE));
			inventory.setItem(1, new ItemStack(Items.HONEYCOMB));
		});
	}

	private static void assertBeetasticTab(Collection<ItemStack> items) {
		List<NectarProfile> varieties = Arrays.stream(NectarProfile.values())
			.filter(profile -> !profile.isWildflower())
			.toList();
		List<ItemStack> expected = Stream.concat(
			varieties.stream().map(NectarProducts::honeyBottle),
			varieties.stream().map(profile -> NectarProducts.honeycomb(profile, 1))
		).toList();
		List<ItemStack> actual = List.copyOf(items);
		boolean matches = actual.size() == expected.size()
			&& IntStream.range(0, actual.size()).allMatch(index -> ItemStack.matches(actual.get(index), expected.get(index)));
		if (!matches) {
			throw new AssertionError("Unexpected Beetastic tab contents: " + items);
		}
	}

	private static void assertNoVarieties(ResourceKey<CreativeModeTab> key, Item vanillaItem) {
		Collection<ItemStack> items = BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(key).getDisplayItems();
		// Guards against passing only because the tab contents were never built.
		if (items.stream().noneMatch(stack -> stack.is(vanillaItem))) {
			throw new AssertionError(key + " does not contain " + vanillaItem);
		}
		if (items.stream().anyMatch(stack -> stack.has(BeetasticComponents.NECTAR_PROFILE))) {
			throw new AssertionError(key + " contains varietal stacks");
		}
	}
}
