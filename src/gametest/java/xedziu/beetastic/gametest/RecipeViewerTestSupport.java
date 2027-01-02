package xedziu.beetastic.gametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadEffects;
import xedziu.beetastic.mead.MeadStrength;

/** What the tests of the recipe viewer plugins expect of any viewer. Refers to no viewer's classes. */
final class RecipeViewerTestSupport {
	private RecipeViewerTestSupport() {
	}

	// Listed here independently of the code the plugins use, so that a mistake there shows.
	/** Every brewing recipe of the mod, each written as by {@link #line}. */
	static List<String> expectedBrewing() {
		List<String> expected = new ArrayList<>();
		for (NectarProfile profile : NectarProfile.values()) {
			ItemStack honey = NectarProducts.honeyBottle(profile);
			ItemStack base = NectarProducts.mead(profile, MeadStrength.BASE);
			expected.add(line(honey, new ItemStack(Items.WHEAT), base));
			for (MeadStrength strength : MeadEffects.strengths(profile)) {
				if (strength != MeadStrength.BASE) {
					ItemStack ingredient = new ItemStack(strength == MeadStrength.LONG ? Items.REDSTONE : Items.GLOWSTONE_DUST);
					expected.add(line(base, ingredient, NectarProducts.mead(profile, strength)));
				}
			}
		}
		check(expected.size() == 19, "expected 19 recipes, the test lists " + expected.size());
		return expected;
	}

	static String line(ItemStack input, ItemStack ingredient, ItemStack output) {
		return HiveTestSupport.describe(input) + " + " + HiveTestSupport.describe(ingredient)
			+ " = " + HiveTestSupport.describe(output);
	}

	/** Fails unless the recipes, written as by {@link #line}, are the mod's, each once. */
	static void assertBrewing(List<String> actual) {
		List<String> expected = expectedBrewing();
		check(actual.stream().sorted().toList().equals(expected.stream().sorted().toList()),
			"brewing recipes: expected " + expected + ", got " + actual);
	}

	/** Fails unless every honey bottle, honeycomb and mead is listed once, and nothing else of those items is. */
	static void assertListedOnce(List<ItemStack> listed, String viewer) {
		// Wildflower honey and honeycomb are the vanilla items.
		List<ItemStack> expected = Arrays.stream(NectarProfile.values())
			.flatMap(profile -> Stream.concat(
				Stream.of(NectarProducts.honeyBottle(profile), NectarProducts.honeycomb(profile, 1)),
				MeadEffects.strengths(profile).stream().map(strength -> NectarProducts.mead(profile, strength))
			))
			.toList();
		for (ItemStack stack : expected) {
			long matches = listed.stream().filter(other -> ItemStack.matches(other, stack)).count();
			check(matches == 1, HiveTestSupport.describe(stack) + " is listed " + matches + " times");
		}
		long total = listed.stream()
			.filter(stack -> expected.stream().anyMatch(other -> stack.is(other.getItem())))
			.count();
		check(total == expected.size(), "expected " + expected.size() + " honey, comb and mead entries, got " + total);
		Beetastic.LOGGER.info("{} lists {} honey bottle, honeycomb and mead entries", viewer, total);
	}

	/**
	 * Recipe viewers catch what a plugin throws and drop what they cannot show, and only say so in the log.
	 *
	 * @param started a part of a line the viewer always logs, which shows that this is the log it writes to
	 * @param pluginPackage the package of the mod's plugin, which no stack trace may name
	 * @param failure a part of the viewer's messages about a failing plugin, which need not name the mod
	 */
	static void assertNoPluginErrors(ClientGameTestContext context, String started, String pluginPackage, String failure) {
		List<String> log;
		try {
			log = Files.readAllLines(
				context.computeOnClient(client -> client.gameDirectory.toPath()).resolve("logs/latest.log"),
				StandardCharsets.UTF_8
			);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		check(log.stream().anyMatch(line -> line.contains(started)), "the log has no line with: " + started);
		List<String> errors = log.stream()
			.filter(line -> line.contains(pluginPackage)
				|| (line.contains("/ERROR]") || line.contains("/WARN]"))
					&& (line.contains("beetastic") || line.contains("Beetastic") || line.contains(failure)))
			.toList();
		check(errors.isEmpty(), "plugin errors in the log: " + errors);
	}

	static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
