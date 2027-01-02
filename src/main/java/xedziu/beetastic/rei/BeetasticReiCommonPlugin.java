package xedziu.beetastic.rei;

import me.shedaniel.rei.api.common.entry.comparison.ItemComparatorRegistry;
import me.shedaniel.rei.api.common.plugins.REICommonPlugin;

import xedziu.beetastic.mead.MeadContent;
import xedziu.beetastic.mead.MeadDrink;

/**
 * Tells the meads apart in REI, in the entry list and in lookups alike. Honey bottles and honeycombs need nothing:
 * REI lists their varieties separately and still finds the vanilla recipes for each of them.
 *
 * <p>In the main source set because a dedicated server with REI loads it too. Only the {@code rei_common} entrypoint
 * may refer to this class, so that the mod works without REI.
 */
public class BeetasticReiCommonPlugin implements REICommonPlugin {
	@Override
	public void registerItemComparators(ItemComparatorRegistry registry) {
		// Hashes of the names, which are the same in every run, unlike those of the enum constants.
		registry.register(
			(context, stack) -> 31L * MeadDrink.profile(stack).id().hashCode()
				+ MeadDrink.strength(stack).getSerializedName().hashCode(),
			MeadContent.MEAD
		);
	}
}
