package dev.voidvisuals.mixin;

import dev.voidvisuals.fx.Clarity;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Partikel-Filter: erzeugt unerwuenschte Partikel gar nicht erst. Das spart auch FPS. */
@Mixin(ParticleEngine.class)
public class ParticleEngineMixin {
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true, require = 0)
    private void voidvisuals$filter(ParticleOptions options, double x, double y, double z, double vx, double vy, double vz,
                                    CallbackInfoReturnable<Particle> cir) {
        if (Clarity.shouldDrop(options)) {
            cir.setReturnValue(null);
        }
    }
}
