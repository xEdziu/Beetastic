package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.assertStack;
import static xedziu.beetastic.honey.NectarProfile.CORNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.DANDELION;
import static xedziu.beetastic.honey.NectarProfile.ALLIUM;
import static xedziu.beetastic.honey.NectarProfile.DAISY;
import static xedziu.beetastic.honey.NectarProfile.DARK;
import static xedziu.beetastic.honey.NectarProfile.ORCHID;
import static xedziu.beetastic.honey.NectarProfile.POPPY;
import static xedziu.beetastic.honey.NectarProfile.SUNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.WILDFLOWER;

import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.Identifier;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Rarity;
import java.util.Set;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ConsumeEffect;

import xedziu.beetastic.component.BeetasticComponents;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarDrinkEffect;
import xedziu.beetastic.honey.NectarProfile;

public class HoneyDrinkGameTest {
	// Low enough that vanilla's 6 nutrition does not fill the bar and no saturation gets capped.
	private static final int FOOD_BEFORE = 10;
	private static final int FOOD_AFTER = FOOD_BEFORE + 6;
	private static final float VANILLA_SATURATION = 1.2F;
	private static final int VANILLA_DRINK_TICKS = 40;
	private static final float HEALTH_BEFORE = 10.0F;

	// What each honey does on top of vanilla's: the saturation of the bottle and the only effect, if any.
	private static final Map<NectarProfile, Drink> DRINKS = Map.ofEntries(
		Map.entry(WILDFLOWER, new Drink(VANILLA_SATURATION, null, 0)),
		Map.entry(DANDELION, new Drink(3.6F, null, 0)),
		Map.entry(CORNFLOWER, new Drink(VANILLA_SATURATION, MobEffects.SPEED, 200)),
		Map.entry(POPPY, new Drink(VANILLA_SATURATION, null, 0)),
		Map.entry(ORCHID, new Drink(VANILLA_SATURATION, MobEffects.BREATH_OF_THE_NAUTILUS, 200)),
		Map.entry(ALLIUM, new Drink(VANILLA_SATURATION, MobEffects.FIRE_RESISTANCE, 120)),
		Map.entry(DAISY, new Drink(VANILLA_SATURATION, MobEffects.REGENERATION, 100)),
		Map.entry(SUNFLOWER, new Drink(VANILLA_SATURATION, MobEffects.HASTE, 400)),
		Map.entry(DARK, new Drink(VANILLA_SATURATION, null, 0))
	);
	// Every other honey is common.
	private static final Map<NectarProfile, Rarity> RARITIES =
		Map.of(ORCHID, Rarity.UNCOMMON, ALLIUM, Rarity.UNCOMMON, SUNFLOWER, Rarity.UNCOMMON, DARK, Rarity.RARE);
	private static final Stat<Identifier> SINCE_REST = Stats.CUSTOM.get(Stats.TIME_SINCE_REST);
	// More than the three days after which phantoms come.
	private static final int TIRED = 100_000;

	@GameTest
	public void everyHoneyHasItsDrinkEffect(GameTestHelper helper) {
		ServerPlayer bystander = helper.makeMockServerPlayerInLevel();
		bystander.awardStat(SINCE_REST, TIRED);

		for (NectarProfile profile : NectarProfile.values()) {
			Drink expected = DRINKS.get(profile);
			helper.assertTrue(expected != null, "no expected drink for " + profile);
			ServerPlayer player = drink(helper, NectarProducts.honeyBottle(profile));

			assertFood(helper, player, expected.saturation);
			helper.assertValueEqual(player.getActiveEffects().size(), expected.effect == null ? 0 : 1, profile + " effect count");
			if (expected.effect != null) {
				MobEffectInstance effect = player.getEffect(expected.effect);
				helper.assertTrue(effect != null, profile + " should give " + expected.effect.getRegisteredName());
				helper.assertValueEqual(effect.getAmplifier(), 0, profile + " amplifier");
				helper.assertTrue(
					effect.getDuration() >= expected.ticks - 1 && effect.getDuration() <= expected.ticks,
					profile + " duration " + effect.getDuration()
				);
			}

			int sinceRest = player.getStats().getValue(SINCE_REST);
			// The tick that finishes the drink may already count again.
			helper.assertTrue(
				profile == POPPY ? sinceRest <= 1 : sinceRest >= TIRED,
				profile + " left time since rest at " + sinceRest
			);
			helper.assertValueEqual(player.getHealth(), HEALTH_BEFORE, profile + " health");
			helper.assertTrue(player.getRespawnConfig() == null, profile + " should not set the spawn point");
		}

		helper.assertValueEqual(bystander.getStats().getValue(SINCE_REST), TIRED, "time since rest of another player");
		helper.getLevel().getServer().getPlayerList().remove(bystander);
		helper.succeed();
	}

	@GameTest
	public void onlyDarkHoneyRemovesWither(GameTestHelper helper) {
		for (NectarProfile profile : NectarProfile.values()) {
			ServerPlayer player = HiveTestSupport.mockPlayerInLevel(helper, NectarProducts.honeyBottle(profile));
			player.addEffect(new MobEffectInstance(MobEffects.WITHER, 600));
			player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600));

			HiveTestSupport.useHeldItemToTheEnd(helper, player, VANILLA_DRINK_TICKS);

			helper.assertValueEqual(player.hasEffect(MobEffects.WITHER), profile != DARK, profile + " left wither");
			helper.assertTrue(player.hasEffect(MobEffects.WEAKNESS), profile + " should leave other effects");
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	// Drink numbers must not live in the stacks, or bottles made before a balance change would stop stacking. Only
	// honey that is not common carries its rarity.
	@GameTest
	public void honeyProductsCarryOnlyTheirVariety(GameTestHelper helper) {
		for (NectarProfile profile : NectarProfile.values()) {
			for (ItemStack stack : List.of(NectarProducts.honeyBottle(profile), NectarProducts.honeycomb(profile, 1))) {
				Set<DataComponentType<?>> expected = new HashSet<>();
				if (!profile.isWildflower()) {
					Collections.addAll(expected,
						BeetasticComponents.NECTAR_PROFILE, DataComponents.ITEM_NAME, DataComponents.ITEM_MODEL);
				}
				if (RARITIES.containsKey(profile)) {
					expected.add(DataComponents.RARITY);
				}
				helper.assertValueEqual(
					stack.getComponentsPatch().entrySet().stream().map(Map.Entry::getKey).collect(Collectors.toSet()),
					expected,
					"changed components of " + HiveTestSupport.describe(stack)
				);
				helper.assertValueEqual(stack.getRarity(), RARITIES.getOrDefault(profile, Rarity.COMMON), profile + " rarity");
			}
		}
		helper.succeed();
	}

	@GameTest
	public void honeyBottleKeepsVanillaConsumable(GameTestHelper helper) {
		Consumable vanilla = Consumables.HONEY_BOTTLE;
		List<ConsumeEffect> effects = new ArrayList<>(vanilla.onConsumeEffects());
		effects.add(NectarDrinkEffect.INSTANCE);

		helper.assertValueEqual(
			new ItemStack(Items.HONEY_BOTTLE).get(DataComponents.CONSUMABLE),
			new Consumable(vanilla.consumeSeconds(), vanilla.animation(), vanilla.sound(), vanilla.hasConsumeParticles(), effects),
			"consumable"
		);
		helper.succeed();
	}

	/** Has a poisoned, partly hungry survival player drink the bottle through to the end. */
	private static ServerPlayer drink(GameTestHelper helper, ItemStack bottle) {
		// Drinking sends packets, so this needs a mock player with a connection, unlike HiveTestSupport.mockPlayer.
		ServerPlayer player = HiveTestSupport.mockPlayerInLevel(helper, bottle);
		player.getFoodData().setFoodLevel(FOOD_BEFORE);
		player.getFoodData().setSaturation(0.0F);
		player.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
		player.setHealth(HEALTH_BEFORE);
		player.awardStat(SINCE_REST, TIRED);

		int ticks = HiveTestSupport.useHeldItemToTheEnd(helper, player, VANILLA_DRINK_TICKS);

		helper.assertValueEqual(ticks, VANILLA_DRINK_TICKS, "drinking ticks");
		helper.assertTrue(!player.hasEffect(MobEffects.POISON), "honey should remove poison");
		assertStack(helper, player.getMainHandItem(), new ItemStack(Items.GLASS_BOTTLE));
		helper.getLevel().getServer().getPlayerList().remove(player);
		return player;
	}

	private static void assertFood(GameTestHelper helper, ServerPlayer player, float saturation) {
		helper.assertValueEqual(player.getFoodData().getFoodLevel(), FOOD_AFTER, "food level");
		helper.assertTrue(
			Math.abs(player.getFoodData().getSaturationLevel() - saturation) < 0.001F,
			"expected saturation " + saturation + ", got " + player.getFoodData().getSaturationLevel()
		);
	}

	private record Drink(float saturation, Holder<MobEffect> effect, int ticks) {
	}
}
