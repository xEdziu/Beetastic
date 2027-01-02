package xedziu.beetastic.mead;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;

/** What the brewing stand does with honey and mead. The mixins add it to vanilla's potion brewing. */
public final class MeadBrewing {
	private MeadBrewing() {
	}

	/** One brewing step: what stands in the bottle slot, what is put on top and what the bottle becomes. */
	public record Recipe(ItemStack input, ItemStack ingredient, ItemStack output) {
	}

	/**
	 * Everything the brewing stand makes of honey: a mead from each bottle, then what the mead can be turned into.
	 * For recipe viewers, which cannot see what the mixins add.
	 */
	public static List<Recipe> recipes() {
		List<ItemStack> ingredients = List.of(
			new ItemStack(Items.WHEAT),
			new ItemStack(Items.REDSTONE),
			new ItemStack(Items.GLOWSTONE_DUST)
		);
		List<Recipe> recipes = new ArrayList<>();
		for (NectarProfile profile : NectarProfile.values()) {
			addRecipes(NectarProducts.honeyBottle(profile), ingredients, recipes);
		}
		// The meads just found are the inputs of the upgrades.
		for (Recipe base : List.copyOf(recipes)) {
			addRecipes(base.output(), ingredients, recipes);
		}
		return recipes;
	}

	private static void addRecipes(ItemStack source, List<ItemStack> ingredients, List<Recipe> recipes) {
		for (ItemStack ingredient : ingredients) {
			ItemStack mead = result(source, ingredient);
			if (mead != null) {
				recipes.add(new Recipe(source, ingredient, mead));
			}
		}
	}

	/** Redstone and glowstone dust are vanilla ingredients already. */
	public static boolean isIngredient(ItemStack ingredient) {
		return ingredient.is(Items.WHEAT);
	}

	/** Whether the stack may stand in a bottle slot, besides what vanilla allows there. */
	public static boolean isVessel(ItemStack stack) {
		return stack.is(Items.HONEY_BOTTLE) || stack.is(MeadContent.MEAD);
	}

	/** What the ingredient turns the bottle into, or null when it stays as it is. */
	public static ItemStack result(ItemStack source, ItemStack ingredient) {
		// Honey and mead stack; a slot that was given more than one is left alone rather than lose any.
		if (source.getCount() != 1 || !isVessel(source)) {
			return null;
		}

		NectarProfile profile = MeadDrink.profile(source);
		if (source.is(Items.HONEY_BOTTLE)) {
			return isIngredient(ingredient) ? NectarProducts.mead(profile, MeadStrength.BASE) : null;
		}

		MeadStrength strength = ingredient.is(Items.REDSTONE) ? MeadStrength.LONG
			: ingredient.is(Items.GLOWSTONE_DUST) ? MeadStrength.STRONG
			: null;
		if (strength == null || MeadDrink.strength(source) != MeadStrength.BASE || !MeadEffects.has(profile, strength)) {
			return null;
		}
		return NectarProducts.mead(profile, strength);
	}
}
