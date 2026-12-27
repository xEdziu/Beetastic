package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.HIVE_POS;
import static xedziu.beetastic.gametest.HiveTestSupport.mockPlayerInLevel;
import static xedziu.beetastic.gametest.HiveTestSupport.placeHive;
import static xedziu.beetastic.gametest.HiveTestSupport.silkTouchAxe;
import static xedziu.beetastic.honey.NectarProfile.ALLIUM;
import static xedziu.beetastic.honey.NectarProfile.CORNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.DARK;
import static xedziu.beetastic.honey.NectarProfile.POPPY;
import static xedziu.beetastic.honey.NectarProfile.WILDFLOWER;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarBatch;
import xedziu.beetastic.honey.NectarProfile;

/** Every advancement is earned by playing, and not by what only comes close. */
public class AdvancementGameTest {
	private static final int FULL = NectarBatch.MAX_CONTRIBUTIONS;
	// Three days without sleep, after which phantoms come.
	private static final int TIRED = 72_000;
	// Stays below the three days even while drinking counts on.
	private static final int RESTED = TIRED - 1_000;

	@GameTest
	public void harvestedVarietalBottleEarnsVarietalHoney(GameTestHelper helper) {
		withPlayer(helper, new ItemStack(Items.GLASS_BOTTLE), player -> {
			placeHive(helper, FULL, WILDFLOWER, WILDFLOWER, WILDFLOWER, WILDFLOWER, WILDFLOWER);
			useOnHive(helper, player);
			assertEarned(helper, player, "varietal_honey", false);

			placeHive(helper, FULL, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
			useOnHive(helper, player);
			assertEarned(helper, player, "varietal_honey", true);
		});
	}

	@GameTest
	public void pickedUpVarietalHoneycombEarnsVarietalHoney(GameTestHelper helper) {
		withPlayer(helper, new ItemStack(Items.SHEARS), player -> {
			placeHive(helper, FULL, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER);
			useOnHive(helper, player);
			assertEarned(helper, player, "varietal_honey", false);

			pickUpDrops(helper, player);
			assertEarned(helper, player, "varietal_honey", true);
		});
	}

	@GameTest
	public void onlyEveryVarietyEarnsAllVarieties(GameTestHelper helper) {
		List<NectarProfile> varieties = Arrays.stream(NectarProfile.values())
			.filter(profile -> !profile.isWildflower() && !ProfileAssetsGameTest.NOT_IN_ALL_VARIETIES.contains(profile))
			.toList();
		withPlayer(helper, ItemStack.EMPTY, player -> {
			drink(helper, player, WILDFLOWER);
			varieties.subList(0, varieties.size() - 1).forEach(profile -> drink(helper, player, profile));
			assertEarned(helper, player, "all_varieties", false);

			int experience = player.totalExperience;
			drink(helper, player, varieties.getLast());
			assertEarned(helper, player, "all_varieties", true);
			helper.assertValueEqual(player.totalExperience - experience, 50, "experience reward");
		});
	}

	@GameTest
	public void onlyDarkHoneyBottleEarnsDarkHoney(GameTestHelper helper) {
		withPlayer(helper, new ItemStack(Items.GLASS_BOTTLE), player -> {
			placeHive(helper, FULL, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER, CORNFLOWER);
			useOnHive(helper, player);
			assertEarned(helper, player, "dark_honey", false);

			placeHive(helper, FULL, DARK, DARK, DARK, DARK, DARK);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
			useOnHive(helper, player);
			assertEarned(helper, player, "dark_honey", true);
		});
	}

	@GameTest
	public void pickedUpDarkHoneycombEarnsDarkHoney(GameTestHelper helper) {
		withPlayer(helper, new ItemStack(Items.SHEARS), player -> {
			placeHive(helper, FULL, DARK, DARK, DARK, DARK, DARK);
			useOnHive(helper, player);
			assertEarned(helper, player, "dark_honey", false);

			pickUpDrops(helper, player);
			assertEarned(helper, player, "dark_honey", true);
		});
	}

	@GameTest
	public void silkTouchedHiveWithNectarEarnsMovedHive(GameTestHelper helper) {
		withPlayer(helper, silkTouchAxe(helper), player -> {
			// A hive without nectar.
			placeHive(helper, 0);
			moveHive(helper, player);
			assertEarned(helper, player, "moved_hive", false);

			placeHive(helper, 1, CORNFLOWER);
			player.setItemInHand(InteractionHand.MAIN_HAND, silkTouchAxe(helper));
			moveHive(helper, player);
			assertEarned(helper, player, "moved_hive", true);
		});
	}

	@GameTest
	public void poppyHoneyAfterThreeSleeplessDaysEarnsCalmNight(GameTestHelper helper) {
		withPlayer(helper, ItemStack.EMPTY, player -> {
			player.awardStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST), RESTED);
			drink(helper, player, POPPY);
			assertEarned(helper, player, "calm_night", false);

			player.awardStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST), TIRED);
			drink(helper, player, CORNFLOWER);
			assertEarned(helper, player, "calm_night", false);
			drink(helper, player, POPPY);
			assertEarned(helper, player, "calm_night", true);
		});
	}

	@GameTest
	public void alliumHoneyWhileOnFireEarnsFireHoney(GameTestHelper helper) {
		withPlayer(helper, ItemStack.EMPTY, player -> {
			drink(helper, player, ALLIUM);
			assertEarned(helper, player, "fire_honey", false);

			player.igniteForSeconds(10);
			drink(helper, player, CORNFLOWER);
			assertEarned(helper, player, "fire_honey", false);
			helper.assertTrue(player.isOnFire(), "should still burn");
			drink(helper, player, ALLIUM);
			assertEarned(helper, player, "fire_honey", true);
		});
	}

	private static void withPlayer(GameTestHelper helper, ItemStack stack, Consumer<ServerPlayer> test) {
		ServerPlayer player = mockPlayerInLevel(helper, stack);
		try {
			test.accept(player);
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	// The inventory is checked for changes on the player's tick, which mock players do not get by themselves.
	private static void useOnHive(GameTestHelper helper, ServerPlayer player) {
		HiveTestSupport.click(helper, player, HIVE_POS, Direction.NORTH);
		player.containerMenu.broadcastChanges();
	}

	private static void moveHive(GameTestHelper helper, ServerPlayer player) {
		helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(HIVE_POS)), "hive should break");
		pickUpDrops(helper, player);
	}

	private static void pickUpDrops(GameTestHelper helper, ServerPlayer player) {
		List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM, HIVE_POS, 3.0);
		helper.assertTrue(!drops.isEmpty(), "something should drop");
		for (ItemEntity drop : drops) {
			drop.setNoPickUpDelay();
			drop.playerTouch(player);
			helper.assertTrue(drop.isRemoved(), "drop should be picked up");
		}
		player.containerMenu.broadcastChanges();
	}

	private static void drink(GameTestHelper helper, ServerPlayer player, NectarProfile profile) {
		player.setItemInHand(InteractionHand.MAIN_HAND, NectarProducts.honeyBottle(profile));
		HiveTestSupport.useHeldItemToTheEnd(helper, player, 40);
		helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "should have drunk " + profile);
	}

	private static void assertEarned(GameTestHelper helper, ServerPlayer player, String name, boolean earned) {
		AdvancementHolder advancement = helper.getLevel().getServer().getAdvancements()
			.get(Beetastic.id("husbandry/" + name));
		helper.assertTrue(advancement != null, "missing advancement " + name);
		helper.assertValueEqual(player.getAdvancements().getOrStartProgress(advancement).isDone(), earned, name + " earned");
	}
}
