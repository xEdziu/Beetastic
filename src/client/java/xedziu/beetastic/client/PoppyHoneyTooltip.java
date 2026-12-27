package xedziu.beetastic.client;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;

import xedziu.beetastic.component.BeetasticComponents;
import xedziu.beetastic.honey.NectarProfile;

/** Says what poppy honey does: unlike the other effects, a restarted phantom timer cannot be seen. */
final class PoppyHoneyTooltip {
	private PoppyHoneyTooltip() {
	}

	static void initialize() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (stack.is(Items.HONEY_BOTTLE)
				&& NectarProfile.POPPY.id().equals(stack.get(BeetasticComponents.NECTAR_PROFILE))
				// Hidden together with the profile it describes.
				&& stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT)
					.shows(BeetasticComponents.NECTAR_PROFILE)) {
				// Right under the name, above the lines of advanced tooltips.
				lines.add(1, Component.translatable("tooltip.beetastic.poppy_honey_bottle").withStyle(ChatFormatting.GRAY));
			}
		});
	}
}
