package xedziu.beetastic.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.renderer.v1.sprite.SpriteFinder;
import net.fabricmc.fabric.impl.client.renderer.LayerRenderStateExtension;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import xedziu.beetastic.client.mixin.ItemStackRenderStateAccessor;
import xedziu.beetastic.component.BeetasticComponents;
import xedziu.beetastic.honey.NectarBatch;
import xedziu.beetastic.honey.NectarProfile;

/** Hive items in the inventory, in hand, dropped and framed, and the checks of what they show. */
final class HiveItemScene {
	private static final int FULL = HiveScene.FULL;
	private static final Map<NectarProfile, String> POLISH = Map.ofEntries(
		Map.entry(NectarProfile.DANDELION, "mniszkowa"),
		Map.entry(NectarProfile.CORNFLOWER, "chabrowa"),
		Map.entry(NectarProfile.POPPY, "makowa"),
		Map.entry(NectarProfile.ORCHID, "orchideowa"),
		Map.entry(NectarProfile.ALLIUM, "czosnkowa"),
		Map.entry(NectarProfile.DAISY, "margaretkowa"),
		Map.entry(NectarProfile.SUNFLOWER, "słonecznikowa"),
		Map.entry(NectarProfile.DARK, "ciemna")
	);
	// The order is the column order in the inventory and in the frames. POLISH must be declared above.
	private static final List<Sample> BEEHIVES = samples(Blocks.BEEHIVE);
	private static final List<Sample> BEE_NESTS = samples(Blocks.BEE_NEST);
	private static final int VANILLA = 0;
	private static final int DANDELION = 1;
	private static final int CORNFLOWER = 2;

	private HiveItemScene() {
	}

	/** Every sample shows its texture in all display contexts and only differing looks get differing identities. */
	static void assertSprites(Minecraft client) {
		for (List<Sample> samples : List.of(BEEHIVES, BEE_NESTS)) {
			List<Object> identities = new ArrayList<>();
			for (Sample sample : samples) {
				for (ItemDisplayContext displayContext : ItemDisplayContext.values()) {
					if (displayContext == ItemDisplayContext.NONE) {
						continue;
					}
					List<String> fronts = resolve(client, sample.stack, displayContext).fronts;
					if (!fronts.equals(List.of(sample.front))) {
						throw new AssertionError(HiveTestSupport.describe(sample.stack) + " in " + displayContext
							+ ": expected " + sample.front + ", got " + fronts);
					}
				}
				identities.add(resolve(client, sample.stack, ItemDisplayContext.GUI).identity);
			}

			for (int first = 0; first < samples.size(); first++) {
				for (int second = first + 1; second < samples.size(); second++) {
					boolean sameLook = samples.get(first).front.equals(samples.get(second).front);
					// The level 4 hive uses another model, so it differs from the full vanilla-looking ones.
					if (!sameLook && identities.get(first).equals(identities.get(second))) {
						throw new AssertionError("The GUI would draw one icon for " + samples.get(first).front
							+ " and " + samples.get(second).front);
					}
				}
			}
		}
	}

	/** Takes the screenshots; leaves the player a spectator. */
	static void verify(ClientGameTestContext context, TestSingleplayerContext world, BlockPos origin) {
		BlockPos base = origin.offset(30, 0, 0);
		context.runOnClient(HiveItemScene::assertSprites);
		context.runOnClient(client -> assertTooltips(client, Sample::englishHoney));
		build(world, base);
		verifyWorld(context, world);
		verifyInventory(context, world);
		verifyPolishTooltips(context, world);
		verifyHands(context, world, base);
	}

	/** Each tooltip is vanilla's, followed by the honey line of the samples that have one. */
	private static void assertTooltips(Minecraft client, Function<Sample, String> honeyLine) {
		for (List<Sample> samples : List.of(BEEHIVES, BEE_NESTS)) {
			for (Sample sample : samples) {
				ItemStack vanilla = sample.stack.copy();
				vanilla.remove(BeetasticComponents.NECTAR_BATCH);
				List<String> expected = new ArrayList<>(tooltip(client, vanilla));
				if (honeyLine.apply(sample) != null) {
					expected.add(honeyLine.apply(sample));
				}
				assertTooltip(client, sample.stack, expected);

				ItemStack hidden = sample.stack.copy();
				hidden.set(
					DataComponents.TOOLTIP_DISPLAY,
					TooltipDisplay.DEFAULT.withHidden(BeetasticComponents.NECTAR_BATCH, true)
				);
				assertTooltip(client, hidden, tooltip(client, vanilla));
			}
		}
	}

	private static void assertTooltip(Minecraft client, ItemStack stack, List<String> expected) {
		List<String> actual = tooltip(client, stack);
		if (!actual.equals(expected)) {
			throw new AssertionError(HiveTestSupport.describe(stack) + ": expected " + expected + ", got " + actual);
		}
	}

	static List<String> tooltip(Minecraft client, ItemStack stack) {
		return stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL)
			.stream()
			.map(Component::getString)
			.toList();
	}

	/** Checks the Polish lines and shows one of them over the open inventory, then returns to the old language. */
	private static void verifyPolishTooltips(ClientGameTestContext context, TestSingleplayerContext world) {
		String language = context.computeOnClient(client -> client.getLanguageManager().getSelected());
		setLanguage(context, "pl_pl");
		context.runOnClient(client -> assertTooltips(client, Sample::polishHoney));

		openInventory(context);
		// The dandelion bee nest sits in the second row of the main inventory; the inventory is 176 by 166.
		hoverSlot(context, 18 + DANDELION, 176, 166);
		context.takeScreenshot("hive-tooltip-polish");
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(null);
		setLanguage(context, language);
	}

	/** Puts the cursor on a slot of the open screen, whose centred panel has the given size. */
	static void hoverSlot(ClientGameTestContext context, int index, int panelWidth, int panelHeight) {
		double[] cursor = context.computeOnClient(client -> {
			AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) client.gui.screen();
			Slot slot = screen.getMenu().getSlot(index);
			Window window = client.getWindow();
			// A slot is 16 wide.
			double x = (window.getGuiScaledWidth() - panelWidth) / 2 + slot.x + 8;
			double y = (window.getGuiScaledHeight() - panelHeight) / 2 + slot.y + 8;
			return new double[] {
				x * window.getScreenWidth() / window.getGuiScaledWidth(),
				y * window.getScreenHeight() / window.getGuiScaledHeight()
			};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
		context.waitTicks(5);
	}

	// Reloads only the translations, which is much quicker than reloading all resources.
	static void setLanguage(ClientGameTestContext context, String code) {
		context.runOnClient(client -> {
			client.getLanguageManager().setSelected(code);
			client.getLanguageManager().onResourceManagerReload(client.getResourceManager());
		});
	}

	private static void openInventory(ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
	}

	/** A wall of item frames with the dropped items in front of it, on a stone floor. */
	private static void build(TestSingleplayerContext world, BlockPos base) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (int x = -1; x <= BEEHIVES.size(); x++) {
				for (int z = -6; z <= 0; z++) {
					level.setBlock(base.offset(x, -1, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
				}
				for (int y = 0; y <= 3; y++) {
					level.setBlock(base.offset(x, y, 0), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_ALL);
				}
			}

			for (int row = 0; row < 2; row++) {
				List<Sample> samples = row == 0 ? BEEHIVES : BEE_NESTS;
				for (int column = 0; column < samples.size(); column++) {
					// The camera looks south, so +x is to the left.
					int x = samples.size() - 1 - column;
					ItemFrame frame = new ItemFrame(level, base.offset(x, 2 - row, -1), Direction.NORTH);
					frame.setItem(samples.get(column).stack.copy(), false);
					level.addFreshEntity(frame);

					ItemEntity dropped = new ItemEntity(
						level,
						base.getX() + x + 0.5,
						base.getY() + 0.1,
						base.getZ() - 1.5 - row,
						samples.get(column).stack.copy(),
						0,
						0,
						0
					);
					dropped.setNoGravity(true);
					dropped.setNeverPickUp();
					level.addFreshEntity(dropped);
				}
			}
		});
		world.getServer().runCommand("gamemode spectator @a");
		// The wider the wall, the farther the camera: it has to show the whole nearest row, 2.5 blocks in front of it.
		world.getServer().runCommand("tp @a %s %s %s 0 12".formatted(
			base.getX() + BEEHIVES.size() / 2.0, base.getY() + 1.6, base.getZ() - 2.5 - BEEHIVES.size() * 0.8));
	}

	// Dropped items spin, so a second shot half a turn later shows the sides hidden in the first one.
	private static void verifyWorld(ClientGameTestContext context, TestSingleplayerContext world) {
		HiveScene.sync(context, world.getConnection());
		context.takeScreenshot("hive-items-world");
		context.waitTicks(63);
		context.takeScreenshot("hive-items-world-turned");
	}

	private static void verifyInventory(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			Inventory inventory = HiveScene.player(server).getInventory();
			inventory.clearContent();
			int row = Inventory.getSelectionSize();
			for (int column = 0; column < BEEHIVES.size(); column++) {
				// Beehives in the first row of the main inventory and nests under them. What does not fit in a row goes to
				// the next such pair of rows, the second row of which is the hotbar.
				int beehive = (row + 2 * row * (column / row) + column % row) % Inventory.INVENTORY_SIZE;
				inventory.setItem(beehive, BEEHIVES.get(column).stack.copy());
				inventory.setItem((beehive + row) % Inventory.INVENTORY_SIZE, BEE_NESTS.get(column).stack.copy());
			}
		});
		world.getServer().runCommand("gamemode survival @a");
		context.waitFor(client -> !client.player.hasInfiniteMaterials() && !client.player.getInventory().getItem(9).isEmpty());
		openInventory(context);
		// Keeps tooltips off the icons.
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(5);
		context.takeScreenshot("hive-items-inventory");
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(null);
	}

	/** Both hands at once, so that one shot compares two looks. */
	private static void verifyHands(ClientGameTestContext context, TestSingleplayerContext world, BlockPos base) {
		// Turned away from the wall, so the camera in front of the player stays clear of the dropped items.
		world.getServer().runCommand("tp @a %s %s %s 180 0".formatted(base.getX() + 2.5, base.getY(), base.getZ() - 5.5));
		ChatVisiblity chat = context.computeOnClient(client -> client.options.chatVisibility().get());
		int fov = context.computeOnClient(client -> client.options.fov().get());
		context.runOnClient(client -> client.options.chatVisibility().set(ChatVisiblity.HIDDEN));
		HiveScene.showHud(context, true);
		for (List<Sample> samples : List.of(BEEHIVES, BEE_NESTS)) {
			String name = samples == BEEHIVES ? "beehive" : "bee-nest";
			// The main hand shows more of its item, so each variety gets a turn there.
			takeHandShots(context, world, samples.get(DANDELION), samples.get(CORNFLOWER), name + "-dandelion", fov);
			takeHandShots(context, world, samples.get(CORNFLOWER), samples.get(VANILLA), name + "-cornflower", fov);
		}
		context.runOnClient(client -> {
			client.options.fov().set(fov);
			client.options.chatVisibility().set(chat);
		});
		HiveScene.showHud(context, false);
		world.getServer().runOnServer(server -> HiveScene.player(server).getInventory().clearContent());
		world.getServer().runCommand("gamemode spectator @a");
	}

	private static void takeHandShots(
		ClientGameTestContext context,
		TestSingleplayerContext world,
		Sample main,
		Sample off,
		String name,
		int sceneFov
	) {
		// The hand is framed for the default field of view.
		context.runOnClient(client -> client.options.fov().set(70));
		hold(context, world, main.stack, off.stack);
		context.takeScreenshot("hive-items-hand-" + name);
		context.runOnClient(client -> {
			client.options.fov().set(sceneFov);
			client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		});
		context.waitTicks(5);
		context.takeScreenshot("hive-items-hand-" + name + "-third-person");
		context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
	}

	private static void hold(ClientGameTestContext context, TestSingleplayerContext world, ItemStack main, ItemStack off) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = HiveScene.player(server);
			player.getInventory().clearContent();
			player.getInventory().setItem(0, main.copy());
			player.getInventory().setItem(Inventory.SLOT_OFFHAND, off.copy());
		});
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
		world.getConnection().waitForClientboundPackets();
		// Long enough for the swap animation and the item name to settle.
		context.waitTicks(20);
	}

	/** What the item model resolves to: the front textures of its quads and the key of the GUI cache. */
	private static Resolved resolve(Minecraft client, ItemStack stack, ItemDisplayContext displayContext) {
		TrackingItemStackRenderState state = new TrackingItemStackRenderState();
		client.getItemModelResolver().updateForTopItem(state, stack, displayContext, client.level, client.player, 0);
		ItemStackRenderStateAccessor layers = (ItemStackRenderStateAccessor) state;
		SpriteFinder sprites = client.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).spriteFinder();
		List<String> fronts = new ArrayList<>();
		for (int index = 0; index < layers.beetastic$getActiveLayerCount(); index++) {
			var layer = layers.beetastic$getLayers()[index];
			for (BakedQuad quad : layer.prepareQuadList()) {
				fronts.add(quad.materialInfo().sprite().contents().name().getPath());
			}
			// Recoloured quads live in the mesh, which only Fabric's implementation exposes.
			var mesh = ((LayerRenderStateExtension) layer).fabric_getMutableMesh();
			if (mesh != null) {
				mesh.forEachMutable(quad -> fronts.add(sprites.find(quad).contents().name().getPath()));
			}
		}
		fronts.removeIf(sprite -> !sprite.contains("_front"));
		return new Resolved(fronts, state.getModelIdentity());
	}

	private static List<Sample> samples(Block block) {
		String name = block == Blocks.BEEHIVE ? "block/beehive_front" : "block/bee_nest_front";
		NectarProfile wildflower = NectarProfile.WILDFLOWER;
		NectarProfile dandelion = NectarProfile.DANDELION;
		NectarProfile cornflower = NectarProfile.CORNFLOWER;
		List<Sample> samples = new ArrayList<>();
		samples.add(new Sample(stack(block, FULL, null), name + "_honey", null, null));
		// The varieties in their order, so dandelion and cornflower keep the columns named above.
		for (NectarProfile profile : NectarProfile.values()) {
			if (!profile.isWildflower()) {
				String variety = profile.id().getPath();
				samples.add(new Sample(
					stack(block, FULL, HiveScene.batch(profile, FULL)),
					name + "_honey_beetastic_" + variety,
					"Variety: " + Character.toUpperCase(variety.charAt(0)) + variety.substring(1),
					"Odmiana: " + POLISH.get(profile)
				));
			}
		}
		// No variety reaches the dominance threshold.
		samples.add(new Sample(
			stack(block, FULL, HiveTestSupport.batch(dandelion, dandelion, cornflower, cornflower, wildflower)),
			name + "_honey",
			"Variety: Wildflower",
			"Odmiana: wielokwiatowa"
		));
		samples.add(new Sample(stack(block, FULL - 1, HiveScene.batch(cornflower, FULL - 1)), name, null, null));
		return List.copyOf(samples);
	}

	/** A hive item as silk touch drops it. */
	private static ItemStack stack(Block block, int honeyLevel, NectarBatch batch) {
		ItemStack stack = new ItemStack(block);
		stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(BeehiveBlock.HONEY_LEVEL, honeyLevel));
		if (batch != null) {
			stack.set(BeetasticComponents.NECTAR_BATCH, batch);
		}
		return stack;
	}

	/** The honey lines are null when the tooltip stays vanilla. */
	private record Sample(ItemStack stack, String front, String englishHoney, String polishHoney) {
	}

	private record Resolved(List<String> fronts, Object identity) {
	}
}
