package xedziu.beetastic.mead;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.Level;

import xedziu.beetastic.component.BeetasticComponents;
import xedziu.beetastic.honey.DrinkEffect;
import xedziu.beetastic.honey.NectarProfile;

/** Drinking a mead: its effect and the tipsiness that comes with it, and the tooltip lines that say so. */
public record MeadDrink() implements ConsumeEffect {
	public static final MeadDrink INSTANCE = new MeadDrink();
	static final ConsumeEffect.Type<MeadDrink> TYPE =
		new ConsumeEffect.Type<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));

	private static final int TIPSY_TICKS = 1200;
	/** For the second mead while tipsy. */
	private static final int NAUSEA_TICKS = 200;
	/** For every further one. */
	private static final int HEAVY_NAUSEA_TICKS = 300;

	@Override
	public ConsumeEffect.Type<MeadDrink> getType() {
		return TYPE;
	}

	@Override
	public boolean apply(Level level, ItemStack stack, LivingEntity drinker) {
		MobEffectInstance tipsy = drinker.getEffect(MeadContent.TIPSY);
		boolean drunk = tipsy != null && tipsy.getAmplifier() > 0;
		// One mead too many does nothing good.
		if (!drunk) {
			MeadEffects.Version version = version(stack);
			if (version.status() != null) {
				version.status().apply(drinker);
			}
			version.extra().apply(drinker);
		}

		if (tipsy != null) {
			drinker.addEffect(new MobEffectInstance(MobEffects.NAUSEA, drunk ? HEAVY_NAUSEA_TICKS : NAUSEA_TICKS));
		}
		drinker.addEffect(tipsiness(tipsy == null ? 0 : 1).instance());
		return true;
	}

	/** Written like a potion's: the good effect, then the tipsiness. */
	public static void addTooltip(ItemStack stack, Consumer<Component> lines, float tickRate) {
		describe(stack, List.of(tipsiness(0).instance()), lines, tickRate);
	}

	/** The lines of {@link #addTooltip} without the tipsiness every mead brings. */
	public static void addEffectTooltip(ItemStack stack, Consumer<Component> lines, float tickRate) {
		describe(stack, List.of(), lines, tickRate);
	}

	/** The line of the tipsiness one mead brings. */
	public static void addTipsinessTooltip(Consumer<Component> lines, float tickRate) {
		PotionContents.addPotionTooltip(List.of(tipsiness(0).instance()), lines, 1.0F, tickRate);
	}

	private static void describe(
		ItemStack stack, List<MobEffectInstance> alongside, Consumer<Component> lines, float tickRate
	) {
		MeadEffects.Version version = version(stack);
		List<MobEffectInstance> statuses = new ArrayList<>();
		if (version.status() != null) {
			statuses.add(version.status().instance());
		}
		// A text of the mod goes between the two, so they are written separately around it.
		if (version.extra() != DrinkEffect.NONE) {
			if (!statuses.isEmpty()) {
				PotionContents.addPotionTooltip(statuses, lines, 1.0F, tickRate);
				statuses.clear();
			}
			version.extra().addTooltip(
				"tooltip.beetastic." + profile(stack).id().getPath() + "_mead", lines, tickRate);
		}
		statuses.addAll(alongside);
		// An empty list would be written as "No Effects".
		if (!statuses.isEmpty()) {
			PotionContents.addPotionTooltip(statuses, lines, 1.0F, tickRate);
		}
	}

	private static DrinkEffect.Status tipsiness(int amplifier) {
		return new DrinkEffect.Status(MeadContent.TIPSY, TIPSY_TICKS, amplifier);
	}

	public static NectarProfile profile(ItemStack stack) {
		// A mead without the component is wildflower mead.
		return NectarProfile.fromId(stack.get(BeetasticComponents.NECTAR_PROFILE));
	}

	public static MeadStrength strength(ItemStack stack) {
		return stack.getOrDefault(BeetasticComponents.MEAD_STRENGTH, MeadStrength.BASE);
	}

	private static MeadEffects.Version version(ItemStack stack) {
		return MeadEffects.version(profile(stack), strength(stack));
	}
}
