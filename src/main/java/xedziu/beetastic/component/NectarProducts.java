package xedziu.beetastic.component;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;

import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadContent;
import xedziu.beetastic.mead.MeadStrength;

public final class NectarProducts {
	private NectarProducts() {
	}

	public static ItemStack honeyBottle(NectarProfile profile) {
		return applyProfile(
			new ItemStack(Items.HONEY_BOTTLE), profile, profile.honeyBottleTranslationKey(), profile.honeyBottleModel());
	}

	public static ItemStack honeycomb(NectarProfile profile, int count) {
		return applyProfile(
			new ItemStack(Items.HONEYCOMB, count), profile, profile.honeycombTranslationKey(), profile.honeycombModel());
	}

	public static ItemStack mead(NectarProfile profile, MeadStrength strength) {
		// The one item definition of mead picks the model by the profile.
		ItemStack stack = applyProfile(new ItemStack(MeadContent.MEAD), profile, MeadContent.translationKey(profile), null);
		if (strength != MeadStrength.BASE) {
			stack.set(BeetasticComponents.MEAD_STRENGTH, strength);
		}
		return stack;
	}

	private static ItemStack applyProfile(ItemStack stack, NectarProfile profile, String nameKey, Identifier model) {
		if (profile.isWildflower()) {
			return stack;
		}

		stack.set(BeetasticComponents.NECTAR_PROFILE, profile.id());
		stack.set(DataComponents.ITEM_NAME, Component.translatable(nameKey));
		if (model != null) {
			stack.set(DataComponents.ITEM_MODEL, model);
		}
		if (profile.rarity() != Rarity.COMMON) {
			stack.set(DataComponents.RARITY, profile.rarity());
		}
		return stack;
	}
}
