package xedziu.beetastic.mixin;

import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import xedziu.beetastic.honey.HiveBatchTransport;

@Mixin(BeehiveBlockEntity.class)
public abstract class BeehiveBlockEntityMixin {
	@Inject(method = "collectImplicitComponents", at = @At("TAIL"))
	private void beetastic$collectNectarBatch(DataComponentMap.Builder components, CallbackInfo info) {
		HiveBatchTransport.collect((BeehiveBlockEntity)(Object)this, components);
	}

	@Inject(method = "applyImplicitComponents", at = @At("TAIL"))
	private void beetastic$applyNectarBatch(DataComponentGetter components, CallbackInfo info) {
		HiveBatchTransport.apply((BeehiveBlockEntity)(Object)this, components);
	}
}
