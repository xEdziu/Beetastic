package xedziu.beetastic.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.ShearsDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarHarvest;
import xedziu.beetastic.honey.NectarProfile;

@Mixin(ShearsDispenseItemBehavior.class)
public abstract class ShearsDispenseMixin {
	@WrapOperation(
		method = "tryShearBeehive",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/BeehiveBlock;dropHoneycomb(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/BlockPos;)V"
		)
	)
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
}
