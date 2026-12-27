package xedziu.beetastic.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionBrewing;

import xedziu.beetastic.mead.MeadBrewing;

// Fabric's brewing builder only knows recipes between potions, so mead is added to the three questions the stand asks.
@Mixin(PotionBrewing.class)
public class PotionBrewingMixin {
	@ModifyReturnValue(method = "isIngredient", at = @At("RETURN"))
	private boolean beetastic$isMeadIngredient(boolean original, ItemStack ingredient) {
		return original || MeadBrewing.isIngredient(ingredient);
	}

	@ModifyReturnValue(method = "hasMix", at = @At("RETURN"))
	private boolean beetastic$hasMeadMix(boolean original, ItemStack source, ItemStack ingredient) {
		return original || MeadBrewing.result(source, ingredient) != null;
	}

	@ModifyReturnValue(method = "mix", at = @At("RETURN"))
	private ItemStack beetastic$mixMead(ItemStack original, ItemStack ingredient, ItemStack source) {
		ItemStack mead = MeadBrewing.result(source, ingredient);
		return mead == null ? original : mead;
	}
}
