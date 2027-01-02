package xedziu.beetastic.gametest;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;

import net.minecraft.resources.Identifier;

import xedziu.beetastic.Beetastic;

/** A JEI plugin that only hands the runtime to the test; registered with -Pjei. */
@JeiPlugin
public class JeiRuntimeProbe implements IModPlugin {
	private static volatile IJeiRuntime runtime;

	/** Null outside a world, and until JEI has loaded in one. */
	static IJeiRuntime runtime() {
		return runtime;
	}

	@Override
	public Identifier getPluginUid() {
		return Beetastic.id("gametest");
	}

	@Override
	public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
		runtime = jeiRuntime;
	}

	@Override
	public void onRuntimeUnavailable() {
		runtime = null;
	}
}
