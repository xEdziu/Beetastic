package xedziu.beetastic.gametest;

import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.stream.Stream;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.resources.Identifier;

import xedziu.beetastic.Beetastic;

/** Screenshots of a toast and of the mod's entries in vanilla's husbandry tab, in Polish. */
public class AdvancementClientGameTest implements FabricClientGameTest {
	private static final List<String> NAMES =
		List.of("varietal_honey", "all_varieties", "moved_hive", "calm_night", "fire_honey", "dark_honey", "mead");
	private static final Identifier HUSBANDRY = Identifier.withDefaultNamespace("husbandry/root");

	@Override
	public void runTest(ClientGameTestContext context) {
		String language = context.computeOnClient(client -> client.getLanguageManager().getSelected());
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			HiveItemScene.setLanguage(context, "pl_pl");

			world.getServer().runCommand("advancement grant @a only beetastic:husbandry/all_varieties");
			context.waitTicks(20);
			context.takeScreenshot("advancement-toast-polish");

			// Our entries with their vanilla parents, without the rest of the tab.
			Stream.concat(
				Stream.of("minecraft:husbandry/safely_harvest_honey", "minecraft:husbandry/silk_touch_nest"),
				NAMES.stream().map(name -> Beetastic.id("husbandry/" + name).toString())
			).forEach(id -> world.getServer().runCommand("advancement grant @a only " + id));
			context.waitFor(client -> {
				ClientAdvancements advancements = client.getConnection().getAdvancements();
				return NAMES.stream().allMatch(name -> advancements.get(Beetastic.id("husbandry/" + name)) != null);
			});
			context.getInput().pressKey(options -> options.keyAdvancements);
			context.waitForScreen(AdvancementsScreen.class);
			context.runOnClient(client -> {
				ClientAdvancements advancements = client.getConnection().getAdvancements();
				advancements.setSelectedTab(advancements.get(HUSBANDRY), true);
			});
			context.runOnClient(client -> client.gui.toastManager().clear());
			// Away from every entry, whose description would cover the others.
			context.getInput().setCursorPos(0, 0);
			// The first frame of a tab centres it.
			context.waitTicks(2);
			// The entries are taller than the window: once from the first one down, once from the last one up.
			screenshotScrolled(context, "advancements-polish", false);
			screenshotScrolled(context, "advancements-polish-hive", true);
			context.getInput().pressKey(options -> options.keyAdvancements);
			context.waitForScreen(null);
		} finally {
			HiveItemScene.setLanguage(context, language);
		}
	}

	/** Scrolls the tab's 234 by 113 window to the top or the bottom of the mod's entries. */
	private static void screenshotScrolled(ClientGameTestContext context, String name, boolean bottom) {
		context.runOnClient(client -> {
			AdvancementsScreen screen = (AdvancementsScreen) client.gui.screen();
			ClientAdvancements advancements = client.getConnection().getAdvancements();
			List<AdvancementWidget> widgets = NAMES.stream().map(entry -> {
				AdvancementNode node = advancements.getTree().get(Beetastic.id("husbandry/" + entry));
				return screen.getAdvancementWidget(node);
			}).toList();
			IntSummaryStatistics x = widgets.stream().mapToInt(AdvancementWidget::getX).summaryStatistics();
			IntSummaryStatistics y = widgets.stream().mapToInt(AdvancementWidget::getY).summaryStatistics();
			// An entry is 28 by 26. The offsets are what puts the wanted part into the window.
			double left = 117 - (x.getMin() + x.getMax() + 28) / 2.0;
			double top = bottom ? 113 - 4 - (y.getMax() + 26) : 4 - y.getMin();
			// From the clamped top left corner; a scroll of one unit moves the tab by 16 pixels.
			screen.mouseScrolled(0, 0, 1000, 1000);
			screen.mouseScrolled(0, 0, left / 16, top / 16);
		});
		context.waitTicks(2);
		context.takeScreenshot(name);
	}
}
