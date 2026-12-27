package xedziu.beetastic.mead;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.honey.NectarProfile;

/** The mead item and the tipsiness it brings. */
public final class MeadContent {
	public static final Holder<MobEffect> TIPSY = Registry.registerForHolder(
		BuiltInRegistries.MOB_EFFECT,
		Beetastic.id("tipsy"),
		// The constructor is protected; the effect itself does nothing.
		new MobEffect(MobEffectCategory.HARMFUL, 0xC9861A) {
		}
	);

	public static final Item MEAD = registerMead();

	private MeadContent() {
	}

	public static void initialize() {
		// Loading this class registers the effect and the item.
		Registry.register(BuiltInRegistries.CONSUME_EFFECT_TYPE, Beetastic.id("mead_drink"), MeadDrink.TYPE);
	}

	public static String translationKey(NectarProfile profile) {
		return profile.isWildflower()
			? MEAD.getDescriptionId()
			: "item.beetastic." + profile.id().getPath() + "_mead";
	}

	private static Item registerMead() {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Beetastic.id("mead"));
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties()
			.setId(key)
			.stacksTo(16)
			.usingConvertsTo(Items.GLASS_BOTTLE)
			// Without a food component it can be drunk on a full stomach.
			.component(DataComponents.CONSUMABLE, Consumables.defaultDrink().onConsume(MeadDrink.INSTANCE).build())
		));
	}
}
