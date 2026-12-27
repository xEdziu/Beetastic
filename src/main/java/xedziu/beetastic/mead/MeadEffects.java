package xedziu.beetastic.mead;

import static xedziu.beetastic.mead.MeadStrength.BASE;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;

import xedziu.beetastic.honey.DrinkEffect;
import xedziu.beetastic.honey.NectarProfile;

/** What each mead does when drunk. Durations are in ticks and are half of the matching potion's. */
public final class MeadEffects {
	private MeadEffects() {
	}

	// A switch without a default, so a new nectar profile without its mead does not compile.
	private static Mead of(NectarProfile profile) {
		return switch (profile) {
			case WILDFLOWER -> new Mead(status(MobEffects.LUCK, 1800, 0), null, null);
			case DANDELION -> new Mead(filling(7.2F, ""), null, filling(12.0F, "_strong"));
			case CORNFLOWER -> new Mead(
				status(MobEffects.SPEED, 1800, 0), status(MobEffects.SPEED, 4800, 0), status(MobEffects.SPEED, 900, 1));
			// Besides night vision it does what poppy honey does.
			case POPPY -> new Mead(
				new Version(nightVision(1800), honey(NectarProfile.POPPY)),
				new Version(nightVision(4800), honey(NectarProfile.POPPY)),
				null);
			case ORCHID -> new Mead(
				status(MobEffects.BREATH_OF_THE_NAUTILUS, 1800, 0), status(MobEffects.BREATH_OF_THE_NAUTILUS, 4800, 0), null);
			case ALLIUM -> new Mead(
				status(MobEffects.FIRE_RESISTANCE, 1800, 0), status(MobEffects.FIRE_RESISTANCE, 4800, 0), null);
			case DAISY -> new Mead(
				status(MobEffects.REGENERATION, 450, 0),
				status(MobEffects.REGENERATION, 900, 0),
				status(MobEffects.REGENERATION, 225, 1));
			// Deliberately no Haste II.
			case SUNFLOWER -> new Mead(status(MobEffects.HASTE, 1800, 0), status(MobEffects.HASTE, 4800, 0), null);
			// It does not remove Wither as dark honey does.
			case DARK -> new Mead(status(MobEffects.RESISTANCE, 900, 0), status(MobEffects.RESISTANCE, 1800, 0), null);
		};
	}

	/** The strengths the mead of this profile can have, the base one first. */
	public static List<MeadStrength> strengths(NectarProfile profile) {
		return Arrays.stream(MeadStrength.values()).filter(strength -> has(profile, strength)).toList();
	}

	public static boolean has(NectarProfile profile, MeadStrength strength) {
		return of(profile).version(strength) != null;
	}

	/** A strength this profile does not have, which only commands can make, counts as the base one. */
	static Version version(NectarProfile profile, MeadStrength strength) {
		Mead mead = of(profile);
		return mead.version(has(profile, strength) ? strength : BASE);
	}

	private static Version status(Holder<MobEffect> effect, int ticks, int amplifier) {
		return new Version(new DrinkEffect.Status(effect, ticks, amplifier), DrinkEffect.NONE);
	}

	private static DrinkEffect.Status nightVision(int ticks) {
		return new DrinkEffect.Status(MobEffects.NIGHT_VISION, ticks, 0);
	}

	// The only mead that feeds. The suffix gives a version that feeds better a tooltip text of its own.
	private static Version filling(float saturation, String textSuffix) {
		return new Version(null, new DrinkEffect() {
			@Override
			public void apply(LivingEntity drinker) {
				if (drinker instanceof Player player) {
					player.getFoodData().eat(new FoodProperties(6, saturation, true));
				}
			}

			@Override
			public void addTooltip(String textKey, Consumer<Component> lines, float tickRate) {
				DrinkEffect.super.addTooltip(textKey + textSuffix, lines, tickRate);
			}
		});
	}

	private static DrinkEffect honey(NectarProfile profile) {
		return new DrinkEffect() {
			@Override
			public void apply(LivingEntity drinker) {
				profile.applyDrinkEffect(drinker);
			}

			@Override
			public void addTooltip(String textKey, Consumer<Component> lines, float tickRate) {
				profile.addDrinkTooltip(lines, tickRate);
			}
		};
	}

	/** The status effect, if any, and whatever else happens. */
	record Version(DrinkEffect.Status status, DrinkEffect extra) {
	}

	private record Mead(Version base, Version longer, Version stronger) {
		Version version(MeadStrength strength) {
			return switch (strength) {
				case BASE -> this.base;
				case LONG -> this.longer;
				case STRONG -> this.stronger;
			};
		}
	}
}
