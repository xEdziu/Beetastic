package xedziu.beetastic.gametest;

import java.util.List;
import java.util.stream.IntStream;

import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadStrength;

/** Brews mead with real clicks, then shows the meads, their tooltips and the tipsiness icon. */
public class MeadClientGameTest implements FabricClientGameTest {
	// The first slot of the main inventory in the brewing stand menu.
	static final int MENU_INVENTORY = 5;

	@Override
	public void runTest(ClientGameTestContext context) {
		String language = context.computeOnClient(client -> client.getLanguageManager().getSelected());
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			brew(context, world);
			showCreativeTab(context, world);
			showTipsiness(context, world);
		} finally {
			HiveItemScene.setLanguage(context, language);
		}
	}

	private static void brew(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode survival @a");
		BlockPos stand = world.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			BlockPos pos = player.blockPosition().relative(Direction.SOUTH, 2).above();
			player.level().setBlockAndUpdate(pos, Blocks.BREWING_STAND.defaultBlockState());

			Inventory inventory = player.getInventory();
			inventory.clearContent();
			List<ItemStack> stacks = List.of(
				new ItemStack(Items.BLAZE_POWDER),
				new ItemStack(Items.HONEY_BOTTLE),
				NectarProducts.honeyBottle(NectarProfile.DANDELION),
				NectarProducts.honeyBottle(NectarProfile.CORNFLOWER),
				new ItemStack(Items.WHEAT),
				new ItemStack(Items.GLOWSTONE_DUST)
			);
			for (int i = 0; i < stacks.size(); i++) {
				inventory.setItem(Inventory.getSelectionSize() + i, stacks.get(i));
			}
			return pos;
		});
		context.waitFor(client -> !client.player.getInventory().getItem(Inventory.getSelectionSize()).isEmpty()
			&& client.level.getBlockState(stand).is(Blocks.BREWING_STAND));
		context.waitTicks(10);
		context.getInput().lookAt(stand);
		context.waitTicks(2);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(BrewingStandScreen.class);

		// Fuel, the three honeys and the wheat.
		for (int i = 0; i < 5; i++) {
			shiftClick(context, MENU_INVENTORY + i);
		}
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(100);
		context.takeScreenshot("mead-stand-brewing");
		context.waitTicks(320);
		assertBottles(context,
			NectarProducts.mead(NectarProfile.WILDFLOWER, MeadStrength.BASE),
			NectarProducts.mead(NectarProfile.DANDELION, MeadStrength.BASE),
			NectarProducts.mead(NectarProfile.CORNFLOWER, MeadStrength.BASE));
		context.takeScreenshot("mead-stand-brewed");

		// Glowstone makes the two that have a strong version stronger.
		shiftClick(context, MENU_INVENTORY + 5);
		context.waitTicks(420);
		assertBottles(context,
			NectarProducts.mead(NectarProfile.WILDFLOWER, MeadStrength.BASE),
			NectarProducts.mead(NectarProfile.DANDELION, MeadStrength.STRONG),
			NectarProducts.mead(NectarProfile.CORNFLOWER, MeadStrength.STRONG));

		// Shift-clicked out into the inventory.
		for (int slot = 0; slot < 3; slot++) {
			shiftClick(context, slot);
		}
		assertBottles(context, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(null);
	}

	// The test input sends mouse buttons without modifiers, so the click with Shift is given to the screen itself.
	static void shiftClick(ClientGameTestContext context, int index) {
		context.runOnClient(client -> {
			AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) client.gui.screen();
			Slot slot = screen.getMenu().getSlot(index);
			// The panel is 176 by 166 and centred; a slot is 16 wide.
			MouseButtonEvent click = new MouseButtonEvent(
				(screen.width - 176) / 2 + slot.x + 8,
				(screen.height - 166) / 2 + slot.y + 8,
				new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOD_SHIFT));
			screen.mouseClicked(click, false);
			screen.mouseReleased(click);
		});
		context.waitTicks(5);
	}

	private static void assertBottles(ClientGameTestContext context, ItemStack... expected) {
		context.runOnClient(client -> {
			for (int slot = 0; slot < expected.length; slot++) {
				ItemStack actual = client.player.containerMenu.getSlot(slot).getItem();
				if (!ItemStack.matches(actual, expected[slot])) {
					throw new AssertionError("Bottle slot " + slot + ": expected " + HiveTestSupport.describe(expected[slot])
						+ ", got " + HiveTestSupport.describe(actual));
				}
			}
		});
	}

	/** All meads under the honey products, with vanilla bottles in the hotbar for comparison. */
	private static void showCreativeTab(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode creative @a");
		context.waitFor(client -> client.player.hasInfiniteMaterials());
		world.getServer().runOnServer(server -> {
			Inventory inventory = server.getPlayerList().getPlayers().getFirst().getInventory();
			inventory.clearContent();
			inventory.setItem(0, new ItemStack(Items.HONEY_BOTTLE));
			inventory.setItem(1, new ItemStack(Items.OMINOUS_BOTTLE));
			inventory.setItem(2, PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS));
			inventory.setItem(3, PotionContents.createItemStack(Items.POTION, Potions.LUCK));
		});
		context.waitFor(client -> !client.player.getInventory().getItem(3).isEmpty());
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(CreativeModeInventoryScreen.class);
		context.runOnClient(client -> {
			FabricCreativeModeInventoryScreen screen = (FabricCreativeModeInventoryScreen) client.gui.screen();
			CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Beetastic.id(Beetastic.MOD_ID));
			screen.switchToPage(screen.getPage(tab));
			screen.setSelectedTab(tab);
		});
		context.runOnClient(client -> client.gui.toastManager().clear());
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(5);
		context.takeScreenshot("mead-creative-tab");

		HiveItemScene.setLanguage(context, "pl_pl");
		context.runOnClient(client -> {
			assertTooltipHas(HiveItemScene.tooltip(client, NectarProducts.mead(NectarProfile.DANDELION, MeadStrength.BASE)),
				"Miód pitny mniszkowy", "Sycący: 6 głodu i dodatkowe nasycenie", "Rausz (01:00)");
			assertTooltipHas(HiveItemScene.tooltip(client, NectarProducts.mead(NectarProfile.DANDELION, MeadStrength.STRONG)),
				"Sycący: 6 głodu i duże dodatkowe nasycenie");
			assertTooltipHas(HiveItemScene.tooltip(client, NectarProducts.mead(NectarProfile.POPPY, MeadStrength.LONG)),
				"Miód pitny makowy", "Noktowizja (04:00)", "Jak przespana noc: 3 dni bez fantomów", "Rausz (01:00)");
		});
		hover(context, NectarProducts.mead(NectarProfile.CORNFLOWER, MeadStrength.STRONG), "mead-tooltip-cornflower-strong");
		hover(context, NectarProducts.mead(NectarProfile.POPPY, MeadStrength.LONG), "mead-tooltip-poppy-long");
		hover(context, NectarProducts.mead(NectarProfile.DANDELION, MeadStrength.STRONG), "mead-tooltip-dandelion-strong");
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(null);
	}

	/** Hovers the stack in the open Beetastic tab, which is not scrolled. */
	private static void hover(ClientGameTestContext context, ItemStack stack, String screenshot) {
		int slot = context.computeOnClient(client -> {
			List<ItemStack> items = List.copyOf(
				BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Beetastic.id(Beetastic.MOD_ID)).getDisplayItems());
			return IntStream.range(0, items.size())
				.filter(index -> ItemStack.matches(items.get(index), stack))
				.findFirst()
				.orElseThrow();
		});
		// The creative inventory is 195 by 136.
		HiveItemScene.hoverSlot(context, slot, 195, 136);
		context.takeScreenshot(screenshot);
	}

	private static void assertTooltipHas(List<String> tooltip, String... lines) {
		if (!tooltip.containsAll(List.of(lines))) {
			throw new AssertionError("Expected the lines " + List.of(lines) + " in " + tooltip);
		}
	}

	private static void showTipsiness(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode survival @a");
		world.getServer().runCommand("effect give @a beetastic:tipsy 60 1");
		context.waitFor(client -> !client.player.getActiveEffects().isEmpty());
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(5);
		context.takeScreenshot("mead-tipsiness");
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(null);
	}
}
