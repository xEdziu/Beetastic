package xedziu.beetastic.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import net.fabricmc.fabric.api.blockgetter.v2.RenderDataBlockEntity;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableMesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.sprite.SpriteFinder;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import xedziu.beetastic.attachment.BeetasticAttachments;
import xedziu.beetastic.honey.NectarBatch;
import xedziu.beetastic.honey.NectarHarvest;
import xedziu.beetastic.honey.NectarProfile;

/** A wall of hives in front of the camera and the checks of what they show, shared by the client tests. */
final class HiveScene {
	static final int FULL = BeehiveBlock.MAX_HONEY_LEVELS;
	// Left to right on screen: the camera looks south, so +x is to the left. Every honey, then a hive not yet full.
	static final List<Hive> COLUMNS = Stream.concat(
		Arrays.stream(NectarProfile.values())
			.map(profile -> new Hive(column(profile), FULL, profile)),
		Stream.of(new Hive(0, FULL - 1, NectarProfile.CORNFLOWER))
	).toList();
	// The beehives are the top row, the bee nests the bottom one.
	static final int BEEHIVE_Y = 4;
	static final int BEE_NEST_Y = 2;
	// What changeHives() leaves behind.
	private static final int CHANGED_X = column(NectarProfile.CORNFLOWER);
	static final List<Hive> CHANGED_BEEHIVES = replace(new Hive(CHANGED_X, FULL, NectarProfile.DANDELION));
	static final List<Hive> CHANGED_BEE_NESTS = replace(new Hive(CHANGED_X, 0, NectarProfile.WILDFLOWER));

	private HiveScene() {
	}

	/** Large screenshots without the HUD; closing restores the defaults the other client tests expect. */
	static Camera camera(ClientGameTestContext context) {
		int fov = context.computeOnClient(client -> client.options.fov().get());
		context.getInput().resizeWindow(1600, 900);
		showHud(context, false);
		context.runOnClient(client -> client.options.fov().set(40));
		return () -> {
			context.runOnClient(client -> client.options.fov().set(fov));
			showHud(context, true);
			context.getInput().resizeWindow(854, 480);
		};
	}

	// Set directly: a press of F1 outside a world stays queued until the next one.
	static void showHud(ClientGameTestContext context, boolean visible) {
		context.runOnClient(client -> {
			if (client.gui.hud.isHidden() == visible) {
				client.gui.hud.toggle();
			}
		});
	}

	static BlockPos origin(TestServerContext server) {
		return server.computeOnServer(minecraftServer -> player(minecraftServer).blockPosition().offset(0, 0, 8));
	}

	static void aimAtHives(TestServerContext server, BlockPos origin) {
		server.runCommand("gamemode spectator @a");
		// Centres the camera on the hives: the eyes are 1.62 above the feet. The wider the wall, the farther it is.
		server.runCommand("tp @a %s %s %s 0 0".formatted(
			origin.getX() + COLUMNS.size() / 2.0, origin.getY() + 3.5 - 1.62, origin.getZ() - COLUMNS.size() * 0.85));
	}

	static void placeHives(TestServerContext server, BlockPos origin) {
		server.runOnServer(minecraftServer -> {
			for (Hive column : COLUMNS) {
				placeHive(minecraftServer.overworld(), origin.offset(column.x, BEEHIVE_Y, 0), Blocks.BEEHIVE, column);
				placeHive(minecraftServer.overworld(), origin.offset(column.x, BEE_NEST_Y, 0), Blocks.BEE_NEST, column);
			}
		});
	}

	/** Only the attachment of the cornflower beehive changes; the cornflower bee nest is harvested. */
	static void changeHives(TestServerContext server, BlockPos origin) {
		server.runOnServer(minecraftServer -> {
			setBatch(hive(minecraftServer, origin.offset(CHANGED_X, BEEHIVE_Y, 0)), NectarProfile.DANDELION, FULL);
			BlockPos nestPos = origin.offset(CHANGED_X, BEE_NEST_Y, 0);
			ServerLevel level = minecraftServer.overworld();
			NectarHarvest.takeProfile(hive(minecraftServer, nestPos));
			level.setBlock(nestPos, level.getBlockState(nestPos).setValue(BeehiveBlock.HONEY_LEVEL, 0), Block.UPDATE_ALL);
		});
	}

	// The default state faces north, towards the camera.
	static void placeHive(ServerLevel level, BlockPos pos, Block block, Hive hive) {
		level.setBlock(pos, block.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, hive.honeyLevel), Block.UPDATE_ALL);
		setBatch((BeehiveBlockEntity) level.getBlockEntity(pos), hive.profile, hive.honeyLevel);
	}

	static void setBatch(BeehiveBlockEntity hive, NectarProfile profile, int size) {
		hive.setAttached(BeetasticAttachments.HIVE_NECTAR_BATCH, batch(profile, size));
		hive.setChanged();
	}

	static NectarBatch batch(NectarProfile profile, int size) {
		return HiveTestSupport.batch(Collections.nCopies(size, profile).toArray(NectarProfile[]::new));
	}

	private static int column(NectarProfile profile) {
		return NectarProfile.values().length - profile.ordinal();
	}

	private static List<Hive> replace(Hive changed) {
		return COLUMNS.stream().map(column -> column.x == changed.x ? changed : column).toList();
	}

	/** Lets the client catch up with the server and finish meshing. */
	static void sync(ClientGameTestContext context, TestServerConnection connection) {
		connection.waitForClientboundPackets();
		context.waitTicks(10);
		connection.waitForChunksRender();
	}

	static void verify(
		ClientGameTestContext context,
		TestServerConnection connection,
		BlockPos origin,
		List<Hive> beehives,
		List<Hive> beeNests
	) {
		sync(context, connection);
		context.runOnClient(client -> {
			for (Hive hive : beehives) {
				assertShown(client, origin.offset(hive.x, BEEHIVE_Y, 0), Blocks.BEEHIVE, hive);
			}
			for (Hive hive : beeNests) {
				assertShown(client, origin.offset(hive.x, BEE_NEST_Y, 0), Blocks.BEE_NEST, hive);
			}
		});
	}

	/** Checks the render data of the block entity and the textures the model emits for it. */
	static void assertShown(Minecraft client, BlockPos pos, Block block, Hive expected) {
		BlockState state = client.level.getBlockState(pos);
		String name = block == Blocks.BEEHIVE ? "beehive" : "bee_nest";
		if (!(client.level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive)
			|| !state.is(block)
			|| state.getValue(BeehiveBlock.HONEY_LEVEL) != expected.honeyLevel) {
			throw new AssertionError("Expected a " + name + " at level " + expected.honeyLevel + ", got " + state);
		}

		Object renderData = ((RenderDataBlockEntity) hive).getRenderData();
		if (expected.honeyLevel == FULL && renderData != expected.profile) {
			throw new AssertionError(name + " render data: expected " + expected.profile + ", got " + renderData);
		}

		// Every facing has its own rotated model; the screenshots only show north.
		for (Direction facing : BeehiveBlock.FACING.getPossibleValues()) {
			List<String> fronts = new ArrayList<>();
			forEachQuad(client, pos, state.setValue(BeehiveBlock.FACING, facing), (quad, sprite) -> {
				if (sprite.contains("_front")) {
					fronts.add(sprite);
				}
			});
			List<String> wanted = List.of("block/" + name + expected.frontSuffix());
			if (!fronts.equals(wanted)) {
				throw new AssertionError("Front of the " + name + " at x=" + expected.x + " facing " + facing
					+ ": expected " + wanted + ", got " + fronts);
			}
		}
	}

	/** The quads the block model emits for the hive, each with the path of its block atlas sprite. */
	static void forEachQuad(Minecraft client, BlockPos pos, BlockState state, QuadConsumer consumer) {
		MutableMesh mesh = Renderer.get().mutableMesh();
		client.getModelManager().getBlockStateModelSet().get(state)
			.emitQuads(mesh.emitter(), client.level, pos, state, RandomSource.create(), direction -> false);
		SpriteFinder sprites = client.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).spriteFinder();
		mesh.forEachMutable(quad -> consumer.accept(quad, sprites.find(quad).contents().name().getPath()));
	}

	static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	static BeehiveBlockEntity hive(MinecraftServer server, BlockPos pos) {
		return (BeehiveBlockEntity) server.overworld().getBlockEntity(pos);
	}

	record Hive(int x, int honeyLevel, NectarProfile profile) {
		String frontSuffix() {
			if (this.honeyLevel < FULL) {
				return "_front";
			}
			return this.profile.isWildflower() ? "_front_honey" : "_front_honey_beetastic_" + this.profile.id().getPath();
		}
	}

	interface QuadConsumer {
		void accept(MutableQuadView quad, String sprite);
	}

	interface Camera extends AutoCloseable {
		@Override
		void close();
	}
}
