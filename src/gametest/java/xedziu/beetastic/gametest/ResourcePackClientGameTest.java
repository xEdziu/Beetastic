package xedziu.beetastic.gametest;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntBinaryOperator;

import javax.imageio.ImageIO;

import com.mojang.blaze3d.platform.NativeImage;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;

/**
 * Enables synthetic resource packs while hives are visible. The packs are generated at run time, so they contain
 * no Mojang art, only flat colours and the colours of the palette key.
 */
public class ResourcePackClientGameTest implements FabricClientGameTest {
	private static final String PREFIX = "beetastic-test-";
	private static final List<String> FRONTS = List.of("block/beehive_front_honey", "block/bee_nest_front_honey");
	private static final List<String> ITEMS = List.of("item/honey_bottle", "item/honeycomb");
	// Where each group starts in the palette key.
	private static final int COMB = 0;
	private static final int BOTTLE = 5;
	private static final int HIVE = 9;
	private static final int BACKGROUND = 0xFF3C783C;
	private static final int FOREIGN = 0xFF7828A0;

	@Override
	public void runTest(ClientGameTestContext context) {
		List<String> defaultPacks = context.computeOnClient(client -> List.copyOf(client.getResourcePackRepository().getSelectedIds()));
		int[] key = context.computeOnClient(client -> palette(client, "honey_key"));

		// a) only wood pixels differ; b) other honey colours; c) 32x32 with the vanilla honey colours.
		writeImages("wood", FRONTS, 16, (x, y) -> y >= 4 && y < 11 ? key[HIVE + y - 4] : BACKGROUND);
		writeImages("recoloured", FRONTS, 16, (x, y) -> y >= 4 && y < 11 ? FOREIGN + (y << 16) : BACKGROUND);
		writeImages("recoloured", ITEMS, 16, (x, y) -> x >= 3 && x < 13 && y >= 3 && y < 13 ? FOREIGN + (y << 16) : 0);
		writeImages("hires", FRONTS, 32, (x, y) -> y >= 8 && y < 22 ? key[HIVE + (y - 8) / 2] : (x % 2 == 0 ? BACKGROUND : FOREIGN));
		writeImages("hires", List.of("item/honey_bottle"), 32, (x, y) -> bordered(x, y) ? key[BOTTLE + y / 2 % 4] : 0);
		writeImages("hires", List.of("item/honeycomb"), 32, (x, y) -> bordered(x, y) ? key[COMB + y / 2 % 5] : 0);
		writeShape("shape", "beehive_honey", "beehive_front_honey");
		writeShape("shape", "bee_nest_honey", "bee_nest_front_honey");

		try (HiveScene.Camera camera = HiveScene.camera(context);
				TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			BlockPos origin = HiveScene.origin(world.getServer());
			world.getServer().runCommand("time set noon");
			HiveScene.aimAtHives(world.getServer(), origin);
			HiveScene.placeHives(world.getServer(), origin);
			check(context, world, origin, "vanilla", key);

			for (String pack : List.of("wood", "recoloured", "hires", "shape")) {
				select(context, defaultPacks, pack);
				check(context, world, origin, pack, key);
			}

			// Disabling the last pack brings the vanilla looks back.
			select(context, defaultPacks, null);
			check(context, world, origin, "disabled", key);
		} finally {
			select(context, defaultPacks, null);
		}
	}

	private static boolean bordered(int x, int y) {
		return x >= 6 && x < 26 && y >= 6 && y < 26;
	}

	private static void select(ClientGameTestContext context, List<String> defaultPacks, String pack) {
		CompletableFuture<Void> reload = context.computeOnClient(client -> {
			client.getResourcePackRepository().reload();
			List<String> selected = new ArrayList<>(defaultPacks);
			if (pack != null) {
				selected.add("file/" + PREFIX + pack);
			}
			client.getResourcePackRepository().setSelected(selected);
			if (!List.copyOf(client.getResourcePackRepository().getSelectedIds()).containsAll(selected)) {
				throw new AssertionError("Pack not selected: " + client.getResourcePackRepository().getAvailableIds());
			}
			return client.reloadResourcePacks();
		});
		context.waitFor(client -> reload.isDone() && client.gui.overlay() == null, 1200);
		reload.join();
	}

	/** Hives keep showing their variety, and every sprite is the pack's texture recoloured through the key. */
	private static void check(
		ClientGameTestContext context,
		TestSingleplayerContext world,
		BlockPos origin,
		String pack,
		int[] key
	) {
		HiveScene.verify(context, world.getConnection(), origin, HiveScene.COLUMNS, HiveScene.COLUMNS);
		context.takeScreenshot("resource-pack-" + pack);
		context.runOnClient(client -> {
			for (NectarProfile profile : NectarProfile.values()) {
				if (profile.isWildflower()) {
					continue;
				}
				String suffix = "_beetastic_" + profile.id().getPath();
				int[] colours = palette(client, profile.id().getPath());
				for (String texture : FRONTS) {
					assertRecoloured(client, AtlasIds.BLOCKS, texture, suffix, key, colours, pack);
				}
				for (String texture : ITEMS) {
					assertRecoloured(client, AtlasIds.ITEMS, texture, suffix, key, colours, pack);
				}
				// The items still point at the recoloured sprites.
				assertItemSprite(client, NectarProducts.honeyBottle(profile), "item/honey_bottle" + suffix);
				assertItemSprite(client, NectarProducts.honeycomb(profile, 1), "item/honeycomb" + suffix);
			}
			assertItemSprite(client, new ItemStack(Items.HONEY_BOTTLE), "item/honey_bottle");
			// Hive items keep their variety with the pack's model and textures.
			HiveItemScene.assertSprites(client);
			if (pack.equals("shape")) {
				assertPackShape(client, origin.offset(2, HiveScene.BEEHIVE_Y, 0));
				assertPackShape(client, origin.offset(2, HiveScene.BEE_NEST_Y, 0));
			}
		});
	}

	private static void assertRecoloured(
		Minecraft client,
		Identifier atlas,
		String texture,
		String suffix,
		int[] key,
		int[] colours,
		String pack
	) {
		NativeImage source = image(sprite(client, atlas, texture));
		NativeImage result = image(sprite(client, atlas, texture + suffix));
		if (source.getWidth() != result.getWidth() || source.getHeight() != result.getHeight()) {
			throw new AssertionError(pack + ": " + texture + suffix + " has another size than its source");
		}

		int changed = 0;
		for (int x = 0; x < source.getWidth(); x++) {
			for (int y = 0; y < source.getHeight(); y++) {
				int from = source.getPixel(x, y);
				int expected = from;
				for (int index = 0; index < key.length; index++) {
					if ((from >>> 24) != 0 && (from & 0xFFFFFF) == (key[index] & 0xFFFFFF)) {
						expected = (from & 0xFF000000) | (colours[index] & 0xFFFFFF);
					}
				}
				int actual = result.getPixel(x, y);
				if ((expected >>> 24) != 0 && expected != actual) {
					throw new AssertionError("%s: %s%s at %d,%d: expected %08X, got %08X"
						.formatted(pack, texture, suffix, x, y, expected, actual));
				}
				if ((from >>> 24) != 0 && from != actual) {
					changed++;
				}
			}
		}

		// Only the pack with its own honey colours leaves nothing to recolour.
		boolean keepsPackColours = pack.equals("recoloured");
		if (keepsPackColours != (changed == 0)) {
			throw new AssertionError(pack + ": " + texture + suffix + " has " + changed + " recoloured pixels");
		}
		int width = pack.equals("hires") ? 32 : 16;
		if (source.getWidth() != width) {
			throw new AssertionError(pack + ": " + texture + " is " + source.getWidth() + " wide, expected " + width);
		}
	}

	private static TextureAtlasSprite sprite(Minecraft client, Identifier atlas, String path) {
		TextureAtlasSprite sprite = client.getAtlasManager().getAtlasOrThrow(atlas).getSprite(Identifier.withDefaultNamespace(path));
		if (!sprite.contents().name().getPath().equals(path)) {
			throw new AssertionError("Missing sprite " + path + ", got " + sprite.contents().name());
		}
		return sprite;
	}

	private static NativeImage image(TextureAtlasSprite sprite) {
		try {
			Field field = SpriteContents.class.getDeclaredField("originalImage");
			field.setAccessible(true);
			return (NativeImage) field.get(sprite.contents());
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void assertItemSprite(Minecraft client, ItemStack stack, String path) {
		var state = new net.minecraft.client.renderer.item.ItemStackRenderState();
		client.getItemModelResolver().updateForTopItem(
			state, stack, net.minecraft.world.item.ItemDisplayContext.GUI, client.level, client.player, 0);
		Identifier sprite = state.pickParticleMaterial(net.minecraft.util.RandomSource.create()).sprite().contents().name();
		if (!sprite.getPath().equals(path) || sprite.equals(MissingTextureAtlasSprite.getLocation())) {
			throw new AssertionError("Item " + HiveTestSupport.describe(stack) + " uses " + sprite + ", expected " + path);
		}
	}

	/** The geometry of the pack is kept: six faces, 12 pixels high and inset on the sides. */
	private static void assertPackShape(Minecraft client, BlockPos pos) {
		float[] bounds = {1, 0, 0};
		int[] quads = {0};
		HiveScene.forEachQuad(client, pos, client.level.getBlockState(pos), (quad, sprite) -> {
			quads[0]++;
			for (int vertex = 0; vertex < 4; vertex++) {
				bounds[0] = Math.min(bounds[0], quad.x(vertex));
				bounds[1] = Math.max(bounds[1], quad.x(vertex));
				bounds[2] = Math.max(bounds[2], quad.y(vertex));
			}
		});
		if (quads[0] != 6 || bounds[0] != 0.125F || bounds[1] != 0.875F || bounds[2] != 0.75F) {
			throw new AssertionError("The model of the pack is not used: " + quads[0] + " quads, x " + bounds[0]
				+ ".." + bounds[1] + ", top " + bounds[2]);
		}
	}

	/** The colours of one of the mod's one-row palettes. */
	private static int[] palette(Minecraft client, String name) {
		Identifier id = Identifier.fromNamespaceAndPath("beetastic", "textures/palettes/" + name + ".png");
		try (InputStream stream = client.getResourceManager().open(id); NativeImage image = NativeImage.read(stream)) {
			int[] colours = new int[image.getWidth()];
			for (int x = 0; x < colours.length; x++) {
				colours[x] = image.getPixel(x, 0);
			}
			return colours;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void writeImages(String pack, List<String> textures, int size, IntBinaryOperator argb) {
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		for (int x = 0; x < size; x++) {
			for (int y = 0; y < size; y++) {
				image.setRGB(x, y, argb.applyAsInt(x, y));
			}
		}
		for (String texture : textures) {
			try {
				ImageIO.write(image, "png", file(pack, "assets/minecraft/textures/" + texture + ".png").toFile());
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
	}

	/** Replaces a full-hive model with a smaller box that uses the same front texture. */
	private static void writeShape(String pack, String model, String front) {
		String faces = """
			"north": {"texture": "#front"}, "south": {"texture": "#side"}, "east": {"texture": "#side"},
			"west": {"texture": "#side"}, "up": {"texture": "#side"}, "down": {"texture": "#side"}""";
		write(file(pack, "assets/minecraft/models/block/" + model + ".json"), """
			{
				"parent": "minecraft:block/block",
				"textures": {
					"front": "minecraft:block/%s",
					"side": "minecraft:block/beehive_side",
					"particle": "minecraft:block/beehive_side"
				},
				"elements": [{"from": [2, 0, 2], "to": [14, 12, 14], "faces": {%s}}]
			}
			""".formatted(front, faces));
	}

	/** A file in a folder pack, creating the pack's metadata on the way. */
	private static Path file(String pack, String path) {
		Path root = FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve(PREFIX + pack);
		Path file = root.resolve(path);
		try {
			Files.createDirectories(file.getParent());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		write(root.resolve("pack.mcmeta"), """
			{"pack": {"description": "Beetastic test pack", "min_format": 88, "max_format": 88}}
			""");
		return file;
	}

	private static void write(Path file, String content) {
		try {
			Files.writeString(file, content);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
