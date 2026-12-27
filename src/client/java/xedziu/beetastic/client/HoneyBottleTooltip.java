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

/** Says on a varietal honey bottle what drinking it does, the way potions do. */
final class HoneyBottleTooltip {
	private HoneyBottleTooltip() {
	}

	static void initialize() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (stack.is(Items.HONEY_BOTTLE)
				// Hidden together with the profile it describes.
				&& stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT)
					.shows(BeetasticComponents.NECTAR_PROFILE)) {
				List<Component> effect = new ArrayList<>();
				// A bottle without the component is wildflower honey, which has no lines.
				NectarProfile.fromId(stack.get(BeetasticComponents.NECTAR_PROFILE))
					.addDrinkTooltip(effect::add, context.tickRate());
				// Right under the name, above the lines of advanced tooltips.
				lines.addAll(1, effect);
			}
		});
	}
}
