package xedziu.beetastic.gametest;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import javax.imageio.ImageIO;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.SharedConstants;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadContent;

/** A variety is spread over code and resource files; this fails when one of them is forgotten. */
public class ProfileAssetsGameTest {
	private static final String ASSETS = "assets/beetastic/";
	private static final String ALL_VARIETIES = "data/beetastic/advancement/husbandry/all_varieties.json";
	// Added after "Taste every variety", which players who earned it keep, so it does not ask for these.
	static final Set<NectarProfile> NOT_IN_ALL_VARIETIES = Set.of(NectarProfile.DARK);

	@GameTest
	public void everyProfileIsComplete(GameTestHelper helper) {
		List<String> missing = new ArrayList<>();
		for (NectarProfile profile : NectarProfile.values()) {
			String name = profile.id().getPath();
			checkMeadFiles(missing, name);
			// Also wildflower honey names itself in the tooltip of a full hive item.
			List<String> keys = new ArrayList<>(List.of(
				profile.hiveTooltipTranslationKey(), MeadContent.translationKey(profile),
				profile.almanacTitleTranslationKey()));
			if (!profile.isWildflower()) {
				keys.add(profile.honeyBottleTranslationKey());
				keys.add(profile.honeycombTranslationKey());
				checkFiles(missing, name);
				if (!NOT_IN_ALL_VARIETIES.contains(profile)) {
					require(missing, ALL_VARIETIES, "criteria", "\"beetastic:nectar_profile\":\"beetastic:" + name + "\"");
				}
				if (profile.dripColor() == null) {
					missing.add(name + ": drip colour in NectarProfile");
				}
			}
			// Varieties without a status effect describe their drink in texts of the mod.
			profile.addDrinkTooltip(line -> {
				if (line.getContents() instanceof TranslatableContents text && text.getKey().startsWith("tooltip.beetastic.")) {
					keys.add(text.getKey());
				}
			}, SharedConstants.TICKS_PER_SECOND);

			for (String language : List.of("en_us", "pl_pl")) {
				String file = ASSETS + "lang/" + language + ".json";
				JsonObject translations = json(missing, file);
				keys.stream()
					.filter(key -> !translations.has(key))
					.forEach(key -> missing.add("key " + key + " in " + file));
			}
		}

		helper.assertTrue(missing.isEmpty(), "Incomplete honey varieties, missing: " + String.join("; ", missing));
		helper.succeed();
	}

	private static void checkMeadFiles(List<String> missing, String name) {
		checkPalette(missing, ASSETS + "textures/palettes/mead_" + name + ".png", 6);
		require(missing, "assets/minecraft/atlases/items.json", "sources",
			"\"beetastic_" + name + "\":\"beetastic:palettes/mead_" + name + "\"");
		// Wildflower is the fallback of the one item definition.
		require(missing, ASSETS + "items/mead.json", "model", "\"beetastic:item/" + name + "_mead\"");
		require(missing, ASSETS + "models/item/" + name + "_mead.json", "textures",
			"\"minecraft:item/ominous_bottle_beetastic_" + name + "\"");
	}

	private static void checkFiles(List<String> missing, String name) {
		require(missing, "data/beetastic/tags/block/nectar_sources/" + name + ".json", "values", null);
		checkPalette(missing, ASSETS + "textures/palettes/" + name + ".png", 16);
		for (String atlas : List.of("items", "blocks")) {
			String file = "assets/minecraft/atlases/" + atlas + ".json";
			require(missing, file, "sources", "\"beetastic_" + name + "\":\"beetastic:palettes/" + name + "\"");
		}
		for (String product : List.of("honey_bottle", "honeycomb")) {
			String item = name + "_" + product;
			require(missing, ASSETS + "items/" + item + ".json", "model", "\"beetastic:item/" + item + "\"");
			require(missing, ASSETS + "models/item/" + item + ".json", "textures",
				"\"minecraft:item/" + product + "_beetastic_" + name + "\"");
		}
	}

	/** The file must have the member, mentioning the given text unless it is null. */
	private static void require(List<String> missing, String file, String member, String text) {
		JsonElement value = json(missing, file).get(member);
		// A missing file is already reported as a whole.
		if (!missing.contains(file) && (value == null || text != null && !value.toString().contains(text))) {
			missing.add((text == null ? member : text) + " in " + file);
		}
	}

	private static void checkPalette(List<String> missing, String file, int colours) {
		Optional<Path> path = find(file);
		if (path.isEmpty()) {
			missing.add(file);
			return;
		}

		try (InputStream stream = Files.newInputStream(path.get())) {
			var image = ImageIO.read(stream);
			// One pixel for each colour of the palette key.
			if (image.getWidth() != colours || image.getHeight() != 1) {
				missing.add(colours + "x1 size of " + file);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** The parsed file of the mod, or an empty object after noting that it is missing. */
	private static JsonObject json(List<String> missing, String file) {
		Optional<Path> path = find(file);
		if (path.isEmpty()) {
			if (!missing.contains(file)) {
				missing.add(file);
			}
			return new JsonObject();
		}

		try (Reader reader = Files.newBufferedReader(path.get())) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	// Looks only in this mod: vanilla has atlas files at the same paths.
	private static Optional<Path> find(String file) {
		return FabricLoader.getInstance().getModContainer(Beetastic.MOD_ID).orElseThrow().findPath(file);
	}
}
