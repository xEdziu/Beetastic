package xedziu.beetastic.gametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.mojang.blaze3d.platform.Window;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.almanac.AlmanacItem;
import xedziu.beetastic.client.almanac.AlmanacScreen;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadStrength;

/** The almanac opens as a book whose pages fit, say what each variety does and lead where the contents point. */
public class AlmanacClientGameTest implements FabricClientGameTest {
	// Listed here independently of the flower tags, so that a mistake there shows.
	private static final Map<NectarProfile, Block> FLOWERS = Map.of(
		NectarProfile.DANDELION, Blocks.DANDELION,
		NectarProfile.CORNFLOWER, Blocks.CORNFLOWER,
		NectarProfile.POPPY, Blocks.POPPY,
		NectarProfile.ORCHID, Blocks.BLUE_ORCHID,
		NectarProfile.ALLIUM, Blocks.ALLIUM,
		NectarProfile.DAISY, Blocks.OXEYE_DAISY,
		NectarProfile.SUNFLOWER, Blocks.SUNFLOWER,
		NectarProfile.DARK, Blocks.WITHER_ROSE
	);
	// Intro, choosing, two of contents, harvest, brewing, tipsiness and cake, besides a page for each variety.
	private static final int PAGES = 8 + NectarProfile.values().length;
	private static final int CONTENTS = 2;
	private static final int HONEYS = 3;
	// The order of the varieties' pages, right after the second page of contents.
	private static final int FIRST_VARIETY = HONEYS + 1;
	/** More than fit on one page together with the rest of a variety. */
	private static final List<String> ADDED_FLOWERS = List.of(
		"azure_bluet", "red_tulip", "orange_tulip", "white_tulip", "pink_tulip", "lily_of_the_valley", "torchflower");

	@Override
	public void runTest(ClientGameTestContext context) {
		String language = context.computeOnClient(client -> client.getLanguageManager().getSelected());
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			give(context, world);

			for (String code : List.of("pl_pl", "en_us")) {
				HiveItemScene.setLanguage(context, code);
				open(context);
				context.runOnClient(AlmanacClientGameTest::assertPages);
				followLinks(context, CONTENTS);
				followLinks(context, HONEYS);
				takePages(context, code);
				context.setScreen(() -> null);
				context.waitForScreen(null);
			}

			HiveItemScene.setLanguage(context, language);
			takeIcon(context, world);
			addFlowers(context, world);
		}
		HiveItemScene.setLanguage(context, language);
	}

	private static void give(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory()
			.setItem(0, new ItemStack(AlmanacItem.BEEKEEPERS_ALMANAC)));
		context.waitFor(client -> client.player.getInventory().getItem(0).is(AlmanacItem.BEEKEEPERS_ALMANAC));
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
	}

	/** By using the held almanac, as a player does. */
	private static void open(ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(AlmanacScreen.class);
	}

	private static List<Component> pages(Minecraft client) {
		return ((AlmanacScreen) client.gui.screen()).pages();
	}

	private static void assertPages(Minecraft client) {
		List<Component> pages = pages(client);
		List<String> texts = pages.stream().map(Component::getString).toList();
		Beetastic.LOGGER.info("Almanac in {}: {}", client.getLanguageManager().getSelected(),
			IntStream.range(0, texts.size())
				.mapToObj(page -> "\n--- page " + (page + 1) + " (" + lines(client, pages.get(page)).size() + " lines)\n"
					+ String.join("\n", lines(client, pages.get(page))))
				.collect(Collectors.joining()));

		for (int page = 0; page < pages.size(); page++) {
			check(lines(client, pages.get(page)).size() <= 14, "page " + (page + 1) + " does not fit: " + texts.get(page));
			String text = texts.get(page);
			check(!text.contains("beetastic.") && !text.contains("minecraft.") && !text.contains("%"),
				"raw text on page " + (page + 1) + ": " + text);
		}
		// One page for each thing: nothing spilled onto another one.
		check(pages.size() == PAGES, "expected " + PAGES + " pages, got " + pages.size());

		for (NectarProfile profile : NectarProfile.values()) {
			String text = texts.get(FIRST_VARIETY + profile.ordinal());
			assertContains(text, Component.translatable(profile.almanacTitleTranslationKey()).getString());
			if (!profile.isWildflower()) {
				assertContains(text, FLOWERS.get(profile).getName().getString());
			}
			// The line under the name of the bottle and of the mead: what drinking them does.
			List<String> honey = HiveItemScene.tooltip(client, NectarProducts.honeyBottle(profile));
			if (!profile.isWildflower() && honey.size() > 1) {
				assertContains(text, honey.get(1));
			}
			assertContains(
				text, HiveItemScene.tooltip(client, NectarProducts.mead(profile, MeadStrength.BASE)).get(1));
		}
	}

	/** What the book screen shows of a page, line by line. */
	private static List<String> lines(Minecraft client, Component page) {
		return client.font.split(page, 114).stream().map(AlmanacClientGameTest::string).toList();
	}

	private static String string(FormattedCharSequence line) {
		StringBuilder string = new StringBuilder();
		line.accept((index, style, codePoint) -> {
			string.appendCodePoint(codePoint);
			return true;
		});
		return string.toString();
	}

	/** Clicks every link of a contents page and expects the page with that title. */
	private static void followLinks(ClientGameTestContext context, int contents) {
		List<Integer> links = context.computeOnClient(client -> {
			List<String> lines = lines(client, pages(client).get(contents));
			// Under the title and the blank line.
			return IntStream.range(2, lines.size()).boxed().toList();
		});
		check(!links.isEmpty(), "no links on page " + (contents + 1));
		for (int line : links) {
			String title = context.computeOnClient(client -> {
				((AlmanacScreen) client.gui.screen()).setPage(contents);
				return lines(client, pages(client).get(contents)).get(line);
			});
			context.waitTick();
			click(context, line);
			context.runOnClient(client -> {
				int page = currentPage((AlmanacScreen) client.gui.screen());
				check(page != contents && lines(client, pages(client).get(page)).getFirst().equals(title),
					"the link " + title + " led to page " + (page + 1));
			});
		}
	}

	/** On the start of a line of the open page. */
	private static void click(ClientGameTestContext context, int line) {
		double[] cursor = context.computeOnClient(client -> {
			Window window = client.getWindow();
			// Where vanilla's book screen writes its text.
			double x = (window.getGuiScaledWidth() - 192) / 2 + 36 + 4;
			double y = 2 + 30 + line * 9 + 4;
			return new double[] {
				x * window.getScreenWidth() / window.getGuiScaledWidth(),
				y * window.getScreenHeight() / window.getGuiScaledHeight()
			};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
		context.getInput().pressMouse(0);
		context.waitTick();
	}

	private static int currentPage(BookViewScreen screen) {
		try {
			Field field = BookViewScreen.class.getDeclaredField("currentPage");
			field.setAccessible(true);
			return field.getInt(screen);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void takePages(ClientGameTestContext context, String language) {
		context.getInput().setCursorPos(0, 0);
		int count = context.computeOnClient(client -> pages(client).size());
		for (int page = 0; page < count; page++) {
			int shown = page;
			context.runOnClient(client -> ((AlmanacScreen) client.gui.screen()).setPage(shown));
			context.waitTicks(2);
			context.takeScreenshot("almanac-%s-%02d".formatted(language, page + 1));
		}
	}

	/** Next to the vanilla books it has to be told apart from. */
	private static void takeIcon(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			Inventory inventory = server.getPlayerList().getPlayers().getFirst().getInventory();
			List<ItemStack> books = new ArrayList<>(List.of(new ItemStack(AlmanacItem.BEEKEEPERS_ALMANAC)));
			for (var book : List.of(Items.BOOK, Items.WRITABLE_BOOK, Items.WRITTEN_BOOK, Items.KNOWLEDGE_BOOK,
				Items.ENCHANTED_BOOK)) {
				books.add(new ItemStack(book));
			}
			for (int slot = 0; slot < books.size(); slot++) {
				inventory.setItem(slot, books.get(slot));
			}
		});
		context.waitFor(client -> client.player.getInventory().getItem(5).is(Items.ENCHANTED_BOOK));
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(5);
		context.takeScreenshot("almanac-icon");
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(null);
	}

	/**
	 * A data pack that gives a variety more flowers shows in the almanac, and the variety takes a second page without
	 * breaking the contents.
	 */
	private static void addFlowers(ClientGameTestContext context, TestSingleplayerContext world) {
		give(context, world);
		Path pack = world.getWorldSave().getSaveDirectory().resolve("datapacks/beetastic_flowers");
		int format = SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA).major();
		write(pack.resolve("pack.mcmeta"), """
			{"pack": {"description": "Beetastic test flowers", "min_format": %d, "max_format": %d}}
			""".formatted(format, format));
		write(pack.resolve("data/beetastic/tags/block/nectar_sources/dandelion.json"), "{\"values\": [%s]}".formatted(
			ADDED_FLOWERS.stream().map(flower -> "\"minecraft:" + flower + "\"").collect(Collectors.joining(", "))));
		world.getServer().runCommand("reload");
		context.waitFor(client -> Blocks.TORCHFLOWER.defaultBlockState()
			.is(NectarProfile.DANDELION.flowerTag()), 600);

		open(context);
		context.runOnClient(client -> {
			List<Component> pages = pages(client);
			int first = FIRST_VARIETY + NectarProfile.DANDELION.ordinal();
			String text = pages.get(first).getString() + "\n" + pages.get(first + 1).getString();
			assertContains(text, Blocks.DANDELION.getName().getString());
			assertContains(text, Blocks.TORCHFLOWER.getName().getString());
			check(pages.size() == PAGES + 1, "expected one page more, got " + pages.size());
			check(pages.stream().allMatch(page -> lines(client, page).size() <= 14), "a page does not fit");
		});
		followLinks(context, HONEYS);
		context.setScreen(() -> null);
		context.waitForScreen(null);
	}

	private static void write(Path file, String content) {
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, content);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void assertContains(String text, String part) {
		check(text.contains(part), "\"" + part + "\" is missing in: " + text);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
