package xedziu.beetastic.component;

import net.fabricmc.fabric.api.item.v1.ItemComponentTooltipProviderRegistry;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.honey.NectarBatch;
import xedziu.beetastic.mead.MeadStrength;

public final class BeetasticComponents {
	public static final DataComponentType<Identifier> NECTAR_PROFILE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Beetastic.id("nectar_profile"),
		DataComponentType.<Identifier>builder()
			.persistent(Identifier.CODEC)
			.networkSynchronized(Identifier.STREAM_CODEC)
			.build()
	);

	/** Carries a hive's nectar batch while the hive is an item; a placed hive keeps it as an attachment. */
	public static final DataComponentType<NectarBatch> NECTAR_BATCH = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Beetastic.id("nectar_batch"),
		DataComponentType.<NectarBatch>builder()
			.persistent(NectarBatch.CODEC)
			.networkSynchronized(NectarBatch.STREAM_CODEC)
			.build()
	);

	/** How a mead was brewed further; absent on a base mead. */
	public static final DataComponentType<MeadStrength> MEAD_STRENGTH = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Beetastic.id("mead_strength"),
		DataComponentType.<MeadStrength>builder()
			.persistent(MeadStrength.CODEC)
			.networkSynchronized(MeadStrength.STREAM_CODEC)
			.build()
	);

	private BeetasticComponents() {
	}

	public static void initialize() {
		// Loading this class registers its component types.
		// Vanilla's honey level line comes from the block state component.
		ItemComponentTooltipProviderRegistry.addAfter(DataComponents.BLOCK_STATE, NECTAR_BATCH);
	}
}
