package xedziu.beetastic.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.fabricmc.fabric.api.blockgetter.v2.RenderDataBlockEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableMesh;
import net.fabricmc.fabric.api.client.renderer.v1.sprite.SpriteFinder;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.AtlasIds;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import xedziu.beetastic.attachment.BeetasticAttachments;
import xedziu.beetastic.component.BeetasticComponents;
import xedziu.beetastic.honey.NectarBatch;
import xedziu.beetastic.honey.NectarHarvest;
import xedziu.beetastic.honey.NectarProfile;

/** Full hives show the honey of their variety and follow changes of the synced batch. */
public class HiveAccentClientGameTest implements FabricClientGameTest {
	private static final int FULL = BeehiveBlock.MAX_HONEY_LEVELS;
	// Left to right on screen: the camera looks south, so +x is to the left.
	private static final List<Hive> COLUMNS = List.of(
		new Hive(6, FULL, NectarProfile.WILDFLOWER, "_front_honey"),
		new Hive(4, FULL, NectarProfile.DANDELION, "_front_honey_beetastic_dandelion"),
		new Hive(2, FULL, NectarProfile.CORNFLOWER, "_front_honey_beetastic_cornflower"),
		new Hive(0, FULL - 1, NectarProfile.CORNFLOWER, "_front")
	);
	// The beehives are the top row, the bee nests the bottom one.
	private static final int BEEHIVE_Y = 4;
	private static final int BEE_NEST_Y = 2;

	@Override
	public void runTest(ClientGameTestContext context) {
		TestWorldSave save;
		BlockPos origin;
		int fov = context.computeOnClient(client -> client.options.fov().get());

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
			world.getConnection().waitForChunksRender();
			// Large screenshots without the HUD; the other client tests get the defaults back below.
			context.getInput().resizeWindow(1600, 900);
			context.getInput().pressKey(options -> options.keyToggleGui);
			origin = world.getServer().computeOnServer(server -> player(server).blockPosition().offset(0, 0, 8));
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamemode spectator @a");
			context.runOnClient(client -> client.options.fov().set(40));
			aimAtHives(world, origin);
			world.getServer().runOnServer(server -> placeHives(server, origin));

			verify(context, world, origin, COLUMNS, COLUMNS);
			context.takeScreenshot("hive-accents");

			// Only the attachment of the beehive changes; the bee nest is harvested.
			world.getServer().runOnServer(server -> {
				setBatch(hive(server, origin.offset(2, BEEHIVE_Y, 0)), NectarProfile.DANDELION, FULL);
				BlockPos nestPos = origin.offset(2, BEE_NEST_Y, 0);
				NectarHarvest.takeProfile(hive(server, nestPos));
				server.overworld().setBlock(nestPos, server.overworld().getBlockState(nestPos).setValue(BeehiveBlock.HONEY_LEVEL, 0), Block.UPDATE_ALL);
			});
			List<Hive> beehives = replace(new Hive(2, FULL, NectarProfile.DANDELION, "_front_honey_beetastic_dandelion"));
			List<Hive> beeNests = replace(new Hive(2, 0, NectarProfile.WILDFLOWER, "_front"));
			verify(context, world, origin, beehives, beeNests);
			context.takeScreenshot("hive-accents-updated");

			verifyPlacingFromItem(context, world, origin);
			aimAtHives(world, origin);
		}

		try (TestSingleplayerContext world = save.open()) {
			world.getConnection().waitForChunksRender();
			verify(
				context,
				world,
				origin,
				replace(new Hive(2, FULL, NectarProfile.DANDELION, "_front_honey_beetastic_dandelion")),
				replace(new Hive(2, 0, NectarProfile.WILDFLOWER, "_front"))
			);
			context.takeScreenshot("hive-accents-rejoined");
		} finally {
			context.runOnClient(client -> client.options.fov().set(fov));
			context.getInput().pressKey(options -> options.keyToggleGui);
			context.getInput().resizeWindow(854, 480);
		}
	}

	private static void aimAtHives(TestSingleplayerContext world, BlockPos origin) {
		// Centres the camera on the hives: the eyes are 1.62 above the feet.
		world.getServer().runCommand("tp @a %s %s %s 0 0".formatted(origin.getX() + 3.5, origin.getY() + 3.5 - 1.62, origin.getZ() - 6.0));
	}

	private static void placeHives(MinecraftServer server, BlockPos origin) {
		for (Hive column : COLUMNS) {
			placeHive(server.overworld(), origin.offset(column.x, BEEHIVE_Y, 0), Blocks.BEEHIVE, column);
			placeHive(server.overworld(), origin.offset(column.x, BEE_NEST_Y, 0), Blocks.BEE_NEST, column);
		}
	}

	// The default state faces north, towards the camera.
	private static void placeHive(ServerLevel level, BlockPos pos, Block block, Hive hive) {
		level.setBlock(pos, block.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, hive.honeyLevel), Block.UPDATE_ALL);
		setBatch((BeehiveBlockEntity) level.getBlockEntity(pos), hive.profile, hive.honeyLevel);
	}

	private static void setBatch(BeehiveBlockEntity hive, NectarProfile profile, int size) {
		hive.setAttached(BeetasticAttachments.HIVE_NECTAR_BATCH, batch(profile, size));
		hive.setChanged();
	}

	private static NectarBatch batch(NectarProfile profile, int size) {
		return new NectarBatch(Collections.nCopies(size, profile.id()));
	}

	private static List<Hive> replace(Hive changed) {
		return COLUMNS.stream().map(column -> column.x == changed.x ? changed : column).toList();
	}

	private static void verify(
		ClientGameTestContext context,
		TestSingleplayerContext world,
		BlockPos origin,
		List<Hive> beehives,
		List<Hive> beeNests
	) {
		world.getConnection().waitForClientboundPackets();
		context.waitTicks(10);
		world.getConnection().waitForChunksRender();
		context.runOnClient(client -> {
			for (Hive hive : beehives) {
				assertShown(client, origin.offset(hive.x, BEEHIVE_Y, 0), "beehive", hive);
			}
			for (Hive hive : beeNests) {
				assertShown(client, origin.offset(hive.x, BEE_NEST_Y, 0), "bee_nest", hive);
			}
		});
	}

	/** Checks the render data of the block entity and the textures the model emits for it. */
	private static void assertShown(Minecraft client, BlockPos pos, String block, Hive expected) {
		BlockState state = client.level.getBlockState(pos);
		if (!(client.level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive)
			|| state.getValue(BeehiveBlock.HONEY_LEVEL) != expected.honeyLevel) {
			throw new AssertionError("Expected a " + block + " at level " + expected.honeyLevel + ", got " + state);
		}

		Object renderData = ((RenderDataBlockEntity) hive).getRenderData();
		if (expected.honeyLevel == FULL && renderData != expected.profile) {
			throw new AssertionError(block + " render data: expected " + expected.profile + ", got " + renderData);
		}

		// Every facing has its own rotated model; the screenshots only show north.
		for (Direction facing : BeehiveBlock.FACING.getPossibleValues()) {
			List<String> fronts = emittedFronts(client, pos, state.setValue(BeehiveBlock.FACING, facing));
			List<String> wanted = List.of("block/" + block + expected.frontSuffix);
			if (!fronts.equals(wanted)) {
				throw new AssertionError("Front of the " + block + " at x=" + expected.x + " facing " + facing
					+ ": expected " + wanted + ", got " + fronts);
			}
		}
	}

	private static List<String> emittedFronts(Minecraft client, BlockPos pos, BlockState state) {
		MutableMesh mesh = Renderer.get().mutableMesh();
		client.getModelManager().getBlockStateModelSet().get(state)
			.emitQuads(mesh.emitter(), client.level, pos, state, RandomSource.create(), direction -> false);
		SpriteFinder sprites = client.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).spriteFinder();
		List<String> fronts = new ArrayList<>();
		mesh.forEachMutable(quad -> {
			String sprite = sprites.find(quad).contents().name().getPath();
			if (sprite.contains("_front")) {
				fronts.add(sprite);
			}
		});
		return fronts;
	}

	/** A real click, so that the client predicts the block the way it does for a silk-touched hive. */
	private static void verifyPlacingFromItem(ClientGameTestContext context, TestSingleplayerContext world, BlockPos origin) {
		BlockPos ground = origin.offset(12, -1, 0);
		ItemStack stack = new ItemStack(Blocks.BEEHIVE);
		stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(BeehiveBlock.HONEY_LEVEL, FULL));
		stack.set(BeetasticComponents.NECTAR_BATCH, batch(NectarProfile.CORNFLOWER, FULL));

		world.getServer().runOnServer(server -> {
			server.overworld().setBlock(ground, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
			player(server).getInventory().setItem(0, stack);
		});
		world.getServer().runCommand("gamemode creative @a");
		world.getServer().runCommand("tp @a %s %s %s 0 45".formatted(ground.getX() + 0.5, ground.getY() + 1.0, ground.getZ() - 1.5));
		context.waitFor(client -> !client.player.getInventory().getItem(0).isEmpty());
		world.getConnection().waitForChunksRender();
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> client.level.getBlockState(ground.above()).is(Blocks.BEEHIVE));
		world.getConnection().waitForClientboundPackets();
		context.waitTicks(10);
		context.runOnClient(client -> assertShown(
			client,
			ground.above(),
			"beehive",
			new Hive(12, FULL, NectarProfile.CORNFLOWER, "_front_honey_beetastic_cornflower")
		));
		world.getServer().runCommand("gamemode spectator @a");
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static BeehiveBlockEntity hive(MinecraftServer server, BlockPos pos) {
		return (BeehiveBlockEntity) server.overworld().getBlockEntity(pos);
	}

	private record Hive(int x, int honeyLevel, NectarProfile profile, String frontSuffix) {
	}
}
