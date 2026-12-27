package xedziu.beetastic.honey;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.alchemy.PotionContents;

/** One thing drinking a honey or a mead does, and the tooltip lines that say so. */
@FunctionalInterface
public interface DrinkEffect {
	DrinkEffect NONE = new DrinkEffect() {
		@Override
		public void apply(LivingEntity drinker) {
		}

		@Override
		public void addTooltip(String textKey, Consumer<Component> lines, float tickRate) {
		}
	};

	void apply(LivingEntity drinker);

	/** An effect that vanilla cannot describe says it in its own text, coloured like a beneficial effect. */
	default void addTooltip(String textKey, Consumer<Component> lines, float tickRate) {
		lines.accept(Component.translatable(textKey).withStyle(MobEffectCategory.BENEFICIAL.getTooltipFormatting()));
	}

	/** A status effect, described by vanilla exactly as on a potion. */
	record Status(Holder<MobEffect> effect, int ticks, int amplifier) implements DrinkEffect {
		@Override
		public void apply(LivingEntity drinker) {
			drinker.addEffect(this.instance());
		}

		@Override
		public void addTooltip(String textKey, Consumer<Component> lines, float tickRate) {
			PotionContents.addPotionTooltip(List.of(this.instance()), lines, 1.0F, tickRate);
		}

		public MobEffectInstance instance() {
			return new MobEffectInstance(this.effect, this.ticks, this.amplifier);
		}
	}
}
