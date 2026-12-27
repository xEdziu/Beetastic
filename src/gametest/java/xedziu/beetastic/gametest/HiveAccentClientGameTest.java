package xedziu.beetastic.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import xedziu.beetastic.component.BeetasticComponents;
import xedziu.beetastic.honey.NectarProfile;

/** Full hives, placed and as items, show the honey of their variety; placed ones follow changes of the batch. */
public class HiveAccentClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		TestWorldSave save;
		BlockPos origin;

		try (HiveScene.Camera camera = HiveScene.camera(context)) {
			try (TestSingleplayerContext world = context.worldBuilder().create()) {
				save = world.getWorldSave();
				world.getConnection().waitForChunksRender();
				origin = HiveScene.origin(world.getServer());
				world.getServer().runCommand("time set noon");
				HiveScene.aimAtHives(world.getServer(), origin);
				HiveScene.placeHives(world.getServer(), origin);

				HiveScene.verify(context, world.getConnection(), origin, HiveScene.COLUMNS, HiveScene.COLUMNS);
				context.takeScreenshot("hive-accents");

				HiveScene.changeHives(world.getServer(), origin);
				HiveScene.verify(context, world.getConnection(), origin, HiveScene.CHANGED_BEEHIVES, HiveScene.CHANGED_BEE_NESTS);
				context.takeScreenshot("hive-accents-updated");

				verifyPlacingFromItem(context, world, origin);
				HiveItemScene.verify(context, world, origin);
				HiveScene.aimAtHives(world.getServer(), origin);
			}

			try (TestSingleplayerContext world = save.open()) {
				world.getConnection().waitForChunksRender();
				HiveScene.verify(context, world.getConnection(), origin, HiveScene.CHANGED_BEEHIVES, HiveScene.CHANGED_BEE_NESTS);
				context.takeScreenshot("hive-accents-rejoined");
			}
		}
	}

	/** A real click, so that the client predicts the block the way it does for a silk-touched hive. */
	private static void verifyPlacingFromItem(ClientGameTestContext context, TestSingleplayerContext world, BlockPos origin) {
		BlockPos ground = origin.offset(12, -1, 0);
		ItemStack stack = new ItemStack(Blocks.BEEHIVE);
		stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(BeehiveBlock.HONEY_LEVEL, HiveScene.FULL));
		stack.set(BeetasticComponents.NECTAR_BATCH, HiveScene.batch(NectarProfile.CORNFLOWER, HiveScene.FULL));

		world.getServer().runOnServer(server -> {
			server.overworld().setBlock(ground, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
			HiveScene.player(server).getInventory().setItem(0, stack);
		});
		world.getServer().runCommand("gamemode creative @a");
		world.getServer().runCommand("tp @a %s %s %s 0 45".formatted(ground.getX() + 0.5, ground.getY() + 1.0, ground.getZ() - 1.5));
		context.waitFor(client -> !client.player.getInventory().getItem(0).isEmpty());
		world.getConnection().waitForChunksRender();
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> client.level.getBlockState(ground.above()).is(Blocks.BEEHIVE));
		world.getConnection().waitForClientboundPackets();
		context.waitTicks(10);
		context.runOnClient(client -> HiveScene.assertShown(
			client,
			ground.above(),
			Blocks.BEEHIVE,
			new HiveScene.Hive(12, HiveScene.FULL, NectarProfile.CORNFLOWER)
		));
	}
}
