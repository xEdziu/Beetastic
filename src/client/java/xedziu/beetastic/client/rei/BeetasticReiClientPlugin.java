package xedziu.beetastic.client.rei;

import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.plugin.client.BuiltinClientPlugin;

import xedziu.beetastic.mead.MeadBrewing;

/**
 * Shows mead brewing in REI's own brewing category. Only the {@code rei_client} entrypoint may refer to this class,
 * so that the mod works without REI.
 */
public class BeetasticReiClientPlugin implements REIClientPlugin {
	@Override
	public void registerDisplays(DisplayRegistry registry) {
		for (MeadBrewing.Recipe recipe : MeadBrewing.recipes()) {
			BuiltinClientPlugin.getInstance().registerBrewingRecipe(
				EntryIngredients.of(recipe.input()),
				EntryIngredients.of(recipe.ingredient()),
				EntryIngredients.of(recipe.output())
			);
		}
	}
}
