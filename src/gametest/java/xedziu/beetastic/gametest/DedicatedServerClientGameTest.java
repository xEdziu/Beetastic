package xedziu.beetastic.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.stream.StreamSupport;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;

import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;

import xedziu.beetastic.attachment.BeetasticAttachments;
import xedziu.beetastic.block.BeetasticBlocks;
import xedziu.beetastic.component.BeetasticComponents;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarBatch;
import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadContent;
import xedziu.beetastic.mead.MeadStrength;

/** A client connected to a dedicated server over TCP: synced looks, real clicks, brewing, drinking and eating. */
public class DedicatedServerClientGameTest implements FabricClientGameTest {
	// Not 25565: a server of the developer may be running.
	private static final String PORT = "25599";
	private static final HiveScene.Hive WORK_HIVE = new HiveScene.Hive(0, HiveScene.FULL, NectarProfile.CORNFLOWER);

	@Override
	public void runTest(ClientGameTestContext context) {
		Properties properties = new Properties();
		properties.setProperty("server-port", PORT);
		properties.setProperty("server-ip", "127.0.0.1");

		try (HiveScene.Camera camera = HiveScene.camera(context);
				TestDedicatedServerContext server = context.worldBuilder().createServer(properties)) {
			BlockPos origin;
			// Away from the displayed hives, so that they stay as they are.
			BlockPos work;

			try (TestDedicatedServerConnection connection = server.connect()) {
				connection.waitForChunksRender();
				context.runOnClient(client -> {
					if (client.getSingleplayerServer() != null || client.getCurrentServer() == null) {
						throw new AssertionError("Not connected to a dedicated server");
					}
				});
				origin = HiveScene.origin(server);
				work = origin.offset(-8, 0, -8);
				server.runCommand("time set noon");
				HiveScene.aimAtHives(server, origin);
				HiveScene.placeHives(server, origin);
				HiveScene.verify(context, connection, origin, HiveScene.COLUMNS, HiveScene.COLUMNS);
				context.takeScreenshot("dedicated-hive-accents");

				HiveScene.changeHives(server, origin);
				HiveScene.verify(context, connection, origin, HiveScene.CHANGED_BEEHIVES, HiveScene.CHANGED_BEE_NESTS);
				context.takeScreenshot("dedicated-hive-accents-updated");

				HiveScene.showHud(context, true);
				prepareWorkPlace(context, server, connection, work);
				verifyBottle(context, server, connection, work);
				verifyShears(context, server, connection, work);
				verifyDrinking(context, server, connection, work);
				verifySilkTouch(context, server, connection, work);
				// Beside the hive, which stays for the check after rejoining.
				verifyMead(context, server, connection, work, work.east(2));
				verifyHoneyCake(context, server, connection, work.west(2));
				takeItemScreenshots(context, server, connection);
				HiveScene.showHud(context, false);
				HiveScene.aimAtHives(server, origin);
			}

			try (TestDedicatedServerConnection connection = server.connect()) {
				connection.waitForChunksRender();
				HiveScene.verify(context, connection, origin, HiveScene.CHANGED_BEEHIVES, HiveScene.CHANGED_BEE_NESTS);
				context.takeScreenshot("dedicated-hive-accents-rejoined");
				context.runOnClient(client -> HiveScene.assertShown(client, work, Blocks.BEEHIVE, WORK_HIVE));
			}
		}
	}

	/** A stone floor with the player 1.5 blocks north of the hive position, aiming at its front. */
	private static void prepareWorkPlace(
		ClientGameTestContext context,
		TestDedicatedServerContext server,
		TestDedicatedServerConnection connection,
		BlockPos work
	) {
		server.runOnServer(minecraftServer -> {
			for (BlockPos pos : BlockPos.betweenClosed(work.offset(-3, -1, -4), work.offset(3, -1, 3))) {
				minecraftServer.overworld().setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
			}
		});
		server.runCommand("gamemode survival @a");
		standBeforeWorkPlace(context, server, connection, work);
	}

	private static void standBeforeWorkPlace(
		ClientGameTestContext context,
		TestDedicatedServerContext server,
		TestDedicatedServerConnection connection,
		BlockPos work
	) {
		// Pitch 45 hits the front of a hive, or the top of the floor where a hive goes.
		server.runCommand("tp @a %s %s %s 0 45".formatted(work.getX() + 0.5, work.getY(), work.getZ() - 1.5));
		HiveScene.sync(context, connection);
	}

	/** Puts the stack in the selected first hotbar slot of an otherwise empty inventory. */
	private static void giveOnly(
		ClientGameTestContext context,
		TestDedicatedServerContext server,
		TestDedicatedServerConnection connection,
		ItemStack stack
	) {
		server.runCommand("clear @a");
		server.runOnServer(minecraftServer -> HiveScene.player(minecraftServer).getInventory().setItem(0, stack.copy()));
		context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
		HiveScene.sync(context, connection);
	}

	private static void placeWorkHive(
		ClientGameTestContext context,
		TestDedicatedServerContext server,
		TestDedicatedServerConnection connection,
		BlockPos work
	) {
		server.runOnServer(minecraftServer -> HiveScene.placeHive(minecraftServer.overworld(), work, Blocks.BEEHIVE, WORK_HIVE));
		HiveScene.sync(context, connection);
		context.runOnClient(client -> HiveScene.assertShown(client, work, Blocks.BEEHIVE, WORK_HIVE));
	}

	private static void clickHive(
		ClientGameTestContext context,
		TestDedicatedServerConnection connection,
		BlockPos work
	) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> client.level.getBlockState(work).is(Blocks.BEEHIVE)
			&& client.level.getBlockState(work).getValue(BeehiveBlock.HONEY_LEVEL) == 0);
		connection.waitForServerboundPackets();
		HiveScene.sync(context, connection);
	}

	private static void verifyBottle(
		ClientGameTestContext context,
		TestDedicatedServerContext server,
		TestDedicatedServerConnection connection,
		BlockPos work
	) {
		placeWorkHive(context, server, connection, work);
		giveOnly(context, server, connection, new ItemStack(Items.GLASS_BOTTLE, 2));
		clickHive(context, connection, work);

		assertInventory(context, server, new ItemStack(Items.GLASS_BOTTLE), NectarProducts.honeyBottle(NectarProfile.CORNFLOWER));
		assertNoItemEntities(context, server);
		context.takeScreenshot("dedicated-bottle-harvest");
	}

	private static void verifyShears(
		ClientGameTestContext context,
		TestDedicatedServerContext server,
		TestDedicatedServerConnection connection,
		BlockPos work
	) {
		placeWorkHive(context, server, connection, work);
		giveOnly(context, server, connection, new ItemStack(Items.SHEARS));
		clickHive(context, connection, work);
		collectDrop(context, server, connection, Items.HONEYCOMB);

		ItemStack shears = new ItemStack(Items.SHEARS);
		shears.setDamageValue(1);
		assertInventory(context, server, shears, NectarProducts.honeycomb(NectarProfile.CORNFLOWER, 3));
		assertNoItemEntities(context, server);
		context.takeScreenshot("dedicated-shears-harvest");
		standBeforeWorkPlace(context, server, connection, work);
	}

	private static void verifyDrinking(
		ClientGameTestContext context,
		TestDedicatedServerContext server,
		TestDedicatedServerConnection connection,
		BlockPos work
	) {
		giveOnly(context, server, connection, NectarProducts.honeyBottle(NectarProfile.CORNFLOWER));
		lookAtSky(context, server, connection, work);
		context.runOnClient(client -> {
			if (client.player.hasEffect(MobEffects.SPEED)) {
				throw new AssertionError("The player has Speed before drinking");
			}
		});

		int ticks = drink(context, connection, MobEffects.SPEED);

		context.runOnClient(client -> {
			MobEffectInstance speed = client.player.getEffect(MobEffects.SPEED);
			// Drinking takes two seconds, so the effect cannot have come from a single click.
			if (ticks < 30 || speed.getAmplifier() != 0 || speed.getDuration() > 200 || speed.getDuration() < 100) {
				throw new AssertionError("Unexpected Speed after " + ticks + " ticks: " + speed);
			}
		});
		assertInventory(context, server, new ItemStack(Items.GLASS_BOTTLE));
		context.takeScreenshot("dedicated-drinking");
		server.runCommand("effect clear @a");
		standBeforeWorkPlace(context, server, connection, work);
	}

	// So that no block takes the click.
	private static void lookAtSky(
		ClientGameTestContext context,
		TestDedicatedServerContext server,
		TestDedicatedServerConnection connection,
		BlockPos work
	) {
		server.runCommand("tp @a %s %s %s 0 -90".formatted(work.getX() + 0.5, work.getY(), work.getZ() - 1.5));
		HiveScene.sync(context, connection);
	}

	/** Holds the use key until the effect arrives and returns how many ticks that took. */
	private static int drink(
		ClientGameTestContext context,
		TestDedicatedServerConnection connection,
		Holder<MobEffect> effect
	) {
		context.getInput().holdKey(options -> options.keyUse);
		int ticks = context.waitFor(client -> client.player.hasEffect(effect), 100);
		context.getInput().releaseKey(options -> options.keyUse);
		HiveScene.sync(context, connection);
		return ticks;
	}

	/** Brews dark mead from dark honey in a real stand screen and drinks it. */
	private static void verifyMead(
		ClientGameTestContext context,
		TestDedicatedServerContext server,
		TestDedicatedServerConnection connection,
		BlockPos work,
		BlockPos stand
	) {
		server.runCommand("clear @a");
		server.runOnServer(minecraftServer -> {
			minecraftServer.overworld().setBlock(stand, Blocks.BREWING_STAND.defaultBlockState(), Block.UPDATE_ALL);
			Inventory inventory = HiveScene.player(minecraftServer).getInventory();
			List<ItemStack> stacks = List.of(
				new ItemStack(Items.BLAZE_POWDER),
				NectarProducts.honeyBottle(NectarProfile.DARK),
				new ItemStack(Items.WHEAT));
			for (int i = 0; i < stacks.size(); i++) {
				inventory.setItem(Inventory.getSelectionSize() + i, stacks.get(i));
			}
		});
		standBeforeWorkPlace(context, server, connection, stand);
		context.getInput().lookAt(stand);
		context.waitTicks(2);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(BrewingStandScreen.class);
		for (int i = 0; i < 3; i++) {
			MeadClientGameTest.shiftClick(context, MeadClientGameTest.MENU_INVENTORY + i);
		}

		ItemStack mead = NectarProducts.mead(NectarProfile.DARK, MeadStrength.BASE);
		context.waitFor(client -> ItemStack.matches(client.player.containerMenu.getSlot(0).getItem(), mead), 600);
		context.takeScreenshot("dedicated-mead-brewed");
		// Out of the stand into the empty inventory, which fills from the last hotbar slot.
		MeadClientGameTest.shiftClick(context, 0);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(null);
		context.getInput().pressKey(options -> options.keyHotbarSlots[Inventory.getSelectionSize() - 1]);
		lookAtSky(context, server, connection, work);
		assertInventory(context, server, mead);

		drink(context, connection, MobEffects.RESISTANCE);
		context.runOnClient(client -> {
			if (!client.player.hasEffect(MeadContent.TIPSY)) {
				throw new AssertionError("No tipsiness after the mead");
			}
		});
		assertInventory(context, server, new ItemStack(Items.GLASS_BOTTLE));
		context.takeScreenshot("dedicated-mead-drunk");
		server.runCommand("effect clear @a");
	}

	/** Places a honey cake and eats one slice of it. */
	private static void verifyHoneyCake(
		ClientGameTestContext context,
		TestDedicatedServerContext server,
		TestDedicatedServerConnection connection,
		BlockPos cake
	) {
		giveOnly(context, server, connection, new ItemStack(BeetasticBlocks.HONEY_CAKE_ITEM));
		standBeforeWorkPlace(context, server, connection, cake);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> client.level.getBlockState(cake).is(BeetasticBlocks.HONEY_CAKE));

		server.runOnServer(minecraftServer -> HiveScene.player(minecraftServer).getFoodData().setFoodLevel(10));
		context.waitFor(client -> client.player.getFoodData().getFoodLevel() == 10);
		context.getInput().lookAt(cake);
		context.waitTicks(2);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> client.level.getBlockState(cake).is(BeetasticBlocks.HONEY_CAKE)
			&& client.level.getBlockState(cake).getValue(CakeBlock.BITES) == 1
			&& client.player.getFoodData().getFoodLevel() == 13);
		connection.waitForServerboundPackets();
		HiveScene.sync(context, connection);
		context.takeScreenshot("dedicated-honey-cake");
	}

	private static void verifySilkTouch(
		ClientGameTestContext context,
		TestDedicatedServerContext server,
		TestDedicatedServerConnection connection,
		BlockPos work
	) {
		NectarBatch batch = HiveScene.batch(NectarProfile.CORNFLOWER, HiveScene.FULL);
		placeWorkHive(context, server, connection, work);
		server.runCommand("clear @a");
		server.runCommand("item replace entity @a hotbar.0 with diamond_axe[enchantments={\"minecraft:silk_touch\":1}]");
		context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
		HiveScene.sync(context, connection);

		context.getInput().holdKey(options -> options.keyAttack);
		context.waitFor(client -> client.level.getBlockState(work).isAir(), 200);
		context.getInput().releaseKey(options -> options.keyAttack);
		collectDrop(context, server, connection, Items.BEEHIVE);

		context.runOnClient(client -> assertHiveItem("client", find(client.player, Items.BEEHIVE), batch));
		server.runOnServer(minecraftServer -> assertHiveItem("server", find(HiveScene.player(minecraftServer), Items.BEEHIVE), batch));
		assertSameInventory(context, server);

		context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
		standBeforeWorkPlace(context, server, connection, work);
		context.runOnClient(client -> assertHiveItem("held", client.player.getMainHandItem(), batch));
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> client.level.getBlockState(work).is(Blocks.BEEHIVE));
		connection.waitForServerboundPackets();
		HiveScene.sync(context, connection);

		context.runOnClient(client -> HiveScene.assertShown(client, work, Blocks.BEEHIVE, WORK_HIVE));
		server.runOnServer(minecraftServer -> {
			BeehiveBlockEntity hive = HiveScene.hive(minecraftServer, work);
			if (!batch.equals(hive.getAttached(BeetasticAttachments.HIVE_NECTAR_BATCH))) {
				throw new AssertionError("The placed hive lost its batch: " + hive.getAttached(BeetasticAttachments.HIVE_NECTAR_BATCH));
			}
		});
		assertSameInventory(context, server);
		context.takeScreenshot("dedicated-hive-replaced");
	}

	/** Full hives and nests as items, to see in the screenshots what they look like. */
	private static void takeItemScreenshots(
		ClientGameTestContext context,
		TestDedicatedServerContext server,
		TestDedicatedServerConnection connection
	) {
		List<ItemStack> stacks = new ArrayList<>();
		// All hives first, so that they are in the order of the profiles from the start of the hotbar.
		for (Block block : List.of(Blocks.BEEHIVE, Blocks.BEE_NEST)) {
			for (NectarProfile profile : NectarProfile.values()) {
				ItemStack stack = new ItemStack(block);
				stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(BeehiveBlock.HONEY_LEVEL, HiveScene.FULL));
				stack.set(BeetasticComponents.NECTAR_BATCH, HiveScene.batch(profile, HiveScene.FULL));
				stacks.add(stack);
			}
		}

		server.runCommand("clear @a");
		server.runOnServer(minecraftServer -> {
			for (int slot = 0; slot < stacks.size(); slot++) {
				HiveScene.player(minecraftServer).getInventory().setItem(slot, stacks.get(slot).copy());
			}
		});
		HiveScene.sync(context, connection);

		context.getInput().pressKey(options -> options.keyInventory);
		context.waitTicks(5);
		context.takeScreenshot("dedicated-hive-items-inventory");
		context.setScreen(() -> null);

		// One at a time, as there can be more varieties than hotbar slots. The beehives come first.
		for (NectarProfile profile : NectarProfile.values()) {
			giveOnly(context, server, connection, stacks.get(profile.ordinal()));
			context.waitTicks(15);
			context.takeScreenshot("dedicated-hive-item-in-hand-" + profile.id().getPath());
		}
		server.runCommand("clear @a");
	}

	/** Moves the player onto the dropped stack and waits until it is picked up. */
	private static void collectDrop(
		ClientGameTestContext context,
		TestDedicatedServerContext server,
		TestDedicatedServerConnection connection,
		Item item
	) {
		context.waitTicks(20);
		server.runCommand("execute as @e[type=minecraft:item,limit=1] at @s run tp @a ~ ~ ~");
		context.waitFor(client -> !find(client.player, item).isEmpty(), 100);
		connection.waitForServerboundPackets();
		HiveScene.sync(context, connection);
	}

	private static ItemStack find(Player player, Item item) {
		return StreamSupport.stream(player.getInventory().spliterator(), false)
			.filter(stack -> stack.is(item))
			.findFirst()
			.orElse(ItemStack.EMPTY);
	}

	private static void assertHiveItem(String side, ItemStack stack, NectarBatch batch) {
		BlockItemStateProperties state = stack.get(DataComponents.BLOCK_STATE);
		if (!stack.is(Items.BEEHIVE)
			|| !batch.equals(stack.get(BeetasticComponents.NECTAR_BATCH))
			|| state == null
			|| !Integer.valueOf(HiveScene.FULL).equals(state.get(BeehiveBlock.HONEY_LEVEL))) {
			throw new AssertionError("Wrong hive item on the " + side + ": " + HiveTestSupport.describe(stack));
		}
	}

	// Serialised with each side's own registries: enchantment holders differ between client and server.
	private static List<String> inventory(Player player) {
		List<String> slots = new ArrayList<>();
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (!stack.isEmpty()) {
				slots.add(slot + ": " + ItemStack.CODEC
					.encodeStart(player.registryAccess().createSerializationContext(NbtOps.INSTANCE), stack)
					.getOrThrow());
			}
		}
		return slots;
	}

	private static void assertSameInventory(ClientGameTestContext context, TestDedicatedServerContext server) {
		List<String> onServer = server.computeOnServer(minecraftServer -> inventory(HiveScene.player(minecraftServer)));
		List<String> onClient = context.computeOnClient(client -> inventory(client.player));
		if (!onServer.equals(onClient)) {
			throw new AssertionError("Inventory mismatch, server " + onServer + ", client " + onClient);
		}
	}

	/** The inventory holds exactly these stacks, in any slots, and the client agrees. */
	private static void assertInventory(ClientGameTestContext context, TestDedicatedServerContext server, ItemStack... expected) {
		assertSameInventory(context, server);
		context.runOnClient(client -> {
			List<ItemStack> actual = StreamSupport.stream(client.player.getInventory().spliterator(), false)
				.filter(stack -> !stack.isEmpty())
				.toList();
			boolean matches = actual.size() == expected.length;
			for (ItemStack wanted : expected) {
				matches &= actual.stream().anyMatch(stack -> ItemStack.matches(stack, wanted));
			}
			if (!matches) {
				throw new AssertionError("Unexpected inventory: " + inventory(client.player));
			}
		});
	}

	private static void assertNoItemEntities(ClientGameTestContext context, TestDedicatedServerContext server) {
		server.runOnServer(minecraftServer -> {
			for (var entity : minecraftServer.overworld().getAllEntities()) {
				if (entity instanceof ItemEntity item) {
					throw new AssertionError("Item left on the server: " + item.getItem());
				}
			}
		});
		context.runOnClient(client -> {
			for (var entity : client.level.entitiesForRendering()) {
				if (entity instanceof ItemEntity item) {
					throw new AssertionError("Ghost item on the client: " + item.getItem());
				}
			}
		});
	}
}
