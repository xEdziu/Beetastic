package xedziu.beetastic.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import xedziu.beetastic.client.hive.HoneyDrips;

/** Colours the drips that a full hive spawns itself; other sources of honey particles stay vanilla. */
@Mixin(BeehiveBlock.class)
public abstract class BeehiveDripMixin {
	@WrapOperation(
		method = "animateTick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/BeehiveBlock;trySpawnDripParticles(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"
		)
	)
	private void beetastic$colorDrip(BeehiveBlock block, Level level, BlockPos pos, BlockState state, Operation<Void> original) {
		HoneyDrips.spawn(HoneyDrips.colorOf(level, pos), () -> original.call(block, level, pos, state));
	}
}
