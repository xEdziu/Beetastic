package xedziu.beetastic.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarHarvest;
import xedziu.beetastic.honey.NectarProfile;

/** Replaces only the harvested product; vanilla does everything else. */
@Mixin(BeehiveBlock.class)
public abstract class BeehiveBlockMixin {
	// Shared by the player's and the dispenser's shears.
	@WrapMethod(method = "dropHoneycomb")
	private static void beetastic$dropVarietalHoneycomb(
		ServerLevel level,
		ItemStack tool,
		BlockState state,
		BlockEntity blockEntity,
		Entity entity,
		BlockPos pos,
		Operation<Void> original
	) {
		NectarProfile profile = NectarHarvest.takeProfile(blockEntity);
		if (profile.isWildflower()) {
			// Keeps the vanilla loot table, including data pack changes to it.
			original.call(level, tool, state, blockEntity, entity, pos);
		} else {
			Block.popResource(level, pos, NectarProducts.honeycomb(profile, 3));
		}
	}

	// The only item stacks constructed there are the honey bottle of a player's harvest, one per way of handing it over.
	@ModifyExpressionValue(
		method = "useItemOn",
		at = @At(value = "NEW", target = "(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/item/ItemStack;")
	)
	private ItemStack beetastic$fillVarietalHoneyBottle(
		ItemStack original,
		@Local(argsOnly = true) Level level,
		@Local(argsOnly = true) BlockPos pos,
		@Share("profile") LocalRef<NectarProfile> profile
	) {
		// A failed Inventory.add constructs a second bottle, after the batch has already been consumed.
		if (profile.get() == null) {
			profile.set(NectarHarvest.takeProfile(level.getBlockEntity(pos)));
		}

		return NectarProducts.honeyBottle(profile.get());
	}
}
