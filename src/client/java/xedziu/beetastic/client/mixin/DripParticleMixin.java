package xedziu.beetastic.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import xedziu.beetastic.client.hive.HoneyDrips;

/** Passes the colour of a hanging honey drip to the falling one, and from that to the landed one. */
@Mixin(targets = {
	"net.minecraft.client.particle.DripParticle$DripHangParticle",
	"net.minecraft.client.particle.DripParticle$HoneyFallAndLandParticle"
})
public abstract class DripParticleMixin implements HoneyDrips.Source {
	@Unique
	private Integer beetastic$dripColor;

	@Override
	public void beetastic$setDripColor(Integer color) {
		this.beetastic$dripColor = color;
	}

	// The hanging drip spawns the next phase before moving, the falling one after it has landed.
	@WrapOperation(
		method = {"preMoveUpdate", "postMoveUpdate"},
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"
		)
	)
	private void beetastic$colorNextPhase(
		ClientLevel level,
		ParticleOptions options,
		double x,
		double y,
		double z,
		double xd,
		double yd,
		double zd,
		Operation<Void> original
	) {
		HoneyDrips.spawn(this.beetastic$dripColor, () -> original.call(level, options, x, y, z, xd, yd, zd));
	}
}
