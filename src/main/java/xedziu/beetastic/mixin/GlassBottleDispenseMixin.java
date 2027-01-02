package xedziu.beetastic.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarHarvest;

/** The target is the anonymous glass bottle behavior registered in {@code DispenseItemBehavior.bootStrap()}. */
@Mixin(targets = "net.minecraft.core.dispenser.DispenseItemBehavior$9")
public abstract class GlassBottleDispenseMixin {
	// The only item stack constructed here is the honey bottle of a successful hive harvest.
	@ModifyExpressionValue(
		method = "execute",
		at = @At(value = "NEW", target = "(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/item/ItemStack;")
	)
	private ItemStack beetastic$fillVarietalHoneyBottle(ItemStack original, @Local(argsOnly = true) BlockSource source) {
		// Another mod may have put something else here.
		if (!original.is(Items.HONEY_BOTTLE)) {
			return original;
		}

		BlockPos hivePos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
		return NectarProducts.withProfile(original, NectarHarvest.takeProfile(source.level().getBlockEntity(hivePos)));
	}
}
