package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.assertStack;
import static xedziu.beetastic.gametest.HiveTestSupport.describe;
import static xedziu.beetastic.honey.NectarProfile.ALLIUM;
import static xedziu.beetastic.honey.NectarProfile.CORNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.DAISY;
import static xedziu.beetastic.honey.NectarProfile.DANDELION;
import static xedziu.beetastic.honey.NectarProfile.DARK;
import static xedziu.beetastic.honey.NectarProfile.ORCHID;
import static xedziu.beetastic.honey.NectarProfile.POPPY;
import static xedziu.beetastic.honey.NectarProfile.SUNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.WILDFLOWER;
import static xedziu.beetastic.mead.MeadStrength.BASE;
import static xedziu.beetastic.mead.MeadStrength.LONG;
import static xedziu.beetastic.mead.MeadStrength.STRONG;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.component.BeetasticComponents;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadContent;
import xedziu.beetastic.mead.MeadDrink;
import xedziu.beetastic.mead.MeadEffects;
import xedziu.beetastic.mead.MeadStrength;

public class MeadGameTest {
	// A brew takes 400 ticks; a few more for the hoppers and the order of ticking.
	private static final int AFTER_BREWING = 410;
	private static final int FOOD_BEFORE = 10;
	private static final int TIRED = 100_000;
	private static final Stat<Identifier> SINCE_REST = Stats.CUSTOM.get(Stats.TIME_SINCE_REST);

	// The approved table: what each mead does besides tipsiness. A missing strength does not exist.
	private static final Map<NectarProfile, Map<MeadStrength, Expected>> TABLE = Map.ofEntries(
		Map.entry(WILDFLOWER, Map.of(BASE, status(MobEffects.LUCK, 1800, 0))),
		Map.entry(DANDELION, Map.of(BASE, food(7.2F), STRONG, food(12.0F))),
		Map.entry(CORNFLOWER, Map.of(
			BASE, status(MobEffects.SPEED, 1800, 0),
			LONG, status(MobEffects.SPEED, 4800, 0),
			STRONG, status(MobEffects.SPEED, 900, 1))),
		Map.entry(POPPY, Map.of(
			BASE, status(MobEffects.NIGHT_VISION, 1800, 0), LONG, status(MobEffects.NIGHT_VISION, 4800, 0))),
		Map.entry(ORCHID, Map.of(
			BASE, status(MobEffects.BREATH_OF_THE_NAUTILUS, 1800, 0),
			LONG, status(MobEffects.BREATH_OF_THE_NAUTILUS, 4800, 0))),
		Map.entry(ALLIUM, Map.of(
			BASE, status(MobEffects.FIRE_RESISTANCE, 1800, 0), LONG, status(MobEffects.FIRE_RESISTANCE, 4800, 0))),
		Map.entry(DAISY, Map.of(
			BASE, status(MobEffects.REGENERATION, 450, 0),
			LONG, status(MobEffects.REGENERATION, 900, 0),
			STRONG, status(MobEffects.REGENERATION, 225, 1))),
		Map.entry(SUNFLOWER, Map.of(BASE, status(MobEffects.HASTE, 1800, 0), LONG, status(MobEffects.HASTE, 4800, 0))),
		Map.entry(DARK, Map.of(BASE, status(MobEffects.RESISTANCE, 900, 0), LONG, status(MobEffects.RESISTANCE, 1800, 0)))
	);

	@GameTest
	public void meadIsTaggedAsMagicDrinkInABottle(GameTestHelper helper) {
		ItemStack mead = NectarProducts.mead(NectarProfile.WILDFLOWER, MeadStrength.BASE);
		helper.assertTrue(mead.is(ConventionalItemTags.MAGIC_DRINKS), "not a magic drink");
		helper.assertTrue(mead.is(ConventionalItemTags.DRINK_CONTAINING_BOTTLE), "not a drink in a bottle");
		helper.succeed();
	}

	@GameTest(maxTicks = 500)
	public void brewingStandMakesAndImprovesMead(GameTestHelper helper) {
		List<Brew> brews = new ArrayList<>();
		for (NectarProfile profile : NectarProfile.values()) {
			Map<MeadStrength, Expected> strengths = TABLE.get(profile);
			helper.assertTrue(strengths != null, "no expected mead for " + profile);
			ItemStack honey = NectarProducts.honeyBottle(profile);
			ItemStack base = NectarProducts.mead(profile, BASE);
			// One wheat serves three bottles.
			brews.add(new Brew(Items.WHEAT, List.of(honey, honey, honey), List.of(base, base, base)));
			brews.add(improving(Items.REDSTONE, profile, LONG, strengths));
			brews.add(improving(Items.GLOWSTONE_DUST, profile, STRONG, strengths));
		}

		ItemStack honey = NectarProducts.honeyBottle(CORNFLOWER);
		ItemStack base = NectarProducts.mead(CORNFLOWER, BASE);
		ItemStack longer = NectarProducts.mead(CORNFLOWER, LONG);
		ItemStack stronger = NectarProducts.mead(CORNFLOWER, STRONG);
		// Never both, and nothing for ingredients that are not for this bottle.
		brews.add(unchanged(Items.REDSTONE, honey, longer, stronger));
		brews.add(unchanged(Items.GLOWSTONE_DUST, honey, longer, stronger));
		brews.add(unchanged(Items.WHEAT, base, longer, stronger));
		for (var ingredient : List.of(Items.GUNPOWDER, Items.DRAGON_BREATH, Items.NETHER_WART, Items.SUGAR)) {
			brews.add(unchanged(ingredient, honey, base, longer));
		}
		// A stack put in by force is left alone, next to a single bottle that brews.
		brews.add(new Brew(
			Items.WHEAT,
			List.of(honey.copyWithCount(16), honey, ItemStack.EMPTY),
			List.of(honey.copyWithCount(16), base, ItemStack.EMPTY)));
		brews.add(unchanged(Items.REDSTONE, base.copyWithCount(16)));

		// Vanilla brewing, also next to honey.
		ItemStack water = potion(Items.POTION, Potions.WATER);
		brews.add(new Brew(
			Items.NETHER_WART,
			List.of(water, honey, water),
			List.of(potion(Items.POTION, Potions.AWKWARD), honey, potion(Items.POTION, Potions.AWKWARD))));
		brews.add(new Brew(
			Items.GUNPOWDER,
			List.of(water, base, honey),
			List.of(potion(Items.SPLASH_POTION, Potions.WATER), base, honey)));
		brews.add(new Brew(
			Items.WHEAT,
			List.of(water, honey, new ItemStack(Items.GLASS_BOTTLE)),
			List.of(water, base, new ItemStack(Items.GLASS_BOTTLE))));
		brews.add(unchanged(Items.WHEAT, water, new ItemStack(Items.GLASS_BOTTLE)));

		List<BrewingStandBlockEntity> stands = new ArrayList<>();
		for (int i = 0; i < brews.size(); i++) {
			BlockPos pos = new BlockPos(i % 8, 1, i / 8);
			helper.setBlock(pos, Blocks.BREWING_STAND);
			BrewingStandBlockEntity stand = helper.getBlockEntity(pos, BrewingStandBlockEntity.class);
			List<ItemStack> bottles = brews.get(i).bottles;
			for (int slot = 0; slot < bottles.size(); slot++) {
				stand.setItem(slot, bottles.get(slot).copy());
			}
			// Two ingredients show that one brew takes one.
			stand.setItem(3, new ItemStack(brews.get(i).ingredient, 2));
			stand.setItem(4, new ItemStack(Items.BLAZE_POWDER));
			stands.add(stand);
		}

		helper.runAfterDelay(AFTER_BREWING, () -> {
			for (int i = 0; i < brews.size(); i++) {
				Brew brew = brews.get(i);
				BrewingStandBlockEntity stand = stands.get(i);
				for (int slot = 0; slot < brew.expected.size(); slot++) {
					ItemStack actual = stand.getItem(slot);
					helper.assertTrue(
						ItemStack.matches(actual, brew.expected.get(slot)),
						brew + " slot " + slot + " holds " + describe(actual));
				}
				boolean brewed = !brew.bottles.equals(brew.expected);
				helper.assertValueEqual(stand.getItem(3).getCount(), brewed ? 1 : 2, "ingredient left after " + brew);
			}
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 700)
	public void hoppersFeedAndEmptyTheStand(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, Blocks.BREWING_STAND);
		helper.setBlock(pos.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		helper.setBlock(pos.west(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		HopperBlockEntity top = helper.getBlockEntity(pos.above(), HopperBlockEntity.class);
		HopperBlockEntity side = helper.getBlockEntity(pos.west(), HopperBlockEntity.class);
		BrewingStandBlockEntity stand = helper.getBlockEntity(pos, BrewingStandBlockEntity.class);
		// The bottles first: the stand must not start before all three are in.
		side.setItem(0, NectarProducts.honeyBottle(POPPY).copyWithCount(5));
		side.setItem(1, new ItemStack(Items.BLAZE_POWDER));

		helper.runAfterDelay(60, () -> top.setItem(0, new ItemStack(Items.WHEAT)));
		helper.runAfterDelay(100, () -> {
			for (int slot = 0; slot < 3; slot++) {
				assertStack(helper, stand.getItem(slot), NectarProducts.honeyBottle(POPPY));
			}
			assertStack(helper, side.getItem(0), NectarProducts.honeyBottle(POPPY).copyWithCount(2));
			helper.assertTrue(top.isEmpty(), "wheat should have gone in");
		});
		// The hopper below comes after the brew, as it would take the honey at once, like it takes water bottles.
		helper.runAfterDelay(100 + AFTER_BREWING, () -> helper.setBlock(pos.below(), Blocks.HOPPER));
		helper.runAfterDelay(160 + AFTER_BREWING, () -> {
			HopperBlockEntity bottom = helper.getBlockEntity(pos.below(), HopperBlockEntity.class);
			int meads = 0;
			for (int slot = 0; slot < bottom.getContainerSize(); slot++) {
				ItemStack stack = bottom.getItem(slot);
				if (stack.is(MeadContent.MEAD)) {
					meads += stack.getCount();
				}
			}
			helper.assertValueEqual(meads, 3, "meads taken from below");
			helper.succeed();
		});
	}

	@GameTest
	public void bottleSlotsTakeOneHoneyOrMead(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, Blocks.BREWING_STAND);
		BrewingStandBlockEntity stand = helper.getBlockEntity(pos, BrewingStandBlockEntity.class);
		for (ItemStack stack : List.of(NectarProducts.honeyBottle(WILDFLOWER), NectarProducts.mead(DAISY, BASE))) {
			helper.assertTrue(stand.canPlaceItem(0, stack), "empty slot should take " + describe(stack));
			stand.setItem(0, stack.copy());
			helper.assertTrue(!stand.canPlaceItem(0, stack), "full slot should not take " + describe(stack));
			helper.assertTrue(!stand.canPlaceItem(3, stack), "not an ingredient: " + describe(stack));
			stand.setItem(0, ItemStack.EMPTY);
		}
		helper.assertTrue(stand.canPlaceItem(3, new ItemStack(Items.WHEAT)), "wheat is an ingredient");
		helper.assertTrue(!stand.canPlaceItem(3, new ItemStack(Items.DIRT)), "dirt is not");

		ServerPlayer player = HiveTestSupport.mockPlayerInLevel(helper, ItemStack.EMPTY);
		BrewingStandMenu menu = new BrewingStandMenu(1, player.getInventory());
		// The first slot of the main inventory in this menu.
		int from = 5;
		menu.getSlot(from).set(NectarProducts.honeyBottle(CORNFLOWER).copyWithCount(5));
		for (int click = 0; click < 4; click++) {
			menu.quickMoveStack(player, from);
		}
		for (int slot = 0; slot < 3; slot++) {
			assertStack(helper, menu.getSlot(slot).getItem(), NectarProducts.honeyBottle(CORNFLOWER));
		}
		int left = 0;
		for (int slot = 5; slot < menu.slots.size(); slot++) {
			left += menu.getSlot(slot).getItem().getCount();
		}
		helper.assertValueEqual(left, 2, "bottles left in the inventory");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest
	public void everyMeadHasItsEffectAndTooltip(GameTestHelper helper) {
		for (NectarProfile profile : NectarProfile.values()) {
			helper.assertValueEqual(
				Set.copyOf(MeadEffects.strengths(profile)), TABLE.get(profile).keySet(), profile + " strengths");
			TABLE.get(profile).forEach((strength, expected) -> checkMead(helper, profile, strength, expected));
		}
		helper.succeed();
	}

	private static void checkMead(GameTestHelper helper, NectarProfile profile, MeadStrength strength, Expected expected) {
		String name = profile + " " + strength;
		ServerPlayer player = HiveTestSupport.mockPlayerInLevel(helper, NectarProducts.mead(profile, strength));
		player.getFoodData().setFoodLevel(FOOD_BEFORE);
		player.getFoodData().setSaturation(0.0F);
		player.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
		player.addEffect(new MobEffectInstance(MobEffects.WITHER, 600));
		player.awardStat(SINCE_REST, TIRED);
		player.getMainHandItem().finishUsingItem(helper.getLevel(), player);

		List<MobEffectInstance> effects = new ArrayList<>();
		if (expected.effect != null) {
			assertEffect(helper, player, expected.effect, expected.ticks, expected.amplifier, name);
			effects.add(player.getEffect(expected.effect));
		}
		assertEffect(helper, player, MeadContent.TIPSY, 1200, 0, name);
		helper.assertTrue(player.hasEffect(MobEffects.POISON), name + " should not cure poison");
		// Also not dark mead, unlike dark honey.
		helper.assertTrue(player.hasEffect(MobEffects.WITHER), name + " should not cure wither");
		helper.assertValueEqual(player.getActiveEffects().size(), effects.size() + 3, name + " effect count");
		helper.assertValueEqual(
			player.getFoodData().getFoodLevel(), expected.saturation > 0 ? FOOD_BEFORE + 6 : FOOD_BEFORE, name + " food");
		helper.assertTrue(
			Math.abs(player.getFoodData().getSaturationLevel() - expected.saturation) < 0.001F,
			name + " saturation " + player.getFoodData().getSaturationLevel());
		helper.assertValueEqual(player.getStats().getValue(SINCE_REST), profile == POPPY ? 0 : TIRED, name + " since rest");

		// The tooltip says what drinking did.
		List<Component> lines = new ArrayList<>();
		MeadDrink.addTooltip(NectarProducts.mead(profile, strength), lines::add, SharedConstants.TICKS_PER_SECOND);
		List<Component> said = new ArrayList<>();
		if (profile == DANDELION || profile == POPPY) {
			if (!effects.isEmpty()) {
				addPotionLines(effects, said);
			}
			if (profile == POPPY) {
				profile.addDrinkTooltip(said::add, SharedConstants.TICKS_PER_SECOND);
			} else {
				said.add(Component.translatable("tooltip.beetastic.dandelion_mead" + (strength == STRONG ? "_strong" : ""))
					.withStyle(ChatFormatting.BLUE));
			}
			effects.clear();
		}
		effects.add(player.getEffect(MeadContent.TIPSY));
		addPotionLines(effects, said);
		helper.assertValueEqual(lines, said, name + " tooltip");

		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	@GameTest
	public void moreMeadMakesTipsierUntilItWearsOff(GameTestHelper helper) {
		ServerPlayer player = HiveTestSupport.mockPlayerInLevel(helper, ItemStack.EMPTY);

		finishDrinking(helper, player, NectarProducts.mead(CORNFLOWER, BASE));
		assertEffect(helper, player, MobEffects.SPEED, 1800, 0, "first mead");
		assertEffect(helper, player, MeadContent.TIPSY, 1200, 0, "first mead");
		helper.assertTrue(!player.hasEffect(MobEffects.NAUSEA), "no nausea after one mead");

		finishDrinking(helper, player, NectarProducts.mead(ALLIUM, BASE));
		assertEffect(helper, player, MobEffects.FIRE_RESISTANCE, 1800, 0, "second mead");
		assertEffect(helper, player, MeadContent.TIPSY, 1200, 1, "second mead");
		assertEffect(helper, player, MobEffects.NAUSEA, 200, 0, "second mead");

		tick(player, 100);
		for (NectarProfile profile : List.of(DAISY, DANDELION, POPPY)) {
			player.getFoodData().setFoodLevel(FOOD_BEFORE);
			player.awardStat(SINCE_REST, TIRED);
			ItemStack bottle = finishDrinking(helper, player, NectarProducts.mead(profile, BASE));
			helper.assertTrue(bottle.is(Items.GLASS_BOTTLE), "the bottle is still used up");
			assertEffect(helper, player, MeadContent.TIPSY, 1200, 1, "one too many");
			assertEffect(helper, player, MobEffects.NAUSEA, 300, 0, "one too many");
			helper.assertTrue(!player.hasEffect(MobEffects.REGENERATION), "no regeneration");
			helper.assertTrue(!player.hasEffect(MobEffects.NIGHT_VISION), "no night vision");
			helper.assertValueEqual(player.getFoodData().getFoodLevel(), FOOD_BEFORE, "no food");
			helper.assertTrue(player.getStats().getValue(SINCE_REST) >= TIRED, "no rest");
		}

		tick(player, 1199);
		helper.assertTrue(player.hasEffect(MeadContent.TIPSY), "still tipsy in the last tick");
		tick(player, 1);
		helper.assertTrue(!player.hasEffect(MeadContent.TIPSY), "tipsiness should wear off");
		finishDrinking(helper, player, NectarProducts.mead(WILDFLOWER, BASE));
		assertEffect(helper, player, MeadContent.TIPSY, 1200, 0, "sober again");

		// Honey leaves tipsiness, milk takes it.
		finishDrinking(helper, player, NectarProducts.honeyBottle(WILDFLOWER));
		helper.assertTrue(player.hasEffect(MeadContent.TIPSY), "honey should not sober up");
		finishDrinking(helper, player, new ItemStack(Items.MILK_BUCKET));
		helper.assertTrue(player.getActiveEffects().isEmpty(), "milk should remove everything");

		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest
	public void meadIsDrunkFromAStackLikeAPotion(GameTestHelper helper) {
		ServerPlayer player = HiveTestSupport.mockPlayerInLevel(
			helper, NectarProducts.mead(ORCHID, BASE).copyWithCount(3));
		// A full stomach does not stop it.
		player.getFoodData().setFoodLevel(20);
		helper.assertValueEqual(HiveTestSupport.useHeldItemToTheEnd(helper, player, 32), 32, "drinking ticks");
		assertStack(helper, player.getMainHandItem(), NectarProducts.mead(ORCHID, BASE).copyWithCount(2));
		helper.assertValueEqual(player.getInventory().countItem(Items.GLASS_BOTTLE), 1, "returned bottles");
		helper.assertValueEqual(player.getMainHandItem().getMaxStackSize(), 16, "stack size");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest
	public void meadStacksCarryNoNumbers(GameTestHelper helper) {
		Set<NectarProfile> uncommon = Set.of(ORCHID, ALLIUM, SUNFLOWER);
		for (NectarProfile profile : NectarProfile.values()) {
			for (MeadStrength strength : TABLE.get(profile).keySet()) {
				ItemStack stack = NectarProducts.mead(profile, strength);
				Set<DataComponentType<?>> expected = new HashSet<>();
				if (!profile.isWildflower()) {
					Collections.addAll(expected, BeetasticComponents.NECTAR_PROFILE, DataComponents.ITEM_NAME);
				}
				if (strength != BASE) {
					expected.add(BeetasticComponents.MEAD_STRENGTH);
				}
				if (uncommon.contains(profile) || profile == DARK) {
					expected.add(DataComponents.RARITY);
				}
				Rarity rarity = profile == DARK ? Rarity.RARE : uncommon.contains(profile) ? Rarity.UNCOMMON : Rarity.COMMON;
				helper.assertValueEqual(
					stack.getComponentsPatch().entrySet().stream().map(Map.Entry::getKey).collect(Collectors.toSet()),
					expected,
					"changed components of " + describe(stack));
				helper.assertValueEqual(stack.getRarity(), rarity, profile + " rarity");
			}
		}
		helper.succeed();
	}

	@GameTest
	public void onlyMeadEarnsTheMeadAdvancement(GameTestHelper helper) {
		ServerPlayer player = HiveTestSupport.mockPlayerInLevel(helper, NectarProducts.honeyBottle(CORNFLOWER));
		AdvancementHolder advancement =
			helper.getLevel().getServer().getAdvancements().get(Beetastic.id("husbandry/mead"));
		helper.assertTrue(advancement != null, "missing advancement");
		player.containerMenu.broadcastChanges();
		helper.assertTrue(!player.getAdvancements().getOrStartProgress(advancement).isDone(), "honey is not mead");

		player.getInventory().add(NectarProducts.mead(WILDFLOWER, BASE));
		player.containerMenu.broadcastChanges();
		helper.assertTrue(player.getAdvancements().getOrStartProgress(advancement).isDone(), "mead should earn it");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	private static ItemStack finishDrinking(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return stack.finishUsingItem(helper.getLevel(), player);
	}

	private static void tick(ServerPlayer player, int ticks) {
		for (int i = 0; i < ticks; i++) {
			player.doTick();
		}
	}

	private static void assertEffect(
		GameTestHelper helper, ServerPlayer player, Holder<MobEffect> effect, int ticks, int amplifier, String name
	) {
		MobEffectInstance instance = player.getEffect(effect);
		helper.assertTrue(instance != null, name + " should give " + effect.getRegisteredName());
		helper.assertValueEqual(instance.getDuration(), ticks, name + " duration of " + effect.getRegisteredName());
		helper.assertValueEqual(instance.getAmplifier(), amplifier, name + " level of " + effect.getRegisteredName());
	}

	private static void addPotionLines(List<MobEffectInstance> effects, List<Component> lines) {
		PotionContents.addPotionTooltip(effects, lines::add, 1.0F, SharedConstants.TICKS_PER_SECOND);
	}

	private static ItemStack potion(Item item, Holder<Potion> potion) {
		return PotionContents.createItemStack(item, potion);
	}

	private static Brew unchanged(Item ingredient, ItemStack... bottles) {
		return new Brew(ingredient, List.of(bottles), List.of(bottles));
	}

	/** A base mead becomes the other strength only where the table has it. */
	private static Brew improving(
		Item ingredient,
		NectarProfile profile,
		MeadStrength strength,
		Map<MeadStrength, Expected> strengths
	) {
		ItemStack base = NectarProducts.mead(profile, BASE);
		ItemStack result = strengths.containsKey(strength) ? NectarProducts.mead(profile, strength) : base;
		return new Brew(ingredient, List.of(base), List.of(result));
	}

	private static Expected status(Holder<MobEffect> effect, int ticks, int amplifier) {
		return new Expected(effect, ticks, amplifier, 0.0F);
	}

	private static Expected food(float saturation) {
		return new Expected(null, 0, 0, saturation);
	}

	/** The good effect of a mead: a status effect, or food for the saturation given. */
	private record Expected(Holder<MobEffect> effect, int ticks, int amplifier, float saturation) {
	}

	/** One stand; unchanged bottles are listed as the same stacks. */
	private record Brew(Item ingredient, List<ItemStack> bottles, List<ItemStack> expected) {
	}
}
