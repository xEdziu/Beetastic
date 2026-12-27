package xedziu.beetastic.client.mixin;

import net.minecraft.client.particle.SingleQuadParticle;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads the colour of a particle. */
@Mixin(SingleQuadParticle.class)
public interface SingleQuadParticleAccessor {
	@Accessor("rCol")
	float beetastic$getRed();

	@Accessor("gCol")
	float beetastic$getGreen();

	@Accessor("bCol")
	float beetastic$getBlue();
}
