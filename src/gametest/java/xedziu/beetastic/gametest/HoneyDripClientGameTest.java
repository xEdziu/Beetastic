package xedziu.beetastic.gametest;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import xedziu.beetastic.client.mixin.SingleQuadParticleAccessor;
import xedziu.beetastic.honey.NectarProfile;

/** Honey dripping from full varietal hives has the variety's colour; every other honey particle stays vanilla. */
public class HoneyDripClientGameTest implements FabricClientGameTest {
	// Hanging, falling and landed, as vanilla colours them.
	private static final List<float[]> VANILLA = List.of(
		new float[] {0.622F, 0.508F, 0.082F},
		new float[] {0.582F, 0.448F, 0.082F},
		new float[] {0.522F, 0.408F, 0.082F}
	);
	private static final Map<NectarProfile, Integer> VARIETIES = Map.ofEntries(
		Map.entry(NectarProfile.DANDELION, 0xFFE62B),
		Map.entry(NectarProfile.CORNFLOWER, 0x5C8CFF),
		Map.entry(NectarProfile.POPPY, 0xE03A2F),
		Map.entry(NectarProfile.ORCHID, 0x35E0B8),
		Map.entry(NectarProfile.ALLIUM, 0xA030D0),
		Map.entry(NectarProfile.DAISY, 0xFFFDF6),
		Map.entry(NectarProfile.SUNFLOWER, 0x6A3A14),
		Map.entry(NectarProfile.DARK, 0x574764)
	);
	private static final List<String> PHASES = List.of("DripHangParticle", "HoneyFallAndLandParticle", "DripLandParticle");
	// Enough attempts for vanilla's 30% of skipped drips never to matter.
	private static final int ATTEMPTS = 100;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (HiveScene.Camera camera = HiveScene.camera(context);
			TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			BlockPos origin = HiveScene.origin(world.getServer());
			world.getServer().runCommand("time set noon");
			HiveScene.aimAtHives(world.getServer(), origin);
			HiveScene.placeHives(world.getServer(), origin);
			// A dark wall behind the hives, so that the small drips stand out in the screenshot.
			world.getServer().runCommand("fill %d %d %d %d %d %d minecraft:gray_concrete".formatted(
				origin.getX() - 1, origin.getY(), origin.getZ() + 1,
				origin.getX() + HiveScene.COLUMNS.size(), origin.getY() + 7, origin.getZ() + 1
			));
			BlockPos honeyBlock = origin.offset(HiveScene.COLUMNS.size(), HiveScene.BEEHIVE_Y, 0);
			world.getServer().runOnServer(server -> server.overworld()
				.setBlock(honeyBlock, Blocks.HONEY_BLOCK.defaultBlockState(), Block.UPDATE_ALL));
			HiveScene.sync(context, world.getConnection());

			context.runOnClient(client -> {
				for (HiveScene.Hive hive : HiveScene.COLUMNS) {
					for (int y : new int[] {HiveScene.BEEHIVE_Y, HiveScene.BEE_NEST_Y}) {
						verifyHive(client, origin.offset(hive.x(), y, 0), hive);
					}
				}

				assertNoDrip(client, honeyBlock, "honey block");
				// A honey drip from anything but the hive's own spawn, right under a varietal hive.
				BlockPos under = origin.offset(2, HiveScene.BEEHIVE_Y - 1, 0);
				client.level.addParticle(ParticleTypes.DRIPPING_HONEY,
					under.getX() + 0.5, under.getY() + 0.95, under.getZ() + 0.5, 0, 0, 0);
				verifyChain(client, taken(client), null, "drip from elsewhere");
			});

			// Spread over time, so that every phase is on screen at once.
			for (int round = 0; round < 10; round++) {
				context.runOnClient(client -> {
					for (HiveScene.Hive hive : HiveScene.COLUMNS) {
						for (int y : new int[] {HiveScene.BEEHIVE_Y, HiveScene.BEE_NEST_Y}) {
							BlockPos pos = origin.offset(hive.x(), y, 0);
							animate(client, pos);
							animate(client, pos);
						}
					}
				});
				context.waitTicks(14);
			}
			context.takeScreenshot("honey-drips");
		}
	}

	private static void verifyHive(Minecraft client, BlockPos pos, HiveScene.Hive hive) {
		String name = hive.profile() + " hive at level " + hive.honeyLevel();
		if (hive.honeyLevel() < HiveScene.FULL) {
			assertNoDrip(client, pos, name);
			return;
		}

		queue(client).clear();
		for (int attempt = 0; attempt < ATTEMPTS && queue(client).isEmpty(); attempt++) {
			animate(client, pos);
		}
		verifyChain(client, taken(client), VARIETIES.get(hive.profile()), name);
	}

	/** Follows one drip through its phases by ticking the particles by hand. */
	private static void verifyChain(Minecraft client, Particle particle, Integer color, String source) {
		for (int phase = 0; phase < PHASES.size(); phase++) {
			if (!particle.getClass().getSimpleName().equals(PHASES.get(phase))) {
				throw new AssertionError(source + ": expected " + PHASES.get(phase) + ", got " + particle.getClass());
			}
			assertColor(particle, expected(phase, color), source + ", " + PHASES.get(phase));

			if (phase < PHASES.size() - 1) {
				for (int tick = 0; tick < 1000 && queue(client).isEmpty(); tick++) {
					particle.tick();
				}
				particle = taken(client);
			}
		}
	}

	private static float[] expected(int phase, Integer color) {
		if (color == null) {
			return VANILLA.get(phase);
		}

		float brightness = VANILLA.get(phase)[0] / VANILLA.get(0)[0];
		return new float[] {
			(color >> 16 & 0xFF) / 255F * brightness,
			(color >> 8 & 0xFF) / 255F * brightness,
			(color & 0xFF) / 255F * brightness
		};
	}

	private static void assertColor(Particle particle, float[] expected, String what) {
		SingleQuadParticleAccessor actual = (SingleQuadParticleAccessor) particle;
		float[] rgb = {actual.beetastic$getRed(), actual.beetastic$getGreen(), actual.beetastic$getBlue()};
		for (int channel = 0; channel < 3; channel++) {
			if (Math.abs(rgb[channel] - expected[channel]) > 0.001F) {
				throw new AssertionError("%s: expected colour %s, got %s".formatted(
					what, java.util.Arrays.toString(expected), java.util.Arrays.toString(rgb)));
			}
		}
	}

	private static void assertNoDrip(Minecraft client, BlockPos pos, String what) {
		queue(client).clear();
		for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
			animate(client, pos);
		}
		if (!queue(client).isEmpty()) {
			throw new AssertionError(what + " spawned " + new ArrayList<>(queue(client)));
		}
	}

	private static void animate(Minecraft client, BlockPos pos) {
		BlockState state = client.level.getBlockState(pos);
		state.getBlock().animateTick(state, client.level, pos, RandomSource.create());
	}

	/** The one particle spawned since the queue was last emptied. */
	private static Particle taken(Minecraft client) {
		Queue<Particle> queue = queue(client);
		if (queue.size() != 1) {
			throw new AssertionError("Expected one new particle, got " + new ArrayList<>(queue));
		}
		return queue.remove();
	}

	/** Particles the engine has accepted but not started ticking yet. */
	@SuppressWarnings("unchecked")
	private static Queue<Particle> queue(Minecraft client) {
		try {
			Field field = ParticleEngine.class.getDeclaredField("particlesToAdd");
			field.setAccessible(true);
			return (Queue<Particle>) field.get(client.particleEngine);
		} catch (ReflectiveOperationException exception) {
			throw new AssertionError(exception);
		}
	}
}
