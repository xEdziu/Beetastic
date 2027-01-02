package xedziu.beetastic.client.jei;

import java.util.ArrayList;
import java.util.List;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.vanilla.IJeiBrewingRecipe;
import mezz.jei.api.recipe.vanilla.IVanillaRecipeFactory;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.component.BeetasticComponents;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadBrewing;
import xedziu.beetastic.mead.MeadContent;
import xedziu.beetastic.mead.MeadDrink;

/**
 * Shows the varieties and mead brewing in JEI. Only the {@code jei_mod_plugin} entrypoint may refer to this class,
 * so that the mod works without JEI.
 */
@JeiPlugin
public class BeetasticJeiPlugin implements IModPlugin {
	@Override
	public Identifier getPluginUid() {
		return Beetastic.id("jei");
	}

	@Override
	public void registerItemSubtypes(ISubtypeRegistration registration) {
		registration.registerSubtypeInterpreter(
			MeadContent.MEAD,
			(stack, context) -> List.of(MeadDrink.profile(stack), MeadDrink.strength(stack))
		);
		// Varieties work in every recipe that takes honey or honeycomb, so only the ingredient list tells them apart;
		// looking up what a variety is used in still finds those recipes.
		for (Item item : List.of(Items.HONEY_BOTTLE, Items.HONEYCOMB)) {
			registration.registerSubtypeInterpreter(
				item,
				(stack, context) -> context == UidContext.Ingredient ? stack.get(BeetasticComponents.NECTAR_PROFILE) : null
			);
		}
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		registration.addRecipes(RecipeTypes.BREWING, meadRecipes(registration.getVanillaRecipeFactory()));
	}

	/** Everything the brewing stand makes of honey: a mead from each bottle, then what the mead can be turned into. */
	private static List<IJeiBrewingRecipe> meadRecipes(IVanillaRecipeFactory factory) {
		List<ItemStack> ingredients = List.of(
			new ItemStack(Items.WHEAT),
			new ItemStack(Items.REDSTONE),
			new ItemStack(Items.GLOWSTONE_DUST)
		);
		List<IJeiBrewingRecipe> recipes = new ArrayList<>();
		for (NectarProfile profile : NectarProfile.values()) {
			addRecipes(factory, NectarProducts.honeyBottle(profile), ingredients, recipes);
		}
		// The meads just found are the inputs of the upgrades.
		for (IJeiBrewingRecipe base : List.copyOf(recipes)) {
			addRecipes(factory, base.getPotionOutput(), ingredients, recipes);
		}
		return recipes;
	}

	private static void addRecipes(
		IVanillaRecipeFactory factory,
		ItemStack source,
		List<ItemStack> ingredients,
		List<IJeiBrewingRecipe> recipes
	) {
		for (ItemStack ingredient : ingredients) {
			ItemStack mead = MeadBrewing.result(source, ingredient);
			if (mead != null) {
				Identifier uid = Beetastic.id("brewing/" + MeadDrink.profile(mead).id().getPath()
					+ "_mead_" + MeadDrink.strength(mead).getSerializedName());
				recipes.add(factory.createBrewingRecipe(List.of(ingredient), source, mead, uid));
			}
		}
	}
}
