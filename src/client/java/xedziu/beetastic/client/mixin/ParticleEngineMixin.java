package xedziu.beetastic.client.mixin;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import xedziu.beetastic.client.hive.HoneyDrips;

/** The only place that sees the particle of a level spawn, after vanilla has decided to create it. */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
	@Inject(method = "createParticle", at = @At("RETURN"))
	private void beetastic$colorDrip(CallbackInfoReturnable<Particle> callback) {
		HoneyDrips.colorNew(callback.getReturnValue());
	}
}
