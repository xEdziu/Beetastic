package xedziu.beetastic.gametest;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.TooltipDisplay;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.almanac.AlmanacItem;
import xedziu.beetastic.block.BeetasticBlocks;
import xedziu.beetastic.component.BeetasticComponents;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadEffects;

public class CreativeTabClientGameTest implements FabricClientGameTest {
	// The status effects of the bottles, as long as drinking gives them.
	private static final Map<NectarProfile, MobEffectInstance> STATUSES = Map.of(
		NectarProfile.CORNFLOWER, new MobEffectInstance(MobEffects.SPEED, 200),
		NectarProfile.ORCHID, new MobEffectInstance(MobEffects.BREATH_OF_THE_NAUTILUS, 200),
		NectarProfile.ALLIUM, new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 120),
		NectarProfile.DAISY, new MobEffectInstance(MobEffects.REGENERATION, 100),
		NectarProfile.SUNFLOWER, new MobEffectInstance(MobEffects.HASTE, 400)
	);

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

	/** Varietal bottles say what they do, in both languages; the Polish tooltips are also shown on screen. */
	private static void verifyBottleTooltips(ClientGameTestContext context) {
		String language = context.computeOnClient(client -> client.getLanguageManager().getSelected());
		context.runOnClient(client -> assertBottleTooltips(client, Map.of(
			NectarProfile.DANDELION, "Extra Saturation",
			NectarProfile.POPPY, "Like a night's sleep: 3 days without phantoms",
			NectarProfile.DARK, "Removes Wither"
		)));
		HiveItemScene.setLanguage(context, "pl_pl");
		context.runOnClient(client -> assertBottleTooltips(client, Map.of(
			NectarProfile.DANDELION, "Dodatkowe nasycenie",
			NectarProfile.POPPY, "Jak przespana noc: 3 dni bez fantomów",
			NectarProfile.DARK, "Usuwa obumieranie"
		)));
		for (NectarProfile profile : NectarProfile.values()) {
			if (!profile.isWildflower()) {
				// The tab lists the bottles in the order of the profiles; the creative inventory is 195 by 136.
				HiveItemScene.hoverSlot(context, profile.ordinal() - 1, 195, 136);
				context.takeScreenshot("bottle-tooltip-polish-" + profile.id().getPath());
			}
		}
		HiveItemScene.setLanguage(context, language);
	}

	private static void assertBottleTooltips(Minecraft client, Map<NectarProfile, String> texts) {
		TextColor beneficial = Component.empty()
			.withStyle(MobEffectCategory.BENEFICIAL.getTooltipFormatting())
			.getStyle()
			.getColor();
		for (NectarProfile profile : NectarProfile.values()) {
			MobEffectInstance status = STATUSES.get(profile);
			String text = texts.get(profile);
			List<Line> expected = status != null ? potionLines(client, status)
				: text != null ? List.of(new Line(text, beneficial))
				: List.of();

			ItemStack bottle = NectarProducts.honeyBottle(profile);
			Beetastic.LOGGER.info("Tooltip of {}: {}", profile, HiveItemScene.tooltip(client, bottle));
			assertLines(client, bottle, expected);
			assertLines(client, NectarProducts.honeycomb(profile, 1), List.of());
			bottle.set(
				DataComponents.TOOLTIP_DISPLAY,
				TooltipDisplay.DEFAULT.withHidden(BeetasticComponents.NECTAR_PROFILE, true)
			);
			assertLines(client, bottle, List.of());
		}
	}

	/** What vanilla writes under the name of a potion with only this effect. */
	private static List<Line> potionLines(Minecraft client, MobEffectInstance effect) {
		ItemStack potion = new ItemStack(Items.POTION);
		potion.set(
			DataComponents.POTION_CONTENTS,
			new PotionContents(Optional.empty(), Optional.empty(), List.of(effect), Optional.empty())
		);
		return linesUnderName(client, potion);
	}

	private static List<Line> linesUnderName(Minecraft client, ItemStack stack) {
		return stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL)
			.stream()
			.skip(1)
			.map(line -> new Line(line.getString(), line.getStyle().getColor()))
			.toList();
	}

	private static void assertLines(Minecraft client, ItemStack stack, List<Line> expected) {
		List<Line> actual = linesUnderName(client, stack);
		if (!actual.equals(expected)) {
			throw new AssertionError(HiveTestSupport.describe(stack) + ": expected " + expected + ", got " + actual);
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
		List<ItemStack> expected = Stream.of(
			varieties.stream().map(NectarProducts::honeyBottle),
			varieties.stream().map(profile -> NectarProducts.honeycomb(profile, 1)),
			Stream.of(new ItemStack(BeetasticBlocks.HONEY_CAKE_ITEM)),
			Arrays.stream(NectarProfile.values()).flatMap(profile -> MeadEffects.strengths(profile).stream()
				.map(strength -> NectarProducts.mead(profile, strength))),
			Stream.of(new ItemStack(AlmanacItem.BEEKEEPERS_ALMANAC))
		).flatMap(stacks -> stacks).toList();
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

	private record Line(String text, TextColor color) {
	}
}
