package xedziu.beetastic.gametest;

import java.util.Collection;
import java.util.List;

import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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
		}
	}

	private static void assertBeetasticTab(Collection<ItemStack> items) {
		List<ItemStack> expected = List.of(
			NectarProducts.honeyBottle(NectarProfile.DANDELION),
			NectarProducts.honeyBottle(NectarProfile.CORNFLOWER),
			NectarProducts.honeycomb(NectarProfile.DANDELION, 1),
			NectarProducts.honeycomb(NectarProfile.CORNFLOWER, 1)
		);
		boolean matches = items.size() == expected.size()
			&& expected.stream().allMatch(stack -> items.stream().anyMatch(item -> ItemStack.matches(item, stack)));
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
