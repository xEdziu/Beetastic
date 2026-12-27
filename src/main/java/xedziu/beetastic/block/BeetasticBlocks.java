package xedziu.beetastic.block;

import net.fabricmc.fabric.api.registry.CompostableRegistry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

import xedziu.beetastic.Beetastic;

public final class BeetasticBlocks {
	public static final Block HONEY_CAKE = Blocks.register(
		ResourceKey.create(Registries.BLOCK, Beetastic.id("honey_cake")),
		HoneyCakeBlock::new,
		// Like vanilla's cake, a broken one drops nothing.
		BlockBehaviour.Properties.ofFullCopy(Blocks.CAKE).noLootTable()
	);

	public static final Item HONEY_CAKE_ITEM = registerBlockItem(HONEY_CAKE, new Item.Properties().stacksTo(1));

	private BeetasticBlocks() {
	}

	public static void initialize() {
		// Loading this class registers the blocks and their items.
		CompostableRegistry.INSTANCE.add(HONEY_CAKE_ITEM, 1.0F);
	}

	private static Item registerBlockItem(Block block, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BuiltInRegistries.BLOCK.getKey(block));
		return Registry.register(
			BuiltInRegistries.ITEM, key, new BlockItem(block, properties.setId(key).useBlockDescriptionPrefix())
		);
	}
}
