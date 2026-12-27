package xedziu.beetastic.client;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;

import xedziu.beetastic.component.BeetasticComponents;
import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadContent;
import xedziu.beetastic.mead.MeadDrink;

/** Says on a honey bottle or a mead what drinking it does, the way potions do. */
final class DrinkTooltip {
	private DrinkTooltip() {
	}

	static void initialize() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			boolean honey = stack.is(Items.HONEY_BOTTLE);
			if ((honey || stack.is(MeadContent.MEAD))
				// Hidden together with the profile it describes.
				&& stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT)
					.shows(BeetasticComponents.NECTAR_PROFILE)) {
				List<Component> effect = new ArrayList<>();
				if (honey) {
					// A bottle without the component is wildflower honey, which has no lines.
					NectarProfile.fromId(stack.get(BeetasticComponents.NECTAR_PROFILE))
						.addDrinkTooltip(effect::add, context.tickRate());
				} else {
					MeadDrink.addTooltip(stack, effect::add, context.tickRate());
				}
				// Right under the name, above the lines of advanced tooltips.
				lines.addAll(1, effect);
			}
		});
	}
}
