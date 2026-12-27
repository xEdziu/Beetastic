package xedziu.beetastic.client.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reaches the layers that a wrapped item model has added, to change their quads. */
@Mixin(ItemStackRenderState.class)
public interface ItemStackRenderStateAccessor {
	@Accessor("layers")
	ItemStackRenderState.LayerRenderState[] beetastic$getLayers();

	@Accessor("activeLayerCount")
	int beetastic$getActiveLayerCount();
}
