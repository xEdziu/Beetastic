package xedziu.beetastic.mixin;

import java.util.function.BiConsumer;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarHarvest;
import xedziu.beetastic.honey.NectarProfile;

/** Replaces only the harvested product; vanilla does everything else. */
@Mixin(BeehiveBlock.class)
public abstract class BeehiveBlockMixin {
	// Shared by the player's and the dispenser's shears. The loot table, which data packs may change, still decides what
	// drops; only its honeycombs take the variety.
	@WrapOperation(
		method = "dropHoneycomb",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/BeehiveBlock;dropFromBlockInteractLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/item/ItemInstance;Lnet/minecraft/world/entity/Entity;Ljava/util/function/BiConsumer;)Z"
		)
	)
	private static boolean beetastic$dropVarietalHoneycomb(
		ServerLevel level,
		ResourceKey<LootTable> table,
		BlockState state,
		BlockEntity blockEntity,
		ItemInstance tool,
		Entity entity,
		BiConsumer<ServerLevel, ItemStack> dropper,
		Operation<Boolean> original
	) {
		NectarProfile profile = NectarHarvest.takeProfile(blockEntity);
		BiConsumer<ServerLevel, ItemStack> varietal = (dropLevel, stack) ->
			dropper.accept(dropLevel, NectarProducts.withProfile(stack, profile));
		return original.call(level, table, state, blockEntity, tool, entity, varietal);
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
		// Another mod may have put something else here.
		if (!original.is(Items.HONEY_BOTTLE)) {
			return original;
		}

		// A failed Inventory.add constructs a second bottle, after the batch has already been consumed.
		if (profile.get() == null) {
			profile.set(NectarHarvest.takeProfile(level.getBlockEntity(pos)));
		}

		return NectarProducts.withProfile(original, profile.get());
	}
}
