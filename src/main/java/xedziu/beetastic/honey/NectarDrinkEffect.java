package xedziu.beetastic.honey;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.Level;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.component.BeetasticComponents;

/**
 * Applies the drink effect of the consumed bottle's nectar profile. It is part of the default components of every
 * honey bottle, so no numbers are stored in stacks and balance changes also reach existing bottles.
 */
public record NectarDrinkEffect() implements ConsumeEffect {
	public static final NectarDrinkEffect INSTANCE = new NectarDrinkEffect();

	private static final ConsumeEffect.Type<NectarDrinkEffect> TYPE = Registry.register(
		BuiltInRegistries.CONSUME_EFFECT_TYPE,
		Beetastic.id("nectar_drink"),
		new ConsumeEffect.Type<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE))
	);

	public static void initialize() {
		DefaultItemComponentEvents.MODIFY.register(context -> context.modify(Items.HONEY_BOTTLE, components ->
			components.set(DataComponents.CONSUMABLE, appendTo(components.get(DataComponents.CONSUMABLE)))
		));
	}

	@Override
	public ConsumeEffect.Type<NectarDrinkEffect> getType() {
		return TYPE;
	}

	@Override
	public boolean apply(Level level, ItemStack stack, LivingEntity drinker) {
		// A bottle without the component is wildflower honey.
		NectarProfile profile = NectarProfile.fromId(stack.get(BeetasticComponents.NECTAR_PROFILE));
		profile.applyDrinkEffect(drinker);
		return !profile.isWildflower();
	}

	private static Consumable appendTo(Consumable consumable) {
		List<ConsumeEffect> effects = new ArrayList<>(consumable.onConsumeEffects());
		effects.add(INSTANCE);
		return new Consumable(
			consumable.consumeSeconds(),
			consumable.animation(),
			consumable.sound(),
			consumable.hasConsumeParticles(),
			List.copyOf(effects)
		);
	}
}
