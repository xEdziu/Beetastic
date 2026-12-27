package xedziu.beetastic.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.world.item.ItemStack;

import xedziu.beetastic.mead.MeadBrewing;

// The bottle slots of the menu accept a fixed list of items; they already hold one item at most.
@Mixin(targets = "net.minecraft.world.inventory.BrewingStandMenu$PotionSlot")
public class BrewingStandPotionSlotMixin {
	@ModifyReturnValue(method = "mayPlaceItem", at = @At("RETURN"))
	private static boolean beetastic$mayPlaceHoneyOrMead(boolean original, ItemStack stack) {
		return original || MeadBrewing.isVessel(stack);
	}
}
