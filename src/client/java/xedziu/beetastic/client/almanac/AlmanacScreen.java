package xedziu.beetastic.client.almanac;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;

/** Vanilla's book screen with the almanac's pages, written when it is opened. */
public final class AlmanacScreen extends BookViewScreen {
	private final List<Component> pages;

	private AlmanacScreen(List<Component> pages) {
		super(new BookViewScreen.BookAccess(pages));
		this.pages = pages;
	}

	public static void open() {
		Minecraft client = Minecraft.getInstance();
		client.gui.setScreen(new AlmanacScreen(AlmanacPages.write(client)));
	}

	public List<Component> pages() {
		return this.pages;
	}
}
