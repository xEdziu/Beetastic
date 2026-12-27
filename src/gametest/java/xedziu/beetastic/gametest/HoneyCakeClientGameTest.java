package xedziu.beetastic.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;

import xedziu.beetastic.block.BeetasticBlocks;

/** A screenshot of honey cakes, whole and eaten, next to vanilla's cake. */
public class HoneyCakeClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (
			TestSingleplayerContext world = context.worldBuilder().create();
			HiveScene.Camera camera = HiveScene.camera(context)
		) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			// High up, so that nothing of the terrain is behind the cakes.
			BlockPos origin = new BlockPos(0, 100, 0);
			// Left to right for a camera looking south-east, which sees the faces that eating uncovers.
			BlockState[] cakes = {
				Blocks.CAKE.defaultBlockState(),
				honeyCake(0),
				honeyCake(2),
				honeyCake(4),
			};
			server.runOnServer(minecraftServer -> {
				ServerLevel level = minecraftServer.overworld();
				for (BlockPos floor : BlockPos.betweenClosed(origin.offset(-7, -1, -4), origin.offset(4, -1, 7))) {
					level.setBlock(floor, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_ALL);
				}
				for (int i = 0; i < cakes.length; i++) {
					level.setBlock(origin.offset(-i, 0, i), cakes[i], Block.UPDATE_ALL);
				}
			});
			server.runCommand("gamemode spectator @a");
			// The eyes are 1.62 above the feet.
			server.runCommand("tp @a %s %s %s -45 35".formatted(
				origin.getX() - 1.0 - 2.5, origin.getY() + 0.3 + 2.5 - 1.62, origin.getZ() + 2.0 - 2.5));
			HiveScene.sync(context, world.getConnection());
			context.takeScreenshot("honey-cake");
		}
	}

	private static BlockState honeyCake(int bites) {
		return BeetasticBlocks.HONEY_CAKE.defaultBlockState().setValue(CakeBlock.BITES, bites);
	}
}
