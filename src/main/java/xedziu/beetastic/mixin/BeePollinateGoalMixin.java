package xedziu.beetastic.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.world.entity.animal.bee.Bee;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import xedziu.beetastic.honey.NectarDelivery;

/** The goal calls {@code setHasNectar} only when a pollination completes; loading a bee calls it elsewhere. */
@Mixin(targets = "net.minecraft.world.entity.animal.bee.Bee$BeePollinateGoal")
public abstract class BeePollinateGoalMixin {
	@WrapOperation(
		method = "stop",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/bee/Bee;setHasNectar(Z)V")
	)
	private void beetastic$rememberPollinatedFlower(Bee bee, boolean hasNectar, Operation<Void> original) {
		original.call(bee, hasNectar);
		NectarDelivery.rememberFlower(bee);
	}
}
