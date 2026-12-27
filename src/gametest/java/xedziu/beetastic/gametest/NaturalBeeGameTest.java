package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.HIVE_POS;
import static xedziu.beetastic.gametest.HiveTestSupport.assertStack;
import static xedziu.beetastic.gametest.HiveTestSupport.placeFlower;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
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
import net.minecraft.world.level.block.Block;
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
	private static final String PEACEFUL = "beetastic-gametest:peaceful";
	// One visit is pollination (over 400 ticks) and 2400 ticks inside the hive.
	private static final int ONE_DELIVERY_TICKS = 12_000;
	private static final int FULL_HIVE_TICKS = 40_000;
	private static final int WITHER_TICKS = 6_000;
	private static final int POTTED_FLOWERS_TICKS = 3_000;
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
			room.assertOnly(DANDELION);
			List<NectarProfile> batch = room.batch();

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

	// Peaceful: the planted rose does not hurt there.
	@GameTest(environment = PEACEFUL, maxTicks = ONE_DELIVERY_TICKS)
	public void plantedWitherRoseOnPeaceful(GameTestHelper helper) {
		assertOneDelivery(helper, Blocks.WITHER_ROSE.defaultBlockState(), DARK);
	}

	@GameTest(environment = DAY, maxTicks = POTTED_FLOWERS_TICKS + 100)
	public void otherPottedFlowersAreIgnored(GameTestHelper helper) {
		Room room = new Room(helper);
		List<Block> pots = List.of(Blocks.POTTED_DANDELION, Blocks.POTTED_POPPY, Blocks.POTTED_CORNFLOWER,
			Blocks.POTTED_BLUE_ORCHID, Blocks.POTTED_ALLIUM, Blocks.POTTED_OXEYE_DAISY);
		for (int i = 0; i < pots.size(); i++) {
			room.plant(new BlockPos(1 + i, 1, 5), pots.get(i).defaultBlockState(), WILDFLOWER);
		}
		room.addBees(3);

		helper.startSequence().thenExecuteFor(POTTED_FLOWERS_TICKS, () -> helper.assertTrue(
			helper.getEntities(EntityTypes.BEE).stream().map(entity -> (Bee) entity)
				.noneMatch(bee -> bee.hasNectar() || bee.getSavedFlowerPos() != null),
			"a bee took to a potted flower: " + room.describeBees())).thenSucceed();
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

	@GameTest(environment = WITHER, maxTicks = ONE_DELIVERY_TICKS + 100)
	public void pottedWitherRose0(GameTestHelper helper) {
		watchPottedWitherRose(helper, 0);
	}

	@GameTest(environment = WITHER, maxTicks = ONE_DELIVERY_TICKS + 100)
	public void pottedWitherRose1(GameTestHelper helper) {
		watchPottedWitherRose(helper, 1);
	}

	@GameTest(environment = WITHER, maxTicks = ONE_DELIVERY_TICKS + 100)
	public void pottedWitherRose2(GameTestHelper helper) {
		watchPottedWitherRose(helper, 2);
	}

	@GameTest(environment = WITHER, maxTicks = ONE_DELIVERY_TICKS + 100)
	public void pottedWitherRose3(GameTestHelper helper) {
		watchPottedWitherRose(helper, 3);
	}

	@GameTest(environment = WITHER, maxTicks = ONE_DELIVERY_TICKS + 100)
	public void pottedWitherRose4(GameTestHelper helper) {
		watchPottedWitherRose(helper, 4);
	}

	@GameTest(environment = WITHER, maxTicks = ONE_DELIVERY_TICKS + 100)
	public void pottedWitherRose5(GameTestHelper helper) {
		watchPottedWitherRose(helper, 5);
	}

	@GameTest(environment = WITHER, maxTicks = ONE_DELIVERY_TICKS + 100)
	public void pottedWitherRose6(GameTestHelper helper) {
		watchPottedWitherRose(helper, 6);
	}

	@GameTest(environment = WITHER, maxTicks = ONE_DELIVERY_TICKS + 100)
	public void pottedWitherRose7(GameTestHelper helper) {
		watchPottedWitherRose(helper, 7);
	}

	@GameTest(environment = WITHER, maxTicks = ONE_DELIVERY_TICKS + 100)
	public void pottedWitherRose8(GameTestHelper helper) {
		watchPottedWitherRose(helper, 8);
	}

	@GameTest(environment = WITHER, maxTicks = ONE_DELIVERY_TICKS + 100)
	public void pottedWitherRose9(GameTestHelper helper) {
		watchPottedWitherRose(helper, 9);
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
		watchBee(helper, Blocks.WITHER_ROSE.defaultBlockState(), DARK, WITHER_TICKS, (room, seen) -> {
			LOGGER.info("wither rose bee {}: {}", number, seen);
			helper.assertTrue(seen.damageTick >= 0, "the wither rose never hurt the bee");
		});
	}

	/** Watches a bee that has only a potted wither rose for long enough for several visits: it must never be hurt. */
	private static void watchPottedWitherRose(GameTestHelper helper, int number) {
		watchBee(helper, Blocks.POTTED_WITHER_ROSE.defaultBlockState(), DARK, ONE_DELIVERY_TICKS, (room, seen) -> {
			LOGGER.info("potted wither rose bee {}: {}, {} deliveries, honey level {}, batch {}",
				number, seen, room.deliveries, room.honeyLevel(), room.batch());
			helper.assertTrue(room.violations.isEmpty(), String.join("; ", room.violations));
			helper.assertTrue(seen.damageTick < 0 && seen.deathTick < 0, "the potted wither rose hurt the bee");
			helper.assertTrue(room.deliveries > 0, "the bee delivered no nectar");
			room.assertOnly(DARK);
		});
	}

	// Watches a lone bee until it dies or the time is up.
	private static void watchBee(GameTestHelper helper, BlockState flower, NectarProfile expected, int ticks,
			BiConsumer<Room, Sighting> report) {
		Room room = new Room(helper);
		room.plant(FLOWER_GROUND, flower, expected);
		Bee bee = room.addBees(1).getFirst();
		Sighting sighting = new Sighting();
		Bee[] seen = {bee};

		helper.startSequence().thenWaitUntil(() -> {
			// A bee that goes into the hive is replaced by a new entity when it leaves.
			// The listing has living bees only, so the last one seen is kept to notice its death.
			helper.getEntities(EntityTypes.BEE).forEach(entity -> seen[0] = (Bee) entity);
			room.observe();
			if (seen[0].getHealth() < seen[0].getMaxHealth()) {
				sighting.damageTick = sighting.firstOf(sighting.damageTick, helper);
			}
			if (seen[0].hasNectar()) {
				sighting.nectarTick = sighting.firstOf(sighting.nectarTick, helper);
			}
			if (seen[0].isDeadOrDying()) {
				sighting.deathTick = sighting.firstOf(sighting.deathTick, helper);
			}
			helper.assertTrue(sighting.deathTick >= 0 || helper.getTick() >= ticks, "watching the bee");
		}).thenExecute(() -> report.accept(room, sighting)).thenSucceed();
	}

	/** The ticks at which a watched bee was first hurt, had nectar and was dead; -1 for never. */
	private static final class Sighting {
		private long damageTick = -1;
		private long nectarTick = -1;
		private long deathTick = -1;

		private long firstOf(long tick, GameTestHelper helper) {
			return tick < 0 ? helper.getTick() : tick;
		}

		@Override
		public String toString() {
			return "first damage tick " + this.damageTick + ", nectar tick " + this.nectarTick + ", death tick " + this.deathTick;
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

		/** The batch has the profile only, apart from the padding after double increases. */
		private void assertOnly(NectarProfile expected) {
			// A rare double level increase leaves a gap that the next delivery pads with wildflower.
			List<NectarProfile> batch = this.batch();
			long padded = batch.stream().filter(profile -> profile == WILDFLOWER).count();
			this.helper.assertTrue(batch.contains(expected)
				&& batch.stream().allMatch(profile -> profile == expected || profile == WILDFLOWER)
				&& padded <= this.doubleIncreases, "unexpected contributions in " + batch);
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
