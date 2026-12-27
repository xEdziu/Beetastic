package xedziu.beetastic.gametest;

import static xedziu.beetastic.gametest.HiveTestSupport.useHeldItemToTheEnd;
import static xedziu.beetastic.honey.NectarProfile.POPPY;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;

import xedziu.beetastic.component.NectarProducts;

/** Vanilla's own phantom spawner, ticked by the server. Slow, so it runs only with -PnaturalTests. */
public class NaturalPhantomGameTest {
	private static final Logger LOGGER = LoggerFactory.getLogger("beetastic-gametest");
	// The spawner acts every 1200 to 2380 ticks and then spawns for a tired player about half of the time, so one
	// phase has at least ten chances. Well under the 72000 ticks after which a rested player gets phantoms again.
	private static final int PHASE_TICKS = 24_000;
	private static final int TIRED = 1_000_000;
	private static final int DRINK_TICKS = 40;

	@GameTest(environment = "beetastic-gametest:night", maxTicks = 2 * PHASE_TICKS + 100, skyAccess = true)
	public void poppyHoneyKeepsPhantomsAway(GameTestHelper helper) {
		ServerPlayer drinker = tiredPlayer(helper, new BlockPos(2, 2, 2));
		// Far enough that every phantom is plainly one player's: they appear within 10 blocks of their player.
		ServerPlayer control = tiredPlayer(helper, new BlockPos(2, 2, -100));
		// Phantoms by phase, then by player: drinker, control.
		int[][] phantoms = new int[2][2];
		int[] phase = {0};
		long[] phaseStart = {helper.getTick()};
		// How long the drink took and the drinker's time since rest right after it.
		int[] drink = new int[2];

		helper.startSequence().thenWaitUntil(() -> {
			// A mock player is not ticked by a connection; this also makes time since rest grow.
			drinker.doTick();
			control.doTick();
			for (Entity phantom : helper.getLevel().getEntities(EntityTypes.PHANTOM, Entity::isAlive)) {
				phantoms[phase[0]][phantom.distanceToSqr(drinker.getX(), phantom.getY(), drinker.getZ())
					< phantom.distanceToSqr(control.getX(), phantom.getY(), control.getZ()) ? 0 : 1]++;
				phantom.discard();
			}

			if (phase[0] == 0 && helper.getTick() - phaseStart[0] >= PHASE_TICKS) {
				drinker.setItemInHand(InteractionHand.MAIN_HAND, NectarProducts.honeyBottle(POPPY));
				drink[0] = useHeldItemToTheEnd(helper, drinker, DRINK_TICKS);
				drink[1] = sinceRest(drinker);
				phase[0] = 1;
				phaseStart[0] = helper.getTick();
			}
			helper.assertTrue(phase[0] == 1 && helper.getTick() - phaseStart[0] >= PHASE_TICKS, "counting phantoms");
		}).thenExecute(() -> {
			LOGGER.info("phantoms in {} ticks before drinking: drinker {}, control {}; after: drinker {}, control {};"
					+ " drinker time since rest {}",
				PHASE_TICKS, phantoms[0][0], phantoms[0][1], phantoms[1][0], phantoms[1][1], sinceRest(drinker));
			// What the spawner asks of a player besides tiredness and night; the light is only ready after a few ticks.
			for (ServerPlayer player : new ServerPlayer[] {drinker, control}) {
				helper.assertTrue(helper.getLevel().canSeeSky(player.blockPosition()), "player should be under open sky");
				helper.assertTrue(player.getBlockY() >= helper.getLevel().getSeaLevel(), "player should be above sea level");
			}
			helper.getLevel().getServer().getPlayerList().remove(drinker);
			helper.getLevel().getServer().getPlayerList().remove(control);

			helper.assertValueEqual(drink[0], DRINK_TICKS, "drinking ticks");
			// The tick that finishes the drink may already count again.
			helper.assertTrue(drink[1] <= 1, "time since rest after poppy honey: " + drink[1]);
			helper.assertTrue(phantoms[0][0] > 0, "no phantoms for the drinker before drinking");
			helper.assertTrue(phantoms[0][1] > 0, "no phantoms for the other player before the drink");
			helper.assertValueEqual(phantoms[1][0], 0, "phantoms for the drinker after poppy honey");
			helper.assertTrue(phantoms[1][1] > 0, "no phantoms for the other player after the drink");
		}).thenSucceed();
	}

	private static ServerPlayer tiredPlayer(GameTestHelper helper, BlockPos relativePos) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos pos = helper.absolutePos(relativePos);
		player.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		helper.getLevel().getChunkSource().move(player);
		player.awardStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST), TIRED);
		return player;
	}

	private static int sinceRest(ServerPlayer player) {
		return player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
	}
}
