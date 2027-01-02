package xedziu.beetastic.client;

import net.fabricmc.api.ClientModInitializer;

import xedziu.beetastic.almanac.AlmanacItem;
import xedziu.beetastic.client.almanac.AlmanacScreen;
import xedziu.beetastic.client.hive.VarietalHives;

public class BeetasticClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		VarietalHives.initialize();
		DrinkTooltip.initialize();
		AlmanacItem.setScreen(AlmanacScreen::open);
	}
}