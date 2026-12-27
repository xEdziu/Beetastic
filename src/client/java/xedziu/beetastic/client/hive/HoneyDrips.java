package xedziu.beetastic.client.hive;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;

import xedziu.beetastic.client.mixin.SingleQuadParticleAccessor;
import xedziu.beetastic.honey.NectarHarvest;

/**
 * Colours the honey dripping from a full varietal hive. Vanilla spawns each phase of a drip through the level, which
 * does not hand the particle back, so the colour is held here for the duration of the call that spawns it.
 */
public final class HoneyDrips {
	// The red of vanilla's hanging drip; the falling and landed ones are darker in proportion to theirs.
	private static final float VANILLA_HANGING_RED = 0.622F;

	// Null outside of a varietal spawn. Particles are spawned on the client thread only.
	private static Integer spawnColor;

	private HoneyDrips() {
	}

	/** The drip colour of the hive at the position, or null when its drips stay vanilla. */
	public static Integer colorOf(BlockGetter level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive
			? NectarHarvest.peekProfile(hive).dripColor()
			: null;
	}

	/** Runs a spawn of drip particles in the given colour; null leaves them as they are. */
	public static void spawn(Integer color, Runnable spawn) {
		Integer previous = spawnColor;
		spawnColor = color;
		try {
			spawn.run();
		} finally {
			spawnColor = previous;
		}
	}

	/** Applies the colour of the spawn in progress, if any, to a freshly created particle. */
	public static void colorNew(Particle particle) {
		if (spawnColor == null || !(particle instanceof SingleQuadParticle quad)) {
			return;
		}

		float brightness = ((SingleQuadParticleAccessor) quad).beetastic$getRed() / VANILLA_HANGING_RED;
		quad.setColor(
			ARGB.redFloat(spawnColor) * brightness,
			ARGB.greenFloat(spawnColor) * brightness,
			ARGB.blueFloat(spawnColor) * brightness
		);
		if (particle instanceof Source source) {
			source.beetastic$setDripColor(spawnColor);
		}
	}

	/** A drip particle that spawns the next phase and passes its colour on. */
	public interface Source {
		void beetastic$setDripColor(Integer color);
	}
}
