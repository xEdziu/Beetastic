package xedziu.beetastic.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;

import xedziu.beetastic.mead.MeadBrewing;

// Hoppers ask the block entity, which has its own copy of the menu's list.
@Mixin(BrewingStandBlockEntity.class)
public class BrewingStandBlockEntityMixin {
	@ModifyReturnValue(method = "canPlaceItem", at = @At("RETURN"))
	private boolean beetastic$canPlaceHoneyOrMead(boolean original, int slot, ItemStack stack) {
		// Slots 0 to 2 are the bottle slots.
		return original
			|| slot < 3 && MeadBrewing.isVessel(stack) && ((BrewingStandBlockEntity) (Object) this).getItem(slot).isEmpty();
	}
}
