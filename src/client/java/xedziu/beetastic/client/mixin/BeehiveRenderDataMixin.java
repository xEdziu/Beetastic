package xedziu.beetastic.client.mixin;

import net.fabricmc.fabric.api.blockgetter.v2.RenderDataBlockEntity;

import net.minecraft.world.level.block.entity.BeehiveBlockEntity;

import org.spongepowered.asm.mixin.Mixin;

import xedziu.beetastic.honey.NectarHarvest;

/** Snapshots the hive's honey variety for the chunk meshing threads. */
@Mixin(BeehiveBlockEntity.class)
public abstract class BeehiveRenderDataMixin implements RenderDataBlockEntity {
	@Override
	public Object getRenderData() {
		return NectarHarvest.peekProfile((BeehiveBlockEntity)(Object)this);
	}
}
