package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.HIVE_POS;
import static xedziu.beetastic.gametest.HiveTestSupport.assertStack;
import static xedziu.beetastic.gametest.HiveTestSupport.placeFlower;
import static xedziu.beetastic.gametest.HiveTestSupport.useOnHive;
import static xedziu.beetastic.honey.NectarProfile.ALLIUM;
import static xedziu.beetastic.honey.NectarProfile.CORNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.DAISY;
import static xedziu.beetastic.honey.NectarProfile.DANDELION;
import static xedziu.beetastic.honey.NectarProfile.ORCHID;
import static xedziu.beetastic.honey.NectarProfile.POPPY;
import static xedziu.beetastic.honey.NectarProfile.SUNFLOWER;
import static xedziu.beetastic.honey.NectarProfile.WILDFLOWER;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

import xedziu.beetastic.attachment.BeetasticAttachments;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarBatch;
import xedziu.beetastic.honey.NectarProfile;

/**
 * Unassisted vanilla bees in closed glass rooms: the tests only build the room and watch. Slow, so they run only with
 * -PnaturalTests.
 */
public class NaturalBeeGameTest {
	private static final Logger LOGGER = LoggerFactory.getLogger("beetastic-gametest");
	private static final String DAY = "beetastic-gametest:day";
	private static final String WITHER = "beetastic-gametest:wither";
	// One visit is pollination (over 400 ticks) and 2400 ticks inside the hive.
	private static final int ONE_DELIVERY_TICKS = 12_000;
	private static final int FULL_HIVE_TICKS = 40_000;
	private static final int WITHER_TICKS = 6_000;
	private static final BlockPos FLOWER_GROUND = new BlockPos(4, 1, 5);

	@GameTest(environment = DAY, maxTicks = ONE_DELIVERY_TICKS)
	public void dandelion(GameTestHelper helper) {
		assertOneDelivery(helper, Blocks.DANDELION.defaultBlockState(), DANDELION);
	}

	@GameTest(environment = DAY, maxTicks = ONE_DELIVERY_TICKS)
	public void cornflower(GameTestHelper helper) {
		assertOneDelivery(helper, Blocks.CORNFLOWER.defaultBlockState(), CORNFLOWER);
	}

	@GameTest(environment = DAY, maxTicks = ONE_DELIVERY_TICKS)
	public void poppy(GameTestHelper helper) {
		assertOneDelivery(helper, Blocks.POPPY.defaultBlockState(), POPPY);
	}

	@GameTest(environment = DAY, maxTicks = ONE_DELIVERY_TICKS)
	public void blueOrchid(GameTestHelper helper) {
		assertOneDelivery(helper, Blocks.BLUE_ORCHID.defaultBlockState(), ORCHID);
	}

	@GameTest(environment = DAY, maxTicks = ONE_DELIVERY_TICKS)
	public void allium(GameTestHelper helper) {
		assertOneDelivery(helper, Blocks.ALLIUM.defaultBlockState(), ALLIUM);
	}

	@GameTest(environment = DAY, maxTicks = ONE_DELIVERY_TICKS)
	public void oxeyeDaisy(GameTestHelper helper) {
		assertOneDelivery(helper, Blocks.OXEYE_DAISY.defaultBlockState(), DAISY);
	}

	@GameTest(environment = DAY, maxTicks = ONE_DELIVERY_TICKS)
	public void sunflower(GameTestHelper helper) {
		// Vanilla bees are attracted to the upper half only.
		BlockState upper = Blocks.SUNFLOWER.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER);
		assertOneDelivery(helper, upper, SUNFLOWER);
	}

	@GameTest(environment = DAY, maxTicks = ONE_DELIVERY_TICKS)
	public void tulip(GameTestHelper helper) {
		assertOneDelivery(helper, Blocks.RED_TULIP.defaultBlockState(), WILDFLOWER);
	}

	@GameTest(environment = DAY, maxTicks = FULL_HIVE_TICKS)
	public void oneFlowerFillsTheHive(GameTestHelper helper) {
		Room room = new Room(helper);
		room.plant(FLOWER_GROUND, Blocks.DANDELION.defaultBlockState(), DANDELION);
		room.addBees(3);

		room.run(() -> room.honeyLevel() == NectarBatch.MAX_CONTRIBUTIONS, () -> {
			// A rare double level increase leaves a gap that the next delivery pads with wildflower.
			List<NectarProfile> batch = room.batch();
			long padded = batch.stream().filter(profile -> profile == WILDFLOWER).count();
			helper.assertTrue(batch.stream().allMatch(profile -> profile == DANDELION || profile == WILDFLOWER)
				&& padded <= room.doubleIncreases, "unexpected contributions in " + batch);

			ItemStack held = useOnHive(helper, new ItemStack(Items.GLASS_BOTTLE)).getMainHandItem();
			assertStack(helper, held, NectarProducts.honeyBottle(DANDELION));
			LOGGER.info("full hive: tick {}, {} deliveries, {} double increases, batch {}",
				helper.getTick(), room.deliveries, room.doubleIncreases, batch);
		});
	}

	@GameTest(environment = DAY, maxTicks = FULL_HIVE_TICKS)
	public void mixedFlowersAreCountedAsVisited(GameTestHelper helper) {
		Room room = new Room(helper);
		room.plant(new BlockPos(1, 1, 5), Blocks.DANDELION.defaultBlockState(), DANDELION);
		room.plant(new BlockPos(5, 1, 5), Blocks.CORNFLOWER.defaultBlockState(), CORNFLOWER);
		room.addBees(3);

		// Room.observe compares every delivery with the flower the bee was at.
		room.run(() -> room.honeyLevel() == NectarBatch.MAX_CONTRIBUTIONS,
			() -> LOGGER.info("mixed: tick {}, {} deliveries, batch {}", helper.getTick(), room.deliveries, room.batch()));
	}

	@GameTest(environment = WITHER, maxTicks = WITHER_TICKS + 100)
	public void witherRose0(GameTestHelper helper) {
		watchWitherRose(helper, 0);
	}

	@GameTest(environment = WITHER, maxTicks = WITHER_TICKS + 100)
	public void witherRose1(GameTestHelper helper) {
		watchWitherRose(helper, 1);
	}

	@GameTest(environment = WITHER, maxTicks = WITHER_TICKS + 100)
	public void witherRose2(GameTestHelper helper) {
		watchWitherRose(helper, 2);
	}

	@GameTest(environment = WITHER, maxTicks = WITHER_TICKS + 100)
	public void witherRose3(GameTestHelper helper) {
		watchWitherRose(helper, 3);
	}

	@GameTest(environment = WITHER, maxTicks = WITHER_TICKS + 100)
	public void witherRose4(GameTestHelper helper) {
		watchWitherRose(helper, 4);
	}

	@GameTest(environment = WITHER, maxTicks = WITHER_TICKS + 100)
	public void witherRose5(GameTestHelper helper) {
		watchWitherRose(helper, 5);
	}

	@GameTest(environment = WITHER, maxTicks = WITHER_TICKS + 100)
	public void witherRose6(GameTestHelper helper) {
		watchWitherRose(helper, 6);
	}

	@GameTest(environment = WITHER, maxTicks = WITHER_TICKS + 100)
	public void witherRose7(GameTestHelper helper) {
		watchWitherRose(helper, 7);
	}

	@GameTest(environment = WITHER, maxTicks = WITHER_TICKS + 100)
	public void witherRose8(GameTestHelper helper) {
		watchWitherRose(helper, 8);
	}

	@GameTest(environment = WITHER, maxTicks = WITHER_TICKS + 100)
	public void witherRose9(GameTestHelper helper) {
		watchWitherRose(helper, 9);
	}

	private static void assertOneDelivery(GameTestHelper helper, BlockState flower, NectarProfile expected) {
		Room room = new Room(helper);
		BlockPos flowerPos = room.plant(FLOWER_GROUND, flower, expected);
		room.addBees(1);

		room.run(() -> room.honeyLevel() > 0, () -> {
			helper.assertTrue(room.honeyLevel() <= 2, "honey level " + room.honeyLevel());
			helper.assertValueEqual(room.batch(), List.of(expected), "nectar batch");
			LOGGER.info("delivery of {}: tick {}, honey level {}, saved flower {}",
				expected, helper.getTick(), room.honeyLevel(), helper.getBlockState(flowerPos));
		});
	}

	/** Watches a bee that has only a wither rose until it dies or the time is up, and reports what happened. */
	private static void watchWitherRose(GameTestHelper helper, int number) {
		Room room = new Room(helper);
		room.plant(FLOWER_GROUND, Blocks.WITHER_ROSE.defaultBlockState(), WILDFLOWER);
		Bee bee = room.addBees(1).getFirst();
		// First tick of damage, of nectar and of death; -1 for never.
		long[] first = {-1, -1, -1};
		Bee[] seen = {bee};

		helper.startSequence().thenWaitUntil(() -> {
			// A bee that goes into the hive is replaced by a new entity when it leaves.
			// The listing has living bees only, so the last one seen is kept to notice its death.
			helper.getEntities(EntityTypes.BEE).forEach(entity -> seen[0] = (Bee) entity);
			record(helper, first, 0, seen[0].getHealth() < seen[0].getMaxHealth());
			record(helper, first, 1, seen[0].hasNectar());
			record(helper, first, 2, seen[0].isDeadOrDying());
			helper.assertTrue(first[2] >= 0 || helper.getTick() >= WITHER_TICKS, "watching the bee");
		}).thenExecute(() -> {
			LOGGER.info("wither rose bee {}: first damage tick {}, nectar tick {}, death tick {}, honey level {}",
				number, first[0], first[1], first[2], room.honeyLevel());
			helper.assertTrue(first[0] >= 0, "the wither rose never hurt the bee");
		}).thenSucceed();
	}

	private static void record(GameTestHelper helper, long[] first, int index, boolean happened) {
		if (happened && first[index] < 0) {
			first[index] = helper.getTick();
		}
	}

	/** A closed glass room with a grass floor and one hive, and what is seen happening in it. */
	private static final class Room {
		private final GameTestHelper helper;
		private final Map<BlockPos, NectarProfile> flowers = new HashMap<>();
		// By bee name: whether it carried nectar a tick ago, and from which profile; a name survives the hive.
		private final Map<String, NectarProfile> carried = new HashMap<>();
		private final List<String> violations = new ArrayList<>();
		private List<NectarProfile> seenBatch = List.of();
		private int seenHoneyLevel;
		private int deliveries;
		private int doubleIncreases;

		private Room(GameTestHelper helper) {
			this.helper = helper;
			for (int x = 0; x <= 7; x++) {
				for (int z = 0; z <= 7; z++) {
					boolean wall = x == 0 || x == 7 || z == 0 || z == 7;
					helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
					for (int y = 2; y <= 4; y++) {
						helper.setBlock(x, y, z, wall ? Blocks.GLASS : Blocks.AIR);
					}
					helper.setBlock(x, 5, z, Blocks.GLASS);
				}
			}
			helper.setBlock(HIVE_POS, Blocks.BEEHIVE);
		}

		private BlockPos plant(BlockPos ground, BlockState flower, NectarProfile profile) {
			BlockPos pos = placeFlower(this.helper, ground, flower);
			this.flowers.put(pos, profile);
			return pos;
		}

		private List<Bee> addBees(int count) {
			List<Bee> bees = new ArrayList<>();
			for (int i = 0; i < count; i++) {
				Bee bee = this.helper.spawn(EntityTypes.BEE, HIVE_POS.east(i - 1).south().above());
				bee.setCustomName(Component.literal("bee" + i));
				bees.add(bee);
			}
			return bees;
		}

		private void run(BooleanSupplier done, Runnable assertions) {
			this.helper.startSequence().thenWaitUntil(() -> {
				this.observe();
				this.helper.assertTrue(
					!this.violations.isEmpty() || done.getAsBoolean(),
					"honey level " + this.honeyLevel() + ", batch " + this.batch() + ", bees " + this.describeBees()
				);
			}).thenExecute(() -> {
				this.helper.assertTrue(this.violations.isEmpty(), String.join("; ", this.violations));
				assertions.run();
			}).thenSucceed();
		}

		// Runs after the level has ticked, so a bee just out of the hive has not moved or chosen a flower yet.
		private void observe() {
			List<NectarProfile> delivered = new ArrayList<>();
			for (var entity : this.helper.getEntities(EntityTypes.BEE)) {
				Bee bee = (Bee) entity;
				String name = bee.getName().getString();
				if (bee.hasNectar() && !this.carried.containsKey(name)) {
					this.carried.put(name, this.visitedProfile(bee));
				} else if (!bee.hasNectar() && this.carried.containsKey(name)) {
					delivered.add(this.carried.remove(name));
				}
			}

			int honeyLevel = this.honeyLevel();
			List<NectarProfile> batch = this.batch();
			this.checkBatch(delivered, honeyLevel, batch);
			if (honeyLevel - this.seenHoneyLevel > 1) {
				this.doubleIncreases++;
			}
			this.seenHoneyLevel = honeyLevel;
			this.seenBatch = batch;
		}

		/**
		 * Checks that the batch changed only by what the returning bees visited. Bees leaving in the same tick raise the
		 * honey level once between them (vanilla reads the hive's state before the first one), and each of them after the
		 * first replaces the entry above that level, so at most two entries are added.
		 */
		private void checkBatch(List<NectarProfile> delivered, int honeyLevel, List<NectarProfile> batch) {
			if (delivered.isEmpty() || this.seenHoneyLevel >= NectarBatch.MAX_CONTRIBUTIONS) {
				if (!batch.equals(this.seenBatch)) {
					this.violations.add("the batch went from " + this.seenBatch + " to " + batch + " without a delivery");
				}
				return;
			}

			this.deliveries += delivered.size();
			if (delivered.size() > 1) {
				LOGGER.info("{} bees left the hive in tick {}: honey level {} -> {}, batch {} -> {}", delivered.size(),
					this.helper.getTick(), this.seenHoneyLevel, honeyLevel, this.seenBatch, batch);
			}

			List<NectarProfile> kept = this.seenBatch.subList(0, Math.min(this.seenHoneyLevel, this.seenBatch.size()));
			boolean prefixKept = batch.size() >= kept.size() && batch.subList(0, kept.size()).equals(kept);
			List<NectarProfile> added = new ArrayList<>(prefixKept ? batch.subList(kept.size(), batch.size()) : List.of());
			// Wildflower entries here are padding after a double increase, unless a bee brought wildflower.
			if (!delivered.contains(WILDFLOWER)) {
				added.removeIf(profile -> profile == WILDFLOWER);
			}
			int expected = Math.min(Math.min(delivered.size(), 2), NectarBatch.MAX_CONTRIBUTIONS - this.seenHoneyLevel);
			List<NectarProfile> unmatched = new ArrayList<>(delivered);
			if (!prefixKept || added.size() != expected || !added.stream().allMatch(unmatched::remove)) {
				this.violations.add("delivered " + delivered + " but the batch went from " + this.seenBatch + " to " + batch);
			}
		}

		/** The profile of the flower the bee is at when it gets its nectar, which should be the one it remembers. */
		private NectarProfile visitedProfile(Bee bee) {
			BlockPos nearest = this.flowers.keySet().stream()
				.min((a, b) -> Double.compare(this.distance(bee, a), this.distance(bee, b)))
				.orElseThrow();
			BlockPos saved = bee.getSavedFlowerPos();
			if (this.distance(bee, nearest) > 2.0 || !this.helper.absolutePos(nearest).equals(saved)) {
				this.violations.add(bee.getName().getString() + " got nectar " + this.distance(bee, nearest)
					+ " from the nearest flower, remembering " + saved);
			}
			return this.flowers.get(nearest);
		}

		private double distance(Bee bee, BlockPos flower) {
			return bee.position().distanceTo(Vec3.atBottomCenterOf(this.helper.absolutePos(flower)));
		}

		private int honeyLevel() {
			return this.helper.getBlockState(HIVE_POS).getValue(BeehiveBlock.HONEY_LEVEL);
		}

		private List<NectarProfile> batch() {
			return this.helper.getBlockEntity(HIVE_POS, BeehiveBlockEntity.class)
				.getAttachedOrElse(BeetasticAttachments.HIVE_NECTAR_BATCH, NectarBatch.EMPTY)
				.contributions().stream().map(NectarProfile::fromId).toList();
		}

		private String describeBees() {
			return this.helper.getEntities(EntityTypes.BEE).stream()
				.map(entity -> (Bee) entity)
				.map(bee -> bee.getName().getString() + " at " + this.helper.relativeVec(bee.position())
					+ (bee.hasNectar() ? " with nectar" : "") + ", flower " + bee.getSavedFlowerPos())
				.toList()
				+ ", in hive " + this.helper.getBlockEntity(HIVE_POS, BeehiveBlockEntity.class).getOccupantCount();
		}
	}
}
