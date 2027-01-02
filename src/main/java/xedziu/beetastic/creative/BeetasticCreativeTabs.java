package xedziu.beetastic.creative;

import java.util.Arrays;
import java.util.List;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.almanac.AlmanacItem;
import xedziu.beetastic.block.BeetasticBlocks;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadEffects;

public final class BeetasticCreativeTabs {
	private BeetasticCreativeTabs() {
	}

	public static void initialize() {
		Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			Beetastic.id(Beetastic.MOD_ID),
			FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.beetastic"))
				.icon(() -> NectarProducts.honeyBottle(NectarProfile.DANDELION))
				.displayItems((parameters, output) -> {
					output.acceptAll(honeyBottles());
					output.acceptAll(honeycombs());
					output.accept(BeetasticBlocks.HONEY_CAKE_ITEM);
					output.acceptAll(meads());
					output.accept(AlmanacItem.BEEKEEPERS_ALMANAC);
				})
				.build()
		);
	}

	private static List<ItemStack> honeyBottles() {
		return varietalProfiles().stream().map(NectarProducts::honeyBottle).toList();
	}

	private static List<ItemStack> honeycombs() {
		return varietalProfiles().stream().map(profile -> NectarProducts.honeycomb(profile, 1)).toList();
	}

	private static List<ItemStack> meads() {
		return Arrays.stream(NectarProfile.values())
			.flatMap(profile -> MeadEffects.strengths(profile).stream()
				.map(strength -> NectarProducts.mead(profile, strength)))
			.toList();
	}

	private static List<NectarProfile> varietalProfiles() {
		return Arrays.stream(NectarProfile.values()).filter(profile -> !profile.isWildflower()).toList();
	}
}
