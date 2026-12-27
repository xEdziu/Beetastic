package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.HIVE_POS;
import static xedziu.beetastic.gametest.HiveTestSupport.assertBatch;
import static xedziu.beetastic.gametest.HiveTestSupport.assertStack;
import static xedziu.beetastic.gametest.HiveTestSupport.deliverNectar;
import static xedziu.beetastic.gametest.HiveTestSupport.placeHive;
import static xedziu.beetastic.gametest.HiveTestSupport.useOnHive;
import static xedziu.beetastic.honey.NectarProfile.ALLIUM;
import static xedziu.beetastic.honey.NectarProfile.CORNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.DAISY;
import static xedziu.beetastic.honey.NectarProfile.DANDELION;
import static xedziu.beetastic.honey.NectarProfile.DARK;
import static xedziu.beetastic.honey.NectarProfile.ORCHID;
import static xedziu.beetastic.honey.NectarProfile.POPPY;
import static xedziu.beetastic.honey.NectarProfile.SUNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.WILDFLOWER;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;

/** From the flower a bee visits to the products of the hive, for every variety. */
public class VarietyGameTest {
	private static final List<Source> SOURCES = List.of(
		source(Blocks.DANDELION, DANDELION),
		source(Blocks.CORNFLOWER, CORNFLOWER),
		source(Blocks.POPPY, POPPY),
		source(Blocks.BLUE_ORCHID, ORCHID),
		source(Blocks.ALLIUM, ALLIUM),
		source(Blocks.OXEYE_DAISY, DAISY),
		sunflower(DoubleBlockHalf.LOWER),
		sunflower(DoubleBlockHalf.UPPER),
		source(Blocks.POTTED_WITHER_ROSE, DARK),
		source(Blocks.WITHER_ROSE, DARK),
		source(Blocks.POTTED_POPPY, WILDFLOWER),
		source(Blocks.ORANGE_TULIP, WILDFLOWER),
		source(Blocks.TORCHFLOWER, WILDFLOWER)
	);

	@GameTest
	public void everyFlowerGivesItsHoney(GameTestHelper helper) {
		helper.assertValueEqual(
			SOURCES.stream().map(Source::profile).collect(Collectors.toSet()),
			Set.copyOf(Arrays.asList(NectarProfile.values())),
			"tested profiles"
		);

		for (Source source : SOURCES) {
			NectarProfile profile = source.profile;
			placeHive(helper, 0);
			// Vanilla raises the honey level after a delivery, so the test does that in the bee's place.
			for (int level = 0; level < BeehiveBlock.MAX_HONEY_LEVELS; level++) {
				helper.setBlock(HIVE_POS, Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, level));
				deliverNectar(helper, source.flower);
			}
			helper.setBlock(HIVE_POS, Blocks.BEEHIVE.defaultBlockState()
				.setValue(BeehiveBlock.HONEY_LEVEL, BeehiveBlock.MAX_HONEY_LEVELS));
			assertBatch(helper, helper.getBlockEntity(HIVE_POS, BeehiveBlockEntity.class),
				profile, profile, profile, profile, profile);
			ItemStack bottle = useOnHive(helper, new ItemStack(Items.GLASS_BOTTLE)).getMainHandItem();
			assertStack(helper, bottle, NectarProducts.honeyBottle(profile));

			placeHive(helper, BeehiveBlock.MAX_HONEY_LEVELS, profile, profile, profile, profile, profile);
			useOnHive(helper, new ItemStack(Items.SHEARS));
			List<ItemStack> dropped = helper.getEntities(EntityTypes.ITEM, HIVE_POS, 3.0).stream()
				.map(entity -> entity.getItem())
				.toList();
			helper.assertValueEqual(dropped.size(), 1, "dropped stack count for " + profile);
			assertStack(helper, dropped.getFirst(), NectarProducts.honeycomb(profile, 3));

			helper.getEntities(EntityTypes.ITEM, HIVE_POS, 3.0).forEach(Entity::discard);
			helper.getEntities(EntityTypes.BEE, HIVE_POS, 8.0).forEach(Entity::discard);
		}
		helper.succeed();
	}

	// Vanilla bees ignore potted flowers; the mod makes an exception for the wither rose only.
	@GameTest
	public void onlyPottedWitherRoseAttractsBees(GameTestHelper helper) {
		List<Block> attractive = BuiltInRegistries.BLOCK.stream()
			.filter(block -> block instanceof FlowerPotBlock && Bee.attractsBees(block.defaultBlockState()))
			.toList();
		helper.assertValueEqual(attractive, List.of(Blocks.POTTED_WITHER_ROSE), "potted flowers that attract bees");
		helper.succeed();
	}

	private static Source source(Block flower, NectarProfile profile) {
		return new Source(flower.defaultBlockState(), profile);
	}

	// A bee may remember either half of a tall flower.
	private static Source sunflower(DoubleBlockHalf half) {
		return new Source(Blocks.SUNFLOWER.defaultBlockState().setValue(DoublePlantBlock.HALF, half), SUNFLOWER);
	}

	private record Source(BlockState flower, NectarProfile profile) {
	}
}
