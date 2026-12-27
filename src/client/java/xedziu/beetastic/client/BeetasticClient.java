package xedziu.beetastic.client;

import net.fabricmc.api.ClientModInitializer;

import xedziu.beetastic.client.hive.VarietalHives;

public class BeetasticClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		VarietalHives.initialize();
		HoneyBottleTooltip.initialize();
	}
}