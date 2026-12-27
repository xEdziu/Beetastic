package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.assertStack;
import static xedziu.beetastic.honey.NectarProfile.CORNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.DANDELION;
import static xedziu.beetastic.honey.NectarProfile.WILDFLOWER;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.GameType;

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

	@GameTest
	public void plainHoneyStaysVanilla(GameTestHelper helper) {
		ServerPlayer player = drink(helper, NectarProducts.honeyBottle(WILDFLOWER));

		assertFood(helper, player, VANILLA_SATURATION);
		helper.assertTrue(player.getActiveEffects().isEmpty(), "plain honey should give no effect");
		helper.succeed();
	}

	@GameTest
	public void dandelionHoneyIsMoreSaturating(GameTestHelper helper) {
		ServerPlayer player = drink(helper, NectarProducts.honeyBottle(DANDELION));

		assertFood(helper, player, 3.6F);
		helper.assertTrue(player.getActiveEffects().isEmpty(), "dandelion honey should give no effect");
		helper.succeed();
	}

	@GameTest
	public void cornflowerHoneyGivesSpeed(GameTestHelper helper) {
		ServerPlayer player = drink(helper, NectarProducts.honeyBottle(CORNFLOWER));

		assertFood(helper, player, VANILLA_SATURATION);
		helper.assertValueEqual(player.getActiveEffects().size(), 1, "effect count");
		MobEffectInstance speed = player.getEffect(MobEffects.SPEED);
		helper.assertTrue(speed != null, "cornflower honey should give speed");
		helper.assertValueEqual(speed.getAmplifier(), 0, "speed amplifier");
		helper.assertTrue(speed.getDuration() >= 199 && speed.getDuration() <= 200, "speed duration " + speed.getDuration());
		helper.succeed();
	}

	// Drink numbers must not live in the stacks, or bottles made before a balance change would stop stacking.
	@GameTest
	public void honeyBottlesCarryNoExtraComponents(GameTestHelper helper) {
		helper.assertTrue(
			NectarProducts.honeyBottle(WILDFLOWER).getComponentsPatch().isEmpty(),
			"plain honey should have no component changes"
		);
		for (NectarProfile profile : List.of(DANDELION, CORNFLOWER)) {
			helper.assertValueEqual(
				NectarProducts.honeyBottle(profile).getComponentsPatch().entrySet().stream()
					.map(entry -> entry.getKey())
					.collect(java.util.stream.Collectors.toSet()),
				Set.of(BeetasticComponents.NECTAR_PROFILE, DataComponents.ITEM_NAME, DataComponents.ITEM_MODEL),
				"changed components"
			);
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
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, bottle);
		player.getFoodData().setFoodLevel(FOOD_BEFORE);
		player.getFoodData().setSaturation(0.0F);
		player.addEffect(new MobEffectInstance(MobEffects.POISON, 600));

		player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
		int ticks = 0;
		while (player.isUsingItem() && ticks <= VANILLA_DRINK_TICKS) {
			player.doTick();
			ticks++;
		}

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
}
